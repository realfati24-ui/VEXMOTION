# Merilis VEXMOTION di website sendiri

Satu kali (persiapan)
1. Repositori GitHub harus **publik** (kewajiban AGPL: sumber tersedia bagi pengguna aplikasi).
2. Buat keystore, simpan di dua tempat aman. **Jika hilang, pengguna harus uninstall untuk memperbarui.**
   `keytool -genkeypair -v -keystore vexmotion.keystore -alias vexmotion -keyalg RSA -keysize 4096 -validity 10000`
3. Di repo: Settings > Secrets > Actions: `ANDROID_KEYSTORE` (= `base64 -w0 vexmotion.keystore`),
   `ANDROID_KEYSTORE_PASSWORD`, opsional `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
   Settings > Variables > Actions: `SITE_URL` = alamat website Anda (mis. https://contoh.com/vexmotion).
4. Isi tanggal dan email di `privacy.html`. Taruh `index.html` dan `privacy.html` di website (HTTPS).

Tiap rilis
1. Naikkan `version` di `src/Cargo.toml` (versionCode APK dihitung dari sini; tanpa naik, APK baru tidak bisa menimpa yang lama),
   jalankan `cargo update -w` bila Cargo.lock mengeluh.
2. `git tag v0.2.15 && git push --tags`. Workflow **Release** membangun, menandatangani, menjalankan uji emulator,
   lalu menerbitkan APK + `SHA256SUMS` + `version.json` di GitHub Releases.
3. Unggah APK dan `version.json` ke folder yang sama dengan `index.html`. Tambahkan `"source": "https://github.com/<akun>/<repo>"`
   ke `version.json` agar tautan sumber di halaman terisi.
4. Pasang APK itu sendiri di satu ponsel sebelum mengumumkan.
