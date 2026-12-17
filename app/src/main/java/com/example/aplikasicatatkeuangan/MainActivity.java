package com.example.aplikasicatatkeuangan;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    // Komponen UI
    private TextView tvTotalSaldo, tvJudulForm, tvJudulList;
    private LinearLayout layoutTransaksi, layoutDompet;
    private Spinner spinnerDompet;
    private EditText etNominal, etKeterangan, etNamaDompetBaru, etSaldoAwal;
    private Button btnSimpanTransaksi;
    private ListView listViewData;

    // Struktur Data Penyimpanan (di Memori)
    private Map<String, Long> mapDompet = new LinkedHashMap<>();
    private ArrayList<String> listNamaDompet = new ArrayList<>();
    private ArrayList<String> listRiwayatTransaksi = new ArrayList<>();
    private ArrayList<Transaksi> listDataTransaksi = new ArrayList<>();
    private ArrayList<String> listTampilanDompet = new ArrayList<>();

    // Adapter untuk menghubungkan data ke Spinner dan ListView
    private ArrayAdapter<String> spinnerAdapter;
    private ArrayAdapter<String> listAdapter;

    // Penanda mode menu aktif: true = Pemasukan, false = Pengeluaran
    private boolean isModePemasukan = true;
    private boolean sedangDiMenuDompet = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. Hubungkan variabel Java dengan ID di XML
        tvTotalSaldo = findViewById(R.id.tvTotalSaldo);
        tvJudulForm = findViewById(R.id.tvJudulForm);
        tvJudulList = findViewById(R.id.tvJudulList);
        layoutTransaksi = findViewById(R.id.layoutTransaksi);
        layoutDompet = findViewById(R.id.layoutDompet);
        spinnerDompet = findViewById(R.id.spinnerDompet);
        etNominal = findViewById(R.id.etNominal);
        etKeterangan = findViewById(R.id.etKeterangan);
        etNamaDompetBaru = findViewById(R.id.etNamaDompetBaru);
        etSaldoAwal = findViewById(R.id.etSaldoAwal);
        btnSimpanTransaksi = findViewById(R.id.btnSimpanTransaksi);
        listViewData = findViewById(R.id.listViewData);

        Button btnMenuPemasukan = findViewById(R.id.btnMenuPemasukan);
        Button btnMenuPengeluaran = findViewById(R.id.btnMenuPengeluaran);
        Button btnMenuDompet = findViewById(R.id.btnMenuDompet);
        Button btnTambahDompet = findViewById(R.id.btnTambahDompet);

        // 2. Isi data awal Dompet (Sumber Dana Default)
        mapDompet.put("Tunai (Cash)", 150000L);
        mapDompet.put("Rekening Bank", 500000L);
        mapDompet.put("E-Wallet", 100000L);

        // 3. Siapkan Spinner pilihan dompet
        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, listNamaDompet);
        spinnerDompet.setAdapter(spinnerAdapter);

        // 4. Perbarui tampilan awal
        perbaruiDataDompetDanSaldo();
        tampilkanMenuTransaksi(true);

        // 5. Aksi klik 3 tombol Menu Utama
        btnMenuPemasukan.setOnClickListener(v -> tampilkanMenuTransaksi(true));
        btnMenuPengeluaran.setOnClickListener(v -> tampilkanMenuTransaksi(false));
        btnMenuDompet.setOnClickListener(v -> tampilkanMenuDompet());

        // 6. Aksi tombol Simpan Transaksi (Pemasukan / Pengeluaran)
        btnSimpanTransaksi.setOnClickListener(v -> simpanTransaksi());

        // 7. Aksi tombol Tambah Dompet Baru
        btnTambahDompet.setOnClickListener(v -> tambahDompetBaru());

        // 8. Aksi ketuk item riwayat transaksi untuk membatalkan transaksi
        listViewData.setOnItemClickListener((parent, view, position, id) -> {
            if (!sedangDiMenuDompet && position >= 0 && position < listDataTransaksi.size()) {
                konfirmasiBatalkanTransaksi(position);
            }
        });
    }

    // Mengatur tampilan saat berpindah ke Menu Pemasukan atau Pengeluaran
    private void tampilkanMenuTransaksi(boolean pemasukan) {
        isModePemasukan = pemasukan;
        sedangDiMenuDompet = false;

        layoutTransaksi.setVisibility(View.VISIBLE);
        layoutDompet.setVisibility(View.GONE);

        if (isModePemasukan) {
            tvJudulForm.setText("Catat Pemasukan (+)");
            tvJudulForm.setTextColor(Color.parseColor("#2E7D32")); // Hijau
            btnSimpanTransaksi.setText("Simpan Pemasukan");
        } else {
            tvJudulForm.setText("Catat Pengeluaran (-)");
            tvJudulForm.setTextColor(Color.parseColor("#C62828")); // Merah
            btnSimpanTransaksi.setText("Simpan Pengeluaran");
        }

        tvJudulList.setText(R.string.label_riwayat_transaksi);
        listAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listRiwayatTransaksi);
        listViewData.setAdapter(listAdapter);
    }

    // Mengatur tampilan saat berpindah ke Menu Dompet (Sumber Dana)
    private void tampilkanMenuDompet() {
        sedangDiMenuDompet = true;
        layoutTransaksi.setVisibility(View.GONE);
        layoutDompet.setVisibility(View.VISIBLE);

        tvJudulList.setText("Daftar Sumber Dana & Saldo:");
        perbaruiDataDompetDanSaldo();
        listAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listTampilanDompet);
        listViewData.setAdapter(listAdapter);
    }

    // Logika mencatat Pemasukan atau Pengeluaran
    private void simpanTransaksi() {
        if (spinnerDompet.getSelectedItem() == null) {
            Toast.makeText(this, "Tambahkan dompet terlebih dahulu!", Toast.LENGTH_SHORT).show();
            return;
        }

        String dompetDipilih = spinnerDompet.getSelectedItem().toString();
        String strNominal = etNominal.getText().toString().trim();
        String keterangan = etKeterangan.getText().toString().trim();

        if (strNominal.isEmpty()) {
            etNominal.setError("Masukkan nominal!");
            return;
        }
        if (keterangan.isEmpty()) {
            keterangan = isModePemasukan ? "Pemasukan" : "Pengeluaran";
        }

        long nominal = Long.parseLong(strNominal);
        if (nominal <= 0) {
            etNominal.setError("Nominal harus lebih dari 0!");
            return;
        }

        long saldoSekarang = mapDompet.get(dompetDipilih);

        if (isModePemasukan) {
            // Tambah saldo dompet
            mapDompet.put(dompetDipilih, saldoSekarang + nominal);
            String catatan = "[+] " + formatRupiah(nominal) + " - " + keterangan + " (" + dompetDipilih + ")";
            listDataTransaksi.add(0, new Transaksi(true, nominal, keterangan, dompetDipilih));
            listRiwayatTransaksi.add(0, catatan); // Tambah ke urutan paling atas
            Toast.makeText(this, "Pemasukan berhasil dicatat!", Toast.LENGTH_SHORT).show();
        } else {
            // Cek kecukupan saldo sebelum dikurangi
            if (nominal > saldoSekarang) {
                Toast.makeText(this, "Saldo " + dompetDipilih + " tidak cukup!", Toast.LENGTH_LONG).show();
                return;
            }
            mapDompet.put(dompetDipilih, saldoSekarang - nominal);
            String catatan = "[-] " + formatRupiah(nominal) + " - " + keterangan + " (" + dompetDipilih + ")";
            listDataTransaksi.add(0, new Transaksi(false, nominal, keterangan, dompetDipilih));
            listRiwayatTransaksi.add(0, catatan);
            Toast.makeText(this, "Pengeluaran berhasil dicatat!", Toast.LENGTH_SHORT).show();
        }

        // Bersihkan input setelah disimpan
        etNominal.setText("");
        etKeterangan.setText("");

        perbaruiDataDompetDanSaldo();
        listAdapter.notifyDataSetChanged();
    }

    // Logika menambah sumber dana / dompet baru
    private void tambahDompetBaru() {
        String namaBaru = etNamaDompetBaru.getText().toString().trim();
        String strSaldoAwal = etSaldoAwal.getText().toString().trim();

        if (namaBaru.isEmpty()) {
            etNamaDompetBaru.setError("Nama dompet wajib diisi!");
            return;
        }
        if (mapDompet.containsKey(namaBaru)) {
            etNamaDompetBaru.setError("Dompet ini sudah ada!");
            return;
        }

        long saldoAwal = strSaldoAwal.isEmpty() ? 0 : Long.parseLong(strSaldoAwal);
        mapDompet.put(namaBaru, saldoAwal);

        etNamaDompetBaru.setText("");
        etSaldoAwal.setText("");

        perbaruiDataDompetDanSaldo();
        if (sedangDiMenuDompet && listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }

        Toast.makeText(this, "Dompet " + namaBaru + " ditambahkan!", Toast.LENGTH_SHORT).show();
    }

    // Menghitung ulang total seluruh dompet & menyegarkan isi Spinner
    private void perbaruiDataDompetDanSaldo() {
        long totalSemua = 0;
        listNamaDompet.clear();
        listTampilanDompet.clear();

        for (String nama : mapDompet.keySet()) {
            long saldo = mapDompet.get(nama);
            totalSemua += saldo;
            listNamaDompet.add(nama);
            listTampilanDompet.add(nama + " :  " + formatRupiah(saldo));
        }

        tvTotalSaldo.setText(formatRupiah(totalSemua));
        spinnerAdapter.notifyDataSetChanged();
    }

    // Menampilkan dialog konfirmasi sebelum membatalkan transaksi
    private void konfirmasiBatalkanTransaksi(int position) {
        String catatan = listRiwayatTransaksi.get(position);
        new AlertDialog.Builder(this)
                .setTitle("Batalkan Transaksi?")
                .setMessage(catatan + "\n\nSaldo dompet akan dikembalikan seperti semula.")
                .setPositiveButton("Ya, Batalkan", (dialog, which) -> batalkanTransaksi(position))
                .setNegativeButton("Tidak", null)
                .show();
    }

    // Membatalkan transaksi dan mengembalikan saldo dompet terkait
    private void batalkanTransaksi(int position) {
        if (position < 0 || position >= listDataTransaksi.size()) {
            return;
        }

        Transaksi trx = listDataTransaksi.get(position);
        Long saldoSekarang = mapDompet.get(trx.dompet);
        if (saldoSekarang == null) {
            Toast.makeText(this, "Dompet tidak ditemukan!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (trx.isPemasukan) {
            if (saldoSekarang < trx.nominal) {
                Toast.makeText(this, "Saldo " + trx.dompet + " tidak cukup untuk membatalkan pemasukan ini!", Toast.LENGTH_LONG).show();
                return;
            }
            mapDompet.put(trx.dompet, saldoSekarang - trx.nominal);
        } else {
            mapDompet.put(trx.dompet, saldoSekarang + trx.nominal);
        }

        listDataTransaksi.remove(position);
        listRiwayatTransaksi.remove(position);

        perbaruiDataDompetDanSaldo();
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }

        Toast.makeText(this, "Transaksi berhasil dibatalkan!", Toast.LENGTH_SHORT).show();
    }

    // Mengubah angka menjadi format Rupiah (contoh: Rp 150.000)
    private String formatRupiah(long angka) {
        Locale localeID = new Locale("id", "ID");
        NumberFormat format = NumberFormat.getCurrencyInstance(localeID);
        format.setMaximumFractionDigits(0);
        return format.format(angka);
    }

    private static class Transaksi {
        final boolean isPemasukan;
        final long nominal;
        final String keterangan;
        final String dompet;

        Transaksi(boolean isPemasukan, long nominal, String keterangan, String dompet) {
            this.isPemasukan = isPemasukan;
            this.nominal = nominal;
            this.keterangan = keterangan;
            this.dompet = dompet;
        }
    }
}
