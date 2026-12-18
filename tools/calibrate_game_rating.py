#!/usr/bin/env python3
"""
Measures how the accuracy of a game relates to the strength that played it, so that a
report can give each side a game rating on the app's Elo scale.

The players are the app's own opponent levels, whose strength calibrate_elo.py measured
on Stockfish's scale (EngineLadder.kt). Each level plays the levels next to it from the
starting position, the first moves picked among the plausible ones, as players follow
theory. The app then analyses every game exactly as a report does (GameRatingCalibration
in :core's tests: the same Stockfish, the same settings, Lichess's accuracy), and the fit
reads, for each accuracy, the strength whose typical game has that accuracy (the median
accuracy of each level, smoothed, made to rise with the level, and read between the levels).

  calibrate_game_rating.py play --games rating-games.tsv [--per-pair 6] [--workers 4]
  (analyse: gradle :core:test --tests '*GameRatingCalibration*' with -DgameRating.games=... )
  calibrate_game_rating.py fit --games rating-games.tsv --analysed rating-analysed.tsv

Needs python-chess, numpy and a Stockfish binary with its network (STOCKFISH, EVALFILE).
"""

import argparse
import math
import multiprocessing
import os
import random
import sys
import zlib

import chess
import chess.engine

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import calibrate_elo as ce  # noqa: E402

# The app's levels and their measured strength (EngineLadder.kt). Stockfish's UCI_Elo
# levels are read at their label, as the ladder does between its anchors.
LEVELS = [
    ("sampled-1-12-360", 354), ("sampled-1-12-310", 429), ("sampled-1-10-260", 559),
    ("sampled-1-10-220", 640), ("sampled-2-9-275", 720), ("sampled-2-9-230", 769),
    ("sampled-3-8-280", 877), ("sampled-2-9-160", 980), ("sampled-3-8-200", 1023),
    ("sampled-4-7-240", 1099), ("sampled-4-7-205", 1157), ("sampled-3-7-130", 1289),
    ("skill-1320", 1320), ("skill-1460", 1460), ("skill-1600", 1600), ("skill-1750", 1750),
    ("skill-1900", 1900), ("skill-2050", 2050), ("skill-2200", 2200), ("skill-2350", 2350),
    ("skill-2500", 2500), ("skill-2700", 2700),
    ("full-7", 2803), ("full-8", 2908), ("full-10", 3121), ("full-12", 3219), ("full-14", 3315),
]
ELO = dict(LEVELS)


def opening_moves(engine, rng):
    """6 to 9 plies from the start, each among the moves within 40 centipawns of the best."""
    board = chess.Board()
    for _ in range(rng.choice([6, 7, 8, 9])):
        infos = engine.analyse(board, chess.engine.Limit(depth=8), multipv=4)
        best = ce.centipawns(infos[0]["score"].relative)
        moves = [i["pv"][0] for i in infos if i.get("pv") and best - ce.centipawns(i["score"].relative) <= 40]
        board.push(rng.choice(moves))
    return board.move_stack


def play_chunk(chunk):
    """Games of one pairing on the same two engines, each from its own opening."""
    names = sorted({chunk[0][1], chunk[0][2]})
    engines = {name: ce.Engine(ce.parse_player(name)) for name in names}
    helper = chess.engine.SimpleEngine.popen_uci(ce.STOCKFISH)
    helper.configure({"Threads": 1, "Hash": 16, **({"EvalFile": ce.EVALFILE} if ce.EVALFILE else {})})
    lines = []
    try:
        for game_id, white, black, seed in chunk:
            opening = opening_moves(helper, random.Random(seed))
            board = chess.Board()
            for move in opening:
                board.push(move)
            for engine in engines.values():
                engine.new_game()
            sides = {chess.WHITE: engines[white], chess.BLACK: engines[black]}
            while not board.is_game_over(claim_draw=True) and board.ply() < 300:
                move, _ = sides[board.turn].move(board)
                board.push(move)
            result = board.result(claim_draw=True) if board.is_game_over(claim_draw=True) else "1/2-1/2"
            moves = " ".join(m.uci() for m in board.move_stack)
            lines.append(f"{game_id}\t{white}\t{black}\t{result}\t{moves}")
    finally:
        for engine in list(engines.values()):
            engine.close()
        helper.quit()
    return lines


def command_play(args):
    done = set()
    if os.path.exists(args.games):
        with open(args.games) as f:
            done = {line.split("\t", 1)[0] for line in f if line.strip()}
    tasks = []
    for i, (a, _) in enumerate(LEVELS):
        for step in (1, 2):
            if i + step >= len(LEVELS):
                continue
            b = LEVELS[i + step][0]
            for g in range(args.per_pair):
                game_id = f"{a}~{b}~{g}"
                if game_id in done:
                    continue
                white, black = (a, b) if g % 2 == 0 else (b, a)
                tasks.append((game_id, white, black, zlib.crc32(game_id.encode())))
    by_pair = {}
    for task in tasks:
        by_pair.setdefault(tuple(sorted(task[1:3])), []).append(task)
    chunks = [games[i:i + 3] for games in by_pair.values() for i in range(0, len(games), 3)]
    random.Random(1).shuffle(chunks)
    print(f"{len(tasks)} games to play", flush=True)
    played = 0
    with multiprocessing.Pool(args.workers) as pool, open(args.games, "a") as out:
        for lines in pool.imap_unordered(play_chunk, chunks):
            for line in lines:
                out.write(line + "\n")
            out.flush()
            played += len(lines)
            print(f"{played}/{len(tasks)}", flush=True)


