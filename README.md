# Costume Fishing Auto (Alpha 0.7)

Mod client Fabric (Minecraft 1.21.10, butuh Fabric API) untuk Costume Fishing di Crispy Network.

## Cara pakai
1. Pasang jar dan Fabric API ke folder `mods`.
2. Di server, tekan **K** atau ketik `/cfa` untuk mengaktifkan (`/cfa debug` = catat teks server).
3. Klik kanan sekali secara manual.
4. Tekan **K** lagi untuk berhenti.

## Alur
Lempar kail (manual, sekali) -> tunggu -> `RIGHT CLICK NOW!` -> klik kanan otomatis -> spam Shift (jongkok) cepat -> selesai (tali pancing hilang) -> lempar ulang -> ulangi.

Mod menganggap ikan selesai saat tali pancing hilang, jadi tidak bergantung pada teks rarity/costume. Jika tali tidak terdeteksi, spam berhenti dan mod melempar ulang setelah `batas_tunggu_hasil_tick` (200 tick = 10 detik).

## Pengaturan
`config/costume-fishing-auto.properties` dibuat saat game pertama dijalankan. Dibaca ulang setiap mod diaktifkan.
`interval_tarik_tick` mengatur kecepatan Shift saat menarik (6 tick = 0,3 detik).
Sesuaikan `kata_hasil_tangkapan` (pisahkan dengan `|`) dengan pesan tangkapan di server.

Tekan **L** untuk mencatat semua teks dari server ke `logs/latest.log` (baris `DEBUG`).

Cek aturan server soal auto fishing/macro sebelum memakai mod ini.

## Lisensi
CC0.
