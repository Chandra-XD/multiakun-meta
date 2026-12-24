# MultiAkun

Aplikasi Android buat membuka banyak akun Muse dalam satu HP, dengan sesi
yang terpisah-pisah per akun. Satu akun masuk, akun lain tidak ikut masuk
dan tidak bisa melihat sesi akun sebelahnya.

## Cara pakai

1. Buka aplikasi, ketuk **+ Tambah Akun**, kasih nama bebas.
2. Halaman muse.ai langsung terbuka, masuk pakai akun itu seperti biasa.
3. Balik ke daftar, tambah akun berikutnya, masuk pakai akun lain.
4. Ketuk nama akun buat pindah. Tahan nama akun buat ganti nama atau hapus.

Menghapus akun dari daftar juga menghapus sesinya di HP ini. Akun aslinya
tidak terpengaruh.

## Cara sesi dipisah

Tiap akun dapat profil WebView sendiri (AndroidX Webkit ProfileStore).
Cookie, local storage, dan cache tiap profil terpisah total.

Di HP dengan WebView lama yang belum mendukung multi profil, aplikasi
beralih ke cara cadangan: cookie akun disimpan terpisah per akun di
penyimpanan privat aplikasi, lalu dibersihkan dan dipulihkan tiap ganti
akun. Cara cadangan ini tetap memisahkan sesi, tapi halaman bisa terasa
sedikit lebih lambat saat pertama pindah akun.

Kata sandi tidak pernah dibaca atau disimpan aplikasi ini. Proses masuk
sepenuhnya terjadi di halaman resmi di dalam WebView.

## Batasan

- Android 7.0 ke atas.
- Pemisahan profil penuh butuh WebView yang cukup baru. Kalau WebView di
  HP sudah lama tidak diperbarui, cara cadangan cookie yang dipakai.
- Ini aplikasi tidak resmi, bukan buatan Meta. Halaman yang dibuka adalah
  situs resminya.

## Build

APK dibangun otomatis lewat GitHub Actions tiap ada push ke `main`.
Hasilnya bisa diambil dari halaman Releases repo ini.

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
