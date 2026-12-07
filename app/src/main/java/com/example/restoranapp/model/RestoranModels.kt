package com.example.restoranapp.model

import com.google.gson.annotations.SerializedName

// --- MENU ---
data class MenuResponse(
    val data: List<MenuItem>
)

data class MenuItem(
    @SerializedName("kode_makanan") val kodeMakanan: String,
    @SerializedName("nama_makanan") val namaMakanan: String,
    @SerializedName("harga_rupiah") val hargaRupiah: Int
)

// --- BUAT PESANAN (POST) ---
data class BuatPesananRequest(
    @SerializedName("nomor_meja") val nomorMeja: Int,
    val items: List<ItemPesananRequest>
)

data class ItemPesananRequest(
    @SerializedName("kode_makanan") val kodeMakanan: String,
    @SerializedName("jumlah_porsi") val jumlahPorsi: Int
)

// --- DAFTAR PESANAN (GET pesanan.php) ---
data class DaftarPesananResponse(
    val data: List<PesananRingkas>,
    @SerializedName("sebelum_berikutnya") val sebelumBerikutnya: String?
)

data class PesananRingkas(
    val id: String,
    @SerializedName("nomor_meja") val nomorMeja: Int,
    val status: String,
    @SerializedName("dibuat_pada") val dibuatPada: String
)

// --- DETAIL PESANAN (GET pesanan.php?id=... / POST / PATCH) ---
data class DetailPesananResponse(
    val data: PesananDetail
)

data class PesananDetail(
    val id: String,
    @SerializedName("nomor_meja") val nomorMeja: Int,
    val status: String,
    @SerializedName("dibuat_pada") val dibuatPada: String,
    val items: List<DetailItemPesanan>,
    @SerializedName("total_rupiah") val totalRupiah: Int
)

data class DetailItemPesanan(
    @SerializedName("kode_makanan") val kodeMakanan: String,
    @SerializedName("nama_makanan") val namaMakanan: String,
    @SerializedName("harga_satuan_rupiah") val hargaSatuanRupiah: Int,
    @SerializedName("jumlah_porsi") val jumlahPorsi: Int,
    @SerializedName("subtotal_rupiah") val subtotalRupiah: Int
)

// --- UBAH STATUS (PATCH) ---
data class UpdateStatusRequest(
    val status: String
)

// --- ERROR RESPONSE ---
data class ApiErrorResponse(
    val pesan: String? = null,
    val message: String? = null
)