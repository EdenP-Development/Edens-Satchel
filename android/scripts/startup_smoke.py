"""Focused startup smoke on the exact disposable debug APK; no user data."""
import os, re, subprocess, time, xml.etree.ElementTree as ET
from pathlib import Path
import sys
serial=os.environ.get("ANDROID_SERIAL","")
app="com.playereden.edensatchel.debug"
activity=app+"/com.playereden.edensatchel.MainActivity"
if not re.fullmatch(r"emulator-\d+",serial):
    raise RuntimeError("Explicit emulator required")
def adb(*args):
    return subprocess.check_output(["adb","-s",serial,*map(str,args)],timeout=40)
def sh(*args):
    return adb("shell",*args).decode().strip()
if sh("getprop","ro.kernel.qemu")!="1":
    raise RuntimeError("Not emulator")
adb("install","-r","-t",Path(sys.argv[1])/"app.apk")
scales=("window_animation_scale","transition_animation_scale","animator_duration_scale")
original={k:sh("settings","get","global",k) for k in scales}
def scale(v):
    for k in scales: sh("settings","put","global",k,str(v))
    if float(sh("settings","get","global","animator_duration_scale"))!=v:
        raise RuntimeError("Animation scale not set")
def cold():
    sh("am","force-stop",app)
    sh("am","start","-n",activity)
def tree():
    sh("uiautomator","dump","/sdcard/satchel-startup.xml")
    return list(ET.fromstring(adb("exec-out","cat","/sdcard/satchel-startup.xml")).iter("node"))
def logo(nodes):
    return any(n.get("package")==app and n.get("content-desc")=="Spudacus" for n in nodes)
def menu(nodes):
    return any(n.get("package")==app and n.get("text")=="Dice tray" for n in nodes)
def await_menu():
    deadline=time.monotonic()+20
    while time.monotonic()<deadline:
        nodes=tree()
        if menu(nodes) and not logo(nodes): return
    raise RuntimeError("Menu did not become available")
try:
    if sh("pm","clear",app)!="Success": raise RuntimeError("Fixture reset failed")
    # Slower animator scale gives the external accessibility sampler time
    # to observe the actual overlay. Nominal 1x timing is a separate check.
    scale(5)
    cold()
    nodes=tree()
    if not logo(nodes) or menu(nodes):
        raise RuntimeError("Branding not visible or menu exposed during startup")
    n=next(n for n in nodes if n.get("content-desc")=="Spudacus" and n.get("package")==app)
    x1,y1,x2,y2=map(int,re.findall(r"\d+",n.get("bounds","")))
    sh("input","tap",str((x1+x2)//2),str((y1+y2)//2))
    await_menu()
    print("STARTUP_TAP PASS: actual logo, isolated menu and tap dismissal",flush=True)
    cold()
    nodes=tree()
    if not logo(nodes): raise RuntimeError("Logo missing before Back")
    sh("input","keyevent","KEYCODE_BACK")
    await_menu()
    print("STARTUP_BACK PASS",flush=True)
    scale(1)
    cold()
    await_menu()
    sh("input","keyevent","KEYCODE_HOME")
    sh("am","start","-n",activity)
    await_menu()
    print("STARTUP_NORMAL_RESUME PASS: normal-scale completion and resumed menu",flush=True)
    scale(0)
    cold()
    nodes=tree()
    if logo(nodes): raise RuntimeError("Reduced motion showed logo")
    await_menu()
    print("STARTUP_REDUCED_MOTION PASS",flush=True)
finally:
    sh("am","force-stop",app)
    for k,v in original.items():
        if v=="null": sh("settings","delete","global",k)
        else: sh("settings","put","global",k,v)
    sh("pm","clear",app)
