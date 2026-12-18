#!/usr/bin/env python3
"""
Measures the playing strength of every opponent the app can put in front of the player,
on one Elo scale, by playing them against each other with the app's own Stockfish.

The scale is Stockfish's own: UCI_Elo is calibrated by Stockfish (CCRL blitz, see Skill in
search.h). A limited Stockfish picks its move at depth 1 + level, but among scores that the
rest of its search (and the previous moves' searches) have refined: played with a fixed
budget of nodes, large enough for its strength to stop changing with it, it plays as
calibrated, on any machine. Levels up to 2700 (picked at depth 10 at most) are the anchors.
Every other level is measured against them and against each other:

  sampled  weaker than Stockfish's lowest level: a shallow search, then a random pick
           among the best moves, weighted by how much worse each one is (the app's
           AdaptiveOpponent.pick)
  skill    Stockfish UCI_LimitStrength / UCI_Elo, with a fixed budget of nodes
  full     Stockfish at full strength, searched to a fixed depth

Depth and node limits make every level independent of the hardware: the same settings
play the same way on the computer that measures them and on any phone.

  calibrate_elo.py openings --out openings.txt
  calibrate_elo.py run --plan plan.json --games games.jsonl [--workers 4]
  calibrate_elo.py fit --games games.jsonl[,more.jsonl] [--anchors skill-1320,...]

Needs python-chess and a Stockfish binary with its network (STOCKFISH, EVALFILE).
"""

import argparse
import json
import math
import multiprocessing
import os
import random
import sys
import time

import chess
import chess.engine

STOCKFISH = os.environ.get("STOCKFISH", "stockfish")
# Nodes searched by a limited Stockfish: enough for its strength to stop depending on them.
SKILL_NODES = 150_000
EVALFILE = os.environ.get("EVALFILE")


# ---------------------------------------------------------------------------- players

def skill_level(uci_elo):
    """Stockfish's mapping from UCI_Elo to its fractional skill level (search.h)."""
    e = (uci_elo - 1320) / (3190 - 1320)
    level = ((37.2473 * e - 40.8525) * e + 22.2943) * e - 0.311438
    return min(max(level, 0.0), 19.0)


def skill_depth(uci_elo):
    """The depth at which a limited Stockfish picks its move: 1 + int(level)."""
    return 1 + int(skill_level(uci_elo))


def parse_player(name):
    """
    A player from its name:
      sampled-D-N-T  depth D, N candidate moves, temperature T centipawns
      skill-E[-N]    UCI_Elo E, N nodes (SKILL_NODES by default)
      full-D         full strength, depth D
    """
    kind, *rest = name.split("-")
    if kind == "sampled":
        return {"kind": kind, "depth": int(rest[0]), "multipv": int(rest[1]), "temperature": float(rest[2])}
    if kind == "skill":
        return {"kind": kind, "elo": int(rest[0]), "nodes": int(rest[1]) if len(rest) > 1 else SKILL_NODES}
    if kind == "full":
        return {"kind": kind, "depth": int(rest[0])}
    raise ValueError(f"unknown player {name}")


def centipawns(score):
    """The app's Score -> centipawns (AdaptiveOpponent.centipawnsOf)."""
    mate = score.mate()
    if mate is not None:
        return 10_000.0 - mate if mate > 0 else -10_000.0 - mate
    return float(score.score())


