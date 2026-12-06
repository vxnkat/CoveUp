<div align="center">

<img src="docs/icon.png" width="120" alt="Cove Up icon">

# Cove Up

**Your private, fully offline vault for images, PDFs and documents.**

</div>

Cove Up keeps your personal documents inside the app (`Android/data/…/files/vault/<folder>/<file>`),
sorted into folders you create yourself, like albums. It has **no internet permission** — nothing is
ever uploaded.

## Features

- Import images, PDFs, Word (`.docx`) and text files, or **take a photo** with the built-in camera button
- Create your own **folders**; add, move, rename and delete files
- When you save an image, choose **PDF** or the **same format** (PNG / JPG…). Set a default in *Settings*
- Everything **opens inside the app**: images (pinch-zoom), PDFs, Word and text files
- **Long-press a folder**: Open · Rename · Share · Backup as ZIP (you pick where to save) · Delete
- **Long-press a file**: Open · Rename · Move · Share · Save to device · Delete
- Confirmations: *"Are you sure you want to share this file?"* / *"Are you sure you want to delete this?"*
- **Backup everything** to one ZIP and **restore** it later
- **App lock** (separate from your phone's lock screen): PIN (4-10 digits), pattern, fingerprint / face, auto-lock delay
- **Backup Options**: automatic daily backup (latest 5 kept, oldest replaced) and unlimited manual backups, stored hidden inside the app with download, restore and delete
- Themes: System, Light, Dark, Crimson, Nebula, Gradient and a slowly colour-changing RGB theme; start-up animation; About page; GitHub link and a *Buy me a coffee* QR (UPI) with the app logo in the middle
- **Several files at once:** upload them one by one, or combine pictures, PDFs, Word and text files into **one PDF** (pictures can also become one DOCX)
- Print images, PDFs, Word and text files
- Pinch-to-zoom in the viewer follows your fingers
- First-run **tour**, and a small "what's new" card after an update
- Full-screen viewer with pinch-to-zoom, plus Print, Save, Share, Delete and Options
- Save images as PDF, JPEG, JPG, PNG or DOCX (or keep the same format)
- "Share to Cove Up" from your gallery or file manager

## Build

Requirements: JDK 17+ and Android SDK (API 37). Open the folder in Android Studio and press *Run*, or:

```bash
./gradlew :app:assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

## Get a release APK on GitHub

1. Create a repo and push this folder.
2. Go to **Actions → Build APK → Run workflow**, type a tag such as `v1.0.0`
   (or just `git tag v1.0.0 && git push --tags`).
3. The APK appears under **Releases** as `CoveUp.apk`.

## Signing (needed so updates install over the old app)

Android only installs a new version over an old one when both are signed with the **same key**.
Create one key, once, and keep it safe (never commit it):

```bat
"C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore coveup.jks -alias coveup -keyalg RSA -keysize 2048 -validity 10000
powershell -Command "[Convert]::ToBase64String([IO.File]::ReadAllBytes('coveup.jks')) | Set-Clipboard"
```

Then in GitHub: **Settings > Secrets and variables > Actions > New repository secret**, add:

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | paste (the base64 text from the clipboard) |
| `KEYSTORE_PASSWORD` | the password you typed for the keystore |
| `KEY_ALIAS` | `coveup` |
| `KEY_PASSWORD` | the key password (the same as the keystore password if keytool did not ask separately) |

Release builds stop with a clear message if these secrets are missing. Also bump `versionCode`
in `app/build.gradle.kts` for every release.

## Credits & license

Redesigned from the open-source project [CoverIt](https://github.com/InlitX/CoverIt) by InlitX.
Released under the **GNU GPL v3** (see `LICENSE`). Poppins font — SIL Open Font License.
