"""Synthetic visual evidence from the exact disposable debug APK; never run on a phone."""
import base64
import hashlib
import json
import os
import pathlib
import re
import struct
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
import zlib

PACKAGE = "com.playereden.edensatchel.debug"
ACTIVITY = PACKAGE + "/com.playereden.edensatchel.MainActivity"
SERIAL = os.environ.get("ANDROID_SERIAL", "")
XML = "/sdcard/satchel-visual-window.xml"
if os.environ.get("EDEN_DISPOSABLE_CI") != "1" or not re.fullmatch(r"emulator-\d+", SERIAL):
    raise SystemExit("Explicit disposable CI emulator required")

def adb(*args, timeout=45):
    return subprocess.check_output(["adb", "-s", SERIAL, *map(str, args)], timeout=timeout)

def shell(*args):
    return adb("shell", *args).decode().strip()

def tree():
    shell("uiautomator", "dump", XML)
    return ET.fromstring(adb("exec-out", "cat", XML))

def find(text, scroll=False, clickable=False, description=False):
    for attempt in range(24):
        root = tree()
        parents = {child:parent for parent in root.iter() for child in parent}
        for n in root.iter("node"):
            if n.get("package") != PACKAGE or n.get("content-desc" if description else "text") != text:
                continue
            if clickable:
                while n is not None and n.get("clickable") != "true":
                    n = parents.get(n)
                if n is None or n.get("enabled") != "true":
                    continue
            coords = list(map(int, re.findall(r"\d+", n.get("bounds", ""))))
            if len(coords) == 4 and coords[2] > coords[0] and coords[3] > coords[1]:
                return coords
        if scroll and attempt >= 2:
            start, end = (.78, .34) if attempt < 13 else (.34, .78)
            shell("input", "swipe", WIDTH//2, int(HEIGHT*start), WIDTH//2, int(HEIGHT*end), 350)
        time.sleep(.3)
    raise RuntimeError("Satchel screen/control not found: " + text)

def tap(text, description=False):
    x1,y1,x2,y2 = find(text, scroll=True, clickable=True, description=description)
    shell("input", "tap", (x1+x2)//2, (y1+y2)//2)

def png_dimensions(data):
    if len(data) < 10240 or not data.startswith(b"\x89PNG\r\n\x1a\n"):
        raise RuntimeError("Missing or implausible screenshot")
    at = 8
    dimensions = None
    has_data = False
    while at + 12 <= len(data):
        size = struct.unpack_from(">I", data, at)[0]
        end = at + 12 + size
        if end > len(data):
            raise RuntimeError("Truncated PNG")
        kind = data[at+4:at+8]
        payload = data[at+8:at+8+size]
        if zlib.crc32(kind + payload) != struct.unpack_from(">I",data,end-4)[0]:
            raise RuntimeError("PNG CRC mismatch")
        if kind == b"IHDR":
            if at != 8 or size != 13:
                raise RuntimeError("Invalid IHDR")
            dimensions = struct.unpack_from(">II",payload)
        elif kind == b"IDAT":
            has_data = True
        elif kind == b"IEND":
            if end != len(data) or size or not has_data or dimensions != (WIDTH,HEIGHT):
                raise RuntimeError("Unexpected screenshot dimensions or PNG structure")
            return dimensions
        at = end
    raise RuntimeError("PNG IEND missing")

if shell("getprop","ro.kernel.qemu") != "1":
    raise SystemExit("Not an emulator")
if len(sys.argv) != 3:
    raise SystemExit("Usage: capture_visuals.py exact-apk-directory output-directory")
source = pathlib.Path(sys.argv[1])
out = pathlib.Path(sys.argv[2])
out.mkdir(parents=True,exist_ok=False)
revision = (source/"revision.txt").read_text().strip()
if revision != os.environ.get("GITHUB_SHA") or not re.fullmatch(r"[0-9a-f]{40}",revision):
    raise RuntimeError("Wrong source revision")
print(adb("install","-r",source/"app.apk").decode(),flush=True)
if shell("pm","clear",PACKAGE) != "Success":
    raise RuntimeError("Disposable reset failed")
shell("settings","put","system","accelerometer_rotation","0")
shell("settings","put","system","user_rotation","0")
WIDTH,HEIGHT = map(int,re.findall(r"(\d+)x(\d+)",shell("wm","size"))[-1])
if HEIGHT <= WIDTH:
    raise RuntimeError("Portrait display required")

def launch(anchor="Dice tray"):
    shell("am","force-stop",PACKAGE)
    shell("am","start","-W","-n",ACTIVITY)
    find(anchor)

launch()
# Seed known records from already accepted cold_restart fixtures.
shell("am","force-stop",PACKAGE)
fixtures = {
    "table-counters.record": b"eden-local\n1\n3\n1:19:UUEtSGVhbHRo\n2:125:UUFER29sZA==",
    "roll-history.record": b"eden-local\n1\n20:2:17,8\n6:-1:4",
    "preferences.record": b"eden-local\n1\ntrue,false,false",
}
def seed_records(records):
    for name,data in records.items():
        subprocess.run(["adb","-s",SERIAL,"shell","run-as",PACKAGE,"sh","-c","'cat > files/"+name+"'"],input=data,check=True,timeout=30)
        if adb("exec-out","run-as",PACKAGE,"cat","files/"+name) != data:
            raise RuntimeError("Fixture write mismatch: "+name)

seed_records(fixtures)

receipt = {
    "revision": revision, "apk_sha256": hashlib.sha256((source/"app.apk").read_bytes()).hexdigest(),
    "package": PACKAGE, "synthetic_only": True, "emulator_model": shell("getprop","ro.product.model"),
    "api": shell("getprop","ro.build.version.sdk"), "size": [WIDTH,HEIGHT],
    "density": shell("wm","density"), "font_scale": shell("settings","get","system","font_scale"),
    "images": []
}
profile = "phone-portrait-default"

def capture(name, anchor, scroll=False):
    find(anchor, scroll=scroll)
    time.sleep(.5)
    find(anchor)
    data = adb("exec-out","screencap","-p")
    dimensions = png_dimensions(data)
    path = out/(name+".png")
    path.write_bytes(data)
    receipt["images"].append({"name":path.name,"anchor":anchor,"dimensions":dimensions,"profile":profile,
        "wm_size":shell("wm","size"),"wm_density":shell("wm","density"),
        "font_scale":shell("settings","get","system","font_scale"),"sha256":hashlib.sha256(data).hexdigest()})
    (out/"receipt.json").write_text(json.dumps(receipt,indent=2)+"\n")
    print("VISUAL_CAPTURE PASS:",name,flush=True)

launch()
capture("01-home", "Dice tray")
for name, action, anchor in [
    ("02-dice", "Dice tray", "Choose your dice. Make your roll."),
    ("04-counters", "Tabletop counters", "QA-Health"),
    ("05-characters", "Character library", "New character"),
    ("06-inventory", "Inventory", "New item"),
    ("07-initiative", "Initiative tracker", "New participant"),
    ("08-creative", "Creative collection", "New creation"),
    ("09-adventures", "Adventure preview", "My Adventures"),
    ("10-backup", "Satchel backup", "Keep a portable copy of your tabletop data."),
]:
    launch()
    tap(action)
    capture(name,anchor)
    if name == "02-dice":
        tap("Roll history (2)")
        capture("03-roll-history", "Total: 27")
# Preserve the original ten empty/baseline shots before adding synthetic populated records.
# The first three records are the exact accepted cold_restart fixture formats/values.
def pack(value):
    return base64.b64encode(value.encode("utf-8")).decode("ascii")

populated = {
    "characters.record": ("eden-local\n1\n3\n1:"+pack("QA-Rook")+":"+pack("Scout")+":"+pack("Local journal")+":"+pack("Health")+":"+pack("7/12")+"\n2:"+pack("QA-Mira")+"::").encode(),
    "inventory.record": ("eden-local\n1\n3\n1:4:"+pack("QA-Torch")+":"+pack("Supplies")+":"+pack("Keep dry")+"\n2:0:"+pack("QA-Rope")+"::").encode(),
    "encounter.record": ("eden-local\n1\n3:2:1\n1:12:"+pack("QA-Rook")+"\n2:18:"+pack("QA-Mira")).encode(),
    # CreativeCollectionCodec: id, kind, encoded name/notes, empty image digest, property pairs.
    "creative.record": ("eden-local\n1\n3\n1:CREATURE:"+pack("QA-Warden")+":"+pack("Forest guardian")+":" + ":"+pack("Health")+":"+pack("24")+"\n2:PROP:"+pack("QA-Lantern")+":"+pack("Light source")+":").encode(),
}
shell("am","force-stop",PACKAGE)
seed_records(populated)
fixtures.update(populated)
for name, action, anchor in [
    ("11-characters-populated", "Character library", "QA-Rook"),
    ("12-inventory-populated", "Inventory", "QA-Torch"),
    ("13-initiative-active", "Initiative tracker", "Current turn: QA-Rook"),
    ("14-creative-populated", "Creative collection", "QA-Warden"),
]:
    launch()
    tap(action)
    capture(name,anchor)
    if name == "11-characters-populated":
        tap("Edit character")
        capture("15-character-editor", "Edit character")
    if name == "13-initiative-active":
        tap("End encounter")
        capture("16-encounter-confirmation", "End encounter?")
        tap("Cancel")

# Actual built-in adventure flow on this disposable installation, not a fake scene.
launch()
tap("Adventure preview")
tap("Begin adventure")
capture("17-adventure-crossroads", "The Crossroads")
tap("Help the traveler")
capture("18-adventure-bridge", "The Old Bridge")
# Read-only comparison is complete before making intentionally new synthetic rolls.
for name,data in fixtures.items():
    if adb("exec-out","run-as",PACKAGE,"cat","files/"+name) != data:
        raise RuntimeError("Capture unexpectedly altered fixture "+name)

def capture_roll(name, anchor):
    find(anchor, scroll=True)
    shell("input", "swipe", WIDTH//2, int(HEIGHT*.78), WIDTH//2, int(HEIGHT*.34), 350)
    capture(name, anchor)

launch()
tap("Dice tray")
tap("Roll 1D20")
capture_roll("19-d20-result", "1D20 result")
launch()
tap("Dice tray")
tap("D100")
tap("Increase Quantity", description=True)
tap("Roll 2D100")
capture_roll("20-d100-pair-result", "2D100 result")
expected = {
    "01-home", "02-dice", "03-roll-history", "04-counters", "05-characters",
    "06-inventory", "07-initiative", "08-creative", "09-adventures", "10-backup",
    "11-characters-populated", "12-inventory-populated", "13-initiative-active",
    "14-creative-populated", "15-character-editor", "16-encounter-confirmation",
    "17-adventure-crossroads", "18-adventure-bridge",
    "19-d20-result", "20-d100-pair-result",
}
expected = {name+".png" for name in expected}
if len(receipt["images"]) != len(expected) or {i["name"] for i in receipt["images"]} != expected or {p.name for p in out.glob("*.png")} != expected:
    raise RuntimeError("Incomplete visual capture")
# The roll-history fixture must change through the actual app; other seeded records must not.
for name,data in fixtures.items():
    actual=adb("exec-out","run-as",PACKAGE,"cat","files/"+name)
    if name=="roll-history.record":
        rows=actual.splitlines()
        original=data.splitlines()
        if rows[:2]!=original[:2] or rows[4:]!=original[2:] or len(rows)!=len(original)+2:
            raise RuntimeError("Expected exactly two new rolls, preserving earlier history")
        for row,sides,count in [(rows[2],100,2),(rows[3],20,1)]:
            fields=row.split(b":")
            if len(fields)!=3 or fields[:2]!=[str(sides).encode(),b"0"]:
                raise RuntimeError("Unexpected recorded roll identity")
            values=[int(v) for v in fields[2].split(b",")]
            if len(values)!=count or not all(1<=v<=sides for v in values):
                raise RuntimeError("Unexpected recorded roll values")
    elif actual != data:
        raise RuntimeError("Capture unexpectedly altered fixture "+name)
print("VISUAL_BASELINE PASS: 20 synthetic screenshots with source/device receipt",flush=True)

# Responsive evidence uses the same disposable installation and APK. It is not physical-device QA.
# Preserve the verified 20 baseline images, and record state before the read-only profiles.
saved = {name:adb("exec-out","run-as",PACKAGE,"cat","files/"+name) for name in fixtures}
default_width,default_height = WIDTH,HEIGHT
default_font = shell("settings","get","system","font_scale")
default_size = shell("wm","size")
default_density = shell("wm","density")

def refresh_profile(name, landscape):
    global WIDTH,HEIGHT,profile
    # Rotation and display overrides are asynchronous. Read actual screencap dimensions.
    observed = set()
    for _ in range(40):
        raw = adb("exec-out","screencap","-p")
        if raw.startswith(b"\x89PNG\r\n\x1a\n"):
            w,h=struct.unpack_from(">II",raw,16)
            observed.add((w,h))
            if (w>h if landscape else h>w):
                WIDTH,HEIGHT,profile=w,h,name
                png_dimensions(raw)
                return
        time.sleep(.5)
    print("PROFILE_ROTATION_DIAGNOSTIC",name,"observed",sorted(observed),
          "user_rotation",shell("settings","get","system","user_rotation"),
          "accelerometer_rotation",shell("settings","get","system","accelerometer_rotation"),
          "wm_size",shell("wm","size"),flush=True)
    for line in shell("dumpsys","window","displays").splitlines():
        if any(key in line for key in ("mRotation=","mUserRotation","mFixedToUserRotation","mCurrentAppOrientation","mLastOrientation","DisplayInfo")):
            print(line.strip(),flush=True)
    raise RuntimeError("Profile screenshot orientation did not settle: "+name)

def home_profile(name, profile_name, landscape):
    # The launcher can remain portrait-locked: start Satchel before sampling rotation.
    launch("Infinite worlds. One satchel.")
    refresh_profile(profile_name,landscape)
    capture(name,"Infinite worlds. One satchel.")

try:
    shell("am","force-stop",PACKAGE)
    shell("settings","put","system","font_scale","1.5")
    if float(shell("settings","get","system","font_scale")) != 1.5:
        raise RuntimeError("Large font override not active")
    home_profile("21-large-text-home","phone-portrait-font-1.5",False)
    tap("Inventory")
    capture("22-large-text-inventory","New item",scroll=True)

    shell("am","force-stop",PACKAGE)
    shell("settings","put","system","font_scale","1.0")
    shell("settings","put","system","user_rotation","0")
    # Simulate a tablet-class 800dp-wide portrait window, not a physical tablet.
    shell("wm","size","1200x1920")
    shell("wm","density","240")
    if "Override size: 1200x1920" not in shell("wm","size") or "Override density: 240" not in shell("wm","density"):
        raise RuntimeError("Simulated tablet display override not active")
    home_profile("25-tablet-home","simulated-tablet-portrait",False)
    tap("Initiative tracker")
    capture("26-tablet-initiative","Current turn: QA-Rook",scroll=True)

    # Restore phone geometry before testing landscape. The tablet evidence remains
    # available even if the separate rotation check fails again.
    shell("am","force-stop",PACKAGE)
    size_override=re.search(r"Override size: (\d+x\d+)",default_size)
    density_override=re.search(r"Override density: (\d+)",default_density)
    shell("wm","size",size_override.group(1) if size_override else "reset")
    shell("wm","density",density_override.group(1) if density_override else "reset")
    launch("Infinite worlds. One satchel.")
    # Setting the system preference alone did not rotate this API 36 AVD.
    # Force WindowManager user rotation while the actual app is foregrounded.
    print("Fixed rotation:",shell("cmd","window","fixed-to-user-rotation","enabled"),flush=True)
    print("User rotation:",shell("cmd","window","user-rotation","lock","1"),flush=True)
    refresh_profile("phone-landscape",True)
    if (WIDTH,HEIGHT) != (default_height,default_width):
        raise RuntimeError("Landscape dimensions differ from rotated baseline")
    capture("23-landscape-home","Infinite worlds. One satchel.")
    tap("Adventure preview")
    capture("24-landscape-adventure-library","My Adventures",scroll=True)
finally:
    shell("am","force-stop",PACKAGE)
    # This is an explicitly disposable emulator; nevertheless restore original overrides.
    size_override=re.search(r"Override size: (\d+x\d+)",default_size)
    density_override=re.search(r"Override density: (\d+)",default_density)
    shell("wm","size",size_override.group(1) if size_override else "reset")
    shell("wm","density",density_override.group(1) if density_override else "reset")
    shell("cmd","window","user-rotation","lock","0")
    shell("cmd","window","fixed-to-user-rotation","default")
    shell("settings","put","system","user_rotation","0")
    if default_font == "null":
        shell("settings","delete","system","font_scale")
    else:
        shell("settings","put","system","font_scale",default_font)

expected |= {name+".png" for name in (
    "21-large-text-home","22-large-text-inventory","23-landscape-home",
    "24-landscape-adventure-library","25-tablet-home","26-tablet-initiative")}
if len(receipt["images"]) != len(expected) or {i["name"] for i in receipt["images"]} != expected or {p.name for p in out.glob("*.png")} != expected:
    raise RuntimeError("Incomplete responsive visual capture")
for name,data in saved.items():
    if adb("exec-out","run-as",PACKAGE,"cat","files/"+name) != data:
        raise RuntimeError("Responsive profile unexpectedly altered fixture "+name)
print("VISUAL_RESPONSIVE PASS: 26 total screenshots, six responsive profile views",flush=True)
