"""One bounded retry for observed Maven Central rate-limited resolution only."""
import re
import subprocess
import sys
import time

def retryable(output):
    # Fail closed for failed tests, compiler errors or unrelated Gradle failures.
    return (
        "Could not resolve" in output
        and bool(re.search(r"https://repo\.maven\.apache\.org/maven2/[^\s'\"]+.*Received status code 429", output))
        and not re.search(r"(?m)^\s*(?:> Task .* FAILED|e: |.* > .* FAILED|.* tests completed, .* failed)", output)
    )

def run(args, execute=None, sleep=time.sleep):
    if execute is None:
        def execute(command):
            # No credentials or debug tracing added; preserve regular Gradle diagnostics.
            completed = subprocess.run(command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
            print(completed.stdout, end="", flush=True)
            return completed.returncode, completed.stdout
    command = ["gradle", *args]
    code, output = execute(command)
    if code == 0 or not retryable(output):
        return code
    print("Confirmed Maven Central HTTP 429 during resolution; one retry after 60 seconds.", flush=True)
    sleep(60)
    code, _ = execute(command)
    return code

if __name__ == "__main__":
    sys.exit(run(sys.argv[1:]))
