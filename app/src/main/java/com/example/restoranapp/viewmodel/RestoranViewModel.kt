package com.example.restoranapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restoranapp.model.*
import com.example.restoranapp.network.ApiClient
import com.example.restoranapp.network.AuthSession
import com.google.gson.Gson
import kotlinx.coroutines.launch
import retrofit2.Response
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

data class StatistikHarian(
    val tanggal: String,
    val totalPesanan: Int,
    val baru: Int,
    val diproses: Int,
    val selesai: Int,
    val dibatalkan: Int,
    val nilaiSelesaiRupiah: Int
)

class RestoranViewModel : ViewModel() {

    private val api = ApiClient.apiService
    private val gson = Gson()

    // --- STATE AUTENTIKASI ---
    var isAuthenticated by mutableStateOf(false)
        private set
    var isLoginLoading by mutableStateOf(false)
        private set
    var loginError by mutableStateOf<String?>(null)
        private set

    // --- STATE MENU ---
    var menuList by mutableStateOf<List<MenuItem>>(emptyList())
        private set
    var isMenuLoading by mutableStateOf(false)
        private set
    var menuError by mutableStateOf<String?>(null)
        private set

    // --- STATE BUAT PESANAN ---
    var nomorMejaInput by mutableStateOf("")
    val keranjangPorsi = mutableStateMapOf<String, Int>() // kode_makanan -> jumlah_porsi
    var currentIdempotencyKey by mutableStateOf(UUID.randomUUID().toString())
        private set
    var isSubmittingOrder by mutableStateOf(false)
        private set
    var orderSubmitMessage by mutableStateOf<String?>(null)
        private set
    var orderSubmitError by mutableStateOf<String?>(null)
        private set
    var lastCreatedOrder by mutableStateOf<PesananDetail?>(null)
        private set

    // --- STATE RIWAYAT & DETAIL PESANAN ---
    var daftarPesanan by mutableStateOf<List<PesananRingkas>>(emptyList())
        private set
    var sebelumBerikutnya by mutableStateOf<String?>(null)
        private set
    var isPesananLoading by mutableStateOf(false)
        private set
    var isLoadingMorePesanan by mutableStateOf(false)
        private set
    var pesananError by mutableStateOf<String?>(null)
        private set

    var selectedPesanan by mutableStateOf<PesananDetail?>(null)
        private set
    var isDetailLoading by mutableStateOf(false)
        private set
    var detailError by mutableStateOf<String?>(null)
        private set
    var isUpdatingStatus by mutableStateOf(false)
        private set

    // --- STATE STATISTIK HARIAN ---
    var tanggalStatistik by mutableStateOf(getTodayWib())
    var statistikHarian by mutableStateOf<StatistikHarian?>(null)
        private set
    var isStatistikLoading by mutableStateOf(false)
        private set
    var statistikError by mutableStateOf<String?>(null)
        private set

    private fun getTodayWib(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        return sdf.format(Date())
    }

    // --- PEMETAAN ERROR HTTP SESUAI PANDUAN ---
    private fun parseError(response: Response<*>, endpointInfo: String): String {
        val code = response.code()
        val rawBody = response.errorBody()?.string()
        val serverMsg = try {
            val parsed = gson.fromJson(rawBody, ApiErrorResponse::class.java)
            parsed?.pesan ?: parsed?.message
        } catch (_: Exception) {
            null
        }

        return when (code) {
            400 -> serverMsg ?: "Permintaan tidak valid (400). Periksa format input atau parameter."
            401 -> "Autentikasi gagal (401). Periksa kembali username dan kata sandi akun uji."
            404 -> serverMsg ?: "Data atau jalur API tidak ditemukan (404)."
            409 -> serverMsg ?: "Konflik status pesanan atau Idempotency-Key (409)."
            415 -> "Format konten harus application/json (415)."
            422 -> serverMsg ?: "Validasi data ditolak server (422)."
            500 -> "Gangguan pada server (500) saat mengakses $endpointInfo."
            else -> serverMsg ?: "Terjadi kesalahan HTTP $code."
        }
    }

