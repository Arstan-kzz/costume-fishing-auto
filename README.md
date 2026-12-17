# Costume Fishing Auto (Alpha 0.2)

Mod client Fabric (Minecraft 1.21.10, butuh Fabric API) untuk Costume Fishing di Crispy Network.

## Cara pakai
1. Pasang jar dan Fabric API ke folder `mods`.
2. Di server, tekan **K** untuk mengaktifkan.
3. Klik kanan sekali secara manual.
4. Tekan **K** lagi untuk berhenti.

## Alur
`DON'T REEL IN!` -> tekan Shift tiap 2 detik -> `SNEAK NOW` -> tekan Shift berkali-kali (tiap 0,3 detik) -> notifikasi tangkapan -> klik kanan otomatis -> ulangi.

Jika notifikasi tidak dikenali, mod melempar ulang 15 detik setelah `SNEAK NOW`.

## Pengaturan
`config/costume-fishing-auto.properties` dibuat saat game pertama dijalankan. Dibaca ulang setiap mod diaktifkan.
`interval_tarik_tick` mengatur kecepatan Shift saat menarik (6 tick = 0,3 detik).
Sesuaikan `kata_hasil_tangkapan` (pisahkan dengan `|`) dengan pesan tangkapan di server.

Tekan **L** untuk mencatat semua teks dari server ke `logs/latest.log` (baris `DEBUG`).

Cek aturan server soal auto fishing/macro sebelum memakai mod ini.

## Lisensi
CC0.
