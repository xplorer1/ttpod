# Durable release signing

Android updates must be signed by the same private key forever. The original key's password was lost, so the 0.5.0 release uses a fresh app identity (`org.ttpod.recreation`) and a new key. The old signed app remains installed under `org.ttpod.recreation.dev` until its private lyrics and skin data can be reviewed.

1. The new key was created with `powershell -NoProfile -File tools\create-managed-release-key.ps1`. It is `%USERPROFILE%\.boomtrack\boomtrack-release-v2.jks`. Its random password is protected in `boomtrack-release-v2.password.dpapi` for the `STUDENT` Windows profile. The creation script refuses to overwrite either file; do not delete them.
2. Run `powershell -NoProfile -File tools\show-managed-release-password.ps1` locally, save the displayed password in a password manager, and back up the JKS separately. The DPAPI file alone may not decrypt on another PC or Windows profile. Never paste the password into chat or commit it.
3. Run `tools\build-signed-release.cmd`. It uses the protected password on this Windows profile and verifies the APK certificate. The output is `app\build\outputs\apk\release\app-release.apk`.

`BOOMTRACK_KEYSTORE` may point to a different JKS. Ordinary release builds remain unsigned when the required environment variables are absent. The release signing script currently excludes two lint tasks whose artifacts are unavailable in the offline cache; run those checks before wider distribution.
