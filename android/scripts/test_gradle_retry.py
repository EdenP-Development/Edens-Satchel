"""Host-only regression checks for bounded retry decisions."""
import unittest
from gradle_retry import run

RATE_LIMIT = "Could not resolve example\nCould not GET 'https://repo.maven.apache.org/maven2/example.pom'. Received status code 429 from server: Too Many Requests"

class RetryPolicyTests(unittest.TestCase):
    def check(self, results, expected_code, expected_calls):
        calls, waits = [], []
        def execute(command):
            calls.append(command)
            return results[len(calls)-1]
        self.assertEqual(expected_code, run(["--no-daemon", ":core:test"], execute, waits.append))
        self.assertEqual(expected_calls, len(calls))
        self.assertEqual([60] if expected_calls == 2 else [], waits)
        self.assertTrue(all(c == ["gradle", "--no-daemon", ":core:test"] for c in calls))

    def test_success(self):
        self.check([(0, "ok")], 0, 1)
    def test_rate_limit_recovers(self):
        self.check([(1, RATE_LIMIT), (0, "ok")], 0, 2)
    def test_no_retry_storm(self):
        self.check([(1, RATE_LIMIT), (1, RATE_LIMIT)], 1, 2)
    def test_test_failure_not_retried(self):
        self.check([(1, RATE_LIMIT+"\n> Task :core:test FAILED")], 1, 1)
    def test_compiler_failure_not_retried(self):
        self.check([(1, RATE_LIMIT+"\ne: compile error")], 1, 1)
    def test_unrelated_failure(self):
        self.check([(1, "Could not resolve example")], 1, 1)

if __name__ == "__main__":
    unittest.main()