class Engine:
    def __init__(self, player):
        self.player = player
        self.engine = chess.engine.SimpleEngine.popen_uci(STOCKFISH)
        options = {"Threads": 1, "Hash": 16}
        if EVALFILE:
            options["EvalFile"] = EVALFILE
        if player["kind"] == "skill":
            options.update({"UCI_LimitStrength": True, "UCI_Elo": player["elo"]})
        else:
            options.update({"UCI_LimitStrength": False, "Skill Level": 20})
        self.engine.configure(options)
        self.rng = random.Random()

    def new_game(self):
        # python-chess sends ucinewgame when the game object changes.
        self.game_id = object()

    def move(self, board):
        """The move played and the score seen (centipawns, side to move)."""
        player = self.player
        limit = chess.engine.Limit(nodes=player["nodes"]) if "nodes" in player else chess.engine.Limit(depth=player["depth"])
        if player["kind"] == "sampled":
            infos = self.engine.analyse(board, limit, multipv=player["multipv"], game=self.game_id)
            candidates = [(info["pv"][0], centipawns(info["score"].relative)) for info in infos if info.get("pv")]
            if not candidates:
                return next(iter(board.legal_moves)), 0.0
            best = max(value for _, value in candidates)
            temperature = player["temperature"]
            if temperature <= 0 or len(candidates) == 1:
                return candidates[0][0], candidates[0][1]
            weights = [math.exp(-(best - value) / temperature) for _, value in candidates]
            r = self.rng.random() * sum(weights)
            for (move, value), weight in zip(candidates, weights):
                r -= weight
                if r <= 0:
                    return move, best
            return candidates[-1][0], best
        result = self.engine.play(board, limit, info=chess.engine.INFO_SCORE, game=self.game_id)
        score = result.info.get("score")
        return result.move, centipawns(score.relative) if score else 0.0

    def close(self):
        try:
            self.engine.quit()
        except Exception:
            self.engine.close()


# ---------------------------------------------------------------------------- games

def strong(player):
    """Players whose own evaluation is trusted to end a decided game early."""
    return (player["kind"] == "full" and player["depth"] >= 8) or (player["kind"] == "skill" and player["elo"] >= 2400)


def play_chunk(chunk):
    """Several games of one pairing, on the same two engines; returns their records."""
    names = sorted({chunk[0][0], chunk[0][1]})
    engines = {name: Engine(parse_player(name)) for name in names}
    try:
        return [play_game(engines[white], engines[black], white, black, fen, opening) for white, black, fen, opening in chunk]
    finally:
        for engine in engines.values():
            engine.close()


def play_game(white_engine, black_engine, white_name, black_name, fen, opening):
    """One game; adjudicated only between strong players."""
    engines = {chess.WHITE: white_engine, chess.BLACK: black_engine}
    adjudicate = strong(white_engine.player) and strong(black_engine.player)
    board = chess.Board(fen)
    for engine in engines.values():
        engine.new_game()
    started = time.time()
    winning = {chess.WHITE: 0, chess.BLACK: 0}
    quiet = 0
    while True:
        if board.is_game_over(claim_draw=True):
            result = board.result(claim_draw=True)
            break
        if board.ply() >= 400:
            result = "1/2-1/2"
            break
        side = board.turn
        move, score = engines[side].move(board)
        board.push(move)
        if adjudicate:
            # Both engines see the same side clearly ahead for four moves each: decided.
            if abs(score) >= 1000:
                ahead = side if score > 0 else not side
                winning[ahead] += 1
                winning[not ahead] = 0
            else:
                winning = {chess.WHITE: 0, chess.BLACK: 0}
            if winning[chess.WHITE] >= 8:
                result = "1-0"
                break
            if winning[chess.BLACK] >= 8:
                result = "0-1"
                break
            # Level for a while late in the game: a draw.
            quiet = quiet + 1 if abs(score) <= 25 else 0
            if board.ply() >= 80 and quiet >= 12:
                result = "1/2-1/2"
                break
    score = {"1-0": 1.0, "0-1": 0.0, "1/2-1/2": 0.5}[result]
    return {
        "white": white_name, "black": black_name, "score": score, "opening": opening,
        "plies": board.ply(), "seconds": round(time.time() - started, 1),
    }


# ---------------------------------------------------------------------------- openings

