# Universe CRM

CRM berbahasa Indonesia berdasarkan PRD CRM Universe (implementasi Odoo). Halaman ini statis dan bisa langsung di-hosting di GitHub Pages. Datanya tersimpan di **Supabase** (PostgreSQL), lengkap dengan login karyawan.

- **Tanpa `config.js` terisi**, aplikasi berjalan sebagai **demo**: data contoh disimpan di browser dan kembali seperti semula saat halaman dimuat ulang.
- **Dengan `config.js` terisi**, aplikasi menyimpan semua data ke Supabase. Data bisa dipakai bersama oleh seluruh tim, dan perubahan dari pengguna lain langsung muncul.

## Tampilan

- **Gaya umum**: abu-abu bersih dengan satu "jendela" membulat, navigasi pil hitam di header, dan kartu putih.
- **Kartu biru tua**: menampung visual utama.
- **Warna penanda**: oranye, merah dan ungu menandai prioritas.

Visual dan animasi:

- **Ringkasan**:
  - Orbit 3D (Three.js): akun di tengah, dikelilingi peluang P4–P7, P0–P3, leads, dan dokumen. Titik merah/oranye menandai prioritas tinggi.
  - Arahkan kursor ke titik untuk melihat detail, atau klik untuk membukanya.
  - Di sebelahnya ada daftar **Menunggu Anda**, grafik **Aktivitas 8 hari**, dan **Kesehatan dokumen**.
- **Pipeline**: garis waktu **Pantauan closing** di canvas. Peluang jatuh ke baris prioritasnya, dan yang Very High berdenyut.
- **Pelanggan & Laporan**: **matriks 3D probabilitas × nilai**. Balok naik saat halaman dibuka, dan peluang terbesar ditandai A, B, C.
- **Animasi lain**:
  - Perpindahan halaman dengan blur.
  - Kartu peluang membesar jadi jendela detail.
  - Kanban bisa diseret.
  - Angka menghitung naik.
- **Tema dan gerakan**: tema terang/gelap mengikuti perangkat. Kalau perangkat meminta gerakan dikurangi, semua animasi dimatikan.

Pintasan:

- **Ctrl/⌘ K**: cari pelanggan, peluang, dokumen dan leads.
- **Ctrl/⌘ S**: simpan form.
- **Esc**: tutup jendela.

## Fitur

- **Ringkasan**:
  - Grafik pendapatan 6/12 bulan dengan garis rata-rata dan tooltip.
  - Peluang panas.
  - Kuota tim (P4–P7) dan komposisi tahap.
  - Kecepatan & konversi (KPI dari PRD).
- **Pipeline (P0–P7)**: tiga tampilan.
  - Board (kanban, seret untuk pindah tahap).
  - Daftar.
  - 3D (Three.js).

  Bisa difilter per salesperson dan prioritas.
- **Leads**: buat lead lalu konversi menjadi peluang di P0.
- **Pelanggan**:
  - Kartu atau tabel.
  - Halaman informasi pelanggan dengan skor, pembelian 12 bulan, dan riwayat interaksi.
- **Quotation & Sales Order**:
  - Alur status: Quotation → Quotation Sent → Giro Receipt → Giro OK / Giro Reject → Pro Forma INV Sent → Sales Order → BAST.
  - Pembayaran TOP wajib lewat Giro; Transfer hanya untuk CBD/COD.
  - Kirim ulang quotation butuh persetujuan Manager + Cluster.
  - Nomor `SO/YYYY/MM/XXXX` direset tiap bulan.
  - Sales Order terkunci setelah disubmit; tab BAST terbuka setelah pengiriman selesai.
  - Pratinjau cetak Quotation, Pro Forma Invoice dan BAST.
- **Produk**: data master. Pricing rules pelanggan otomatis masuk ke baris order.
- **Laporan**:
  - Pendapatan per Sales Team.
  - Sumber leads.
  - Pelanggan baru per bulan.
  - Analisis peluang per tahap, salesperson, tim, medium, source atau prioritas.
- **Karyawan** (Manager/Admin): tambah akun, ubah peran, aktif/nonaktifkan, ganti password.

## Aplikasi Android

