# MultiAkun

Aplikasi Android ringan buat membuka banyak akun Muse dalam satu HP,
dengan sesi yang terpisah-pisah per akun. Satu akun masuk, akun lain
tidak ikut masuk dan tidak bisa melihat sesi akun sebelahnya.

## Fitur

- Tambah akun sebanyak yang dibutuhkan, tiap akun diberi nama bebas.
- Sesi terpisah total per akun: cookie, local storage, dan cache tidak
  tercampur antar akun.
- Pindah akun cukup ketuk nama di daftar, tidak perlu keluar-masuk lagi.
- Tahan nama akun buat ganti nama atau hapus. Menghapus akun juga
  menghapus sesinya di HP ini, akun aslinya tidak terpengaruh.
- Ukuran aplikasi kecil, tidak ada iklan, tidak ada pelacakan.
- Kata sandi tidak pernah dibaca atau disimpan aplikasi ini. Proses
  masuk sepenuhnya terjadi di halaman resmi di dalam WebView.

## Cara pakai

1. Buka aplikasi, ketuk **+ Tambah Akun**, kasih nama bebas.
2. Halaman muse.ai langsung terbuka, masuk pakai akun itu seperti biasa.
3. Balik ke daftar lewat tombol **‹ Akun**, tambah akun berikutnya,
   masuk pakai akun lain.
4. Ketuk nama akun buat pindah. Tombol rumah dan muat ulang ada di bar
   atas halaman akun.

## Cara sesi dipisah

Tiap akun dapat profil WebView sendiri (AndroidX Webkit ProfileStore),
jadi cookie, local storage, dan cache tiap profil benar-benar terpisah.

Di HP dengan WebView lama yang belum mendukung multi profil, aplikasi
beralih ke cara cadangan: cookie akun disimpan terpisah per akun di
penyimpanan privat aplikasi, lalu dibersihkan dan dipulihkan tiap ganti
akun. Cara cadangan ini tetap memisahkan sesi, tapi halaman bisa terasa
sedikit lebih lambat saat pertama pindah akun.

## Batasan

- Android 7.0 ke atas.
- Pemisahan profil penuh butuh WebView yang cukup baru. Kalau WebView di
  HP sudah lama tidak diperbarui, cara cadangan cookie yang dipakai.
- **Alamat IP tidak ikut terpisah.** Semua akun tetap memakai IP HP yang
  sama, yang dipisah hanya sesinya. Aplikasi ini tidak menyembunyikan
  bahwa akun-akun itu dibuka dari HP dan jaringan yang sama.
- Ini aplikasi tidak resmi, bukan buatan Meta. Halaman yang dibuka
  adalah situs resminya.

## Build

APK dibangun otomatis lewat GitHub Actions tiap ada push ke `main`.
Hasilnya bisa diambil dari halaman Releases repo ini.

Build sendiri dari source:

```bash
./gradlew assembleDebug
```

APK hasil build ada di `app/build/outputs/apk/debug/`.

## Struktur

```text
MultiAkun/
├── app/src/main/java/id/pnggilajacn/multiakun/
│   ├── MainActivity.java    # daftar akun
│   ├── WebActivity.java     # halaman akun
│   ├── AccountStore.java    # simpan daftar akun
│   └── SessionManager.java  # pisah sesi per akun
└── .github/workflows/       # build APK otomatis
```
