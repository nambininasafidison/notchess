#!/usr/bin/env bash
# Builds app/src/main/assets/puzzles/puzzles.csv from the Lichess puzzle database
# (public domain, CC0: https://database.lichess.org/#puzzles).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="$ROOT/build/puzzles"
OUT_DIR="$ROOT/app/src/main/assets/puzzles"
URL="https://database.lichess.org/lichess_db_puzzle.csv.zst"

mkdir -p "$WORK" "$OUT_DIR"
if [ ! -s "$WORK/lichess_db_puzzle.csv.zst" ]; then
  echo "Downloading the Lichess puzzle database..."
  curl -fL --retry 4 --retry-delay 5 -o "$WORK/lichess_db_puzzle.csv.zst.part" "$URL"
  mv "$WORK/lichess_db_puzzle.csv.zst.part" "$WORK/lichess_db_puzzle.csv.zst"
fi

echo "Selecting puzzles..."
zstd -dc "$WORK/lichess_db_puzzle.csv.zst" | python3 "$ROOT/tools/build_puzzles.py" > "$OUT_DIR/puzzles.csv.part"
mv "$OUT_DIR/puzzles.csv.part" "$OUT_DIR/puzzles.csv"
cat > "$OUT_DIR/SOURCE.txt" <<TXT
Puzzles: Lichess puzzle database (https://database.lichess.org/#puzzles),
released into the public domain (CC0 1.0). Downloaded on $(date -u +%Y-%m-%d).
TXT
echo "Pack: $(($(wc -l < "$OUT_DIR/puzzles.csv") - 1)) puzzles, $(du -h "$OUT_DIR/puzzles.csv" | cut -f1)"