def make_openings(count, seed):
    """Balanced start positions: a few plausible random moves, kept when the evaluation is level."""
    rng = random.Random(seed)
    engine = chess.engine.SimpleEngine.popen_uci(STOCKFISH)
    options = {"Threads": 1, "Hash": 16}
    if EVALFILE:
        options["EvalFile"] = EVALFILE
    engine.configure(options)
    found, seen = [], set()
    try:
        while len(found) < count:
            board = chess.Board()
            for _ in range(rng.choice([6, 7, 8, 9])):
                infos = engine.analyse(board, chess.engine.Limit(depth=8), multipv=4)
                best = centipawns(infos[0]["score"].relative)
                moves = [info["pv"][0] for info in infos if info.get("pv") and best - centipawns(info["score"].relative) <= 40]
                board.push(rng.choice(moves))
            if board.is_game_over():
                continue
            info = engine.analyse(board, chess.engine.Limit(depth=16))
            if abs(centipawns(info["score"].white())) > 50:
                continue
            fen = board.fen()
            key = " ".join(fen.split()[:4])
            if key in seen:
                continue
            seen.add(key)
            found.append(fen)
    finally:
        engine.quit()
    return found


# ---------------------------------------------------------------------------- fit

PRIOR_DRAWS = 1.0


def fit(records, anchors):
    """
    Maximum-likelihood Elo of every player (logistic model, a draw counts as half a win
    and half a loss), with the anchors fixed at their Stockfish ratings when anchored by
    name ("skill-1320") or at 0 for the first player. Returns ratings and standard errors.
    """
    names = sorted({r["white"] for r in records} | {r["black"] for r in records})
    index = {name: i for i, name in enumerate(names)}
    fixed = {}
    for name in anchors:
        if name in index:
            fixed[index[name]] = float(parse_player(name)["elo"])
    if not fixed:
        fixed[0] = 0.0
    pairs = {}
    for r in records:
        a, b = index[r["white"]], index[r["black"]]
        key = (min(a, b), max(a, b))
        score = r["score"] if a == key[0] else 1.0 - r["score"]
        games, points = pairs.get(key, (0, 0.0))
        pairs[key] = (games + 1, points + score)
    # One virtual draw per pairing keeps a one-sided result finite (as BayesElo's prior).
    pairs = {key: (games + PRIOR_DRAWS, points + PRIOR_DRAWS / 2) for key, (games, points) in pairs.items()}
    n = len(names)
    c = math.log(10) / 400
    ratings = [fixed.get(i, 1500.0) for i in range(n)]
    free = [i for i in range(n) if i not in fixed]
    hessian = None
    for _ in range(200):
        gradient = [0.0] * n
        hessian = [[0.0] * n for _ in range(n)]
        for (a, b), (games, points) in pairs.items():
            expected = 1 / (1 + 10 ** ((ratings[b] - ratings[a]) / 400))
            g = c * (points - games * expected)
            gradient[a] += g
            gradient[b] -= g
            h = c * c * games * expected * (1 - expected)
            hessian[a][a] += h
            hessian[b][b] += h
            hessian[a][b] -= h
            hessian[b][a] -= h
        reduced = [[hessian[i][j] for j in free] for i in free]
        step = solve(reduced, [gradient[i] for i in free])
        largest = 0.0
        for k, i in enumerate(free):
            delta = max(-200.0, min(200.0, step[k]))
            ratings[i] += delta
            largest = max(largest, abs(delta))
        if largest < 0.01:
            break
    covariance = invert([[hessian[i][j] for j in free] for i in free])
    errors = [0.0] * n
    for k, i in enumerate(free):
        errors[i] = math.sqrt(max(covariance[k][k], 0.0))
    return names, ratings, errors, pairs


def solve(matrix, vector):
    """Gaussian elimination with partial pivoting (small dense systems)."""
    n = len(vector)
    m = [row[:] + [vector[i]] for i, row in enumerate(matrix)]
    for col in range(n):
        pivot = max(range(col, n), key=lambda r: abs(m[r][col]))
        if abs(m[pivot][col]) < 1e-12:
            raise ValueError("the games do not connect every player")
        m[col], m[pivot] = m[pivot], m[col]
        for r in range(n):
            if r != col:
                f = m[r][col] / m[col][col]
                for k in range(col, n + 1):
                    m[r][k] -= f * m[col][k]
    return [m[i][n] / m[i][i] for i in range(n)]


def invert(matrix):
    n = len(matrix)
    return list(map(list, zip(*[solve(matrix, [1.0 if i == j else 0.0 for i in range(n)]) for j in range(n)])))


