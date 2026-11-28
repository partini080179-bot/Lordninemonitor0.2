# LORDNINE Monitor V0.2

## Yang sudah ada
- Pilih screenshot melalui Android file picker.
- OCR lokal menggunakan Google ML Kit Text Recognition.
- Deteksi teks `Completed` sebagai sinyal quest selesai.
- Heuristik indikator jarak untuk memberi petunjuk quest mungkin sedang berjalan.
- Pemindaian piksel bernuansa merah sebagai indikator visual awal.
- Hasil OCR dan status ditampilkan di aplikasi.

## Batasan penting V0.2
- Belum menangkap layar VSPhone secara otomatis.
- Belum memantau frame secara terus-menerus.
- Belum membandingkan frame berurutan, jadi belum bisa memastikan lantai BARU berubah merah.
- Belum ada dashboard jarak jauh.
- Tidak melakukan klik, dodge, atau input otomatis ke game.
- Deteksi OCR/warna adalah heuristik dan perlu diuji dengan screenshot nyata. Kata `Completed` di bagian lain layar bisa menghasilkan sinyal positif palsu.

## Build
1. Buka folder ini di Android Studio.
2. Gunakan JDK 17 dan Android Gradle Plugin 8.7.3.
3. Tunggu Gradle sync selesai.
4. Build > Build Bundle(s) / APK(s) > Build APK(s).

Gradle wrapper tidak disertakan. Android Studio dapat membuka project dan memakai instalasi Gradle yang tersedia, atau wrapper bisa dibuat dari Android Studio/Gradle lokal.

## Tahap berikutnya
V0.3: izin MediaProjection dan pemantauan frame berkelanjutan dengan deteksi perubahan non-AI, lalu OCR hanya ketika panel quest berubah. Implementasi harus mengikuti izin Android dan aturan game.


## Build APK langsung dari HP melalui GitHub Actions
1. Buat repository GitHub baru, misalnya `LordnineMonitorV02`.
2. Upload seluruh isi folder project ini ke repository, termasuk folder `.github`.
3. Buka tab **Actions** pada repository. Jika diminta, aktifkan Actions.
4. Pilih workflow **Build Android APK**, lalu tekan **Run workflow**. Push ke branch `main` juga otomatis memulai build.
5. Setelah job selesai dengan status hijau, buka hasil run dan bagian **Artifacts**.
6. Download `LORDNINE-Monitor-V0.2-debug`, ekstrak ZIP artifact, lalu instal `app-debug.apk`.

Workflow memakai JDK 17 dan Gradle 8.9 di runner GitHub. Tidak perlu Android Studio atau laptop lokal.
