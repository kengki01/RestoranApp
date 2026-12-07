package com.example.restoranapp.ui.theme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restoranapp.model.MenuItem
import com.example.restoranapp.model.PesananDetail
import com.example.restoranapp.model.PesananRingkas
import com.example.restoranapp.viewmodel.RestoranViewModel
import java.text.NumberFormat
import java.util.Locale

fun formatRupiah(nominal: Int): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
    formatter.maximumFractionDigits = 0
    return formatter.format(nominal)
}

@Composable
fun RestoranAppRoot(vm: RestoranViewModel = viewModel()) {
    if (!vm.isAuthenticated) {
        LoginScreen(vm = vm)
    } else {
        val detail = vm.selectedPesanan
        if (detail != null || vm.isDetailLoading || vm.detailError != null) {
            DetailPesananScreen(
                detail = detail,
                isLoading = vm.isDetailLoading,
                error = vm.detailError,
                isUpdating = vm.isUpdatingStatus,
                onBack = { vm.tutupDetailPesanan() },
                onUpdateStatus = { id, statusBaru -> vm.ubahStatusPesanan(id, statusBaru) }
            )
        } else {
            MainScaffold(vm = vm)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(vm: RestoranViewModel) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Masuk Akun Pelayan") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Aplikasi Pemesanan Restoran",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Masukan akun ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Kata Sandi") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (vm.loginError != null) {
                Text(
                    text = vm.loginError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Button(
                onClick = { vm.login(username, password) },
                enabled = !vm.isLoginLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (vm.isLoginLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Masuk & Muat Menu")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(vm: RestoranViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val titles = listOf("Daftar Menu", "Pesanan Baru", "Riwayat Pesanan", "Statistik Harian")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titles[selectedTab]) },
                actions = {
                    IconButton(onClick = { vm.logout() }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Keluar")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.RestaurantMenu, contentDescription = null) },
                    label = { Text("Menu") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        BadgedBox(badge = {
                            if (vm.keranjangPorsi.isNotEmpty()) {
                                Badge { Text("${vm.keranjangPorsi.size}") }
                            }
                        }) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null)
                        }
                    },
                    label = { Text("Pesan") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = {
                        selectedTab = 2
                        if (vm.daftarPesanan.isEmpty()) vm.loadPesananAwal()
                    },
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text("Riwayat") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                    label = { Text("Statistik") }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> MenuTab(vm)
                1 -> BuatPesananTab(vm)
                2 -> RiwayatPesananTab(vm)
                3 -> StatistikHarianTab(vm)
            }
        }
    }
}

@Composable
fun MenuTab(vm: RestoranViewModel) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Makanan Aktif (${vm.menuList.size})", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { vm.loadMenu() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Muat Ulang")
            }
        }

        if (vm.isMenuLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (vm.menuError != null) {
            ErrorRetryCard(message = vm.menuError!!, onRetry = { vm.loadMenu() })
        } else if (vm.menuList.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada makanan aktif yang tersedia.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.menuList, key = { it.kodeMakanan }) { item ->
                    MenuCard(
                        item = item,
                        porsiDipilih = vm.keranjangPorsi[item.kodeMakanan] ?: 0,
                        onTambah = { vm.ubahPorsi(item.kodeMakanan, 1) },
                        onKurang = { vm.ubahPorsi(item.kodeMakanan, -1) }
                    )
                }
            }
        }
    }
}

@Composable
fun MenuCard(
    item: MenuItem,
    porsiDipilih: Int,
    onTambah: () -> Unit,
    onKurang: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "[${item.kodeMakanan}] ${item.namaMakanan}",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = formatRupiah(item.hargaRupiah),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (porsiDipilih > 0) {
                    IconButton(onClick = onKurang) {
                        Icon(Icons.Default.Remove, contentDescription = "Kurangi")
                    }
                    Text("$porsiDipilih", fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onTambah) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah")
                }
            }
        }
    }
}

