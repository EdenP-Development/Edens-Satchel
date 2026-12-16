"""Sign an isolated QA APK and verify the exact output. No key bytes in receipts."""
import hashlib, json, os, pathlib, re, subprocess, sys, tempfile
PACKAGE = "com.playereden.edensatchel.qa"
ALIAS = "edens-satchel-internal"
def run(*args):
    return subprocess.check_output([str(a) for a in args], text=True)
def require(ok, message):
    if not ok: raise RuntimeError(message)
def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()
def check_apk(apk, version, aapt):
    info=run(aapt,"dump","badging",apk)
    require(re.search(r"(?m)^package: name='"+re.escape(PACKAGE)+r"' versionCode='"+str(version)+r"' versionName='0\.1-internal'",info),"QA identity/version mismatch")
    require("application-debuggable" not in info,"Debuggable APK")
    perms=run(aapt,"dump","permissions",apk)
    for p in ("INTERNET","CAMERA","READ_EXTERNAL_STORAGE","WRITE_EXTERNAL_STORAGE","MANAGE_EXTERNAL_STORAGE","READ_MEDIA_IMAGES","READ_MEDIA_VIDEO","READ_MEDIA_AUDIO"):
        require("'android.permission."+p+"'" not in perms,"Unexpected permission: "+p)
    manifest=run(aapt,"dump","xmltree",apk,"AndroidManifest.xml")
    require(re.search(r"android:allowBackup[^\n]*\(type 0x12\)0x0(?:\s|$)",manifest),"Backup enabled")
    require(PACKAGE+".creative-camera" in manifest,"Camera authority mismatch")
def main():
    source, output, key = map(pathlib.Path,sys.argv[1:4])
    version=int(sys.argv[4]); expected=sys.argv[5].lower(); revision=sys.argv[6]
    require(100001<=version<=999999999,"Invalid version")
    require(re.fullmatch(r"[0-9a-f]{64}",expected) is not None,"Expected public certificate required")
    require(re.fullmatch(r"[0-9a-f]{40}",revision) is not None,"Expected source revision required")
    require(bool(os.environ.get("SATCHEL_KEY_PASSWORD")),"Missing password")
    require(key.is_file() and source.is_file() and not output.exists(),"Invalid input/output paths")
    sdk=pathlib.Path(os.environ["ANDROID_HOME"])/"build-tools/35.0.0"
    aapt,signer,align=(sdk/x for x in ("aapt","apksigner","zipalign"))
    check_apk(source,version,aapt)
    cert=subprocess.check_output(["keytool","-exportcert","-storetype","PKCS12","-keystore",str(key),"-alias",ALIAS,"-storepass:env","SATCHEL_KEY_PASSWORD"])
    require(hashlib.sha256(cert).hexdigest()==expected,"Keystore certificate mismatch")
    with tempfile.TemporaryDirectory() as tmp:
        aligned=pathlib.Path(tmp)/"aligned.apk"
        run(align,"-P","16","-f","4",source,aligned)
        run(signer,"sign","--ks",key,"--ks-type","PKCS12","--ks-key-alias",ALIAS,"--ks-pass","env:SATCHEL_KEY_PASSWORD","--key-pass","env:SATCHEL_KEY_PASSWORD","--out",output,aligned)
    verified=run(signer,"verify","--verbose","--print-certs",output)
    fingerprints=re.findall(r"(?m)^Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]{64})\s*$",verified)
    require([x.lower() for x in fingerprints]==[expected],"APK signer mismatch")
    run(align,"-c","-P","16","4",output)
    check_apk(output,version,aapt)
    receipt={"package":PACKAGE,"version_code":version,"version_name":"0.1-internal","certificate_sha256":expected,"source":revision,"apk_sha256":sha(output)}
    output.with_suffix(".json").write_text(json.dumps(receipt,indent=2)+"\n")
    print("QA_SIGN PASS: certificate, package, version, alignment and checksum",flush=True)
if __name__=="__main__":
    main()