# ---------------------------------------------------------------------------- commands

def load_records(paths):
    """The games of one file, or of several separated by commas."""
    records = []
    for path in paths.split(","):
        if os.path.exists(path):
            with open(path) as f:
                records += [json.loads(line) for line in f if line.strip()]
    return records


# Games of one pairing played in a row on the same two engines.
CHUNK = 10


def command_run(args):
    with open(args.plan) as f:
        plan = json.load(f)
    with open(plan["openings"]) as f:
        openings = [line.strip() for line in f if line.strip()]
    done = {}
    for r in load_records(args.games):
        key = (r["white"], r["black"], r["opening"])
        done[key] = done.get(key, 0) + 1
    tasks = []
    for match in plan["matches"]:
        a, b, games = match["a"], match["b"], match["games"]
        for g in range(games):
            opening = (match.get("offset", 0) + g // 2) % len(openings)
            white, black = (a, b) if g % 2 == 0 else (b, a)
            key = (white, black, opening)
            if done.get(key, 0) > 0:
                done[key] -= 1
                continue
            tasks.append((white, black, openings[opening], opening))
    by_pair = {}
    for task in tasks:
        by_pair.setdefault(tuple(sorted(task[:2])), []).append(task)
    chunks = [games[i:i + CHUNK] for games in by_pair.values() for i in range(0, len(games), CHUNK)]
    random.Random(1).shuffle(chunks)
    print(f"{len(tasks)} games to play", flush=True)
    played = 0
    with multiprocessing.Pool(args.workers) as pool, open(args.games, "a") as out:
        for records in pool.imap_unordered(play_chunk, chunks):
            for record in records:
                out.write(json.dumps(record) + "\n")
            out.flush()
            played += len(records)
            print(f"{played}/{len(tasks)}", flush=True)


def command_fit(args):
    records = load_records(args.games)
    anchors = [a for a in args.anchors.split(",") if a]
    names, ratings, errors, pairs = fit(records, anchors)
    order = sorted(range(len(names)), key=lambda i: ratings[i])
    games = {name: 0 for name in names}
    for r in records:
        games[r["white"]] += 1
        games[r["black"]] += 1
    result = []
    for i in order:
        label = " (anchor)" if names[i] in anchors else ""
        print(f"{names[i]:>24} {ratings[i]:7.0f} ± {errors[i]:3.0f}  games {games[names[i]]:5d}{label}")
        result.append({"player": names[i], "elo": round(ratings[i]), "error": round(errors[i]), "games": games[names[i]]})
    print()
    for (a, b), (n, points) in sorted(pairs.items(), key=lambda kv: (ratings[kv[0][0]], ratings[kv[0][1]])):
        n, points = n - PRIOR_DRAWS, points - PRIOR_DRAWS / 2
        print(f"{names[a]:>24} vs {names[b]:<24} {points:6.1f}/{n:<4.0f} {100 * points / n:5.1f}%")
    if args.out:
        with open(args.out, "w") as f:
            json.dump(result, f, indent=1)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="command", required=True)
    p = sub.add_parser("openings")
    p.add_argument("--out", required=True)
    p.add_argument("--count", type=int, default=400)
    p.add_argument("--seed", type=int, default=7)
    p = sub.add_parser("run")
    p.add_argument("--plan", required=True)
    p.add_argument("--games", required=True)
    p.add_argument("--workers", type=int, default=os.cpu_count() or 1)
    p = sub.add_parser("fit")
    p.add_argument("--games", required=True)
    p.add_argument("--anchors", default="skill-1320,skill-1600,skill-1900,skill-2200,skill-2500,skill-2700")
    p.add_argument("--out")
    args = parser.parse_args()
    if args.command == "openings":
        found = make_openings(args.count, args.seed)
        with open(args.out, "w") as f:
            f.write("\n".join(found) + "\n")
        print(f"{len(found)} openings")
    elif args.command == "run":
        command_run(args)
    else:
        command_fit(args)


if __name__ == "__main__":
    sys.exit(main())
