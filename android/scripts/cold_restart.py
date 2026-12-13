"""Disposable CI emulator only: real process stop/relaunch with exact saved bytes."""
import os, subprocess, time, re, xml.etree.ElementTree as ET

PACKAGE = "com.playereden.edensatchel.debug"
ACTIVITY = PACKAGE + "/com.playereden.edensatchel.MainActivity"
SERIAL = os.environ.get("ANDROID_SERIAL", "")
if os.environ.get("EDEN_DISPOSABLE_CI") != "1" or not re.fullmatch(r"emulator-\d+", SERIAL):
    raise SystemExit("Explicit disposable emulator serial required")
def adb(*args):
    return subprocess.check_output(["adb","-s",SERIAL,*args],timeout=30)
def shell(*args):
    return adb("shell",*args).decode().strip()
def node(text):
    deadline=time.monotonic()+25
    while time.monotonic()<deadline:
        shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
        xml=adb("exec-out","cat","/sdcard/eden-starter-window.xml")
        for n in ET.fromstring(xml).iter("node"):
            if n.get("text")==text: return n
        time.sleep(.25)
    raise RuntimeError("UI text not found: "+text)
def tap(text):
    coords=list(map(int,re.findall(r"\d+",node(text).get("bounds",""))))
    if len(coords)!=4: raise RuntimeError("Missing button bounds: "+text)
    shell("input","tap",str((coords[0]+coords[2])//2),str((coords[1]+coords[3])//2))
def launch():
    shell("am","start","-W","-n",ACTIVITY)
def record():
    return adb("exec-out","run-as",PACKAGE,"cat","files/progress.record")
# connectedDebugAndroidTest can uninstall the app after execution.
# Require an explicitly installed fixture before any destructive action.
if shell("getprop","ro.kernel.qemu") != "1":
    raise SystemExit("Not an emulator")
if not shell("pm","path",PACKAGE).startswith("package:"):
    raise SystemExit("Demo APK not installed")
try:
    if shell("pm","clear",PACKAGE)!="Success": raise RuntimeError("Fixture reset failed")
    launch()
    node("Progress ready.")
    node("Count: 0")
    coords=list(map(int,re.findall(r"\d+",node("Add one").get("bounds",""))))
    if len(coords)!=4: raise RuntimeError("Missing button bounds")
    shell("input","tap",str((coords[0]+coords[2])//2),str((coords[1]+coords[3])//2))
    node("Saved locally.")
    node("Count: 1")
    before=record()
    if before!=b"eden-local\n1\n1": raise RuntimeError("Unexpected saved bytes")
    shell("am","force-stop",PACKAGE)
    # pidof exit 1 means no process. Other errors fail closed.
    stopped=subprocess.run(["adb","-s",SERIAL,"shell","pidof",PACKAGE],capture_output=True,timeout=30)
    if stopped.returncode!=1 or stopped.stdout.strip(): raise RuntimeError("Process stop not verified")
    launch()
    node("Progress ready.")
    node("Count: 1")
    if record()!=before: raise RuntimeError("Record changed on restart")
    print("COLD_RESTART PASS: process stopped, UI count restored, exact record unchanged",flush=True)
    # Seed a known valid counter record only in the disposable debug fixture.
    # Native instrumentation independently covers UI creation and actual atomic writes.
    shell("am","force-stop",PACKAGE)
    fixture=b"eden-local\n1\n3\n1:19:UUEtSGVhbHRo\n2:125:UUFER29sZA=="
    subprocess.run(["adb","-s",SERIAL,"shell","run-as",PACKAGE,"sh","-c","'cat > files/table-counters.record'"],input=fixture,check=True,timeout=30)
    def counter_record():
        return adb("exec-out","run-as",PACKAGE,"cat","files/table-counters.record")
    if counter_record()!=fixture: raise RuntimeError("Counter fixture bytes differ")
    launch()
    tap("Tabletop counters")
    node("QA-Health")
    node("19")
    node("QADGold")
    node("125")
    shell("am","force-stop",PACKAGE)
    stopped=subprocess.run(["adb","-s",SERIAL,"shell","pidof",PACKAGE],capture_output=True,timeout=30)
    if stopped.returncode!=1 or stopped.stdout.strip(): raise RuntimeError("Counter process stop not verified")
    launch()
    tap("Tabletop counters")
    node("QA-Health")
    node("19")
    node("QADGold")
    node("125")
    if counter_record()!=fixture: raise RuntimeError("Counter bytes changed on restart")
    print("COUNTER_COLD_RESTART PASS: two fixture values and exact record preserved",flush=True)
    # Seed exact valid history and preferences after stopping the disposable app.
    shell("am","force-stop",PACKAGE)
    fixtures={
        "roll-history.record":b"eden-local\n1\n20:2:17,8\n6:-1:4",
        "preferences.record":b"eden-local\n1\ntrue,false,false",
    }
    for name,data in fixtures.items():
        subprocess.run(["adb","-s",SERIAL,"shell","run-as",PACKAGE,"sh","-c","'cat > files/"+name+"'"],input=data,check=True,timeout=30)
    def check_tools():
        launch()
        node("Preferences ready.")
        tap("Dice tray")
        tap("Roll history (2)")
        node("Total: 27")
        node("Faces: 17, 8")
        node("Total: 3")
        node("Faces: 4")
        for name,data in fixtures.items():
            if adb("exec-out","run-as",PACKAGE,"cat","files/"+name)!=data:
                raise RuntimeError("Tool fixture bytes changed: "+name)
    check_tools()
    shell("am","force-stop",PACKAGE)
    stopped=subprocess.run(["adb","-s",SERIAL,"shell","pidof",PACKAGE],capture_output=True,timeout=30)
    if stopped.returncode!=1 or stopped.stdout.strip(): raise RuntimeError("Tool process stop not verified")
    check_tools()
    print("TOOLS_COLD_RESTART PASS: history UI and exact history/preferences bytes preserved",flush=True)
finally:
    # Preserve the primary error even if cleanup fails.
    for args in [("am","force-stop",PACKAGE),("pm","clear",PACKAGE),("rm","-f","/sdcard/eden-starter-window.xml")]:
        try:
            shell(*args)
        except (subprocess.SubprocessError, OSError) as exc:
            print(f"Cleanup warning: {exc}",flush=True)
