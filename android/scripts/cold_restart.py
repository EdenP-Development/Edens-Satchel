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
    # Simulate interruption after some records were replaced, with the previous snapshot journaled.
    import base64, hashlib
    shell("am","force-stop",PACKAGE)
    def seed(name,data):
        subprocess.run(["adb","-s",SERIAL,"shell","run-as",PACKAGE,"sh","-c","'cat > files/"+name+"'"],input=data,check=True,timeout=30)
    def pack(value):
        return base64.b64encode(value).decode("ascii")
    previous_counters=b"3\n1:19:UUEtSGVhbHRo\n2:125:UUFER29sZA=="
    previous_history=b"20:2:17,8\n6:-1:4"
    previous_prefs=b"true,false,false"
    body="\n".join(["eden-satchel-backup","1","counters:"+pack(previous_counters),"history:"+pack(previous_history),"preferences:"+pack(previous_prefs)]).encode()
    pending=b"eden-restore-pending\n"+body+b"\nsha256:"+hashlib.sha256(body).hexdigest().encode()
    seed("restore-journal.record",pending)
    seed("table-counters.record",b"eden-local\n1\n1")
    seed("roll-history.record",b"eden-local\n1\n")
    seed("preferences.record",b"eden-local\n1\nfalse")
    launch()
    node("Preferences ready.")
    tap("Tabletop counters")
    node("QA-Health")
    node("19")
    node("QADGold")
    node("125")
    expected={"table-counters.record":previous_counters,"roll-history.record":previous_history,"preferences.record":previous_prefs}
    for name,value in expected.items():
        if adb("exec-out","run-as",PACKAGE,"cat","files/"+name)!=b"eden-local\n1\n"+value:
            raise RuntimeError("Recovery record mismatch: "+name)
    if adb("exec-out","run-as",PACKAGE,"cat","files/restore-journal.record")!=b"eden-restore-idle\n":
        raise RuntimeError("Recovery journal not settled")
    print("STARTUP_RECOVERY PASS: previous tool snapshot restored before access",flush=True)
    shell("am","force-stop",PACKAGE)
    seed("restore-journal.record",b"invalid recovery journal")
    launch()
    node("Recovery required. Your existing records are protected.")
    tap("Retry recovery")
    node("Recovery required. Your existing records are protected.")
    for name,value in expected.items():
        if adb("exec-out","run-as",PACKAGE,"cat","files/"+name)!=b"eden-local\n1\n"+value:
            raise RuntimeError("Blocked recovery modified record: "+name)
    if adb("exec-out","run-as",PACKAGE,"cat","files/restore-journal.record")!=b"invalid recovery journal":
        raise RuntimeError("Invalid journal was overwritten")
    print("STARTUP_RECOVERY_BLOCKED PASS: invalid journal and tool records preserved",flush=True)
    # Actual system document picker round-trip, on the same disposable emulator.
    shell("am","force-stop",PACKAGE)
    seed("restore-journal.record",b"eden-restore-idle\n")
    def exact_records():
        return {name:adb("exec-out","run-as",PACKAGE,"cat","files/"+name) for name in expected}
    original=exact_records()
    def visible(text):
        shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
        return next((n for n in ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml")).iter("node") if n.get("text")==text),None)
    def diagnose_window():
        try:
            shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
            tree=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml"))
            for n in tree.iter("node"):
                if n.get("text") or n.get("content-desc") or n.get("resource-id"):
                    print("WINDOW", {k:n.get(k) for k in ("package","text","content-desc","resource-id","enabled","clickable","bounds")},flush=True)
            print("ACTIVITY", "\n".join(x for x in shell("dumpsys","activity","activities").splitlines() if "ResumedActivity" in x or "topResumedActivity" in x),flush=True)
        except Exception as exc:
            print("Window diagnostic unavailable:",exc,flush=True)
    def scroll_to(text):
        for _ in range(12):
            if visible(text) is not None: return
            size=shell("wm","size")
            w,h=map(int,re.findall(r"(\d+)x(\d+)",size)[-1])
            shell("input","swipe",str(w//2),str(int(h*.78)),str(w//2),str(int(h*.35)),"350")
        raise RuntimeError("Scrollable text not found: "+text)
    def scroll_tap(text):
        scroll_to(text)
        deadline=time.monotonic()+25
        while time.monotonic()<deadline:
            n=visible(text)
            if n is not None and n.get("enabled")=="true":
                coords=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
                if len(coords)==4 and coords[2]>coords[0] and coords[3]>coords[1]:
                    shell("input","tap",str((coords[0]+coords[2])//2),str((coords[1]+coords[3])//2))
                    return
            time.sleep(.25)
        diagnose_window()
        raise RuntimeError("Enabled control not found: "+text)
    def picker_save():
        deadline=time.monotonic()+30
        while time.monotonic()<deadline:
            shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
            tree=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml"))
            for n in tree.iter("node"):
                package=n.get("package","")
                label=(n.get("text") or n.get("content-desc") or "").strip().casefold()
                resource=n.get("resource-id","").split("/")[-1]
                if not package.endswith("documentsui") or n.get("enabled")!="true": continue
                if label!="save" and resource!="save_button": continue
                coords=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
                if len(coords)==4 and coords[2]>coords[0] and coords[3]>coords[1]:
                    print("DOCUMENT_PICKER SAVE CONTROL",package,label,resource,flush=True)
                    shell("input","tap",str((coords[0]+coords[2])//2),str((coords[1]+coords[3])//2))
                    return
            time.sleep(.25)
        diagnose_window()
        raise RuntimeError("Enabled DocumentsUI save control not found")
    def open_backup():
        launch()
        node("Preferences ready.")
        tap("Satchel backup")
        scroll_to("Export Satchel")
    open_backup()
    scroll_tap("Export Satchel")
    # Use the picker-provided default filename and local destination.
    picker_save()
    scroll_to("Backup saved and verified.")
    if exact_records()!=original: raise RuntimeError("Export modified source data")
    print("DOCUMENT_EXPORT PASS: provider write/readback and source preservation",flush=True)
    shell("am","force-stop",PACKAGE)
    seed("table-counters.record",b"eden-local\n1\n1")
    seed("roll-history.record",b"eden-local\n1\n")
    seed("preferences.record",b"eden-local\n1\nfalse")
    changed=exact_records()
    open_backup()
    scroll_tap("Preview backup")
    tap("Eden-Satchel.satchel")
    scroll_to("Validated backup preview")
    scroll_tap("Restore backup")
    node("Replace current Satchel data?")
    tap("Cancel")
    if exact_records()!=changed: raise RuntimeError("Cancel modified records")
    scroll_tap("Restore backup")
    tap("Replace data")
    # Restore returns to the backup screen, potentially at the top.
    scroll_to("Backup restored and verified.")
    if exact_records()!=original: raise RuntimeError("Confirmed restore did not reproduce exact fixture")
    if adb("exec-out","run-as",PACKAGE,"cat","files/restore-journal.record")!=b"eden-restore-idle\n":
        raise RuntimeError("Restore journal not settled")
    print("DOCUMENT_ROUNDTRIP PASS: actual picker, preview, cancel, confirm and exact restored records",flush=True)
    # Actual UI-created adventure, not a seeded save. Reinstall/reset above is disposable only.
    shell("am","force-stop",PACKAGE)
    launch()
    node("Preferences ready.")
    scroll_tap("Adventure preview")
    scroll_tap("Begin adventure")
    scroll_to("The Crossroads")
    scroll_tap("Help the traveler")
    scroll_to("Lantern: 1")
    def adventure_record():
        return adb("exec-out","run-as",PACKAGE,"cat","files/adventure-preview.record")
    before=adventure_record()
    lines=before.decode("utf-8").split("\n")
    if len(lines)!=12 or lines[:3]!=["eden-local","1","adventure-run-v1"] or lines[7:11]!=["bridge","1","lantern:1","helped:true"]:
        raise RuntimeError("Unexpected adventure checkpoint")
    shell("am","force-stop",PACKAGE)
    stopped=subprocess.run(["adb","-s",SERIAL,"shell","pidof",PACKAGE],capture_output=True,timeout=30)
    if stopped.returncode!=1 or stopped.stdout.strip(): raise RuntimeError("Adventure process stop not verified")
    launch()
    node("Preferences ready.")
    scroll_tap("Adventure preview")
    scroll_tap("Open journey 1")
    node("The Old Bridge")
    scroll_to("Lantern: 1")
    if adventure_record()!=before: raise RuntimeError("Adventure changed on restart")
    scroll_tap("Light the lantern and explore")
    scroll_to("Adventure complete")
    after=adventure_record().decode("utf-8").split("\n")
    if after[7:11]!=["sanctuary","2","lantern:1","helped:true"]: raise RuntimeError("Unexpected ending checkpoint")
    print("ADVENTURE_COLD_RESTART PASS: actual UI action, exact saved state, process restart and conditional ending",flush=True)
    original_journey=adventure_record()
    scroll_tap("Back to adventures")
    scroll_tap("Begin another journey")
    scroll_to("The Crossroads")
    scroll_tap("Continue alone")
    scroll_to("Follow the main road")
    if visible("Light the lantern and explore") is not None:
        raise RuntimeError("Unqualified conditional path offered")
    scroll_tap("Follow the main road")
    scroll_to("Adventure complete")
    def second_record():
        return adb("exec-out","run-as",PACKAGE,"cat","files/adventure-preview-slot-1.record")
    other=second_record()
    other_lines=other.decode("utf-8").split("\n")
    if len(other_lines)!=12 or other_lines[7:11]!=["village","2","",""]:
        raise RuntimeError("Unexpected second ending")
    if other_lines[3]==after[3] or adventure_record()!=original_journey:
        raise RuntimeError("Journey identity or isolation failure")
    shell("am","force-stop",PACKAGE)
    stopped=subprocess.run(["adb","-s",SERIAL,"shell","pidof",PACKAGE],capture_output=True,timeout=30)
    if stopped.returncode!=1 or stopped.stdout.strip(): raise RuntimeError("Library process stop not verified")
    launch()
    node("Preferences ready.")
    scroll_tap("Adventure preview")
    scroll_tap("Open journey 1")
    scroll_to("The Hidden Sanctuary")
    scroll_tap("Back to adventures")
    scroll_tap("Open journey 2")
    scroll_to("Journey's End")
    if adventure_record()!=original_journey or second_record()!=other:
        raise RuntimeError("Journey bytes changed after reopening")
    print("ADVENTURE_LIBRARY PASS: independent endings, exact original preservation and both journeys reopened after process stop",flush=True)
except Exception:
    if "diagnose_window" in globals(): diagnose_window()
    raise
finally:
    # Preserve the primary error even if cleanup fails.
    for args in [("am","force-stop",PACKAGE),("pm","clear",PACKAGE),("rm","-f","/sdcard/eden-starter-window.xml")]:
        try:
            shell(*args)
        except (subprocess.SubprocessError, OSError) as exc:
            print(f"Cleanup warning: {exc}",flush=True)
