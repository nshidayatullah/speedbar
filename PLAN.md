# SpeedBar: rencana pengaturan tampilan dan pemakaian data

Acuan: dua layar Bandwidth+ di Mac (pilihan tampilan, dan tabel "Today").

## 1. Pilihan tampilan di bar atas (satu pilihan)

| Pilihan | Contoh tampil | Arti (tafsiran, perlu dicek di Mac) |
|---|---|---|
| ↕ Unduh dan unggah | `↓0,9 ↑1,7 MB` | Jumlah data hari ini |
| ↓ Unduh | `↓0,9 MB` | Jumlah unduh hari ini |
| ↑ Unggah | `↑1,7 MB` | Jumlah unggah hari ini |
| ↓/↑ Kecepatan (bit/detik) | `↓112 Kb/s` | Hanya arah yang sedang paling besar |
| ↓/↑ Kecepatan (byte/detik) | `↓14 KB/s` | Sama, dalam byte |
| ↓+↑ Kecepatan (bit/detik) | `↓112 ↑48 Kb/s` | Keduanya |
| ↓+↑ Kecepatan (byte/detik) | `↓14 ↑6 KB/s` | Keduanya (**bawaan**, sama dengan sekarang) |

- Bit: kelipatan 1000 (Kb, Mb). Byte: kelipatan 1024 (KB, MB).
- Pilihan disimpan, dan langsung berlaku tanpa tekan Mulai lagi.
- Layar pengaturan menampilkan contoh hasil di bawah pilihan.

## 2. Tabel pemakaian "Hari ini"

| | ↓ | ↑ | ⇅ |
|---|---|---|---|
| Wi-Fi (nama jaringan) | 0,9 | 1,7 | 2,6 MB |
| Seluler | ... | ... | ... |

- **Split** mati: satu baris total. **Split** hidup: satu baris per jaringan, jaringan aktif diberi centang.
- **Reset...**: minta konfirmasi, lalu nolkan data hari ini.
- Data berganti otomatis tiap hari.

### Nama Wi-Fi
Android hanya memberikan nama Wi-Fi kalau aplikasi diberi **izin lokasi**.
- Tanpa izin: baris bertuliskan "Wi-Fi" dan "Seluler".
- Dengan izin: nama Wi-Fi asli. Izin diminta hanya saat Split dinyalakan; layanan perlu tipe `location`.
- Aplikasi tetap tanpa izin internet, jadi data lokasi tidak bisa dikirim keluar.

## 3. Perbaikan yang ikut dikerjakan
- Sekarang dihitung dari total semua antarmuka, sehingga saat VPN (Tailscale) aktif bisa **dobel**.
- Ganti: Wi-Fi dari antarmuka `wlan0`, seluler dari penghitung seluler Android.
  Perlu Android 12+ untuk Wi-Fi (S25 Ultra memenuhi; `minSdk` naik dari 29 ke 31).
- Sekaligus memberi pemisahan Wi-Fi / seluler untuk Split.
- Tidak terhitung: tethering USB dan LAN kabel.

## 4. Pembagian kerja
- Rust (`src/lib.rs`): teks untuk 7 pilihan, satuan bit/byte, dengan uji.
- Java: layar pengaturan, penyimpanan pilihan dan total harian per jaringan.
- Tanpa pustaka tambahan.

## 5. Tahapan
1. Hitungan per antarmuka (perbaikan dobel).
2. Tujuh pilihan tampilan.
3. Tabel Hari ini, Split Wi-Fi/Seluler, Reset.
4. Nama Wi-Fi (izin lokasi), opsional.

## 6. Dianggap selesai bila
- Uji Rust lulus untuk ketujuh pilihan.
- Angka cocok (selisih < 10%) dengan unduhan uji berukuran diketahui, dengan Tailscale mati dan hidup.
- Pilihan bertahan setelah aplikasi ditutup.
- Reset menolkan, dan data berganti saat ganti tanggal.
