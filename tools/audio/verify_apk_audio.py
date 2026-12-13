"""Verify packaged dice audio by exact bytes, not resource names alone."""
import hashlib
import pathlib
import sys
import zipfile

EXPECTED = {
    "dice_single.wav": "5fa543cf941fe30af05b0a7de0dd8e6eea6ec3a518a2d54be2beb67a5245f840",
    "dice_small.wav": "ef112d371568a7ba849b1ecb25c783a4c6718b630b446048cebe557f07fdaef8",
    "dice_large.wav": "943772ebb05da95a4d872f42d2d0cd51af1683afb11143fc726d930cf910fb3c",
}

def verify(apk):
    with zipfile.ZipFile(apk) as archive:
        for name, expected in EXPECTED.items():
            path = "res/raw/" + name
            if archive.namelist().count(path) != 1:
                raise ValueError("Missing or duplicate packaged asset: " + path)
            digest = hashlib.sha256(archive.read(path)).hexdigest()
            if digest != expected:
                raise ValueError("Packaged bytes differ: " + path)
            print(path, digest)
    print("PACKAGED_DICE_AUDIO PASS: 3/3 exact assets")

if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Usage: verify_apk_audio.py APK")
    verify(pathlib.Path(sys.argv[1]))