@Composable
fun BuatPesananTab(vm: RestoranViewModel) {
    val itemKeranjang = vm.keranjangPorsi.mapNotNull { (kode, qty) ->
        val menu = vm.menuList.find { it.kodeMakanan == kode }
        if (menu != null) Triple(menu, qty, menu.hargaRupiah * qty) else null
    }
    val estimasiTotal = itemKeranjang.sumOf { it.third }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = vm.nomorMejaInput,
                onValueChange = { vm.nomorMejaInput = it.filter { c -> c.isDigit() } },
                label = { Text("Nomor Meja (1 - 999)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text(
                text = "Idempotency-Key: ${vm.currentIdempotencyKey}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (itemKeranjang.isEmpty()) {
            item {
                Text(
                    "Keranjang kosong. Pilih makanan dari tab Menu terlebih dahulu.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(itemKeranjang, key = { it.first.kodeMakanan }) { (menu, qty, subtotal) ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${menu.namaMakanan} (${menu.kodeMakanan})", fontWeight = FontWeight.SemiBold)
                            Text("${formatRupiah(menu.hargaRupiah)} x $qty = ${formatRupiah(subtotal)}")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { vm.ubahPorsi(menu.kodeMakanan, -1) }) {
                                Icon(Icons.Default.Remove, contentDescription = "Kurangi")
                            }
                            Text("$qty", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { vm.ubahPorsi(menu.kodeMakanan, 1) }) {
                                Icon(Icons.Default.Add, contentDescription = "Tambah")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Estimasi Total: ${formatRupiah(estimasiTotal)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (vm.orderSubmitError != null) {
            item {
                Text(vm.orderSubmitError!!, color = MaterialTheme.colorScheme.error)
            }
        }

        if (vm.orderSubmitMessage != null && vm.lastCreatedOrder != null) {
            item {
                val created = vm.lastCreatedOrder!!
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(vm.orderSubmitMessage!!, fontWeight = FontWeight.Bold)
                        Text("ID Pesanan: #${created.id}")
                        Text("Status: ${created.status}")
                        Text("Total Server: ${formatRupiah(created.totalRupiah)}")
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { vm.kirimPesanan() },
                    enabled = !vm.isSubmittingOrder,
                    modifier = Modifier.weight(1f)
                ) {
                    if (vm.isSubmittingOrder) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (vm.lastCreatedOrder != null) "Kirim Ulang (Kunci Sama)" else "Kirim Pesanan")
                }

                if (vm.lastCreatedOrder != null || vm.keranjangPorsi.isNotEmpty()) {
                    OutlinedButton(onClick = { vm.resetFormPesananBaru() }) {
                        Text("Transaksi Baru")
                    }
                }
            }
        }
    }
}

@Composable
fun RiwayatPesananTab(vm: RestoranViewModel) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Daftar Pesanan (${vm.daftarPesanan.size})", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { vm.loadPesananAwal() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Segarkan")
            }
        }

        if (vm.pesananError != null) {
            ErrorRetryCard(message = vm.pesananError!!, onRetry = { vm.loadPesananAwal() })
            Spacer(Modifier.height(8.dp))
        }

        if (vm.isPesananLoading && vm.daftarPesanan.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (vm.daftarPesanan.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada riwayat pesanan.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.daftarPesanan, key = { it.id }) { pesanan ->
                    PesananRingkasCard(pesanan = pesanan, onClick = { vm.bukaDetailPesanan(pesanan.id) })
                }

                if (vm.sebelumBerikutnya != null) {
                    item {
                        Button(
                            onClick = { vm.loadPesananBerikutnya() },
                            enabled = !vm.isLoadingMorePesanan,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (vm.isLoadingMorePesanan) "Memuat..." else "Muat Halaman Berikutnya")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PesananRingkasCard(pesanan: PesananRingkas, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Pesanan #${pesanan.id} • Meja ${pesanan.nomorMeja}", fontWeight = FontWeight.Bold)
                Text(
                    text = "Dibuat: ${pesanan.dibuatPada}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusChip(status = pesanan.status)
        }
    }
}

@Composable
fun StatusChip(status: String) {
    val bgColor = when (status) {
        "baru" -> Color(0xFFE3F2FD)
        "diproses" -> Color(0xFFFFF3E0)
        "selesai" -> Color(0xFFE8F5E9)
        "dibatalkan" -> Color(0xFFFFEBEE)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = when (status) {
        "baru" -> Color(0xFF1565C0)
        "diproses" -> Color(0xFFEF6C00)
        "selesai" -> Color(0xFF2E7D32)
        "dibatalkan" -> Color(0xFFC62828)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = bgColor, shape = MaterialTheme.shapes.small) {
        Text(
            text = status.uppercase(),
            color = textColor,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailPesananScreen(
    detail: PesananDetail?,
    isLoading: Boolean,
    error: String?,
    isUpdating: Boolean,
    onBack: () -> Unit,
    onUpdateStatus: (String, String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Pesanan ${detail?.let { "#${it.id}" } ?: ""}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            when {
                isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                error != null && detail == null -> Text(error, color = MaterialTheme.colorScheme.error)
                detail != null -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Meja ${detail.nomorMeja}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                StatusChip(detail.status)
                            }
                            Text("Waktu (UTC): ${detail.dibuatPada}", style = MaterialTheme.typography.bodySmall)
                        }

                        items(detail.items) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${item.namaMakanan} (${item.kodeMakanan})", fontWeight = FontWeight.SemiBold)
                                        Text("${formatRupiah(item.hargaSatuanRupiah)} x ${item.jumlahPorsi} porsi")
                                    }
                                    Text(formatRupiah(item.subtotalRupiah), fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        item {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Keseluruhan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(formatRupiah(detail.totalRupiah), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        if (error != null) {
                            item {
                                Text(error, color = MaterialTheme.colorScheme.error)
                            }
                        }

                        item {
                            when (detail.status) {
                                "baru" -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { onUpdateStatus(detail.id, "diproses") },
                                            enabled = !isUpdating,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Proses Pesanan")
                                        }
                                        OutlinedButton(
                                            onClick = { onUpdateStatus(detail.id, "dibatalkan") },
                                            enabled = !isUpdating,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Batalkan")
                                        }
                                    }
                                }
                                "diproses" -> {
                                    Button(
                                        onClick = { onUpdateStatus(detail.id, "selesai") },
                                        enabled = !isUpdating,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Tandai Selesai")
                                    }
                                }
                                else -> {
                                    Text(
                                        "Pesanan sudah berstatus ${detail.status}. Tidak ada tindakan lanjutan.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatistikHarianTab(vm: RestoranViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Laporan Harian (Zona WIB)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = vm.tanggalStatistik,
                onValueChange = { vm.tanggalStatistik = it },
                label = { Text("Tanggal (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { vm.hitungStatistikHarian() },
                enabled = !vm.isStatistikLoading
            ) {
                Text("Tampilkan")
            }
        }

        if (vm.isStatistikLoading) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (vm.statistikError != null) {
            ErrorRetryCard(message = vm.statistikError!!, onRetry = { vm.hitungStatistikHarian() })
        } else if (vm.statistikHarian != null) {
            val stat = vm.statistikHarian!!
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tanggal: ${stat.tanggal}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    HorizontalDivider()
                    Text("Total Pesanan: ${stat.totalPesanan}")
                    Text("• Baru: ${stat.baru}")
                    Text("• Diproses: ${stat.diproses}")
                    Text("• Selesai: ${stat.selesai}")
                    Text("• Dibatalkan: ${stat.dibatalkan}")
                    HorizontalDivider()
                    Text(
                        text = "Nilai Pesanan Selesai: ${formatRupiah(stat.nilaiSelesaiRupiah)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun ErrorRetryCard(message: String, onRetry: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onRetry) {
                Text("Coba Lagi")
            }
        }
    }
}