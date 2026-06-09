package com.example.rengame21.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.rengame21.data.PeminjamanWithDetails
import com.example.rengame21.data.Produk
import com.example.rengame21.ui.component.InputField
import com.example.rengame21.ui.theme.*
import com.example.rengame21.ui.viewmodel.AdminViewModel
import com.example.rengame21.ui.viewmodel.UiState
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val products by viewModel.products.collectAsState()
    val pendingLoans by viewModel.pendingLoans.collectAsState()
    val allLoans by viewModel.allLoans.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val actionState by viewModel.actionState.collectAsState()

    var showForm by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Produk?>(null) }
    
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Calculate stats
    val totalProductsCount = products.size
    val activeLoansCount = allLoans.count { it.peminjaman.status == "Disetujui" }
    val pendingLoansCount = allLoans.count { it.peminjaman.status == "Menunggu" }

    // Handle feedback from actions
    LaunchedEffect(actionState) {
        if (actionState is UiState.Success) {
            val msg = (actionState as UiState.Success<String>).data
            scope.launch {
                snackbarHostState.showSnackbar(msg)
            }
            showForm = false
            editingProduct = null
            viewModel.resetActionState()
        } else if (actionState is UiState.Error) {
            val msg = (actionState as UiState.Error).message
            scope.launch {
                snackbarHostState.showSnackbar(msg)
            }
            viewModel.resetActionState()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text("Dashboard Admin", fontWeight = FontWeight.ExtraBold)
                    }
                },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = "Keluar",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        },
        floatingActionButton = {
            if (selectedTab == 0 && !showForm) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingProduct = null
                        showForm = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Default.Add, contentDescription = "Add Product") },
                    text = { Text("Tambah Produk", fontWeight = FontWeight.Bold) }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tab Selector
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                indicator = { tabPositions ->
                    TabRowDefaults.Indicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Kelola Produk", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Category, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { 
                        BadgedBox(
                            badge = { 
                                if (pendingLoansCount > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                        Text(pendingLoansCount.toString(), color = Color.White)
                                    }
                                }
                            }
                        ) {
                            Text("Peminjaman", fontWeight = FontWeight.Bold)
                        }
                    },
                    icon = { Icon(Icons.Default.Assignment, contentDescription = null) }
                )
            }

            // Statistics summary bar at the top of the panel (Professional layout upgrade)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatsCard(
                    title = "Total Produk",
                    value = totalProductsCount.toString(),
                    icon = Icons.Default.Category,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatsCard(
                    title = "Sewa Aktif",
                    value = activeLoansCount.toString(),
                    icon = Icons.Default.CheckCircle,
                    color = Emerald600,
                    modifier = Modifier.weight(1f)
                )
                StatsCard(
                    title = "Menunggu",
                    value = pendingLoansCount.toString(),
                    icon = Icons.Default.PendingActions,
                    color = Color(0xFFEAB308), // Amber color
                    modifier = Modifier.weight(1f)
                )
            }

            Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                if (selectedTab == 0) {
                    ProductManagementTab(
                        products = products,
                        searchQuery = searchQuery,
                        onSearchChange = { viewModel.searchProducts(it) },
                        onEdit = { produk ->
                            editingProduct = produk
                            showForm = true
                        },
                        onDelete = { produk -> viewModel.deleteProduct(produk) }
                    )
                } else {
                    PeminjamanManagementTab(
                        pendingLoans = pendingLoans,
                        allLoans = allLoans,
                        onApprove = { id -> viewModel.approveLoan(id) },
                        onReject = { id -> viewModel.rejectLoan(id) }
                    )
                }

                // Show slide-up form for product editing / creation
                if (showForm) {
                    ProductFormOverlay(
                        product = editingProduct,
                        onDismiss = {
                            showForm = false
                            editingProduct = null
                        },
                        onSave = { nama, desc, cat, harga, stok, imgUri, link ->
                            viewModel.saveProduct(
                                id = editingProduct?.id ?: 0,
                                nama = nama,
                                deskripsi = desc,
                                kategori = cat,
                                harga = harga,
                                stok = stok,
                                gambarUri = imgUri,
                                linkAkses = link
                            )
                        }
                    )
                }
            }
        }
    }
}

