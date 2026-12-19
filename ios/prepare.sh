#!/bin/bash
# Prepare one resource directory for both the simulator and the iPhone target.
set -euo pipefail
cd "$(dirname "$0")"
assets=../app/src/main/assets
pdf="$assets/mahabharata.pdf"
mkdir -p Book
if [[ -n "${1:-}" ]]; then
    # A clean checkout has no PDF. CI reuses the exact copy shipped on Android.
    echo "eaca112f9cd34a8f62c3510b01ade2ff16aa20c150ebba5262883fccac31c596  $1" | shasum -a 256 -c -
    unzip -p "$1" assets/mahabharata.pdf > Book/mahabharata.pdf
else
    cp "$pdf" Book/mahabharata.pdf
fi
echo '1c387059efc070f9e1c414a5968a7c9de465d736aaa33f98cd284c1a3c7f9863  Book/mahabharata.pdf' | shasum -a 256 -c -
for file in pages.txt summaries.json ledger.json gita.json; do
    gzip -dc "$assets/$file.gz" > "Book/$file"
done
