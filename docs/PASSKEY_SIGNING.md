# Passkeys — what Django needs from the Android side

Android is the only platform where the WebAuthn origin is **not** a URL. Credential
Manager reports

```
android:apk-key-hash:<base64url of the SHA-256 of the signing certificate, no padding>
```

so every key that signs a build we hand out needs its fingerprint on the server
(`https://workis.ai/.well-known/assetlinks.json`, live since 2026-12-20 with the upload key
and the Play keys). A build signed with any other key is refused with `code: "verify"`, and
its App Link (`/workis/panel/davet/<token>/`, ledger 188) is not verified — see
`jowiAIs/docs/API_CONTRACT.md` §2 "Passkeys". The same list feeds both.

`rpIdHash` is `workis.ai` for all of them; only the origin differs per key.

## The key this machine signs with

| key | where it applies |
|---|---|
| **upload** (`keystore/jowi-release.jks`, alias `jowi`) | every build made here: the Firebase tester builds AND `assembleDebug` (the emulator included) — `app/build.gradle.kts` signs debug with it whenever `keystore.properties` exists |

The default **debug** key (`~/.android/debug.keystore`) is NEVER on the server's list (decided
2026-12-20: its password is public, only the file's place protects it; Django took it off).
A debug build made without `keystore.properties` — another machine — falls back to that key:
it runs, but passkeys and the invitation link are not verified against prod.

```
upload
  sha256_cert_fingerprints : 29:51:47:20:89:EA:EC:51:9A:DA:9E:21:34:22:5A:4C:91:46:18:C9:4C:D2:61:2C:AB:BB:74:01:88:A4:73:07
  origin                   : android:apk-key-hash:KVFHIInq7FGa2p4hNCJaTJFGGMlM0mEsq7t0AYikcwc
```

## The Play key — only Play has it

With Play App Signing the store re-signs the upload with its own key, so an app installed
from Play does not report the upload key. Its fingerprint comes from
**Play Console → the app → Test and release → Setup → App signing → "App signing key
certificate" → SHA-256**. That one matters for every real install; the upload key matters
for every build that does not come from Play (testers, the emulator, a phone on a cable).

Turn any SHA-256 into the origin form with:

```bash
python3 -c 'import base64,sys; print("android:apk-key-hash:"+base64.urlsafe_b64encode(bytes.fromhex(sys.argv[1].replace(":",""))).decode().rstrip("="))' <SHA-256>
```

## What to hand over

- `WORKIS_PASSKEY_ANDROID_FINGERPRINTS` — the SHA-256 values (colon-separated hex), for
  `assetlinks.json` `sha256_cert_fingerprints`.
- `WORKIS_PASSKEY_ORIGINS` — the matching `android:apk-key-hash:…` values, for the verifier.

Both lists hold the Play app-signing keys **and** the upload key — never a debug key.

## Regenerating these

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
"$JAVA_HOME/bin/keytool" -list -v -keystore keystore/jowi-release.jks -alias jowi | grep SHA256:
# what a built APK is really signed with:
"$HOME/Library/Android/sdk/build-tools/36.0.0/apksigner" verify --print-certs app/build/outputs/apk/debug/app-debug.apk | grep SHA-256
```

Android's own verification of `assetlinks.json` goes through Google's cache: a change to the
list can take a while to show on a phone.
