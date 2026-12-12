# Panduan APK Release VEXMOTION v0.3.0

## Isi dan kebersihan source
Source ini menggunakan versi `0.3.0` dari `src/Cargo.toml`.
File build/cache lokal seperti `target/`, `.gradle/`, `build/`, `.git/`,
`node_modules/`, file editor, dan file OS tidak disertakan. File source,
dependency manifest, workflow, aset, lisensi, dan test/fixture dipertahankan.
Jangan menghapus folder `src`, `android-native`, `.github`, `assets`, atau
`scripts`: semuanya dapat dibutuhkan oleh proses build, pengujian, atau lisensi.

## Sebelum build
1. Push seluruh source v0.3.0 ini ke branch `main` repository GitHub VEXMOTION.
2. Di Settings > Secrets and variables > Actions, buat:
   - `ANDROID_KEYSTORE`: isi Base64 dari `vexmotion-release.jks`
   - `ANDROID_KEYSTORE_PASSWORD`: password keystore
   - `ANDROID_KEY_ALIAS`: `vexmotion`
   - `ANDROID_KEY_PASSWORD`: opsional; kosongkan bila sama dengan password keystore.
3. Jangan commit/upload file `.jks`, file Base64, atau password ke repository.

## Membuat Base64 di Windows PowerShell
Jalankan:
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\vexmotion-release.jks")) | Set-Content -NoNewline "$HOME\vexmotion-release.base64"
```
Untuk menyalin isi Base64 ke clipboard:
```powershell
Get-Content "$HOME\vexmotion-release.base64" -Raw | Set-Clipboard
```
Paste ke secret `ANDROID_KEYSTORE`.

## Build Release
Workflow `.github/workflows/release.yml` menerbitkan APK bertanda tangan:
1. Pastikan Secrets di atas sudah dibuat.
2. Di GitHub, buka Releases > Draft a new release.
3. Buat tag baru `v0.3.0` pada branch `main`.
4. Klik Publish release. Push tag akan memicu workflow Release.
5. Buka Actions dan tunggu workflow selesai. Workflow membangun engine Rust,
   APK Android, menjalankan pemeriksaan emulator, menandatangani APK ARM64,
   lalu mengunggah APK ke GitHub Release.
6. Jika berhasil, buka Releases dan unduh file
   `VEXMOTION-0.3.0-android-arm64.apk`.

## Catatan
- Build belum dijalankan atau diverifikasi di komputer/runner pada saat ZIP ini dibuat.
- Log build versi lama yang menyebut `AuroraFrame.kt` / `accent2` tidak cocok
  dengan source ZIP v0.3.0 ini: file `AuroraFrame.kt` dan teks `accent2`
  tidak ditemukan dalam source yang diperiksa.
- Jangan membuat Release Key baru. Simpan `vexmotion-release.jks` dan backup
  dengan aman; kehilangan key dapat menghalangi pembaruan APK yang ditandatangani
  dengan key yang sama.
