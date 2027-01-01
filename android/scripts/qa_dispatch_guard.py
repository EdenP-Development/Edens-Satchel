"""Fail closed before any persistent QA build or signing."""
import os
import pathlib
import re

def version_for_dispatch(env, signing):
    if env.get("GITHUB_EVENT_NAME") not in ("workflow_dispatch", "push"):
        raise ValueError("Invalid protected dispatch: GITHUB_EVENT_NAME")
    required = {
        "GITHUB_REPOSITORY": "EdenP-Development/Edens-Satchel",
        "GITHUB_REF": "refs/heads/main",
        "GITHUB_RUN_ATTEMPT": "1",
    }
    for name, value in required.items():
        if env.get(name) != value:
            raise ValueError("Invalid protected dispatch: " + name)
    if not re.fullmatch(r"[0-9a-f]{40}", env.get("GITHUB_SHA", "")):
        raise ValueError("Invalid source revision")
    raw = env.get("GITHUB_RUN_NUMBER", "")
    if not re.fullmatch(r"[1-9][0-9]{0,8}", raw):
        raise ValueError("Invalid run number")
    version = 100000 + int(raw)
    if version > 999999999:
        raise ValueError("Invalid QA version")
    if (signing / "internal-custody.txt").read_text().strip() != "OWNER_RECOVERY_VERIFIED":
        raise ValueError("Owner recovery not verified")
    if not re.fullmatch(r"[0-9a-f]{64}", (signing / "internal-certificate.sha256").read_text().strip()):
        raise ValueError("Pinned certificate not provisioned")
    return version

if __name__ == "__main__":
    try:
        print(version_for_dispatch(os.environ, pathlib.Path(__file__).resolve().parents[1] / "signing"))
    except (ValueError, OSError) as exc:
        raise SystemExit(str(exc))