// Professional Statistics Card Widget
@Composable
fun StatsCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// TAB 1: Product Management
@Composable
fun ProductManagementTab(
    products: List<Produk>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onEdit: (Produk) -> Unit,
    onDelete: (Produk) -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf<Produk?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search View
        TextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Cari produk berdasarkan nama atau kategori...", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )

        if (products.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isNotEmpty()) "Produk tidak ditemukan" else "Daftar produk masih kosong",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(products, key = { it.id }) { produk ->
                    ProductItemRow(
                        produk = produk,
                        onEdit = { onEdit(produk) },
                        onDelete = { showDeleteConfirm = produk }
                    )
                }
            }
        }
    }

    if (showDeleteConfirm != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            title = { Text("Hapus Produk?", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin menghapus produk '${showDeleteConfirm?.namaProduk}'? Tindakan ini tidak dapat dibatalkan.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm?.let { onDelete(it) }
                        showDeleteConfirm = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = null }) {
                    Text("Batal")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ProductItemRow(
    produk: Produk,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val localeID = Locale("in", "ID")
    val formatter = NumberFormat.getCurrencyInstance(localeID)
    formatter.maximumFractionDigits = 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Product Image
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (produk.gambarUri.isNotEmpty()) {
                    Image(
                        painter = rememberAsyncImagePainter(produk.gambarUri),
                        contentDescription = produk.namaProduk,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (produk.kategori == "game") Icons.Default.Gamepad else Icons.Default.Android,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .size(32.dp)
                            .align(Alignment.Center)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Details
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = produk.namaProduk,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    // Tag Category
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (produk.kategori == "game") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = produk.kategori.uppercase(),
                            color = if (produk.kategori == "game") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = "${formatter.format(produk.hargaSewa)} / minggu",
                    color = Emerald600,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 1.dp)
                )

                Text(
                    text = "Stok: ${produk.stok}",
                    color = if (produk.stok > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Action Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onEdit,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onDelete,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

// TAB 2: Peminjaman Management (Loan Confirmations)
@Composable
fun PeminjamanManagementTab(
    pendingLoans: List<PeminjamanWithDetails>,
    allLoans: List<PeminjamanWithDetails>,
    onApprove: (Int) -> Unit,
    onReject: (Int) -> Unit
) {
    var showAll by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (showAll) "Semua Riwayat Peminjaman" else "Pengajuan Menunggu Persetujuan",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { showAll = !showAll }) {
                Text(if (showAll) "Tampilkan Menunggu" else "Tampilkan Semua", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }

        val displayedList = if (showAll) allLoans else pendingLoans

        if (displayedList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (showAll) "Riwayat peminjaman kosong" else "Tidak ada pengajuan sewa baru",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayedList, key = { it.peminjaman.id }) { loan ->
                    LoanRequestItemCard(
                        loan = loan,
                        isPendingOnly = loan.peminjaman.status == "Menunggu",
                        onApprove = { onApprove(loan.peminjaman.id) },
                        onReject = { onReject(loan.peminjaman.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun LoanRequestItemCard(
    loan: PeminjamanWithDetails,
    isPendingOnly: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val localeID = Locale("in", "ID")
    val formatter = NumberFormat.getCurrencyInstance(localeID)
    formatter.maximumFractionDigits = 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Customer Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = loan.userName,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = loan.userEmail,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }

                // Status Badge
                val badgeColor = when (loan.peminjaman.status) {
                    "Menunggu" -> Color(0xFFEAB308) // Yellow
                    "Disetujui" -> Emerald600
                    "Ditolak" -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = loan.peminjaman.status,
                        color = badgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 10.dp))

            // Rent items
            Text(
                text = "Item Sewa:",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            var totalPrice = 0L
            loan.details.forEach { detail ->
                totalPrice += detail.hargaSewa * detail.qty
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${detail.namaProduk} (${detail.kategori.uppercase()})",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${detail.qty} x ${formatter.format(detail.hargaSewa)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 10.dp))

            // Total Price Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Total Sewa", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                Text(
                    text = formatter.format(totalPrice),
                    color = Emerald600,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Loan Date Detail (if approved)
            if (loan.peminjaman.status == "Disetujui") {
                Spacer(modifier = Modifier.height(8.dp))
                val datePinjam = java.util.Date(loan.peminjaman.tanggalPinjam)
                val dateKembali = java.util.Date(loan.peminjaman.tanggalKembali)
                val dateFormat = android.text.format.DateFormat.getMediumDateFormat(LocalContext.current)
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(6.dp)
                ) {
                    Text(
                        text = "Masa Sewa: ${dateFormat.format(datePinjam)} s/d ${dateFormat.format(dateKembali)}",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Pending Actions
            if (isPendingOnly) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onReject,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tolak", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600, contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Setujui", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// Sub-composable overlay form for creation & modifications
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormOverlay(
    product: Produk?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Int, String, String) -> Unit
) {
    var name by remember { mutableStateOf(product?.namaProduk ?: "") }
    var desc by remember { mutableStateOf(product?.deskripsi ?: "") }
    var category by remember { mutableStateOf(product?.kategori ?: "game") }
    var priceStr by remember { mutableStateOf(product?.hargaSewa?.toString() ?: "") }
    var stockStr by remember { mutableStateOf(product?.stok?.toString() ?: "") }
    var imageUri by remember { mutableStateOf(product?.gambarUri ?: "") }
    var linkAkses by remember { mutableStateOf(product?.linkAkses ?: "") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var stockError by remember { mutableStateOf<String?>(null) }
    var linkError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Activity launcher for choosing an image from gallery
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            imageUri = it.toString()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(0.6f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .clickable(enabled = false) {}, // prevent closing click
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                // Header of the sheet
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (product == null) "Tambah Produk Baru" else "Ubah Produk",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 10.dp))

                // Form body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                ) {
                    // Category Selection
                    Text(
                        text = "Kategori Produk",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { category = "game" }
                        ) {
                            RadioButton(
                                selected = category == "game",
                                onClick = { category = "game" },
                                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                            )
                            Text("Aplikasi Game", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { category = "android" }
                        ) {
                            RadioButton(
                                selected = category == "android",
                                onClick = { category = "android" },
                                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                            )
                            Text("Aplikasi Android", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    InputField(
                        value = name,
                        onValueChange = { name = it; nameError = null },
                        label = "Nama Produk",
                        placeholder = "Masukkan nama produk/game",
                        error = nameError
                    )

                    InputField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = "Deskripsi Produk",
                        placeholder = "Masukkan deskripsi singkat produk"
                    )

                    Row(modifier = Modifier.fillMaxWidth()) {
                        InputField(
                            value = priceStr,
                            onValueChange = { priceStr = it; priceError = null },
                            label = "Harga Sewa (Rp/Minggu)",
                            placeholder = "25000",
                            error = priceError,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        InputField(
                            value = stockStr,
                            onValueChange = { stockStr = it; stockError = null },
                            label = "Stok Tersedia",
                            placeholder = "5",
                            error = stockError,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    InputField(
                        value = linkAkses,
                        onValueChange = { linkAkses = it; linkError = null },
                        label = "Link Akses Unduhan",
                        placeholder = "https://github.com/itchio/game-url",
                        error = linkError,
                        keyboardType = KeyboardType.Uri
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Image picker section
                    Text(
                        text = "Media Gambar",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            .padding(8.dp)
                    ) {
                        // Image Preview box
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (imageUri.isNotEmpty()) {
                                Image(
                                    painter = rememberAsyncImagePainter(imageUri),
                                    contentDescription = "Preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Button(
                                onClick = { galleryLauncher.launch("image/*") },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Pilih Foto Galeri", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            if (imageUri.isNotEmpty()) {
                                TextButton(
                                    onClick = { imageUri = "" },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Hapus Foto", fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                    ) {
                        Text("Batal")
                    }

                    Button(
                        onClick = {
                            var isValid = true

                            if (name.isBlank()) {
                                nameError = "Nama produk wajib diisi"
                                isValid = false
                            }

                            val hargaVal = priceStr.toIntOrNull()
                            if (hargaVal == null || hargaVal <= 0) {
                                priceError = "Harga sewa harus berupa angka positif"
                                isValid = false
                            }

                            val stokVal = stockStr.toIntOrNull()
                            if (stokVal == null || stokVal < 0) {
                                stockError = "Stok harus berupa angka positif/0"
                                isValid = false
                            }

                            if (linkAkses.isBlank() || (!linkAkses.startsWith("http://") && !linkAkses.startsWith("https://"))) {
                                linkError = "Link akses harus diisi dengan format URL valid"
                                isValid = false
                            }

                            if (isValid) {
                                onSave(name.trim(), desc.trim(), category, hargaVal!!, stokVal!!, imageUri, linkAkses.trim())
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) {
                        Text("Simpan Produk", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
