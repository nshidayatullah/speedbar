# SpeedBar

Pengukur kecepatan jaringan di bar status Android, terinspirasi Bandwidth+ di macOS.
Hitungan dan format ditulis dengan Rust; tampilannya Java. Tanpa Gradle, tanpa pustaka Android tambahan.

```
↓14 ↑6 KB/s
```

## Unduh
**[⬇ Unduh SpeedBar-0.5.apk](https://github.com/nshidayatullah/speedbar/releases/download/v0.5/SpeedBar-0.5.apk)** (Android 12 ke atas, arm64)

1. Buka tautan di atas dari HP.
2. Buka file yang terunduh, izinkan pemasangan dari sumber ini.
3. Samsung: bila diblokir, matikan **Auto Blocker** sementara, lalu nyalakan lagi.

## Fitur
- Teks kecepatan di kanan atas bar status, posisinya bisa digeser. Tanpa izin overlay, angka tampil sebagai ikon notifikasi.
- 7 pilihan tampilan: data hari ini (unduh, unggah, keduanya) atau kecepatan (bit/detik, byte/detik).
- Tabel pemakaian hari ini, bisa dipisah per jaringan (Wi-Fi / seluler), dengan tombol Reset.
- Pilihan jalan otomatis saat HP dinyalakan.

## Privasi
Aplikasi **tidak meminta izin internet**, jadi tidak bisa mengirim data ke mana pun.

| Izin | Untuk apa |
|---|---|
| Notifikasi, layanan latar | Mengukur terus-menerus |
| Tampil di atas aplikasi lain | Teks di bar atas (opsional) |
| Lokasi | Hanya untuk membaca nama Wi-Fi saat Split dinyalakan (opsional) |
| Status Wi-Fi | Membaca nama Wi-Fi |
| Mulai saat boot | Jalan otomatis (opsional) |

## Syarat
- Android 12 ke atas, arm64.
- Dikembangkan untuk Samsung Galaxy S25 Ultra. Perangkat lain belum diuji.

## Merakit APK
Butuh Rust, JDK 17 atau lebih baru, Android SDK (platform 35, build-tools 35.0.0), dan NDK.

```sh
rustup target add aarch64-linux-android
export ANDROID_SDK=/path/ke/android-sdk
export ANDROID_NDK=/path/ke/android-ndk
export JAVA_HOME=/path/ke/jdk
./build.sh                      # hasil: build/SpeedBar.apk
adb install -r build/SpeedBar.apk
```

Nilai bawaan skrip mengikuti lokasi Homebrew di macOS. APK ditandatangani dengan kunci debug lokal
yang dibuat otomatis, cukup untuk dipakai sendiri.

## Cara pakai
1. Buka SpeedBar, izinkan notifikasi, ketuk **Mulai**.
2. Ketuk **Izinkan teks di bar atas**, lalu atur posisinya.
3. Di pengaturan HP, atur baterai SpeedBar ke **Tidak dibatasi**.

## Keterbatasan
- Tethering USB dan LAN kabel tidak dihitung.
- Teks disembunyikan saat layar mendatar.

## Lisensi
[MIT](LICENSE)