- **Unduh**: [UniverseCRM.apk](https://edvanusd.github.io/universe-crm/download/UniverseCRM.apk) (sekitar 170 KB, Android 7.0 ke atas). Link ini juga muncul di halaman login kalau dibuka dari HP Android.
- **Cara memasang**:
  1. Buka link di HP, lalu unduh file-nya.
  2. Buka file yang sudah diunduh. Kalau diminta, izinkan browser memasang aplikasi dari sumber tidak dikenal.
  3. Ketuk **Instal**.
- Aplikasi ini membuka situs CRM di dalam aplikasi. Setiap perubahan di situs langsung ikut, tanpa perlu memasang APK baru.
- Tombol kembali di HP menutup menu, jendela dan form terlebih dahulu.
- **Cetak / PDF** di pratinjau dokumen membuka menu cetak Android, termasuk **Simpan sebagai PDF**.
- **Membangun ulang APK** (folder `android/`):
  - Butuh JDK 17+ dan Android SDK.
  - Butuh file `android/keystore.properties` yang menunjuk ke kunci tanda tangan. Kunci ini sengaja tidak disimpan di repo.
  - Jalankan `./gradlew assembleRelease`.
  - Pakai kunci yang sama untuk setiap versi, supaya aplikasi bisa diperbarui tanpa dihapus dulu.

## Backend (Supabase)

Semua aturan penting dijaga di database, bukan hanya di tampilan:

| Aturan | Dijaga oleh |
|---|---|
| Hanya karyawan aktif yang bisa membaca/menulis data | Row Level Security |
| Login dengan username | fungsi `login_lookup` |
| Akun baru hanya dari Manager/Admin; pendaftaran mandiri otomatis nonaktif | `create_employee`, trigger `handle_new_user` |
| Nomor SO berurutan dan aman dipakai banyak orang sekaligus | `next_so_number` + tabel `so_counters` |
| Alur status, Giro untuk TOP, Transfer hanya CBD/COD | trigger `orders_guard`, constraint |
| Persetujuan kirim ulang hanya oleh Manager dan Cluster | trigger `orders_guard` |
| Sales Order dan barisnya terkunci, BAST final | trigger `orders_guard`, `order_lines_guard` |
| Riwayat dan aktivitas tidak bisa diubah atau dihapus | hak akses tabel |
| Quotation + baris + riwayat tersimpan dalam satu transaksi | fungsi `save_order` |

File di folder `supabase/`:

- `schema.sql`: tabel, aturan, keamanan dan realtime. Aman dijalankan ulang.
- `seed.sql`: data contoh untuk database kosong. Opsional. Isinya:
  - 8 pelanggan, 10 produk, 8 leads dan 18 peluang.
  - 50 dokumen, termasuk riwayat penjualan 12 bulan.
- `seed-riwayat.sql`: riwayat penjualan 12 bulan saja (42 dokumen BAST) supaya grafik terisi. Opsional.
  - Pakai file ini kalau data contoh versi sebelumnya sudah pernah dimasukkan.
  - Aman dijalankan ulang.
- `employees.sql`: akun karyawan awal.

## Cara memasang

1. **Buat proyek** di [supabase.com](https://supabase.com/dashboard). Pilih region Southeast Asia (Singapore).
2. **Jalankan SQL**: buka **SQL Editor → New query**, tempel isi `supabase/schema.sql`, lalu klik **Run**. Lakukan hal yang sama untuk `supabase/seed.sql` (kalau mau data contoh) dan `supabase/employees.sql`. Kalau data contoh versi lama sudah pernah dijalankan, cukup jalankan `supabase/seed-riwayat.sql` untuk mengisi grafik. Minimal harus ada satu akun **Manager** atau **Admin**.
3. **Matikan pendaftaran publik**: buka **Authentication → Sign In / Providers**, lalu matikan **Allow new users to sign up**. Akun cukup dibuat dari halaman Karyawan.
4. **Isi `config.js`** dengan **Project URL** dan **publishable/anon key** dari **Project Settings → API**. Commit ke branch `main`, dan GitHub Pages akan memperbarui situs dalam 1–2 menit.

```js
window.UNIVERSE_CONFIG = {
  supabaseUrl: 'https://xxxxxxxxxxxx.supabase.co',
  supabaseAnonKey: 'sb_publishable_...'
};
```

Publishable/anon key memang dirancang untuk dipasang di website. Jangan pernah memasang `service_role` / secret key atau password database di repo ini.

## Mengelola karyawan

- **Dari aplikasi**: login sebagai Manager/Admin, buka tab **Karyawan**, lalu klik **Karyawan baru**.
- **Dari SQL Editor**:

  ```sql
  select public.create_employee('rina', 'Rina Kartika', 'Sales', 'rina@universedigital.id', 'PasswordAwal123');
  ```

- Setiap karyawan bisa mengganti password sendiri lewat ikon kunci di bilah kiri atau menu nama di kanan atas.
- Karyawan yang dinonaktifkan tidak bisa login dan tidak bisa melihat data.

## Menghapus data contoh

Jalankan di SQL Editor saat siap memakai data asli. Akun karyawan tidak ikut terhapus.

```sql
truncate public.activity, public.order_log, public.order_lines, public.orders,
         public.opportunities, public.leads, public.customers, public.products;
delete from public.so_counters;
select setval('public.customer_seq', 1, false);
```

## Catatan

- Belum tersambung ke Odoo. Status "Tersimpan" menunjukkan data sudah masuk ke Supabase.
- Layout cetak Quotation, Pro Forma Invoice dan BAST masih contoh sampai desain resmi Universe tersedia.
- Halaman pencarian username (`login_lookup`) memberi tahu email dari sebuah username. Ini wajar untuk CRM internal. Kalau tidak diinginkan, login bisa diubah memakai email.
- Library dari CDN: Three.js r128 (cdnjs) dan supabase-js 2.117.3 (jsDelivr). Font dari Google Fonts.

## Menjalankan di komputer

```bash
python3 -m http.server 8000
# buka http://localhost:8000
```
