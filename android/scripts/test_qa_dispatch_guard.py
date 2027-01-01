"""Disposable non-secret guard fixtures; no signing material."""
import pathlib
import tempfile
import unittest
from qa_dispatch_guard import version_for_dispatch

class GuardTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.signing = pathlib.Path(self.tmp.name)
        (self.signing / "internal-custody.txt").write_text("OWNER_RECOVERY_VERIFIED\n")
        (self.signing / "internal-certificate.sha256").write_text("a" * 64 + "\n")
        self.env = dict(GITHUB_EVENT_NAME="workflow_dispatch", GITHUB_REPOSITORY="EdenP-Development/Edens-Satchel",
                        GITHUB_REF="refs/heads/main", GITHUB_RUN_ATTEMPT="1", GITHUB_SHA="b"*40, GITHUB_RUN_NUMBER="1")

    def check(self, **overrides):
        return version_for_dispatch({**self.env, **overrides}, self.signing)

    def test_fresh_versions(self):
        self.assertEqual(self.check(), 100001)
        self.assertEqual(self.check(GITHUB_RUN_NUMBER="2"), 100002)
        self.assertEqual(self.check(GITHUB_RUN_NUMBER="999899999"), 999999999)

    def test_reviewed_main_push(self):
        self.assertEqual(self.check(GITHUB_EVENT_NAME="push"), 100001)
        for name, value in (("GITHUB_REF", "refs/heads/feature"), ("GITHUB_REPOSITORY", "fork/Edens-Satchel"), ("GITHUB_RUN_ATTEMPT", "2")):
            with self.subTest(name=name), self.assertRaises(ValueError):
                self.check(GITHUB_EVENT_NAME="push", **{name: value})

    def test_retry_rejected(self):
        for attempt in ("2", "3", "", "01"):
            with self.subTest(attempt=attempt), self.assertRaises(ValueError):
                self.check(GITHUB_RUN_ATTEMPT=attempt)

    def test_wrong_trigger_repo_ref_or_revision(self):
        for name, value in (("GITHUB_EVENT_NAME", "pull_request"), ("GITHUB_REPOSITORY", "fork/Edens-Satchel"),
                            ("GITHUB_REF", "refs/heads/feature"), ("GITHUB_SHA", "bad")):
            with self.subTest(name=name), self.assertRaises(ValueError):
                self.check(**{name: value})

    def test_invalid_or_exhausted_version(self):
        for raw in ("0", "-1", "", "01", "999900000", "1+2", "1000000000"):
            with self.subTest(raw=raw), self.assertRaises(ValueError):
                self.check(GITHUB_RUN_NUMBER=raw)

    def test_unprovisioned_fingerprint(self):
        for value in ("UNPROVISIONED", "a"*63, "x"*64):
            (self.signing / "internal-certificate.sha256").write_text(value)
            with self.assertRaises(ValueError):
                self.check()

    def test_pending_custody(self):
        (self.signing / "internal-custody.txt").write_text("PENDING")
        with self.assertRaises(ValueError):
            self.check()

    def test_missing_custody(self):
        (self.signing / "internal-custody.txt").unlink()
        with self.assertRaises(OSError):
            self.check()

if __name__ == "__main__":
    unittest.main()
