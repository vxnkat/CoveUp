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

For a properly signed public release, create a keystore and add the secrets
`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Without them the APK is
signed with the debug key (it installs fine, but you can't update it later from a differently-signed build).

## Credits & license

Redesigned from the open-source project [CoverIt](https://github.com/InlitX/CoverIt) by InlitX.
Released under the **GNU GPL v3** (see `LICENSE`). Poppins font — SIL Open Font License.
