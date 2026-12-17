#!/usr/bin/env python3
"""Selects the app's puzzle pack from the Lichess puzzle database (CC0).

Reads the Lichess CSV (decompressed) on stdin or from a file, keeps well-tested,
popular puzzles spread over every rating and every theme the app teaches, and
writes the pack (id,fen,moves,rating,themes) sorted by rating on stdout.
"""
import csv
import heapq
import sys

MIN_RATING, MAX_RATING = 400, 3100
MIN_PLAYS, MIN_POPULARITY, MAX_DEVIATION = 300, 80, 100
PER_BUCKET = 350          # puzzles kept per 50-point rating band
PER_THEME_BUCKET = 25     # extra puzzles per theme and 100-point band

THEMES = """
fork pin skewer discoveredAttack doubleCheck hangingPiece trappedPiece capturingDefender
deflection attraction clearance interference intermezzo xRayAttack sacrifice quietMove
defensiveMove zugzwang exposedKing kingsideAttack queensideAttack attackingF2F7 advancedPawn
promotion underPromotion enPassant castling mateIn1 mateIn2 mateIn3 mateIn4 mateIn5
backRankMate smotheredMate anastasiaMate arabianMate bodenMate doubleBishopMate dovetailMate
hookMate opening middlegame endgame pawnEndgame rookEndgame bishopEndgame knightEndgame
queenEndgame queenRookEndgame master masterVsMaster
""".split()
KEEP_THEMES = set(THEMES) | {"short", "long", "veryLong", "oneMove", "crushing", "advantage", "equality", "mate"}


def push(heap, size, key, item):
    if len(heap) < size:
        heapq.heappush(heap, (key, item))
    elif key > heap[0][0]:
        heapq.heapreplace(heap, (key, item))


def main():
    source = open(sys.argv[1], newline="") if len(sys.argv) > 1 else sys.stdin
    reader = csv.DictReader(source)
    by_band = {}
    by_theme = {}
    seen = 0
    for row in reader:
        seen += 1
        try:
            rating = int(row["Rating"])
            plays = int(row["NbPlays"])
            popularity = int(row["Popularity"])
            deviation = int(row["RatingDeviation"])
        except (KeyError, ValueError):
            continue
        if not (MIN_RATING <= rating <= MAX_RATING) or plays < MIN_PLAYS:
            continue
        if popularity < MIN_POPULARITY or deviation > MAX_DEVIATION:
            continue
        themes = [t for t in row["Themes"].split() if t in KEEP_THEMES]
        line = ",".join([row["PuzzleId"], row["FEN"], row["Moves"], str(rating), " ".join(themes)])
        key = (plays, row["PuzzleId"])
        push(by_band.setdefault(rating // 50, []), PER_BUCKET, key, (rating, line))
        for theme in themes:
            if theme in THEMES:
                push(by_theme.setdefault((theme, rating // 100), []), PER_THEME_BUCKET, key, (rating, line))
    chosen = {}
    for heap in list(by_band.values()) + list(by_theme.values()):
        for _, (rating, line) in heap:
            chosen[line.split(",", 1)[0]] = (rating, line)
    out = sys.stdout
    out.write("id,fen,moves,rating,themes\n")
    for rating, line in sorted(chosen.values()):
        out.write(line + "\n")
    print(f"{seen} puzzles read, {len(chosen)} kept", file=sys.stderr)


if __name__ == "__main__":
    main()
