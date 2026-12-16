set -euo pipefail
umask 077
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export SATCHEL_KEY_PASSWORD="$(openssl rand -hex 24)"
keytool -genkeypair -alias edens-satchel-internal -keyalg RSA -keysize 2048 -validity 30 -dname CN=Disposable-CI -storetype PKCS12 -keystore "$tmp/fixture.p12" -storepass:env SATCHEL_KEY_PASSWORD -keypass:env SATCHEL_KEY_PASSWORD >/dev/null 2>&1
fingerprint=$(keytool -exportcert -storetype PKCS12 -keystore "$tmp/fixture.p12" -alias edens-satchel-internal -storepass:env SATCHEL_KEY_PASSWORD | sha256sum | cut -d' ' -f1)
python scripts/gradle_retry.py --no-daemon -PsatchelQaVersion=100001 :app:assembleQa
apk=app/build/outputs/apk/qa/app-qa-unsigned.apk
python scripts/sign_qa.py "$apk" "$tmp/fixture.apk" "$tmp/fixture.p12" 100001 "$fingerprint" "$GITHUB_SHA"
if python scripts/sign_qa.py "$apk" "$tmp/rejected.apk" "$tmp/fixture.p12" 100001 "$(printf '%064d' 0)" "$GITHUB_SHA"; then
  echo "Wrong certificate accepted"; exit 1
fi
test ! -e "$tmp/rejected.apk"
echo "QA_SIGN_NEGATIVE PASS: wrong certificate rejected"
