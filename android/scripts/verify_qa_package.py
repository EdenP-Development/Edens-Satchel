"""Verify unsigned QA packaging before any owner key is provisioned."""
import os, re, subprocess, sys, pathlib, zipfile
apk=pathlib.Path(sys.argv[1])
sdk=pathlib.Path(os.environ["ANDROID_HOME"])
aapt=sdk/"build-tools/35.0.0/aapt"
def dump(*args):
    return subprocess.check_output([str(aapt),"dump",*args,str(apk)],text=True)
badging=dump("badging")
assert re.search(r"(?m)^package: name='com\.playereden\.edensatchel\.qa' versionCode='1' versionName='0\.1-internal'",badging),badging
assert "application-debuggable" not in badging
permissions=dump("permissions")
for permission in ("INTERNET","CAMERA","READ_EXTERNAL_STORAGE","WRITE_EXTERNAL_STORAGE","MANAGE_EXTERNAL_STORAGE","READ_MEDIA_IMAGES","READ_MEDIA_VIDEO","READ_MEDIA_AUDIO"):
    assert "'android.permission."+permission+"'" not in permissions,permissions
manifest=subprocess.check_output([str(aapt),"dump","xmltree",str(apk),"AndroidManifest.xml"],text=True)
assert re.search(r"android:allowBackup[^\n]*\(type 0x12\)0x0(?:\s|$)",manifest), "Backup must be disabled"
assert "com.playereden.edensatchel.qa.creative-camera" in manifest
with zipfile.ZipFile(apk) as z:
    assert not any(re.match(r"META-INF/.*\.(RSA|DSA|EC|SF)$",n,re.I) for n in z.namelist())
signer=sdk/"build-tools/35.0.0/apksigner"
result=subprocess.run([str(signer),"verify",str(apk)],capture_output=True,text=True)
assert result.returncode!=0 and "DOES NOT VERIFY" in result.stderr+result.stdout, "Expected unsigned QA candidate"
print("QA_PACKAGE PASS: isolated non-debuggable unsigned APK, backup disabled, restricted permissions",flush=True)