    // --- 1. LOGIN & VERIFIKASI AKUN ---
    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            loginError = "Username dan kata sandi wajib diisi."
            return
        }
        viewModelScope.launch {
            isLoginLoading = true
            loginError = null
            AuthSession.setCredentials(username, password)
            try {
                val res = api.getMenu()
                if (res.isSuccessful) {
                    menuList = res.body()?.data ?: emptyList()
                    isAuthenticated = true
                    loadPesananAwal()
                } else {
                    AuthSession.clear()
                    loginError = parseError(res, "GET menu.php")
                }
            } catch (e: IOException) {
                AuthSession.clear()
                loginError = "Gagal terhubung ke server. Periksa koneksi internet Anda."
            } catch (e: Exception) {
                AuthSession.clear()
                loginError = "Kesalahan tak terduga: ${e.localizedMessage}"
            } finally {
                isLoginLoading = false
            }
        }
    }

    fun logout() {
        AuthSession.clear()
        isAuthenticated = false
        menuList = emptyList()
        daftarPesanan = emptyList()
        selectedPesanan = null
        statistikHarian = null
        keranjangPorsi.clear()
        nomorMejaInput = ""
    }

    // --- 2. MUAT MENU ---
    fun loadMenu() {
        viewModelScope.launch {
            isMenuLoading = true
            menuError = null
            try {
                val res = api.getMenu()
                if (res.isSuccessful) {
                    menuList = res.body()?.data ?: emptyList()
                } else {
                    menuError = parseError(res, "GET menu.php")
                }
            } catch (e: IOException) {
                menuError = "Koneksi terputus saat memuat menu. Ketuk Coba Lagi."
            } finally {
                isMenuLoading = false
            }
        }
    }

    // --- 3. KELOLA KERANJANG & KIRIM PESANAN BARU ---
    fun ubahPorsi(kodeMakanan: String, delta: Int) {
        val saatIni = keranjangPorsi[kodeMakanan] ?: 0
        val baru = (saatIni + delta).coerceIn(0, 999)
        if (baru == 0) {
            keranjangPorsi.remove(kodeMakanan)
        } else {
            keranjangPorsi[kodeMakanan] = baru
        }
        // Reset kunci idempotency jika isi pesanan diubah setelah transaksi sebelumnya selesai
        if (lastCreatedOrder != null) {
            lastCreatedOrder = null
            orderSubmitMessage = null
            currentIdempotencyKey = UUID.randomUUID().toString()
        }
    }

    fun setPorsiLangsung(kodeMakanan: String, porsi: Int) {
        if (porsi <= 0) {
            keranjangPorsi.remove(kodeMakanan)
        } else {
            keranjangPorsi[kodeMakanan] = porsi.coerceAtMost(999)
        }
    }

    fun resetFormPesananBaru() {
        nomorMejaInput = ""
        keranjangPorsi.clear()
        lastCreatedOrder = null
        orderSubmitMessage = null
        orderSubmitError = null
        currentIdempotencyKey = UUID.randomUUID().toString()
    }

    fun kirimPesanan(ulangDenganKunciSama: Boolean = false) {
        if (isSubmittingOrder) return // Cegah klik ganda

        val meja = nomorMejaInput.toIntOrNull()
        if (meja == null || meja !in 1..999) {
            orderSubmitError = "Nomor meja harus berupa bilangan bulat 1–999."
            return
        }

        val itemValid = keranjangPorsi.filterValues { it > 0 }
        if (itemValid.isEmpty() || itemValid.size > 50) {
            orderSubmitError = "Pilih 1 sampai 50 jenis makanan."
            return
        }
        if (itemValid.values.any { it !in 1..999 }) {
            orderSubmitError = "Jumlah porsi tiap makanan harus 1–999."
            return
        }

        val itemsPayload = itemValid.map { (kode, jumlah) ->
            ItemPesananRequest(kodeMakanan = kode, jumlahPorsi = jumlah)
        }

        viewModelScope.launch {
            isSubmittingOrder = true
            orderSubmitError = null
            try {
                val res = api.buatPesanan(
                    idempotencyKey = currentIdempotencyKey,
                    request = BuatPesananRequest(nomorMeja = meja, items = itemsPayload)
                )
                if (res.isSuccessful) {
                    val data = res.body()?.data
                    lastCreatedOrder = data
                    val statusHttp = res.code()
                    orderSubmitMessage = if (statusHttp == 201) {
                        "Pesanan baru berhasil dicatat (HTTP 201)!"
                    } else {
                        "Pesanan sudah tercatat sebelumnya dengan kunci yang sama (HTTP 200)."
                    }
                    loadPesananAwal()
                } else {
                    orderSubmitError = parseError(res, "POST pesanan.php")
                }
            } catch (e: IOException) {
                orderSubmitError = "Koneksi terputus saat mengirim pesanan. Tekan Kirim Ulang untuk memakai Idempotency-Key yang sama."
            } finally {
                isSubmittingOrder = false
            }
        }
    }

    // --- 4. DAFTAR PESANAN & PAGINATION ---
    fun loadPesananAwal() {
        viewModelScope.launch {
            isPesananLoading = true
            pesananError = null
            try {
                val res = api.getDaftarPesanan()
                if (res.isSuccessful) {
                    val body = res.body()
                    daftarPesanan = body?.data ?: emptyList()
                    sebelumBerikutnya = body?.sebelumBerikutnya
                } else {
                    pesananError = parseError(res, "GET pesanan.php")
                }
            } catch (e: IOException) {
                pesananError = "Koneksi gagal saat memuat riwayat pesanan."
            } finally {
                isPesananLoading = false
            }
        }
    }

    fun loadPesananBerikutnya() {
        val kursor = sebelumBerikutnya ?: return
        if (isLoadingMorePesanan) return

        viewModelScope.launch {
            isLoadingMorePesanan = true
            try {
                val res = api.getDaftarPesanan(sebelum = kursor)
                if (res.isSuccessful) {
                    val body = res.body()
                    val baru = body?.data ?: emptyList()
                    // Gabungkan tanpa ID ganda
                    val existingIds = daftarPesanan.map { it.id }.toSet()
                    val unik = baru.filter { it.id !in existingIds }
                    daftarPesanan = daftarPesanan + unik
                    sebelumBerikutnya = body?.sebelumBerikutnya
                } else {
                    pesananError = parseError(res, "GET pesanan.php?sebelum=$kursor")
                }
            } catch (e: IOException) {
                pesananError = "Gagal memuat halaman berikutnya. Periksa koneksi."
            } finally {
                isLoadingMorePesanan = false
            }
        }
    }

    // --- 5. DETAIL & UPDATE STATUS PESANAN ---
    fun bukaDetailPesanan(id: String) {
        viewModelScope.launch {
            isDetailLoading = true
            detailError = null
            selectedPesanan = null
            try {
                val res = api.getDetailPesanan(id)
                if (res.isSuccessful) {
                    selectedPesanan = res.body()?.data
                } else {
                    detailError = parseError(res, "GET pesanan.php?id=$id")
                }
            } catch (e: IOException) {
                detailError = "Gagal memuat detail pesanan."
            } finally {
                isDetailLoading = false
            }
        }
    }

    fun tutupDetailPesanan() {
        selectedPesanan = null
        detailError = null
    }

    fun ubahStatusPesanan(id: String, statusBaru: String) {
        if (isUpdatingStatus) return
        viewModelScope.launch {
            isUpdatingStatus = true
            detailError = null
            try {
                val res = api.updateStatusPesanan(id, UpdateStatusRequest(statusBaru))
                if (res.isSuccessful) {
                    val updated = res.body()?.data
                    selectedPesanan = updated
                    if (updated != null) {
                        daftarPesanan = daftarPesanan.map {
                            if (it.id == updated.id) it.copy(status = updated.status) else it
                        }
                    }
                } else {
                    detailError = parseError(res, "PATCH pesanan.php?id=$id")
                }
            } catch (e: IOException) {
                detailError = "Gagal mengubah status pesanan karena masalah jaringan."
            } finally {
                isUpdatingStatus = false
            }
        }
    }

    // --- 6. STATISTIK HARIAN (AMBIL SEMUA HALAMAN & HITUNG TOTAL SELESAI) ---
    fun hitungStatistikHarian() {
        val tgl = tanggalStatistik.trim()
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(tgl)) {
            statistikError = "Format tanggal harus YYYY-MM-DD (contoh: 2026-12-06)."
            return
        }

        viewModelScope.launch {
            isStatistikLoading = true
            statistikError = null
            try {
                val semuaPesananUnik = linkedMapOf<String, PesananRingkas>()
                var kursor: String? = null

                while (true) {
                    val res = api.getDaftarPesanan(
                        sebelum = kursor,
                        tanggalAwal = tgl,
                        tanggalAkhir = tgl
                    )
                    if (!res.isSuccessful) {
                        statistikError = parseError(res, "GET pesanan.php (Statistik)")
                        isStatistikLoading = false
                        return@launch
                    }
                    val body = res.body()
                    body?.data?.forEach { item ->
                        semuaPesananUnik[item.id] = item
                    }
                    kursor = body?.sebelumBerikutnya
                    if (kursor == null) break
                }

                var countBaru = 0
                var countDiproses = 0
                var countSelesai = 0
                var countDibatalkan = 0
                var totalNilaiSelesai = 0

                for (pesanan in semuaPesananUnik.values) {
                    when (pesanan.status) {
                        "baru" -> countBaru++
                        "diproses" -> countDiproses++
                        "selesai" -> {
                            countSelesai++
                            val detailRes = api.getDetailPesanan(pesanan.id)
                            if (detailRes.isSuccessful) {
                                totalNilaiSelesai += detailRes.body()?.data?.totalRupiah ?: 0
                            } else {
                                statistikError = parseError(detailRes, "GET pesanan.php?id=${pesanan.id}")
                                isStatistikLoading = false
                                return@launch
                            }
                        }
                        "dibatalkan" -> countDibatalkan++
                    }
                }

                statistikHarian = StatistikHarian(
                    tanggal = tgl,
                    totalPesanan = semuaPesananUnik.size,
                    baru = countBaru,
                    diproses = countDiproses,
                    selesai = countSelesai,
                    dibatalkan = countDibatalkan,
                    nilaiSelesaiRupiah = totalNilaiSelesai
                )
            } catch (e: IOException) {
                statistikError = "Koneksi terputus saat menghitung statistik. Coba lagi agar data tidak parsial."
            } finally {
                isStatistikLoading = false
            }
        }
    }
}