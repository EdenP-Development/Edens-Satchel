"""Verify the packaged kit exactly matches the seven authoritative files."""
from pathlib import Path
import sys
import zipfile

root = Path(__file__).resolve().parents[2]
paths = [
    "authoring/README.md", "authoring/GENERATE.md", "authoring/REPAIR.md",
    "authoring/adventure-v1.schema.json", "docs/ADVENTURE_EXCHANGE_V1.md",
    "examples/adventures/lost-coin.json", "examples/adventures/bridge-bell.json",
]
with zipfile.ZipFile(sys.argv[1]) as apk:
    for path in paths:
        if apk.read("assets/" + path) != (root / path).read_bytes():
            raise SystemExit("Authoring asset mismatch: " + path)
print("AUTHORING_ASSETS PASS: seven exact source resources")
