 <div align="center">

<img src="docs/icon.png" width="120" alt="Cove Up icon">

# Cove Up

**Your private, offline vault for images, PDFs and documents, in a fast, native Android app.**

No account. No ads. No internet permission. One small APK.

<p>
  <img src="https://img.shields.io/badge/Release-v1.0.6--Premium.1-8B5CF6?style=for-the-badge&logo=github" alt="Release">
  <img src="https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/Internet-Not%20Required-22C55E?style=for-the-badge&logo=wifi&logoColor=white" alt="Offline">
  <img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge&logo=gnu" alt="GPL 3.0">
  <img src="https://img.shields.io/badge/Built%20With-Kotlin%20%2B%20Compose-7F52FF?style=for-the-badge&logo=kotlin" alt="Kotlin and Compose">
</p>

</div>

---

## 📸 Screenshots

<!-- Add screenshots inside the docs folder -->

<!--
<p align="center">
  <img src="docs/screenshot-home.png" width="230" alt="Home screen">
  <img src="docs/screenshot-viewer.png" width="230" alt="Viewer screen">
  <img src="docs/screenshot-settings.png" width="230" alt="Settings screen">
</p>
-->

## 📱 What is Cove Up?

Cove Up keeps your personal documents in one place on your phone, sorted into folders you create yourself. Add a photo, a PDF or a Word file, and it stays inside the app until you decide to share it or save a copy.

It works completely offline.

## 🆕 What's New in v1.0.6-Premium.1

- **New theme update:** Refreshed visual styling and theme improvements across the app.
- **Folder locks:** Every locked folder has its own PIN, pattern or password, separate from the app lock.
- **GIFs and videos:** Add GIFs and MP4 videos without conversion. They work with locking, sharing, favourites, trash and backups.
- **Hand-written start-up:** "Cove Up" is written by hand when the app opens.
- **Centred lock screens:** PIN and pattern screens are centred.
- **Locked folders stay hidden:** Their files never appear in the Files tab, search or favourites.
- **Big libraries:** Daily automatic backups pause when your files exceed 1 GB. Manual backups always work.
- **Bug fixes and stability:** Improvements to folder lock alignment, storage, trash and build errors.

## ✨ Features

| Feature | Description |
|---|---|
| 🔒 Private by design | Files stay inside the app's private storage. Nothing is uploaded, and there is no internet permission. |
| 📁 Custom folders | Create folders, rename, move, share or delete files. |
| 📥 Import anything | Import images, PDFs, Word and text files, take photos or use Share to Cove Up. |
| 📄 PDF conversion | Save images as PDFs or keep their original format. |
| 👁️ Built-in viewer | Open images, GIFs, videos, PDFs, DOCX and text files inside the app. |
| 🖱️ Long-press menus | Manage folders and files using convenient long-press actions. |
| 💾 Backup and restore | Back up everything into a ZIP and restore it later. |
| 🎨 Themes | System, Light, Dark, Crimson, Nebula, Gradient and RGB themes. |
| 🔍 Full-screen viewer | Pinch-to-zoom, double-tap zoom, print, save, share and delete. |
| 📝 Multiple formats | Save as PDF, JPEG, JPG, PNG, DOCX or original format. |
| ⚙️ Pop-up settings | Theme and image-saving settings with visual icons. |
| 🖼️ Word pictures | Display pictures inside Word documents alongside their text. |
| 🔐 App lock | PIN, pattern, fingerprint or face unlock on supported Android versions. |
| ⏱️ Automatic backups | One automatic backup daily, retaining the latest five backups. |
| 🌈 Gradient and RGB | Blue-to-pink gradient and slowly changing RGB colours. |
| 📚 Multiple files | Combine pictures, PDFs, Word and text files into one PDF. |
| 🎯 Smart zoom | Zoom around the exact position of your fingers. |
| 📦 Backup details | Rename backups and view their date, time, size and file count. |
| 🖨️ Printing | Print Word and text files, images and PDFs. |
| 🔄 Update checker | Open the Releases page directly from Settings or About. |
| 🛡️ Wrong PIN protection | Five incorrect attempts trigger a 15-second lockout. |
| 🚀 App tour | New users get a short introduction with a Skip button. |
| 🏠 Cleaner Home | Home displays your folders without the Recent list. |
| 🔑 File encryption | Protect individual files with AES-256 encryption. |
| 🔒 Folder protection | Lock individual folders with PIN, pattern or password. |
| 🗑️ Trash bin | Deleted files and folders stay for 30 days and can be restored. |
| ☑️ Batch selection | Select multiple files to move, share or delete together. |
| ↕️ Sorting and grid | Sort by name, date or size and switch between list and grid views. |
| ⭐ Favourites | Star files to pin them to the top of Home. |
| 📊 Storage screen | View storage used by folders, backups and trash. |
| 🔐 Protected backups | Password-protected AES-256 ZIP backups compatible with 7-Zip. |
| 📷 Document scanner | Scan pages, adjust corners, brighten and export as PDFs or pictures. |
| 📑 Page ordering | Arrange files in your preferred order before combining them. |

## 📲 Install

1. Open the **Releases** page of this repository.
2. Download `CoveUp.apk`.
3. Open the APK on your Android phone.
4. If prompted, allow installation from your browser or file manager.
5. Open **Cove Up** and start adding files.

> **Updating from v1.0.4 or v1.0.5?** Simply install the new APK over the existing app. Your files are retained because every release uses the same signing key.

## 🛠️ Build It Yourself

Requirements:
- JDK 17 or newer
- Android SDK
- Android Studio (optional)

Build the release APK:

```bash
./gradlew :app:assembleRelease
```

APK output:

```text
app/build/outputs/apk/release/app-release.apk
```

### GitHub Actions Release

Add these four repository secrets under **Settings → Secrets and variables → Actions**:

- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

Then run **Actions → Build APK** with a tag such as:

```text
v1.0.6-Premium.1
```

Always sign releases using the same key and increase `versionCode` in `app/build.gradle.kts` for every release.

## 🛡️ Privacy

Cove Up has:
- No internet permission.
- No analytics.
- No accounts.
- No cloud uploads.

Your files stay in the app's private storage on your phone. Backups and shared files go only where you send them.

## ☕ Support the Project

If Cove Up is useful to you, you can buy me a coffee from:

**Settings → Buy me a coffee**

The app displays a QR code that you can scan using any UPI app.

## 👨‍💻 Credits & License

Designed and developed by **Venkatraj**.

- GitHub: [@vxnkat](https://github.com/vxnkat)
- License: [GNU GPL v3](LICENSE)

Built with:

- [Kotlin](https://kotlinlang.org/)
- [Jetpack Compose](https://developer.android.com/compose)
- [Material 3](https://m3.material.io/)
- [Phosphor Icons](https://phosphoricons.com/) — MIT
- [ZXing](https://github.com/zxing/zxing) — Apache 2.0
- Poppins Font — SIL Open Font License

---

<div align="center">

**Cove Up — Your files. Your privacy. Your space.**

Made with ❤️ by Venkatraj

</div>
