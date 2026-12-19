#!/usr/bin/env python3
"""
Fits the game rating: the strength a side played at in one game, on the app's Elo scale,
from what the analysis says of its play (GameRating.kt).

The players are the app's own opponent levels, whose strength calibrate_elo.py measured
on Stockfish's scale (EngineLadder.kt). Each level plays levels near it and far from it
from the starting position, the first moves picked among the plausible ones, as players
follow theory. The app then analyses every game exactly as a report does
(GameRatingCalibration in :core's tests: the same Stockfish, the same settings) and writes,
for each side, the inputs of the rating (RatingSigns.inputs: accuracy, centipawn loss,
shares of blunders, mistakes, inaccuracies and best moves, the opponent's accuracy, the
result, the length).

The fit is a linear model of the inputs on the levels' strength, one from the play alone
and one with the opponent's rating too. A linear fit pulls its answers towards the middle,
so its output is read back on the levels' scale: the median output of each level, smoothed,
made to rise with the level, gives the knots between which a game's output is read. The
models are checked on games left out of their fit, and written for GameRating.kt.

  calibrate_game_rating.py play --games rating-games.tsv [--per-pair 6] [--gaps 1,2] [--workers 4]
  (analyse: gradle :core:test --tests '*GameRatingCalibration*' -DgameRating.games=rating-games.tsv
            -DgameRating.out=rating-signs.tsv)
  calibrate_game_rating.py fit --games rating-games.tsv --signs rating-signs.tsv [--kotlin GameRatingModels.kt]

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
        for step in args.gaps:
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


INPUTS = ["log accuracy gap", "log centipawn loss", "blunders", "mistakes", "inaccuracies", "best moves",
          "log opponent accuracy gap", "result", "log moves"]


def load(args):
    players = {}
    with open(args.games) as f:
        for line in f:
            if line.strip():
                game_id, white, black, *_ = line.rstrip("\n").split("\t")
                players[game_id] = (white, black)
    rows = []  # (game id, own Elo, opponent Elo, inputs)
    with open(args.signs) as f:
        for line in f:
            parts = line.rstrip("\n").split("\t")
            if len(parts) < 4 or parts[1] not in ("W", "B") or int(parts[2]) < args.min_moves:
                continue
            white, black = players[parts[0]]
            own, other = (white, black) if parts[1] == "W" else (black, white)
            rows.append((parts[0], ELO[own], ELO[other], [float(x) for x in parts[3].split(",")]))
    return rows


def fit_model(X, y, levels, ridge=0.0):
    """Ridge least squares on the standardised inputs (the inputs move together: a little
    ridge keeps each weight steady), then knots (output, Elo) that read the output on the
    levels' scale. Returns the weights on the raw inputs, intercept first."""
    import numpy as np
    mean, sd = X.mean(axis=0), X.std(axis=0)
    sd[sd == 0] = 1.0
    Z = (X - mean) / sd
    centred = y - y.mean()
    w = np.linalg.solve(Z.T @ Z + ridge * len(Z) * np.eye(Z.shape[1]), Z.T @ centred)
    raw = w / sd
    weights = np.concatenate([[y.mean() - raw @ mean], raw])
    out = weights[0] + X @ raw
    by_level = sorted(set(levels))
    counts = [int(np.sum(levels == e)) for e in by_level]
    medians = [float(np.median(out[levels == e])) for e in by_level]
    smoothed = []
    for i in range(len(by_level)):
        near = range(max(i - 1, 0), min(i + 2, len(by_level)))
        smoothed.append(sum(medians[k] * counts[k] for k in near) / sum(counts[k] for k in near))
    knots = []
    for value, members in pool_rising(smoothed, counts):
        weight = sum(counts[i] for i in members)
        knots.append((value, sum(by_level[i] * counts[i] for i in members) / weight))
    return weights, knots


def rate(weights, knots, x, reach=4):
    """As GameRating.Model.rate reads a game."""
    output = weights[0] + sum(w * v for w, v in zip(weights[1:], x))
    if output <= knots[0][0]:
        i, j = 0, reach
    elif output >= knots[-1][0]:
        i, j = len(knots) - 1 - reach, len(knots) - 1
    else:
        i = next(k for k in range(len(knots) - 1) if output <= knots[k + 1][0])
        j = i + 1
    (x0, y0), (x1, y1) = knots[i], knots[j]
    return y0 + (output - x0) / (x1 - x0) * (y1 - y0)


def rounded(rating):
    return min(max(int(math.floor(rating / 50.0 + 0.5)) * 50, 100), 4000)


