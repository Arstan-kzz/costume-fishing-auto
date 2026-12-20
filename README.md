# Costume Fishing Auto (Alpha 0.10)

Mod client Fabric (Minecraft 1.21.10, butuh Fabric API) untuk Costume Fishing di Crispy Network.

## Cara pakai
1. Pasang jar dan Fabric API ke folder `mods`.
2. Di server, tekan **K** atau ketik `/cfa` untuk mengaktifkan (`/cfa debug` = catat teks server).
3. Klik kanan sekali secara manual.
4. Tekan **K** lagi untuk berhenti.

## Alur
Lempar kail (manual, sekali) -> `RIGHT CLICK NOW!` -> klik kanan otomatis -> langsung spam Shift (6-7 kali per detik) -> tali pancing hilang -> lempar ulang -> ulangi.

Subtitle hasil tangkapan (`xx cm | RARITY`) dan `IT GOT AWAY!` juga dikenali sebagai tanda selesai.

## Pengaturan
`config/costume-fishing-auto.properties` dibuat saat game pertama dijalankan. Dibaca ulang setiap mod diaktifkan.
`interval_tarik_tick` mengatur kecepatan Shift saat menarik (6 tick = 0,3 detik).
Sesuaikan `kata_hasil_tangkapan` (pisahkan dengan `|`) dengan pesan tangkapan di server.

Tekan **L** untuk mencatat semua teks dari server ke `logs/latest.log` (baris `DEBUG`).

Cek aturan server soal auto fishing/macro sebelum memakai mod ini.

## Lisensi
CC0.
