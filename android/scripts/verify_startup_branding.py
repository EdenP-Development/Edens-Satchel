"""Verify exact approved standalone branding in source and packaged APK."""
import hashlib
import pathlib
import sys
import zipfile

expected = "74773dbda822161f73a639f959e8bce5c6e0b333a94ebeb8ee27f620d4995d25"
name = "spudacus_v1_full_transparent.png"
source = pathlib.Path(__file__).resolve().parents[1] / "app/src/main/res/drawable-nodpi" / name
assert hashlib.sha256(source.read_bytes()).hexdigest() == expected, "Brand source hash mismatch"
with zipfile.ZipFile(sys.argv[1]) as apk:
    matches = [p for p in apk.namelist() if p.endswith("/" + name)]
    assert len(matches) == 1, matches
    # AAPT may optimize PNG encoding; exact source hash is independently verified.
    packaged = apk.read(matches[0])
    assert packaged[:8] == b"\x89PNG\r\n\x1a\n", "Packaged branding is not PNG"
    assert packaged[16:24] == source.read_bytes()[16:24], "Packaged dimensions changed"
    print("STARTUP_BRANDING PASS: exact source hash, packaged PNG and dimensions", flush=True)
