package com.example.restoranapp.network

import com.example.restoranapp.model.BuatPesananRequest
import com.example.restoranapp.model.DaftarPesananResponse
import com.example.restoranapp.model.DetailPesananResponse
import com.example.restoranapp.model.MenuResponse
import com.example.restoranapp.model.UpdateStatusRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface RestoranApiService {

    @GET("menu.php")
    suspend fun getMenu(): Response<MenuResponse>

    @Headers("Content-Type: application/json")
    @POST("pesanan.php")
    suspend fun buatPesanan(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: BuatPesananRequest
    ): Response<DetailPesananResponse>

    @GET("pesanan.php")
    suspend fun getDaftarPesanan(
        @Query("sebelum") sebelum: String? = null,
        @Query("tanggal_awal") tanggalAwal: String? = null,
        @Query("tanggal_akhir") tanggalAkhir: String? = null
    ): Response<DaftarPesananResponse>

    @GET("pesanan.php")
    suspend fun getDetailPesanan(
        @Query("id") id: String
    ): Response<DetailPesananResponse>

    @Headers("Content-Type: application/json")
    @PATCH("pesanan.php")
    suspend fun updateStatusPesanan(
        @Query("id") id: String,
        @Body request: UpdateStatusRequest
    ): Response<DetailPesananResponse>
}