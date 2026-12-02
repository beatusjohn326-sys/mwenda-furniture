package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.MigrationResult
import com.example.data.firestore.AppDistributionConfig
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.ChatConversation
import com.example.model.ChatMessage
import com.example.model.Furniture
import com.example.model.FurnitureOrder
import com.example.model.OrderStatus
import com.example.model.Promotion
import com.example.model.SalesReportSummary
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary
import com.example.util.ShareHelper
import kotlinx.coroutines.launch

@Composable
fun AdminScreen(
    userRole: UserRole,
    userProfile: UserProfile?,
    isAuthBusy: Boolean,
    authError: String?,
    products: List<Furniture>,
    orders: List<FurnitureOrder>,
    promotions: List<Promotion>,
    customers: List<UserProfile>,
    salesReport: SalesReportSummary,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onBackToShop: () -> Unit,
    onAddProduct: (
        name: String,
        category: String,
        price: Long,
        description: String,
        woodType: String,
        dimensions: String,
        iconEmoji: String,
        imageUri: Uri?,
        stockQuantity: Int,
        originalPrice: Long,
        isFeatured: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onUpdateProduct: (
        id: Long,
        name: String,
        category: String,
        price: Long,
        description: String,
        woodType: String,
        dimensions: String,
        iconEmoji: String,
        newImageUri: Uri?,
        keepExistingImage: Boolean,
        stockQuantity: Int,
        originalPrice: Long,
        isFeatured: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onDeleteProduct: (Long) -> Unit,
    onResetDefaults: () -> Unit,
    onUpdateOrderStatus: (
        orderId: String,
        newStatus: OrderStatus,
        statusNotes: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onCreatePromotion: (
        titleSw: String,
        titleEn: String,
        subtitleSw: String,
        subtitleEn: String,
        badgeText: String,
        discountPercent: Int,
        targetCategory: String,
        accentColorKey: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onTogglePromotionActive: (String, Boolean) -> Unit,
    onDeletePromotion: (String) -> Unit,
    onSetCustomerActive: (String, Boolean) -> Unit,
    onPublishAnnouncement: (
        title: String,
        message: String,
        targetProductId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onSyncAllToFirestore: (
        onSuccess: (MigrationResult) -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    appDistributionConfig: AppDistributionConfig,
    onUpdateAppDistributionConfig: (
        downloadUrl: String,
        playStoreUrl: String,
        latestVersionCode: Long,
        latestVersionName: String,
        releaseNotes: String,
        isApkAvailable: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    chatConversations: List<ChatConversation> = emptyList(),
    selectedConversationId: String? = null,
    activeChatMessages: List<ChatMessage> = emptyList(),
    initialTab: Int = 0,
    onSelectConversation: (String?) -> Unit = {},
    onSendChatReply: (
        customerId: String,
        customerName: String,
        text: String,
        imageUri: Uri?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    onMarkChatRead: (String) -> Unit = {},
    onToggleConversationArchived: (String, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    when (userRole) {
        UserRole.ADMIN -> {
            AdminDashboardScreen(
                products = products,
                orders = orders,
                promotions = promotions,
                customers = customers,
                salesReport = salesReport,
                userEmail = userProfile?.email ?: "Mwenda Admin",
                userName = userProfile?.displayName ?: "Fundi Mwenda",
                onLogout = onSignOut,
                onAddProduct = onAddProduct,
                onUpdateProduct = onUpdateProduct,
                onDeleteProduct = onDeleteProduct,
                onResetDefaults = onResetDefaults,
                onUpdateOrderStatus = onUpdateOrderStatus,
                onCreatePromotion = onCreatePromotion,
                onTogglePromotionActive = onTogglePromotionActive,
                onDeletePromotion = onDeletePromotion,
                onSetCustomerActive = onSetCustomerActive,
                onPublishAnnouncement = onPublishAnnouncement,
                appDistributionConfig = appDistributionConfig,
                onUpdateAppDistributionConfig = onUpdateAppDistributionConfig,
                onSyncAllToFirestore = onSyncAllToFirestore,
                chatConversations = chatConversations,
                selectedConversationId = selectedConversationId,
                activeChatMessages = activeChatMessages,
                initialTab = initialTab,
                onSelectConversation = onSelectConversation,
                onSendChatReply = onSendChatReply,
                onMarkChatRead = onMarkChatRead,
                onToggleConversationArchived = onToggleConversationArchived,
                modifier = modifier
            )
        }

        UserRole.CUSTOMER -> {
            AdminAccessDeniedScreen(
                userEmail = userProfile?.email.orEmpty(),
                onSignOutAndSwitch = onSignOut,
                onBackToShop = onBackToShop,
                modifier = modifier
            )
        }

        UserRole.GUEST -> {
            AdminLoginScreen(
                isAuthBusy = isAuthBusy,
                authError = authError,
                onSignInWithGoogle = onSignInWithGoogle,
                onBackToShop = onBackToShop,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun AdminAccessDeniedScreen(
    userEmail: String,
    onSignOutAndSwitch: () -> Unit,
    onBackToShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("admin_access_denied_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.errorContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = strings.adminProtectedTitle,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = WoodBrownPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        if (userEmail.isNotBlank()) {
            Text(
                text = userEmail,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
        }
        Text(
            text = strings.adminSignedInAsCustomerError,
            fontSize = 13.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onBackToShop,
            colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(strings.browseFurnitureBtn, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onSignOutAndSwitch,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(strings.signOutBtn)
        }
    }
}

@Composable
fun AdminLoginScreen(
    isAuthBusy: Boolean,
    authError: String?,
    onSignInWithGoogle: () -> Unit,
    onBackToShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .testTag("admin_login_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(WoodBrownPrimary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.AdminPanelSettings,
                contentDescription = null,
                tint = ArtisanGold,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = strings.adminProtectedTitle,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = WoodBrownPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = strings.adminProtectedDesc,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (!authError.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = authError,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onSignInWithGoogle,
            enabled = !isAuthBusy,
            colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("admin_google_signin_btn")
        ) {
            if (isAuthBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(strings.signingInProgress, color = Color.White)
            } else {
                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = ArtisanGold)
                Spacer(Modifier.width(10.dp))
                Text(strings.signInWithGoogleBtn, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Spacer(Modifier.height(12.dp))

        TextButton(onClick = onBackToShop) {
            Text(strings.browseFurnitureBtn)
        }
    }
}

@Composable
fun AdminDashboardScreen(
    products: List<Furniture>,
    orders: List<FurnitureOrder>,
    promotions: List<Promotion>,
    customers: List<UserProfile>,
    salesReport: SalesReportSummary,
    userEmail: String,
    userName: String,
    onLogout: () -> Unit,
    onAddProduct: (
        name: String,
        category: String,
        price: Long,
        description: String,
        woodType: String,
        dimensions: String,
        iconEmoji: String,
        imageUri: Uri?,
        stockQuantity: Int,
        originalPrice: Long,
        isFeatured: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onUpdateProduct: (
        id: Long,
        name: String,
        category: String,
        price: Long,
        description: String,
        woodType: String,
        dimensions: String,
        iconEmoji: String,
        newImageUri: Uri?,
        keepExistingImage: Boolean,
        stockQuantity: Int,
        originalPrice: Long,
        isFeatured: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onDeleteProduct: (Long) -> Unit,
    onResetDefaults: () -> Unit,
    onUpdateOrderStatus: (
        orderId: String,
        newStatus: OrderStatus,
        statusNotes: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onCreatePromotion: (
        titleSw: String,
        titleEn: String,
        subtitleSw: String,
        subtitleEn: String,
        badgeText: String,
        discountPercent: Int,
        targetCategory: String,
        accentColorKey: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onTogglePromotionActive: (String, Boolean) -> Unit,
    onDeletePromotion: (String) -> Unit,
    onSetCustomerActive: (String, Boolean) -> Unit,
    onPublishAnnouncement: (
        title: String,
        message: String,
        targetProductId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    appDistributionConfig: AppDistributionConfig = AppDistributionConfig(),
    onUpdateAppDistributionConfig: (
        downloadUrl: String,
        playStoreUrl: String,
        latestVersionCode: Long,
        latestVersionName: String,
        releaseNotes: String,
        isApkAvailable: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSyncAllToFirestore: (
        onSuccess: (MigrationResult) -> Unit,
        onError: (String) -> Unit
    ) -> Unit = { _, _ -> },
    chatConversations: List<ChatConversation> = emptyList(),
    selectedConversationId: String? = null,
    activeChatMessages: List<ChatMessage> = emptyList(),
    initialTab: Int = 0,
    onSelectConversation: (String?) -> Unit = {},
    onSendChatReply: (
        customerId: String,
        customerName: String,
        text: String,
        imageUri: Uri?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    onMarkChatRead: (String) -> Unit = {},
    onToggleConversationArchived: (String, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 8)) }
    LaunchedEffect(initialTab) {
        if (initialTab > 0) {
            selectedTab = initialTab.coerceIn(0, 8)
        }
    }
    var productToDelete by remember { mutableStateOf<Furniture?>(null) }
    var productToEdit by remember { mutableStateOf<Furniture?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var isSyncingCloud by remember { mutableStateOf(false) }
    var cloudSyncStatus by remember { mutableStateOf<String?>(null) }
    val totalUnreadMessages = remember(chatConversations) {
        chatConversations.sumOf { it.unreadByAdminCount }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_dashboard_screen")
    ) {
        // Admin Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.adminTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = WoodBrownPrimary
                )
                Text(
                    text = "$userName ($userEmail)",
                    fontSize = 12.sp,
                    color = ArtisanGold,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                Text(
                    text = "Room DB & Firestore Sync: ${products.size} • ${orders.size} ${strings.navOrders}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.signOutBtn, fontSize = 12.sp)
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 8.dp
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(strings.adminTabOverview) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("${strings.adminTabOrders} (${orders.size})") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                modifier = Modifier.testTag("admin_tab_messages"),
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(strings.adminTabMessages)
                        if (totalUnreadMessages > 0) {
                            Badge(containerColor = Color(0xFFD32F2F)) {
                                Text(totalUnreadMessages.toString(), color = Color.White, fontSize = 10.sp)
                            }
                        }
                    }
                }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text(strings.adminTabAddProduct) }
            )
            Tab(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                text = { Text("${strings.adminTabCatalog} (${products.size})") }
            )
            Tab(
                selected = selectedTab == 5,
                onClick = { selectedTab = 5 },
                text = { Text(strings.adminTabPromotions) }
            )
            Tab(
                selected = selectedTab == 6,
                onClick = { selectedTab = 6 },
                text = { Text("${strings.adminTabCustomers} (${customers.size})") }
            )
            Tab(
                selected = selectedTab == 7,
                onClick = { selectedTab = 7 },
                text = { Text(strings.adminTabAnnouncements) }
            )
            Tab(
                selected = selectedTab == 8,
                onClick = { selectedTab = 8 },
                text = { Text(strings.adminTabDistribution) }
            )
        }

        when (selectedTab) {
            0 -> AdminOverviewReportsSection(
                report = salesReport,
                orders = orders,
                products = products
            )
            1 -> AdminOrdersManagementSection(
                orders = orders,
                onUpdateOrderStatus = onUpdateOrderStatus
            )
            2 -> AdminMessagesSection(
                conversations = chatConversations,
                selectedConversationId = selectedConversationId,
                activeMessages = activeChatMessages,
                orders = orders,
                onSelectConversation = onSelectConversation,
                onSendReply = onSendChatReply,
                onMarkRead = onMarkChatRead,
                onToggleArchive = onToggleConversationArchived
            )
            3 -> AddFurnitureForm(
                onSave = { name, cat, price, desc, wood, dims, emoji, uri, stock, origPrice, featured, onSuccess, onError ->
                    onAddProduct(
                        name, cat, price, desc, wood, dims, emoji, uri, stock, origPrice, featured,
                        {
                            onSuccess()
                            selectedTab = 4
                        },
                        onError
                    )
                }
            )
            4 -> ManageCatalogList(
                products = products,
                isSyncing = isSyncingCloud,
                syncStatus = cloudSyncStatus,
                onEditClick = { productToEdit = it },
                onDeleteClick = { productToDelete = it },
                onResetClick = { showResetDialog = true },
                onSyncAllClick = {
                    isSyncingCloud = true
                    cloudSyncStatus = null
                    onSyncAllToFirestore(
                        { result ->
                            isSyncingCloud = false
                            val failureMsg = if (result.failureCount > 0) " (Makosa: ${result.failureCount})" else ""
                            cloudSyncStatus = "Hongera! Bidhaa ${result.totalProcessed} (picha zote ${result.imagesUploaded}) zimesawazishwa kikamilifu na Cloud Firestore kwa wateja wote!$failureMsg"
                        },
                        { err ->
                            isSyncingCloud = false
                            cloudSyncStatus = "Kosa la kusawazisha: $err"
                        }
                    )
                }
            )
            5 -> AdminPromotionsSection(
                promotions = promotions,
                onCreatePromotion = onCreatePromotion,
                onToggleActive = onTogglePromotionActive,
                onDeletePromotion = onDeletePromotion
            )
            6 -> AdminCustomersSection(
                customers = customers,
                orders = orders,
                onToggleActive = onSetCustomerActive
            )
            7 -> PublishAnnouncementForm(
                products = products,
                onPublish = onPublishAnnouncement
            )
            8 -> AppDistributionAdminSection(
                config = appDistributionConfig,
                onSaveConfig = onUpdateAppDistributionConfig
            )
        }
    }

    if (productToEdit != null) {
        EditFurnitureDialog(
            product = productToEdit!!,
            onDismiss = { productToEdit = null },
            onSave = { name, cat, price, desc, wood, dims, emoji, newUri, keepOld, stock, origPrice, featured, onSuccess, onError ->
                onUpdateProduct(
                    productToEdit!!.id,
                    name,
                    cat,
                    price,
                    desc,
                    wood,
                    dims,
                    emoji,
                    newUri,
                    keepOld,
                    stock,
                    origPrice,
                    featured,
                    {
                        onSuccess()
                        productToEdit = null
                    },
                    onError
                )
            }
        )
    }

    if (productToDelete != null) {
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Futa Samani na Picha?") },
            text = {
                Text(
                    "Je, una uhakika unataka kufuta '${productToDelete?.name}' kutoka kwenye database na Cloud Firestore?\n\n" +
                        "Picha yake itafutwa kabisa kutoka kwenye internal app storage ikiwa haitumiki na bidhaa nyingine."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        productToDelete?.let { onDeleteProduct(it.id) }
                        productToDelete = null
                    }
                ) {
                    Text(strings.deleteLabel, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Rejesha Katalogi ya Awali?") },
            text = { Text("Hatua hii itarejesha samani zote za awali za mbao za Mwenda Furniture kwenye database.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetDefaults()
                        showResetDialog = false
                    }
                ) {
                    Text("Rejesha")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }
}

@Composable
fun PublishAnnouncementForm(
    products: List<Furniture>,
    onPublish: (
        title: String,
        message: String,
        targetProductId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var selectedProduct by remember { mutableStateOf<Furniture?>(null) }
    var productDropdownExpanded by remember { mutableStateOf(false) }
    var isPublishing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var isSuccess by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Tuma Tangazo la Warsha kwa Wateja Wote",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = WoodBrownPrimary
        )

        Text(
            "Tangazo hili litasawazishwa mara moja kupitia Firestore na kutuma notification kwa wateja wote wenye app.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Kichwa cha Tangazo *") },
            placeholder = { Text("Mf. Ofa ya Msimu wa Mavuno: Punguzo la 15%") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            label = { Text("Ujumbe wa Tangazo *") },
            placeholder = { Text("Andika maelezo ya tangazo au ofa mpya...") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Text("Husisha na Samani Maalum (Hiari):", fontSize = 13.sp, fontWeight = FontWeight.Medium)

        Box {
            OutlinedButton(
                onClick = { productDropdownExpanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(selectedProduct?.name ?: "Bila kuhusisha bidhaa yoyote")
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
            }

            DropdownMenu(
                expanded = productDropdownExpanded,
                onDismissRequest = { productDropdownExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Bila kuhusisha bidhaa yoyote") },
                    onClick = {
                        selectedProduct = null
                        productDropdownExpanded = false
                    }
                )
                products.forEach { prod ->
                    DropdownMenuItem(
                        text = { Text("${prod.name} (${prod.formattedPrice()})") },
                        onClick = {
                            selectedProduct = prod
                            productDropdownExpanded = false
                        }
                    )
                }
            }
        }

        if (statusMessage.isNotEmpty()) {
            Text(
                statusMessage,
                color = if (isSuccess) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }

        Button(
            onClick = {
                if (title.isBlank() || message.isBlank()) {
                    statusMessage = "Tafadhali weka kichwa na ujumbe wa tangazo."
                    isSuccess = false
                    return@Button
                }
                isPublishing = true
                statusMessage = ""
                onPublish(
                    title.trim(),
                    message.trim(),
                    selectedProduct?.id?.toString() ?: "",
                    {
                        isPublishing = false
                        isSuccess = true
                        statusMessage = "Tangazo limetangazwa kwa ufanisi kwa wateja wote!"
                        title = ""
                        message = ""
                        selectedProduct = null
                    },
                    { err ->
                        isPublishing = false
                        isSuccess = false
                        statusMessage = "Kosa: $err"
                    }
                )
            },
            enabled = !isPublishing,
            colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (isPublishing) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Inatuma tangazo...")
            } else {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = ArtisanGold)
                Spacer(Modifier.width(8.dp))
                Text("Tangaza kwa Wateja Wote", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun AddFurnitureForm(
    onSave: (
        name: String,
        category: String,
        price: Long,
        description: String,
        woodType: String,
        dimensions: String,
        iconEmoji: String,
        imageUri: Uri?,
        stockQuantity: Int,
        originalPrice: Long,
        isFeatured: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Vitanda") }
    var priceText by remember { mutableStateOf("") }
    var originalPriceText by remember { mutableStateOf("") }
    var stockText by remember { mutableStateOf("8") }
    var isFeatured by remember { mutableStateOf(false) }
    var woodType by remember { mutableStateOf("Mbao ya Mninga") }
    var dimensions by remember { mutableStateOf("6x6 ft") }
    var description by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedEmoji by remember { mutableStateOf("🛏️") }
    var error by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    val categories = listOf("Vitanda", "Makabati", "Sofa", "Meza", "Viti", "Milango", "Ofisi", "Nyingine")
    var categoryExpanded by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                if (strings.language == AppLanguage.SWAHILI) "Weka Samani Mpya Kwenye Database" else "Add New Furniture Item",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = WoodBrownPrimary
            )
            Text(
                "Picha itakiliwa na kuhifadhiwa kudumu kwenye filesDir/furniture_images na kutunzwa kwenye Room Database na Cloud Firestore.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Jina la Samani *") },
                placeholder = { Text("Mf. Kitanda cha Kisasa") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("new_product_name_input"),
                shape = RoundedCornerShape(12.dp)
            )
        }

        item {
            Text("Aina ya Samani (Category)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Box {
                OutlinedButton(
                    onClick = { categoryExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.categoryLabel(category))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }

                DropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(strings.categoryLabel(cat)) },
                            onClick = {
                                category = cat
                                categoryExpanded = false
                                selectedEmoji = when (cat) {
                                    "Vitanda" -> "🛏️"
                                    "Makabati" -> "🚪"
                                    "Sofa" -> "🛋️"
                                    "Meza" -> "🪵"
                                    "Viti" -> "🪑"
                                    "Milango" -> "🚪"
                                    "Ofisi" -> "💼"
                                    else -> "🪑"
                                }
                            }
                        )
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { if (it.all(Char::isDigit)) priceText = it },
                    label = { Text("Bei (TSh) *") },
                    placeholder = { Text("450000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("new_product_price_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { if (it.all(Char::isDigit)) stockText = it },
                    label = { Text(strings.stockQuantityLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f).testTag("new_product_stock_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        item {
            OutlinedTextField(
                value = originalPriceText,
                onValueChange = { if (it.all(Char::isDigit)) originalPriceText = it },
                label = { Text(strings.originalPriceLabel) },
                placeholder = { Text("Mf. 550000") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.featuredProductSwitch, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                Switch(checked = isFeatured, onCheckedChange = { isFeatured = it })
            }
        }

        item {
            OutlinedTextField(
                value = woodType,
                onValueChange = { woodType = it },
                label = { Text(strings.woodTypeLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        item {
            OutlinedTextField(
                value = dimensions,
                onValueChange = { dimensions = it },
                label = { Text(strings.dimensionsLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        item {
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.productDescriptionTitle) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        item {
            Text("Picha ya Samani (Permanent Storage)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))

            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (selectedImageUri == null) "Chagua Picha Kwenye Simu" else "Badilisha Picha")
            }

            if (selectedImageUri != null) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    AsyncImage(
                        model = selectedImageUri,
                        contentDescription = "Picha iliyochaguliwa",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    IconButton(
                        onClick = { selectedImageUri = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Ondoa picha", tint = Color.White)
                    }
                }
            }
        }

        if (error.isNotEmpty()) {
            item {
                Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val price = priceText.toLongOrNull()
                    if (name.isBlank() || price == null || price <= 0) {
                        error = "Tafadhali weka jina sahihi la samani na bei."
                        return@Button
                    }
                    val stockQty = (stockText.toIntOrNull() ?: 8).coerceAtLeast(0)
                    val origPrice = originalPriceText.toLongOrNull() ?: 0L
                    isSaving = true
                    error = ""
                    onSave(
                        name.trim(),
                        category,
                        price,
                        description.trim(),
                        woodType,
                        dimensions,
                        selectedEmoji,
                        selectedImageUri,
                        stockQty,
                        origPrice,
                        isFeatured,
                        { isSaving = false },
                        { err ->
                            isSaving = false
                            error = err
                        }
                    )
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_product_btn")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Inahifadhi...")
                } else {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Hifadhi na Sawazisha Kwenye Katalogi", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun EditFurnitureDialog(
    product: Furniture,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: String,
        price: Long,
        description: String,
        woodType: String,
        dimensions: String,
        iconEmoji: String,
        newImageUri: Uri?,
        keepExistingImage: Boolean,
        stockQuantity: Int,
        originalPrice: Long,
        isFeatured: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(product.name) }
    var category by remember { mutableStateOf(product.category) }
    var priceText by remember { mutableStateOf(product.price.toString()) }
    var originalPriceText by remember { mutableStateOf(if (product.originalPrice > 0) product.originalPrice.toString() else "") }
    var stockText by remember { mutableStateOf(product.stockQuantity.toString()) }
    var isFeatured by remember { mutableStateOf(product.isFeatured) }
    var woodType by remember { mutableStateOf(product.woodType) }
    var dimensions by remember { mutableStateOf(product.dimensions) }
    var description by remember { mutableStateOf(product.description) }
    var selectedNewImageUri by remember { mutableStateOf<Uri?>(null) }
    var keepExistingImage by remember { mutableStateOf(product.imagePath.isNotBlank()) }
    var error by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    val categories = listOf("Vitanda", "Makabati", "Sofa", "Meza", "Viti", "Milango", "Ofisi", "Nyingine")
    var categoryExpanded by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedNewImageUri = uri
            keepExistingImage = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "${strings.editLabel}: ${product.name}",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = WoodBrownPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Jina la Samani") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box {
                    OutlinedButton(
                        onClick = { categoryExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.categoryLabel(category))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }

                    DropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(strings.categoryLabel(cat)) },
                                onClick = {
                                    category = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { if (it.all(Char::isDigit)) priceText = it },
                        label = { Text("Bei (TSh)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { if (it.all(Char::isDigit)) stockText = it },
                        label = { Text(strings.stockQuantityLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                }

                OutlinedTextField(
                    value = originalPriceText,
                    onValueChange = { if (it.all(Char::isDigit)) originalPriceText = it },
                    label = { Text(strings.originalPriceLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.featuredProductSwitch, fontSize = 12.5.sp)
                    Switch(checked = isFeatured, onCheckedChange = { isFeatured = it })
                }

                OutlinedTextField(
                    value = woodType,
                    onValueChange = { woodType = it },
                    label = { Text(strings.woodTypeLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dimensions,
                    onValueChange = { dimensions = it },
                    label = { Text(strings.dimensionsLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.productDescriptionTitle) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Picha ya Samani", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

                if (selectedNewImageUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(10.dp))
                    ) {
                        AsyncImage(
                            model = selectedNewImageUri,
                            contentDescription = "Picha mpya",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                } else if (keepExistingImage && product.imagePath.isNotBlank()) {
                    val context = LocalContext.current
                    val imageStorage = remember { com.example.data.storage.ImageStorageManager(context) }
                    val resolvedFile = remember(product.imagePath) {
                        imageStorage.resolveImageFile(product.imagePath, product.name)
                    }
                    if (resolvedFile != null && resolvedFile.exists()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            AsyncImage(
                                model = resolvedFile,
                                contentDescription = "Picha iliyopo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    } else if (product.imagePath.startsWith("http://") || product.imagePath.startsWith("https://")) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            AsyncImage(
                                model = product.imagePath,
                                contentDescription = "Picha iliyopo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Badilisha Picha", fontSize = 12.sp)
                    }

                    if (selectedNewImageUri != null || keepExistingImage) {
                        OutlinedButton(
                            onClick = {
                                selectedNewImageUri = null
                                keepExistingImage = false
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Ondoa", fontSize = 12.sp)
                        }
                    }
                }

                if (error.isNotEmpty()) {
                    Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toLongOrNull()
                    if (name.isBlank() || price == null || price <= 0) {
                        error = "Weka jina na bei sahihi."
                        return@Button
                    }
                    val stockQty = (stockText.toIntOrNull() ?: product.stockQuantity).coerceAtLeast(0)
                    val origPrice = originalPriceText.toLongOrNull() ?: 0L
                    isSaving = true
                    error = ""
                    onSave(
                        name.trim(),
                        category,
                        price,
                        description.trim(),
                        woodType,
                        dimensions,
                        product.iconEmoji,
                        selectedNewImageUri,
                        keepExistingImage,
                        stockQty,
                        origPrice,
                        isFeatured,
                        { isSaving = false },
                        { err ->
                            isSaving = false
                            error = err
                        }
                    )
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Text(strings.saveProfileBtn, color = Color.White)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}

@Composable
fun ManageCatalogList(
    products: List<Furniture>,
    isSyncing: Boolean = false,
    syncStatus: String? = null,
    onEditClick: (Furniture) -> Unit,
    onDeleteClick: (Furniture) -> Unit,
    onResetClick: () -> Unit,
    onSyncAllClick: () -> Unit = {}
) {
    val strings = LocalAppStrings.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Orodha ya Samani (${products.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = WoodBrownPrimary
                        )

                        TextButton(onClick = onResetClick) {
                            Text("Rejesha za Awali", fontSize = 12.sp)
                        }
                    }

                    Button(
                        onClick = onSyncAllClick,
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(containerColor = ArtisanGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color(0xFF2C1504),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Inasawazisha na Cloud Firestore...", color = Color(0xFF2C1504), fontSize = 12.5.sp)
                        } else {
                            Icon(
                                Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = Color(0xFF2C1504),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Sawazisha Katalogi Yote na Cloud (Wateja Wote)",
                                color = Color(0xFF2C1504),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    var backupStatus by remember { mutableStateOf<String?>(null) }
                    var isBackingUp by remember { mutableStateOf(false) }
                    val context = LocalContext.current
                    val scope = rememberCoroutineScope()

                    OutlinedButton(
                        onClick = {
                            isBackingUp = true
                            scope.launch {
                                val dao = com.example.data.local.FurnitureDatabase.getDatabase(context, scope).furnitureDao()
                                val summary = com.example.data.backup.CatalogBackupManager(context, dao).exportCatalogBackup()
                                isBackingUp = false
                                backupStatus = summary.message
                            }
                        },
                        enabled = !isBackingUp,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBackingUp) "Inatengeneza Backup..." else "Hifadhi Nakala ya Katalogi (Backup JSON)", fontSize = 12.sp)
                    }

                    if (backupStatus != null) {
                        Text(
                            backupStatus!!,
                            fontSize = 11.5.sp,
                            color = Color(0xFF1B5E20),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (syncStatus != null) {
                        Text(
                            syncStatus,
                            fontSize = 12.sp,
                            color = if (syncStatus.startsWith("Hongera")) Color(0xFF1B5E20) else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        items(products, key = { it.id }) { product ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF3E8DB)),
                        contentAlignment = Alignment.Center
                    ) {
                        val context = LocalContext.current
                        val imageStorage = remember { com.example.data.storage.ImageStorageManager(context) }
                        val resolvedFile = remember(product.imagePath) {
                            imageStorage.resolveImageFile(product.imagePath, product.name)
                        }
                        if (resolvedFile != null && resolvedFile.exists() && resolvedFile.length() > 0) {
                            AsyncImage(
                                model = resolvedFile,
                                contentDescription = product.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (product.imagePath.startsWith("http://") || product.imagePath.startsWith("https://")) {
                            AsyncImage(
                                model = product.imagePath,
                                contentDescription = product.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(product.iconEmoji, fontSize = 26.sp)
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            product.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1
                        )
                        Text(
                            "${strings.categoryLabel(product.category)} • Stock: ${product.stockQuantity}",
                            fontSize = 12.sp,
                            color = if (product.stockQuantity <= 2) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                product.formattedPrice(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = WoodBrownPrimary
                            )
                            if (product.hasDiscount()) {
                                Text(
                                    "-${product.discountPercent()}%",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD32F2F)
                                )
                            }
                            if (product.isFeatured) {
                                Text("★", color = ArtisanGold, fontSize = 12.sp)
                            }
                        }
                    }

                    IconButton(
                        onClick = { onEditClick(product) },
                        modifier = Modifier.testTag("edit_item_${product.id}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = strings.editLabel,
                            tint = ArtisanGold
                        )
                    }

                    IconButton(
                        onClick = { onDeleteClick(product) },
                        modifier = Modifier.testTag("delete_item_${product.id}")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = strings.deleteLabel,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppDistributionAdminSection(
    config: AppDistributionConfig,
    onSaveConfig: (
        downloadUrl: String,
        playStoreUrl: String,
        latestVersionCode: Long,
        latestVersionName: String,
        releaseNotes: String,
        isApkAvailable: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    var downloadUrl by remember(config) { mutableStateOf(config.getEffectiveDownloadUrl()) }
    var playStoreUrl by remember(config) { mutableStateOf(config.playStoreUrl) }
    var latestVersionCodeText by remember(config) { mutableStateOf(config.latestVersionCode.toString()) }
    var latestVersionName by remember(config) { mutableStateOf(config.latestVersionName) }
    var releaseNotes by remember(config) { mutableStateOf(config.releaseNotes) }
    var isApkAvailable by remember(config) { mutableStateOf(config.isApkAvailable) }

    var isSaving by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
            .testTag("app_distribution_admin_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = WoodBrownPrimary.copy(alpha = 0.08f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Mfumo wa Usambazaji wa App (APK Distribution)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = WoodBrownPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Dhibiti link ya kupakua, nambari ya toleo, na maelezo ya sasisho ambayo wateja wataona.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = WoodBrownPrimary.copy(alpha = 0.15f))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Application ID:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(BuildConfig.APPLICATION_ID, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Installed Version:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WoodBrownPrimary)
                    }
                }
            }
        }

        if (statusMessage != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else Color(0xFFE8F5E9)
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (isError) Icons.Default.Error else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (isError) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        statusMessage!!,
                        fontSize = 13.sp,
                        color = if (isError) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF1B5E20),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Mipangilio ya Link ya Kupakua",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = WoodBrownPrimary
                )

                OutlinedTextField(
                    value = downloadUrl,
                    onValueChange = { downloadUrl = it },
                    label = { Text("Link Rasmi ya Kupakua APK (Official URL)") },
                    placeholder = { Text("https://...") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_download_url_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                OutlinedTextField(
                    value = playStoreUrl,
                    onValueChange = { playStoreUrl = it },
                    label = { Text("Google Play Store Link (Hiari)") },
                    placeholder = { Text("https://play.google.com/store/apps/details?id=...") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_play_store_url_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = latestVersionName,
                        onValueChange = { latestVersionName = it },
                        label = { Text("Version Name") },
                        modifier = Modifier.weight(1f).testTag("admin_version_name_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = latestVersionCodeText,
                        onValueChange = { if (it.all { char -> char.isDigit() }) latestVersionCodeText = it },
                        label = { Text("Version Code") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("admin_version_code_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = releaseNotes,
                    onValueChange = { releaseNotes = it },
                    label = { Text("Maelezo ya Toleo / Release Notes") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_release_notes_input"),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 3,
                    maxLines = 5
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = isApkAvailable,
                        onCheckedChange = { isApkAvailable = it }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "APK inapatikana na iko tayari kusambazwa kwa wateja",
                        fontSize = 12.sp
                    )
                }

                Button(
                    onClick = {
                        val code = latestVersionCodeText.toLongOrNull() ?: 1L
                        if (downloadUrl.isBlank()) {
                            statusMessage = "Tafadhali ingiza link halali ya kupakua app."
                            isError = true
                            return@Button
                        }
                        isSaving = true
                        statusMessage = null
                        onSaveConfig(
                            downloadUrl,
                            playStoreUrl,
                            code,
                            latestVersionName.ifBlank { "1.0" },
                            releaseNotes,
                            isApkAvailable,
                            {
                                isSaving = false
                                statusMessage = "Taarifa za usambazaji zimehifadhiwa mtandaoni kwa mafanikio!"
                                isError = false
                            },
                            { err ->
                                isSaving = false
                                statusMessage = "Kosa: $err"
                                isError = true
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("admin_save_distribution_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isSaving
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Inahifadhi...")
                    } else {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Hifadhi na Sawazisha kwa Wateja Wote")
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Majaribio na Usambazaji wa Haraka",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = WoodBrownPrimary
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { ShareHelper.openDownloadPage(context, downloadUrl) },
                        modifier = Modifier.weight(1f).testTag("admin_test_download_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Jaribu Link (Web)", fontSize = 11.sp, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { ShareHelper.openDirectApkDownload(context, downloadUrl) },
                        modifier = Modifier.weight(1f).testTag("admin_test_apk_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Jaribu APK", fontSize = 11.sp, maxLines = 1)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { ShareHelper.shareViaWhatsApp(context, downloadUrl) },
                        modifier = Modifier.weight(1f).testTag("admin_share_whatsapp_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("WhatsApp", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { ShareHelper.shareApp(context, downloadUrl) },
                        modifier = Modifier.weight(1f).testTag("admin_share_app_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = ArtisanGold),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sambaza App", fontSize = 12.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
