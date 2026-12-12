# Panduan Membuat APK Release VEXMOTION (Windows)

## Catatan penting

Proyek Android ini memakai mesin pengolah video Rust. Karena itu, APK release yang berfungsi penuh harus membangun mesin tersebut terlebih dahulu. Jangan menghapus folder `src/`, `android-native/`, `scripts/`, atau `.github/`: semuanya dipakai oleh proses build. Arsip sumber ini tidak berisi hasil build/cache (`build/`, `.gradle/`, `target/`, APK, atau file `.so` hasil kompilasi), jadi tidak ada file hasil build yang perlu dibersihkan.

## Cara paling mudah: GitHub Actions

1. Ekstrak ZIP ini ke komputer.
2. Masuk ke https://github.com lalu login atau buat akun.
3. Buat repository baru dengan tombol **New**. Beri nama `VEXMOTION`, pilih **Public** atau **Private**, lalu buat repository. Jika memilih Public, ingat bahwa kode sumber akan terlihat oleh orang lain.
4. Pasang aplikasi **GitHub Desktop** dari https://desktop.github.com/ dan login.
5. Di GitHub Desktop pilih **File → Add Local Repository**. Pilih folder `VEXMOTION-main` hasil ekstrak. Jika diminta membuat repository, pilih **Create a repository** di folder tersebut.
6. Di GitHub Desktop isi ringkasan commit, klik **Commit to main**, lalu klik **Publish repository**. Pilih repository `VEXMOTION` yang dibuat tadi. Tunggu sampai proses upload selesai.
7. Buka repository VEXMOTION di browser. Pilih tab **Actions**. Jika GitHub meminta mengaktifkan Actions, pilih **I understand my workflows, go ahead and enable them**.
8. Di daftar workflow pilih **Android** atau workflow **Mobile** yang berasal dari `.github/workflows/mobile.yml`. Klik **Run workflow**, pilih branch `main`, lalu klik tombol hijau **Run workflow**.
9. Tunggu proses selesai. Build mesin video bisa memerlukan waktu cukup lama (workflow memberi batas hingga 90 menit untuk job Android). Jika status merah/Failed, buka job **Android arm64**, lalu lihat bagian paling bawah log untuk pesan error.
10. Jika status hijau/Success, buka halaman run tersebut. Di bagian **Artifacts**, unduh `VEXMOTION-android-arm64`.
11. Ekstrak ZIP artifact yang diunduh. Di dalamnya ada file seperti `VEXMOTION-0.2.14-android-arm64.apk`. Kirim APK itu ke ponsel Android, lalu buka untuk memasang.

## Tentang tanda tangan APK

Build manual dari tombol **Run workflow** menghasilkan APK varian `release` yang ditandatangani dengan kunci debug sementara milik proses build. APK dapat dipasang, tetapi kunci sementara berbeda pada build berikutnya, sehingga APK baru mungkin tidak bisa dipasang sebagai pembaruan langsung di atas APK sebelumnya. Untuk rilis publik dan pembaruan versi berikutnya, siapkan Android keystore pribadi dan atur GitHub Actions Secrets bernama `ANDROID_KEYSTORE` (isi Base64 keystore) dan `ANDROID_KEYSTORE_PASSWORD`; opsional `ANDROID_KEY_ALIAS` dan `ANDROID_KEY_PASSWORD`. Simpan keystore dan password dengan aman; jangan masukkan ke ZIP atau commit ke GitHub.

## Jika gagal

- Pastikan seluruh isi folder proyek ikut terunggah, termasuk `.github` (folder tersembunyi), `src`, `scripts`, dan `android-native`.
- Jangan hanya mengunggah folder `android-native`; mesin Rust berada di `src`.
- Jangan menghapus `Cargo.toml`, `Cargo.lock`, `rust-toolchain.toml`, skrip build, file lisensi, atau workflow.
- Kirim tangkapan layar error dari tab **Actions** jika build gagal agar penyebabnya bisa diperiksa.
