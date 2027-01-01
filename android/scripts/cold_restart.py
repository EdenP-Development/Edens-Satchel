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
    deadline=time.monotonic()+45
    attempts=0
    while time.monotonic()<deadline:
        shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
        xml=adb("exec-out","cat","/sdcard/eden-starter-window.xml")
        for n in ET.fromstring(xml).iter("node"):
            if n.get("text")==text: return n
        if text in {"Diagnostics","Progress ready.","Count: 0","Count: 1","Add one","Saved locally.","Preferences ready.","Tabletop counters","Dice tray","Satchel backup","Adventure preview"}:
            size=shell("wm","size")
            w,h=map(int,re.findall(r"(\d+)x(\d+)",size)[-1])
            start,end=(.78,.35) if attempts%6<3 else (.35,.78)
            shell("input","swipe",str(w//2),str(int(h*start)),str(w//2),str(int(h*end)),"350")
            attempts+=1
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
    tap("Diagnostics")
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
    tap("Diagnostics")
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
        for attempt in range(24):
            if visible(text) is not None: return
            # visible() already captured the current window; derive display
            # orientation from that same hierarchy instead of guessing.
            root=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml"))
            size=shell("wm","size")
            w,h=map(int,re.findall(r"(\d+)x(\d+)",size)[-1])
            if root.get("rotation") in ("1","3"): w,h=h,w
            start,end=(.78,.35) if attempt<12 else (.35,.78)
            shell("input","swipe",str(w//2),str(int(h*start)),str(w//2),str(int(h*end)),"350")
        if visible(text) is not None: return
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
    def enter_creation_name(value):
        # The label is a TextView, not the editable control. Locate its
        # enclosing EditText from the same fresh hierarchy.
        scroll_to("Name")
        root=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml"))
        parents={child:parent for parent in root.iter() for child in parent}
        label=next((n for n in root.iter("node") if n.get("package")==PACKAGE and n.get("text")=="Name"),None)
        if label is None: raise RuntimeError("Creation name label missing")
        field=label
        while field is not None and field.get("class")!="android.widget.EditText":
            field=parents.get(field)
        if field is None:
            # Some Compose versions expose label and field as siblings.
            # Require the first visible editable field immediately above Notes.
            candidates=[n for n in root.iter("node") if n.get("package")==PACKAGE and n.get("class")=="android.widget.EditText" and n.get("enabled")=="true"]
            if not candidates: raise RuntimeError("Creation name editable control missing")
            field=candidates[0]
        coords=list(map(int,re.findall(r"\d+",field.get("bounds",""))))
        if len(coords)!=4 or coords[2]<=coords[0] or coords[3]<=coords[1]:
            raise RuntimeError("Creation name field bounds invalid")
        shell("input","tap",str((coords[0]+coords[2])//2),str((coords[1]+coords[3])//2))
        shell("input","text",value)
        shell("input","keyevent","4")
        # Confirm actual entry before any external activity or rotation.
        scroll_to(value)
        print("CREATION_NAME_ENTERED",value,flush=True)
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
    # Real DocumentsUI import, not a seeded registry or direct invocation.
    # All external fixture paths are unique to the explicitly disposable emulator.
    import json
    from pathlib import Path
    from tempfile import TemporaryDirectory
    fixture_dir="/sdcard/Download"
    fixture_names=["eden-ci-lost-coin.json","eden-ci-conflicting-coin.json"]
    fixture_paths=[fixture_dir+"/"+name for name in fixture_names]
    source=Path(__file__).resolve().parents[2]/"examples/adventures/lost-coin.json"
    definition=json.loads(source.read_text(encoding="utf-8"))
    conflict=dict(definition,title="Conflicting Lost Coin")
    with TemporaryDirectory() as temporary:
        for name,value in zip(fixture_names,[definition,conflict]):
            local=Path(temporary)/name
            local.write_text(json.dumps(value,ensure_ascii=False),encoding="utf-8")
            adb("push",str(local),fixture_dir+"/"+name)
    # Explicitly locate Downloads in the picker if the previous backup directory differs.
    def select_import(name,control="Import adventure"):
        if control is not None: scroll_tap(control)
        deadline=time.monotonic()+30
        while time.monotonic()<deadline:
            shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
            tree=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml"))
            nodes=[n for n in tree.iter("node") if n.get("package","").endswith("documentsui")]
            for n in nodes:
                if (n.get("text")==name or (n.get("content-desc") or "").startswith(name+", ")) and n.get("enabled")=="true":
                    coords=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
                    if len(coords)==4 and coords[2]>coords[0] and coords[3]>coords[1]:
                        shell("input","tap",str((coords[0]+coords[2])//2),str((coords[1]+coords[3])//2))
                        return
            # Open the navigation drawer via its accessibility label, then Downloads.
            for label in ("Downloads","Show roots","Open navigation drawer"):
                match=next((n for n in nodes if label in (n.get("text"),n.get("content-desc")) and n.get("enabled")=="true" and (n.get("clickable")=="true" or label=="Downloads" and n.get("resource-id","").endswith(":id/title"))),None)
                if match is not None:
                    coords=list(map(int,re.findall(r"\d+",match.get("bounds",""))))
                    if len(coords)==4 and coords[2]>coords[0] and coords[3]>coords[1]:
                        shell("input","tap",str((coords[0]+coords[2])//2),str((coords[1]+coords[3])//2))
                        break
            time.sleep(.25)
        diagnose_window()
        raise RuntimeError("Import fixture not found in DocumentsUI: "+name)
    def registry_bytes():
        return adb("exec-out","run-as",PACKAGE,"cat","files/adventure-definitions.record")
    def assert_no_registry():
        if any(name.startswith("adventure-definitions.record") for name in shell("run-as",PACKAGE,"ls","files").splitlines()):
            raise RuntimeError("Preview unexpectedly created registry")
    scroll_tap("Back to adventures")
    select_import(fixture_names[0])
    scroll_to("Review before installing. No records changed.")
    assert_no_registry()
    scroll_tap("Cancel import")
    scroll_to("Import cancelled. No records changed.")
    assert_no_registry()
    select_import(fixture_names[0])
    scroll_to("Review before installing. No records changed.")
    scroll_tap("Add to my adventures")
    scroll_to("Adventure installed.")
    installed=registry_bytes()
    parts=installed.decode("utf-8").split("\n")
    if len(parts)!=3 or parts[:2]!=["eden-local","1"] or json.loads(base64.b64decode(parts[2],validate=True))!=definition:
        raise RuntimeError("Installed registry differs from fixture")
    select_import(fixture_names[0])
    scroll_to("Review before installing. No records changed.")
    scroll_tap("Add to my adventures")
    scroll_to("Adventure already installed.")
    if registry_bytes()!=installed: raise RuntimeError("Duplicate rewrote registry")
    select_import(fixture_names[1])
    scroll_to("Review before installing. No records changed.")
    scroll_tap("Add to my adventures")
    scroll_to("Conflicting revision. Existing content protected.")
    if registry_bytes()!=installed: raise RuntimeError("Conflict rewrote registry")
    print("ADVENTURE_IMPORT PASS: actual picker, cancel, install, duplicate and conflict",flush=True)
    # Restart from the top of the library so the imported begin button is reachable.
    shell("am","force-stop",PACKAGE)
    launch()
    node("Preferences ready.")
    scroll_tap("Adventure preview")
    scroll_tap("Begin Lost Coin · revision 1")
    scroll_to("The Road")
    scroll_tap("Collect the coin")
    scroll_to("Gold coin: 1")
    scroll_to("Adventure complete")
    names=shell("run-as",PACKAGE,"ls","files").splitlines()
    records=[name for name in names if re.fullmatch(r"adventure-lost-coin-1-[0-9a-f]{64}-0\.record",name)]
    if len(records)!=1: raise RuntimeError("Expected exactly one imported journey")
    imported_name=records[0]
    def imported_record():
        return adb("exec-out","run-as",PACKAGE,"cat","files/"+imported_name)
    imported=imported_record()
    imported_lines=imported.decode("utf-8").split("\n")
    if len(imported_lines)!=12 or imported_lines[7:11]!=["end","1","coin:1","collected:true"]:
        raise RuntimeError("Imported journey checkpoint incorrect")
    shell("rm","-f",*fixture_paths)
    for path in fixture_paths:
        result=subprocess.run(["adb","-s",SERIAL,"shell","test","-e",path],capture_output=True,timeout=30)
        if result.returncode!=1: raise RuntimeError("External fixture removal not confirmed")
    shell("am","force-stop",PACKAGE)
    stopped=subprocess.run(["adb","-s",SERIAL,"shell","pidof",PACKAGE],capture_output=True,timeout=30)
    if stopped.returncode!=1 or stopped.stdout.strip(): raise RuntimeError("Imported adventure process stop not verified")
    launch()
    node("Preferences ready.")
    scroll_tap("Adventure preview")
    scroll_tap("Open Lost Coin journey 1 · revision 1")
    scroll_to("Adventure complete")
    scroll_to("Gold coin: 1")
    if registry_bytes()!=installed or imported_record()!=imported or adventure_record()!=original_journey or second_record()!=other:
        raise RuntimeError("Import restart changed saved records")
    print("ADVENTURE_IMPORT_RESTART PASS: source removed, definition and journey reopened, exact records preserved",flush=True)
    # Export the installed definition via the actual CreateDocument provider.
    # Use the picker default filename, then reimport that exact document.
    scroll_tap("Back to adventures")
    tools_before_export=exact_records()
    scroll_tap("Export The Lost Coin · revision 1")
    picker_save()
    scroll_to("Adventure definition exported and verified.")
    if registry_bytes()!=installed or imported_record()!=imported or adventure_record()!=original_journey or second_record()!=other or exact_records()!=tools_before_export:
        raise RuntimeError("Definition export modified private records")
    # The installed canonical definition is the exact expected export bytes.
    # Locate the document in local shared storage independently of the app.
    exported_paths=shell("find","/sdcard/Download","/sdcard/Documents","-type","f","-name","lost-coin-r1.json").splitlines()
    if len(exported_paths)!=1: raise RuntimeError("Expected one local exported definition: "+repr(exported_paths))
    exported_path=exported_paths[0]
    exported=adb("exec-out","cat",exported_path)
    if exported!=base64.b64decode(parts[2],validate=True):
        raise RuntimeError("Exported bytes differ from installed canonical definition")
    if json.loads(exported)!=definition:
        raise RuntimeError("Export contains unexpected fields or content")
    # The export and import picker share the local document provider; if
    # the file was saved to Documents rather than Downloads, copy the exact
    # exported bytes to the existing disposable Downloads fixture location.
    if exported_path!="/sdcard/Download/lost-coin-r1.json":
        shell("cp",exported_path,"/sdcard/Download/lost-coin-r1.json")
    select_import("lost-coin-r1.json")
    scroll_to("Review before installing. No records changed.")
    scroll_tap("Add to my adventures")
    scroll_to("Adventure already installed.")
    if registry_bytes()!=installed or imported_record()!=imported or adventure_record()!=original_journey or second_record()!=other or exact_records()!=tools_before_export:
        raise RuntimeError("Export roundtrip modified private records")
    print("ADVENTURE_EXPORT_ROUNDTRIP PASS: actual provider export, canonical bytes, definition-only content, duplicate reimport and exact private record preservation",flush=True)
    # Offline authoring kit: actual navigation, provider export and independent
    # exact-byte comparison against the checked-in authoritative documents.
    scroll_tap("Adventure authoring kit")
    scroll_to("Export complete authoring kit")
    scroll_tap("Export complete authoring kit")
    picker_save()
    scroll_to("Authoring kit exported and verified.")
    kit_name="Eden-Satchel-Authoring-v1.txt"
    kit_paths=shell("find","/sdcard/Download","/sdcard/Documents","-type","f","-name",kit_name).splitlines()
    if len(kit_paths)!=1: raise RuntimeError("Expected one local authoring kit: "+repr(kit_paths))
    kit_paths_expected=[
        "authoring/README.md","authoring/GENERATE.md","authoring/REPAIR.md",
        "docs/ADVENTURE_EXCHANGE_V1.md","authoring/adventure-v1.schema.json",
        "examples/adventures/lost-coin.json","examples/adventures/bridge-bell.json"
    ]
    repository=Path(__file__).resolve().parents[2]
    expected_kit=("Eden's Satchel — Adventure Authoring Kit v1\n"
        "Reference resources follow. Use the generation or repair instructions as appropriate. Return only the adventure JSON, not this bundle. No player data is included.\n")
    for path in kit_paths_expected:
        expected_kit+="\n===== BEGIN "+path+" =====\n"+(repository/path).read_bytes().decode("utf-8")+"\n===== END "+path+" =====\n"
    if adb("exec-out","cat",kit_paths[0])!=expected_kit.encode("utf-8"):
        raise RuntimeError("Portable authoring kit differs from authoritative source")
    scroll_tap("The Bridge Bell example")
    scroll_to("Copy selected resource")
    scroll_tap("Back to adventures")
    scroll_to("My Adventures")
    if registry_bytes()!=installed or imported_record()!=imported or adventure_record()!=original_journey or second_record()!=other or exact_records()!=tools_before_export:
        raise RuntimeError("Authoring kit modified private records")
    print("AUTHORING_KIT_EXPORT PASS: actual picker, seven exact source documents, native navigation and private record preservation",flush=True)
    # Independent seeded character record; native test exercises actual creation/edit.
    shell("am","force-stop",PACKAGE)
    character_fixture=("eden-local\n1\n3\n1:"+pack(b"QA-Rook")+":"+pack(b"Scout")+":"+pack(b"Local journal")+":"+pack(b"Health")+":"+pack(b"7/12")+"\n2:"+pack(b"QA-Mira")+"::").encode()
    seed("characters.record",character_fixture)
    def character_bytes():
        return adb("exec-out","run-as",PACKAGE,"cat","files/characters.record")
    launch()
    scroll_tap("Character library")
    scroll_to("QA-Rook")
    scroll_to("Health: 7/12")
    scroll_to("Local journal")
    scroll_to("QA-Mira")
    if character_bytes()!=character_fixture: raise RuntimeError("Character fixture changed on load")
    shell("am","force-stop",PACKAGE)
    stopped=subprocess.run(["adb","-s",SERIAL,"shell","pidof",PACKAGE],capture_output=True,timeout=30)
    if stopped.returncode!=1 or stopped.stdout.strip(): raise RuntimeError("Character process stop not verified")
    launch()
    scroll_tap("Character library")
    scroll_to("QA-Rook")
    scroll_to("Health: 7/12")
    scroll_to("QA-Mira")
    if character_bytes()!=character_fixture: raise RuntimeError("Character bytes changed on restart")
    if registry_bytes()!=installed or imported_record()!=imported or adventure_record()!=original_journey or second_record()!=other or exact_records()!=tools_before_export:
        raise RuntimeError("Character load changed unrelated records")
    print("CHARACTER_COLD_RESTART PASS: two sheets, exact bytes and unrelated records preserved",flush=True)
    shell("am","force-stop",PACKAGE)
    corrupt=b"invalid character record"
    seed("characters.record",corrupt)
    launch()
    scroll_tap("Character library")
    scroll_to("Character storage unavailable. Existing records protected.")
    scroll_to("New character")
    # Compose text descendants can be enabled even when their parent button is disabled.
    # Attempt the actual tap and verify no editor opens or bytes change.
    tap("New character")
    time.sleep(1)
    if visible("Cancel editing") is not None or visible("Save character") is not None:
        raise RuntimeError("Corrupt character store allowed creation")
    if character_bytes()!=corrupt: raise RuntimeError("Blocked creation modified invalid record")
    scroll_tap("Reload characters")
    scroll_to("Character storage unavailable. Existing records protected.")
    if character_bytes()!=corrupt: raise RuntimeError("Corrupt character record overwritten")
    print("CHARACTER_CORRUPT_BLOCK PASS: creation blocked and exact invalid bytes preserved",flush=True)
    # Inventory acceptance uses synthetic records only; native tests cover UI writes.
    shell("am","force-stop",PACKAGE)
    seed("characters.record",character_fixture)
    inventory_fixture=("eden-local\n1\n3\n1:4:"+pack(b"QA-Torch")+":"+pack(b"Supplies")+":"+pack(b"Keep dry")+"\n2:0:"+pack(b"QA-Rope")+"::").encode()
    seed("inventory.record",inventory_fixture)
    def inventory_bytes():
        return adb("exec-out","run-as",PACKAGE,"cat","files/inventory.record")
    launch()
    scroll_tap("Inventory")
    scroll_to("Inventory ready.")
    scroll_to("QA-Torch")
    scroll_to("Keep dry")
    scroll_to("QA-Rope")
    if inventory_bytes()!=inventory_fixture: raise RuntimeError("Inventory fixture changed on load")
    shell("am","force-stop",PACKAGE)
    stopped=subprocess.run(["adb","-s",SERIAL,"shell","pidof",PACKAGE],capture_output=True,timeout=30)
    if stopped.returncode!=1 or stopped.stdout.strip(): raise RuntimeError("Inventory process stop not verified")
    launch()
    scroll_tap("Inventory")
    scroll_to("QA-Torch")
    scroll_to("QA-Rope")
    if inventory_bytes()!=inventory_fixture or character_bytes()!=character_fixture: raise RuntimeError("Inventory or character bytes changed on restart")
    if registry_bytes()!=installed or imported_record()!=imported or adventure_record()!=original_journey or second_record()!=other or exact_records()!=tools_before_export:
        raise RuntimeError("Inventory load changed unrelated records")
    print("INVENTORY_COLD_RESTART PASS: independent items, exact bytes and unrelated records preserved",flush=True)
    shell("am","force-stop",PACKAGE)
    invalid_inventory=b"invalid inventory record"
    seed("inventory.record",invalid_inventory)
    launch()
    scroll_tap("Inventory")
    scroll_to("Inventory storage unavailable. Existing records protected.")
    scroll_to("New item")
    # Compose text descendants can be enabled even when their parent button is disabled.
    # Attempt the actual tap and verify no editor opens or bytes change.
    tap("New item")
    time.sleep(1)
    if visible("Cancel editing") is not None or visible("Save item") is not None:
        raise RuntimeError("Corrupt inventory allowed creation")
    if inventory_bytes()!=invalid_inventory: raise RuntimeError("Blocked creation modified invalid record")
    scroll_tap("Reload inventory")
    scroll_to("Inventory storage unavailable. Existing records protected.")
    if inventory_bytes()!=invalid_inventory or character_bytes()!=character_fixture: raise RuntimeError("Corrupt inventory or character record modified")
    print("INVENTORY_CORRUPT_BLOCK PASS: creation blocked and exact invalid bytes preserved",flush=True)
    # Encounter fixture is independent of characters, inventory and adventures.
    shell("am","force-stop",PACKAGE)
    seed("inventory.record",inventory_fixture)
    encounter_fixture=("eden-local\n1\n3:2:1\n1:12:"+pack(b"QA-Rook")+"\n2:18:"+pack(b"QA-Mira")).encode()
    seed("encounter.record",encounter_fixture)
    def encounter_bytes():
        return adb("exec-out","run-as",PACKAGE,"cat","files/encounter.record")
    launch()
    scroll_tap("Initiative tracker")
    scroll_to("Encounter ready.")
    scroll_to("Round 2")
    scroll_to("Current turn: QA-Rook")
    if encounter_bytes()!=encounter_fixture: raise RuntimeError("Encounter fixture changed on load")
    shell("am","force-stop",PACKAGE)
    stopped=subprocess.run(["adb","-s",SERIAL,"shell","pidof",PACKAGE],capture_output=True,timeout=30)
    if stopped.returncode!=1 or stopped.stdout.strip(): raise RuntimeError("Encounter process stop not verified")
    launch()
    scroll_tap("Initiative tracker")
    scroll_to("Round 2")
    scroll_to("Current turn: QA-Rook")
    if encounter_bytes()!=encounter_fixture: raise RuntimeError("Encounter bytes changed on restart")
    # Actual turn transition must persist, including the round boundary.
    scroll_tap("Next turn")
    scroll_to("Encounter saved locally.")
    scroll_to("Round 3")
    scroll_to("Current turn: QA-Mira")
    advanced=encounter_fixture.replace(b"3:2:1",b"3:3:2",1)
    if encounter_bytes()!=advanced: raise RuntimeError("Encounter turn not persisted exactly")
    if character_bytes()!=character_fixture or inventory_bytes()!=inventory_fixture or registry_bytes()!=installed or imported_record()!=imported or adventure_record()!=original_journey or second_record()!=other or exact_records()!=tools_before_export:
        raise RuntimeError("Encounter changed unrelated records")
    print("ENCOUNTER_COLD_RESTART PASS: exact turn and round restored, next round persisted, unrelated records preserved",flush=True)
    shell("am","force-stop",PACKAGE)
    invalid_encounter=b"invalid encounter record"
    seed("encounter.record",invalid_encounter)
    launch()
    scroll_tap("Initiative tracker")
    scroll_to("Encounter storage unavailable. Existing records protected.")
    scroll_to("New participant")
    tap("New participant")
    time.sleep(1)
    if visible("Cancel editing") is not None or visible("Save participant") is not None:
        raise RuntimeError("Corrupt encounter allowed creation")
    scroll_to("Begin encounter")
    tap("Begin encounter")
    time.sleep(1)
    if visible("Next turn") is not None: raise RuntimeError("Corrupt encounter allowed start")
    scroll_tap("Reload encounter")
    scroll_to("Encounter storage unavailable. Existing records protected.")
    if encounter_bytes()!=invalid_encounter or inventory_bytes()!=inventory_fixture or character_bytes()!=character_fixture:
        raise RuntimeError("Corrupt encounter or unrelated record modified")
    print("ENCOUNTER_CORRUPT_BLOCK PASS: creation and start blocked, exact invalid bytes preserved",flush=True)
    # Real local image provider import. Generate a synthetic PNG using only Python stdlib.
    import struct, zlib
    def png_chunk(kind,data):
        return struct.pack(">I",len(data))+kind+data+struct.pack(">I",zlib.crc32(kind+data)&0xffffffff)
    png=b"\x89PNG\r\n\x1a\n"+png_chunk(b"IHDR",struct.pack(">IIBBBBB",32,16,8,2,0,0,0))+png_chunk(b"IDAT",zlib.compress((b"\x00"+b"\x24\x88\x44"*32)*16))+png_chunk(b"IEND",b"")
    image_name="eden-ci-creative.png"
    with TemporaryDirectory() as temporary:
        local=Path(temporary)/image_name
        local.write_bytes(png)
        adb("push",str(local),fixture_dir+"/"+image_name)
    shell("am","force-stop",PACKAGE)
    seed("encounter.record",advanced)
    launch()
    scroll_tap("Creative collection")
    scroll_to("Collection ready.")
    scroll_tap("New creation")
    enter_creation_name("QA-Image-Asset")
    # Real external picker rotation; draft and selected image must survive.
    previous_rotation=shell("settings","get","system","user_rotation")
    previous_auto=shell("settings","get","system","accelerometer_rotation")
    try:
        shell("settings","put","system","accelerometer_rotation","0")
        shell("settings","put","system","user_rotation","0")
        scroll_to("Choose image")
        scroll_tap("Choose image")
        deadline=time.monotonic()+30
        while time.monotonic()<deadline:
            shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
            nodes=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml")).iter("node")
            if any(n.get("package","").endswith("documentsui") for n in nodes): break
        else: raise RuntimeError("Image picker not opened")
        shell("settings","put","system","user_rotation","1")
        deadline=time.monotonic()+20
        while time.monotonic()<deadline:
            shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
            root=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml"))
            if root.get("rotation")=="1": break
            time.sleep(.5)
        else: raise RuntimeError("Picker landscape rotation not observed")
        select_import(image_name,None)
        # Wait for the actual app window, not a transient notice. wm size
        # reports natural portrait dimensions even when the display is rotated.
        # Return to portrait before using the portrait-oriented scroll helper.
        deadline=time.monotonic()+30
        while time.monotonic()<deadline:
            shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
            root=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml"))
            if any(n.get("package")==PACKAGE for n in root.iter("node")): break
            time.sleep(.5)
        else: raise RuntimeError("Satchel did not resume after picker selection")
        shell("settings","put","system","user_rotation","0")
        deadline=time.monotonic()+20
        while time.monotonic()<deadline:
            shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
            root=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml"))
            if root.get("rotation")=="0" and any(n.get("package")==PACKAGE for n in root.iter("node")): break
            time.sleep(.5)
        else: raise RuntimeError("Satchel portrait rotation not observed")
        scroll_to("Replace image")
        scroll_to("QA-Image-Asset")
    finally:
        for key,value in [("user_rotation",previous_rotation),("accelerometer_rotation",previous_auto)]:
            if value=="null": shell("settings","delete","system",key)
            else: shell("settings","put","system",key,value)

    scroll_tap("Save creation")
    scroll_to("Collection saved locally.")
    def creative_bytes():
        return adb("exec-out","run-as",PACKAGE,"cat","files/creative.record")
    saved_creative=creative_bytes()
    entries=saved_creative.decode().split("\n")[3:]
    entry=next(row.split(":") for row in entries if row.split(":")[2]==pack(b"QA-Image-Asset"))
    digest=entry[4]
    if not re.fullmatch(r"[0-9a-f]{64}",digest): raise RuntimeError("Invalid saved image digest")
    image_path="files/creative-images/"+digest+".png"
    def image_bytes():
        return adb("exec-out","run-as",PACKAGE,"cat",image_path)
    saved_image=image_bytes()
    if hashlib.sha256(saved_image).hexdigest()!=digest or saved_image[:8]!=b"\x89PNG\r\n\x1a\n":
        raise RuntimeError("Stored image does not match digest or PNG signature")
    if struct.unpack(">II",saved_image[16:24])!=(32,16): raise RuntimeError("Unexpected normalized dimensions")
    print("CREATIVE_PICKER_ROTATION PASS: actual provider rotated, original draft retained, saved image digest and dimensions verified",flush=True)
    def wait_preview():
        deadline=time.monotonic()+30
        while time.monotonic()<deadline:
            shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
            nodes=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml")).iter("node")
            if any(n.get("content-desc")=="Creation image" and n.get("package")==PACKAGE for n in nodes): return
            size=shell("wm","size")
            w,h=map(int,re.findall(r"(\d+)x(\d+)",size)[-1])
            shell("input","swipe",str(w//2),str(int(h*.78)),str(w//2),str(int(h*.35)),"300")
        raise RuntimeError("Native image preview not found")
    scroll_to("QA-Image-Asset")
    wait_preview()
    # Duplicate import should reuse the exact private image without a new image file.
    scroll_tap("Edit creation")
    select_import(image_name,"Replace image")
    scroll_to("Image ready. Save creation to attach it.")
    scroll_tap("Save creation")
    scroll_to("Collection saved locally.")
    if creative_bytes()!=saved_creative or image_bytes()!=saved_image: raise RuntimeError("Duplicate import changed saved asset")
    names=shell("run-as",PACKAGE,"ls","files/creative-images").splitlines()
    if names!=[digest+".png"]: raise RuntimeError("Duplicate import created extra image content")
    shell("rm","-f",fixture_dir+"/"+image_name)
    shell("am","force-stop",PACKAGE)
    stopped=subprocess.run(["adb","-s",SERIAL,"shell","pidof",PACKAGE],capture_output=True,timeout=30)
    if stopped.returncode!=1 or stopped.stdout.strip(): raise RuntimeError("Creative process stop not verified")
    launch()
    scroll_tap("Creative collection")
    scroll_to("QA-Image-Asset")
    wait_preview()
    if creative_bytes()!=saved_creative or image_bytes()!=saved_image: raise RuntimeError("Creative data changed on restart")
    if character_bytes()!=character_fixture or inventory_bytes()!=inventory_fixture or encounter_bytes()!=advanced or exact_records()!=tools_before_export:
        raise RuntimeError("Creative image import changed unrelated records")
    print("CREATIVE_IMAGE_ROUNDTRIP PASS: actual provider, duplicate reuse, source removal, cold restart and exact bytes",flush=True)
    shell("am","force-stop",PACKAGE)
    seed("creative-images/"+digest+".png",b"invalid image")
    launch()
    scroll_tap("Creative collection")
    scroll_to("QA-Image-Asset")
    scroll_to("Image unavailable. Reference retained.")
    if creative_bytes()!=saved_creative or image_bytes()!=b"invalid image":
        raise RuntimeError("Missing image fallback modified metadata or invalid bytes")
    print("CREATIVE_IMAGE_CORRUPT PASS: missing-image fallback and exact metadata preserved",flush=True)
    # External camera application acceptance, using the emulator's simulated camera.
    def camera_control(labels,timeout=35):
        deadline=time.monotonic()+timeout
        while time.monotonic()<deadline:
            shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
            root=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml"))
            for n in root.iter("node"):
                pkg=n.get("package","")
                if "camera" not in pkg.lower() or n.get("enabled")!="true": continue
                values=[(n.get(k) or "").strip().casefold() for k in ("text","content-desc")]
                values.append(n.get("resource-id","").split("/")[-1].casefold())
                if not any(v in labels for v in values): continue
                coords=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
                if len(coords)==4 and coords[2]>coords[0] and coords[3]>coords[1]:
                    return coords
            time.sleep(.5)
        diagnose_window()
        raise RuntimeError("External camera control not found: "+str(labels))
    def camera_tap(coords):
        shell("input","tap",str((coords[0]+coords[2])//2),str((coords[1]+coords[3])//2))
    shutter={"take photo","take picture","shutter","shutter_button","shutter button","capture"}
    confirm={"done","ok","use photo","accept","done_button","btn_done","confirm","checkmark"}
    def captures():
        return shell("run-as",PACKAGE,"ls","cache/creative-camera").splitlines()
    scroll_tap("New creation")
    enter_creation_name("QA-Camera-Asset")
    scroll_tap("Take photo")
    camera_control(shutter)
    if len(captures())!=1: raise RuntimeError("Expected one pending camera capture")
    shell("input","keyevent","4")
    scroll_to("Image selection cancelled.")
    scroll_to("QA-Camera-Asset")
    scroll_to("Choose image")
    if captures() or creative_bytes()!=saved_creative: raise RuntimeError("Camera cancellation modified saved data or leaked capture")
    print("CREATIVE_CAMERA_CANCEL PASS: external camera opened, draft retained and temporary output removed",flush=True)
    scroll_tap("Take photo")
    camera_tap(camera_control(shutter))
    camera_tap(camera_control(confirm))
    scroll_to("Replace image")
    scroll_to("QA-Camera-Asset")
    if captures(): raise RuntimeError("Processed camera capture retained temporary output")
    scroll_tap("Save creation")
    scroll_to("Collection saved locally.")
    camera_record=creative_bytes()
    camera_entries=[row.split(":") for row in camera_record.decode().split("\n")[3:] if row]
    camera_entry=next(row for row in camera_entries if row[2]==pack(b"QA-Camera-Asset"))
    if entry not in camera_entries: raise RuntimeError("Camera changed original creation")
    camera_digest=camera_entry[4]
    if not re.fullmatch(r"[0-9a-f]{64}",camera_digest) or camera_digest==digest:
        raise RuntimeError("Camera image digest invalid")
    camera_path="files/creative-images/"+camera_digest+".png"
    camera_bytes=adb("exec-out","run-as",PACKAGE,"cat",camera_path)
    if hashlib.sha256(camera_bytes).hexdigest()!=camera_digest or camera_bytes[:8]!=b"\x89PNG\r\n\x1a\n":
        raise RuntimeError("Camera normalized image invalid")
    width,height=struct.unpack(">II",camera_bytes[16:24])
    if not (1<=width<=1024 and 1<=height<=1024): raise RuntimeError("Camera dimensions out of bounds")
    shell("am","force-stop",PACKAGE)
    launch()
    scroll_tap("Creative collection")
    scroll_to("QA-Camera-Asset")
    wait_preview()
    if creative_bytes()!=camera_record or adb("exec-out","run-as",PACKAGE,"cat",camera_path)!=camera_bytes or image_bytes()!=b"invalid image":
        raise RuntimeError("Camera restart changed saved content")
    if character_bytes()!=character_fixture or inventory_bytes()!=inventory_fixture or encounter_bytes()!=advanced or exact_records()!=tools_before_export:
        raise RuntimeError("Camera changed unrelated records")
    print("CREATIVE_CAMERA_ROUNDTRIP PASS: simulated external camera, exact normalized bytes, cleanup and restart",flush=True)
    # Actual UI creation of reusable presets, process stop, apply and corruption isolation.
    scroll_tap("New creation")
    scroll_tap("Add custom property")
    scroll_tap("Property name")
    shell("input","text","Luck")
    shell("input","keyevent","4")
    scroll_tap("Value (optional)")
    shell("input","text","2d6")
    shell("input","keyevent","4")
    scroll_tap("Save properties as preset")
    tap("Preset name")
    shell("input","text","QA-Luck")
    shell("input","keyevent","4")
    scroll_tap("Save preset")
    scroll_to("Preset saved locally.")
    def preset_bytes():
        return adb("exec-out","run-as",PACKAGE,"cat","files/player-presets.record")
    saved_presets=preset_bytes()
    if not saved_presets.startswith(b"eden-local\n1\n"):
        raise RuntimeError("Invalid preset record header")
    if creative_bytes()!=camera_record: raise RuntimeError("Saving preset changed collection")
    scroll_tap("Cancel editing")
    tap("Discard")
    scroll_to("New creation")
    shell("am","force-stop",PACKAGE)
    stopped=subprocess.run(["adb","-s",SERIAL,"shell","pidof",PACKAGE],capture_output=True,timeout=30)
    if stopped.returncode!=1 or stopped.stdout.strip(): raise RuntimeError("Preset process stop not verified")
    launch()
    scroll_tap("Creative collection")
    scroll_tap("Manage saved presets")
    scroll_to("QA-Luck")
    scroll_to("Luck: 2d6")
    if preset_bytes()!=saved_presets or creative_bytes()!=camera_record:
        raise RuntimeError("Preset restart modified records")
    scroll_tap("New creation")
    enter_creation_name("QA-Preset-Asset")
    scroll_tap("Apply QA-Luck")
    scroll_to("2d6")
    scroll_tap("Save creation")
    scroll_to("Collection saved locally.")
    preset_collection=creative_bytes()
    preset_entries=[row.split(":") for row in preset_collection.decode().split("\n")[3:] if row]
    preset_entry=next(row for row in preset_entries if row[2]==pack(b"QA-Preset-Asset"))
    if preset_entry[-2:]!=[pack(b"Luck"),pack(b"2d6")] or not all(row in preset_entries for row in camera_entries):
        raise RuntimeError("Applied preset values or existing assets changed")
    if preset_bytes()!=saved_presets: raise RuntimeError("Applying preset modified reusable definition")
    print("PLAYER_PRESET_COLD_RESTART PASS: actual UI save, process stop, exact preset retained and applied",flush=True)
    shell("am","force-stop",PACKAGE)
    invalid_presets=b"invalid player preset record"
    seed("player-presets.record",invalid_presets)
    launch()
    scroll_tap("Creative collection")
    scroll_tap("Manage saved presets")
    scroll_to("Preset storage unavailable. Existing records protected.")
    scroll_tap("Reload presets")
    scroll_to("Preset storage unavailable. Existing records protected.")
    scroll_tap("New creation")
    scroll_tap("Add custom property")
    scroll_to("Save properties as preset")
    # Compose exposes the child Text separately from the disabled action.
    # Verify the enclosing control and attempt the actual tap, not its label flag.
    root=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml"))
    parents={child:parent for parent in root.iter() for child in parent}
    n=next((node for node in root.iter("node") if node.get("text")=="Save properties as preset" and node.get("package")==PACKAGE),None)
    if n is None: raise RuntimeError("Preset save label missing")
    coords=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
    if len(coords)!=4 or coords[2]<=coords[0] or coords[3]<=coords[1]:
        raise RuntimeError("Invalid preset save bounds")
    ancestors=[]
    parent=n
    while parent is not None:
        ancestors.append((parent.get("enabled"),parent.get("clickable"),parent.get("class")))
        if parent.get("package")!=PACKAGE: break
        parent=parents.get(parent)
    print("PRESET_SAVE_SEMANTICS",ancestors,flush=True)
    shell("input","tap",str((coords[0]+coords[2])//2),str((coords[1]+coords[3])//2))
    for _ in range(3):
        shell("uiautomator","dump","/sdcard/eden-starter-window.xml")
        root=ET.fromstring(adb("exec-out","cat","/sdcard/eden-starter-window.xml"))
        labels={node.get("text") for node in root.iter("node") if node.get("package")==PACKAGE}
        if "Save reusable preset" in labels or "Preset name" in labels or "Save preset" in labels:
            raise RuntimeError("Corrupt preset storage opened save dialog")
        time.sleep(.3)
    # The warning may be below the viewport; require it after deliberate scroll.
    scroll_to("Preset storage unavailable. Existing records protected.")
    if preset_bytes()!=invalid_presets or creative_bytes()!=preset_collection or adb("exec-out","run-as",PACKAGE,"cat",camera_path)!=camera_bytes:
        raise RuntimeError("Corrupt preset handling modified protected records")
    if character_bytes()!=character_fixture or inventory_bytes()!=inventory_fixture or encounter_bytes()!=advanced or exact_records()!=tools_before_export:
        raise RuntimeError("Preset handling changed unrelated records")
    print("PLAYER_PRESET_CORRUPT PASS: reload and save guard preserve invalid bytes and unrelated data",flush=True)
except Exception:
    if "diagnose_window" in globals(): diagnose_window()
    raise
finally:
    # Preserve the primary error even if cleanup fails.
    for args in [("am","force-stop",PACKAGE),("pm","clear",PACKAGE),("rm","-f","/sdcard/eden-starter-window.xml","/sdcard/Download/eden-ci-lost-coin.json","/sdcard/Download/eden-ci-conflicting-coin.json","/sdcard/Download/eden-ci-creative.png","/sdcard/Download/lost-coin-r1.json","/sdcard/Documents/lost-coin-r1.json","/sdcard/Download/Eden-Satchel-Authoring-v1.txt","/sdcard/Documents/Eden-Satchel-Authoring-v1.txt")]:
        try:
            shell(*args)
        except (subprocess.SubprocessError, OSError) as exc:
            print(f"Cleanup warning: {exc}",flush=True)