def command_fit(args):
    import numpy as np

    rows = load(args)
    games = sorted({r[0] for r in rows})
    y = np.array([r[1] for r in rows], dtype=float)
    opp = np.array([r[2] for r in rows], dtype=float)
    X = np.array([r[3] for r in rows])
    X_against = np.column_stack([X, opp / 1000.0])
    print(f"{len(rows)} sides of {len(games)} games, at least {args.min_moves} judged moves each")

    models = {
        "accuracy only": X[:, :1],
        "play": X,
        "play and opponent's rating": X_against,
    }
    # Checked on games left out: five folds of whole games.
    fold_of = {g: zlib.crc32(g.encode()) % 5 for g in games}
    folds = np.array([fold_of[r[0]] for r in rows])
    def checked(data, ridge):
        estimates = np.zeros(len(rows))
        for k in range(5):
            train, test = folds != k, folds == k
            weights, knots = fit_model(data[train], y[train], y[train], ridge)
            estimates[test] = [rounded(rate(weights, knots, x)) for x in data[test]]
        return estimates

    # What each input must do: errors lower the rating, best moves raise it (None: free).
    expected = [-1, -1, -1, -1, -1, +1, None, None, None, None]

    def sensible(data, ridge):
        weights, _ = fit_model(data, y, y, ridge)
        return all(e is None or e * w >= 0 for e, w in zip(expected, weights[1:]))

    results, ridges = {}, {}
    for name, data in models.items():
        # The ridge that errs least on the games left out, among those whose weights make sense.
        candidates = (0.0, 0.003, 0.01, 0.03, 0.1, 0.3, 1.0, 3.0)
        allowed = [r for r in candidates if sensible(data, r)] or [candidates[-1]]
        tried = {ridge: checked(data, ridge) for ridge in allowed}
        ridges[name] = min(tried, key=lambda r: np.abs(tried[r] - y).mean())
        estimates = tried[ridges[name]]
        errors = estimates - y
        results[name] = (estimates, errors)
        print(f"\n{name} (ridge {ridges[name]}), on games left out of the fit:")
        print(f"  bias {errors.mean():+.0f}, mean error {np.abs(errors).mean():.0f}, "
              f"median error {np.median(np.abs(errors)):.0f}, within 300: {np.mean(np.abs(errors) <= 300):.0%}")
    print("\n level  sides  median estimate (accuracy only / play / with opponent's rating)")
    for level in sorted(set(y)):
        mask = y == level
        cells = "  ".join(f"{np.median(results[name][0][mask]):6.0f}" for name in models)
        print(f"{level:6.0f} {int(mask.sum()):6d}  {cells}")

    play_weights, play_knots = fit_model(X, y, y, ridges["play"])
    against_weights, against_knots = fit_model(X_against, y, y, ridges["play and opponent's rating"])
    print("\nweights of the play model:")
    for name, w in zip(["intercept"] + INPUTS, play_weights):
        print(f"  {name:28s} {w:+10.1f}")
    print("weights with the opponent's rating:")
    for name, w in zip(["intercept"] + INPUTS + ["opponent's rating (thousands)"], against_weights):
        print(f"  {name:28s} {w:+10.1f}")
    if args.kotlin:
        def doubles(values):
            return ", ".join(f"{v:.4f}" for v in values)

        def knots(values):
            return ", ".join(f"{x:.2f} to {round(e)}" for x, e in values)

        with open(args.kotlin, "w") as f:
            f.write("package app.notchess.core.review\n\n")
            f.write("// Written by tools/calibrate_game_rating.py (fit): the game rating's models. Do not edit.\n\n")
            f.write(f"internal val PLAY_WEIGHTS = doubleArrayOf({doubles(play_weights)})\n")
            f.write(f"internal val PLAY_KNOTS = listOf({knots(play_knots)})\n")
            f.write(f"internal val AGAINST_WEIGHTS = doubleArrayOf({doubles(against_weights)})\n")
            f.write(f"internal val AGAINST_KNOTS = listOf({knots(against_knots)})\n")
        print(f"models written to {args.kotlin}")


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


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="command", required=True)
    play = sub.add_parser("play")
    play.add_argument("--games", required=True)
    play.add_argument("--per-pair", type=int, default=6)
    play.add_argument("--workers", type=int, default=4)
    play.add_argument("--gaps", type=lambda text: [int(x) for x in text.split(",")], default=[1, 2],
                      help="how many levels apart the paired levels are (default 1,2)")
    fit = sub.add_parser("fit")
    fit.add_argument("--games", required=True)
    fit.add_argument("--signs", required=True)
    fit.add_argument("--min-moves", type=int, default=10)
    fit.add_argument("--kotlin", help="write the models there (core/.../review/GameRatingModels.kt)")
    args = parser.parse_args()
    {"play": command_play, "fit": command_fit}[args.command](args)


if __name__ == "__main__":
    main()
