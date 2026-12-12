AAH COFFEE POS ANDROID - VERSI 1.0.0
====================================

Ini adalah project sumber aplikasi Android native untuk AAH COFFEE POS.
Project dibuat berdasarkan menu, kategori, dan data awal dari versi Windows yang diberikan.

FITUR YANG SUDAH ADA DI PROJECT
- Dashboard: omzet hari ini, jumlah transaksi, total penjualan, jumlah menu aktif.
- Grafik ringkas transaksi terbaru.
- Kasir: pilih minuman, kategori Coffee / Non Coffee, keranjang, pembayaran, dan kembalian.
- Simpan transaksi dan item transaksi ke database SQLite lokal di HP.
- Menu minuman: tambah, edit, dan nonaktifkan menu.
- Invoice: daftar transaksi tersimpan.
- Laporan ringkas seluruh transaksi.
- Pengaturan nama cafe, alamat, dan Instagram/kontak.
- Tema gelap cokelat dengan aksen oranye.
- Database tetap tersedia offline di perangkat.

DATA MENU AWAL
COFFEE: Americano, AAH Latte, AAH Aren Latte, Spanish Latte, Kelp Coffee,
Regal Latte, Creamy Oat Latte, Signature Delight Coffee, Mont Blanc, CranCoff.
NON COFFEE: Lychee Tea Squash, Orange Squash, Melon Squash, Lemon Health,
Milky Orange, AAH Choco, Matcha Latte.

CARA MEMBUKA DAN MEMBUAT APK
1. Install Android Studio versi stabil pada komputer.
2. Ekstrak ZIP project ini.
3. Android Studio > Open > pilih folder AAH_COFFEE_ANDROID.
4. Tunggu Gradle Sync selesai. Komputer perlu koneksi internet saat pertama kali mengunduh komponen Gradle.
5. Sambungkan HP Android dengan USB Debugging aktif, atau gunakan emulator.
6. Tekan tombol Run untuk memasang dan mencoba aplikasi.
7. Untuk membuat APK: Build > Build Bundle(s) / APK(s) > Build APK(s).
8. APK debug akan muncul pada app/build/outputs/apk/debug/app-debug.apk.

CATATAN PENTING
- ZIP ini berisi project sumber Android Studio, bukan APK yang sudah terkompilasi.
- Project ini belum dapat diuji pada perangkat Android di lingkungan pembuatan ini karena Android SDK/Gradle tidak tersedia.
- Versi 1.0.0 belum mencakup cetak struk Bluetooth/USB, sinkronisasi cloud antar perangkat,
  backup/restore database, dan export laporan. Fitur-fitur tersebut dapat ditambahkan pada tahap berikutnya.
- Database Android terpisah dari database Windows. Belum ada sinkronisasi otomatis antara keduanya.
- Sebelum dipakai untuk transaksi sungguhan, lakukan uji transaksi dan verifikasi perhitungan di HP.