def command_fit(args):
    import numpy as np

    players = {}
    with open(args.games) as f:
        for line in f:
            if line.strip():
                game_id, white, black, *_ = line.rstrip("\n").split("\t")
                players[game_id] = (white, black)
    samples = []  # (level Elo, accuracy, judged moves)
    with open(args.analysed) as f:
        for line in f:
            if not line.strip():
                continue
            game_id, white_acc, black_acc, white_moves, black_moves = line.rstrip("\n").split("\t")
            white, black = players[game_id]
            for name, acc, moves in ((white, white_acc, white_moves), (black, black_acc, black_moves)):
                if acc != "-" and int(moves) >= args.min_moves:
                    samples.append((ELO[name], float(acc), int(moves)))
    print(f"{len(samples)} sides with at least {args.min_moves} judged moves")
    by_level = {}
    for elo, acc, _ in samples:
        by_level.setdefault(elo, []).append(acc)
    print(" level  sides  median  mean   sd")
    for elo in sorted(by_level):
        values = np.array(by_level[elo])
        print(f"{elo:6d} {len(values):6d} {np.median(values):7.1f} {values.mean():6.1f} {values.std():5.1f}")

    # Typical accuracy of each strength: the median of its sides, smoothed with the levels
    # next to it, then made to rise with the strength (levels out of order are pooled),
    # each weighted by its number of sides.
    levels = sorted(by_level)
    counts = [len(by_level[e]) for e in levels]
    medians = [float(np.median(by_level[e])) for e in levels]
    smoothed = []
    for i in range(len(levels)):
        near = range(max(i - 1, 0), min(i + 2, len(levels)))
        smoothed.append(sum(medians[k] * counts[k] for k in near) / sum(counts[k] for k in near))
    pooled = pool_rising(smoothed, counts)
    knots = []  # (accuracy, Elo): pooled levels make one knot at their mean strength
    for accuracy, members in pooled:
        weights = [len(by_level[levels[i]]) for i in members]
        knots.append((accuracy, sum(levels[i] * w for i, w in zip(members, weights)) / sum(weights)))
    print("knots (accuracy -> Elo): " + ", ".join(f"{a:.1f} -> {e:.0f}" for a, e in knots))

    # A game's rating: the strength whose typical game has its accuracy, read between
    # the knots on the log of the gap to 100 %, beyond them along the end segments.
    elos = np.array([s[0] for s in samples], dtype=float)
    estimates = np.array([rating_of(acc, knots) for _, acc, _ in samples])
    errors = estimates - elos
    print(f"one game's estimate: bias {errors.mean():+.0f}, spread (sd) {errors.std():.0f}, "
          f"mean error {np.abs(errors).mean():.0f}, median error {np.median(np.abs(errors)):.0f} Elo")
    for elo in levels:
        level_errors = errors[elos == elo]
        quartiles = np.percentile(elo + level_errors, [25, 75])
        print(f"  {elo:6d}: median estimate {elo + np.median(level_errors):6.0f}  (middle half {quartiles[0]:.0f} to {quartiles[1]:.0f})")
    print("GameRating knots: " + ", ".join(f"{a:.1f} to {round(e)}" for a, e in knots))


def pool_rising(values, weights):
    """Pool adjacent violators: the closest rising sequence; returns (value, member indexes) blocks."""
    blocks = [[v, w, [i]] for i, (v, w) in enumerate(zip(values, weights))]
    i = 0
    while i < len(blocks) - 1:
        if blocks[i][0] >= blocks[i + 1][0]:
            a, b = blocks[i], blocks[i + 1]
            total = a[1] + b[1]
            blocks[i] = [(a[0] * a[1] + b[0] * b[1]) / total, total, a[2] + b[2]]
            del blocks[i + 1]
            i = max(i - 1, 0)
        else:
            i += 1
    return [(v, members) for v, _, members in blocks]


def rating_of(accuracy, knots, top=99.5, low=100, high=4000, reach=4):
    """As GameRating.kt reads the knots: between two of them on the log of the gap to 100 %;
    beyond the ends, along the slope of the last [reach] spans (steadier than one)."""
    gap = math.log(100.0 - min(max(accuracy, 0.0), top))
    xs = [math.log(100.0 - a) for a, _ in knots]  # falling
    ys = [e for _, e in knots]
    if gap >= xs[0]:
        i, j = 0, reach
    elif gap <= xs[-1]:
        i, j = len(xs) - 1 - reach, len(xs) - 1
    else:
        i = next(k for k in range(len(xs) - 1) if xs[k] >= gap >= xs[k + 1])
        j = i + 1
    t = (gap - xs[i]) / (xs[j] - xs[i])
    return min(max(ys[i] + t * (ys[j] - ys[i]), low), high)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="command", required=True)
    play = sub.add_parser("play")
    play.add_argument("--games", required=True)
    play.add_argument("--per-pair", type=int, default=6)
    play.add_argument("--workers", type=int, default=4)
    fit = sub.add_parser("fit")
    fit.add_argument("--games", required=True)
    fit.add_argument("--analysed", required=True)
    fit.add_argument("--min-moves", type=int, default=10)
    args = parser.parse_args()
    {"play": command_play, "fit": command_fit}[args.command](args)


if __name__ == "__main__":
    main()
