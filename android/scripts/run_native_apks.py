"""Run exact debug APKs on disposable CI emulator; fail closed on instrumentation evidence."""
import os
import pathlib
import re
import subprocess
import sys

APP = "com.playereden.edensatchel.debug"
TEST = APP + ".test"
RUNNER = TEST + "/androidx.test.runner.AndroidJUnitRunner"

def verify_output(output, minimum):
    # AndroidJUnitRunner emits a terminal success summary AND final result code.
    # adb exit status alone does not establish test success.
    counts = re.findall(r"(?m)^OK \((\d+) tests?\)\s*$", output)
    codes = re.findall(r"(?m)^INSTRUMENTATION_CODE:\s*(-?\d+)\s*$", output)
    statuses = re.findall(r"(?m)^INSTRUMENTATION_STATUS_CODE:\s*(-?\d+)\s*$", output)
    starts = statuses.count("1")
    successes = statuses.count("0")
    if (len(counts) != 1 or int(counts[0]) < minimum or codes != ["-1"]
            or any(code not in ("0", "1") for code in statuses)
            or starts != successes or successes != int(counts[0])
            or re.search(r"FAILURES!!!|INSTRUMENTATION_FAILED|INSTRUMENTATION_ABORTED|shortMsg=|Process crashed", output)):
        raise RuntimeError("Native instrumentation evidence missing or unsuccessful")
    print(f"NATIVE_APK_TESTS PASS: {successes} tests, zero failures/errors/skips", flush=True)

def main():
    directory = pathlib.Path(sys.argv[1])
    minimum = int(sys.argv[2])
    serial = os.environ.get("ANDROID_SERIAL", "")
    if not re.fullmatch(r"emulator-\d+", serial):
        raise RuntimeError("Explicit emulator serial required")
    def adb(*args, timeout=60):
        return subprocess.check_output(["adb", "-s", serial, *map(str,args)], timeout=timeout, text=True)
    if adb("shell","getprop","ro.kernel.qemu").strip() != "1":
        raise RuntimeError("Not a disposable emulator")
    for apk in ("app.apk","test.apk"):
        print(adb("install","-r","-t",directory/apk), flush=True)
    listing=adb("shell","pm","list","instrumentation")
    if f"instrumentation:{RUNNER} (target={APP})" not in listing:
        raise RuntimeError("Unexpected instrumentation identity")
    startup_class="com.playereden.edensatchel.StartupBrandingTest"
    mode=sys.argv[3] if len(sys.argv)>3 else "regression"
    if mode not in ("regression","startup"):
        raise RuntimeError("Unknown instrumentation mode")
    selector=["-e","class" if mode=="startup" else "notClass",startup_class]
    output=adb("shell","am","instrument","-w","-r",*selector,RUNNER,timeout=1200)
    print(output,flush=True)
    verify_output(output,minimum)

if __name__ == "__main__":
    main()
