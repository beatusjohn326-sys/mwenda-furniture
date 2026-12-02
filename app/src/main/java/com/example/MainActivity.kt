package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.localization.getStrings
import com.example.model.CartItem
import com.example.model.Furniture
import com.example.model.UserRole
import com.example.ui.FurnitureViewModel
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CustomerAccountScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrdersAndTrackingScreen
import com.example.ui.screens.ProductDetailsScreen
import com.example.ui.theme.MwendaTheme
import com.example.util.NotificationHelper
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.initNotificationChannel(this)

        val targetProductId = intent?.getLongExtra("open_product_id", -1L)?.takeIf { it != -1L }
        val openChat = intent?.getBooleanExtra("open_chat", false) == true
        val openAdminMessages = intent?.getBooleanExtra("open_admin_messages", false) == true

        setContent {
            val viewModel: FurnitureViewModel = viewModel()
            val language by viewModel.language.collectAsStateWithLifecycle()
            val darkModeOverride by viewModel.darkModeOverride.collectAsStateWithLifecycle()
            val effectiveDark = darkModeOverride ?: isSystemInDarkTheme()

            CompositionLocalProvider(LocalAppStrings provides getStrings(language)) {
                MwendaTheme(darkTheme = effectiveDark) {
                    MwendaFurnitureApp(
                        initialSelectedProductId = targetProductId,
                        initialOpenChat = openChat,
                        initialOpenAdminMessages = openAdminMessages,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
fun MwendaFurnitureApp(
    initialSelectedProductId: Long? = null,
    initialOpenChat: Boolean = false,
    initialOpenAdminMessages: Boolean = false,
    viewModel: FurnitureViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = LocalAppStrings.current

    val products by viewModel.products.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val latestAnnouncement by viewModel.latestAnnouncement.collectAsStateWithLifecycle()
    val newProductAlert by viewModel.newProductAlert.collectAsStateWithLifecycle()
    val appDistributionConfig by viewModel.appDistributionConfig.collectAsStateWithLifecycle()
    val isSoftwareUpdateAvailable by viewModel.isSoftwareUpdateAvailable.collectAsStateWithLifecycle()
    val promotions by viewModel.promotions.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val customerOrders by viewModel.customerOrders.collectAsStateWithLifecycle()
    val adminOrders by viewModel.adminOrders.collectAsStateWithLifecycle()
    val customerAccounts by viewModel.customerAccounts.collectAsStateWithLifecycle()
    val salesReport by viewModel.salesReport.collectAsStateWithLifecycle()
    val customerConversation by viewModel.customerConversation.collectAsStateWithLifecycle()
    val customerMessages by viewModel.customerMessages.collectAsStateWithLifecycle()
    val adminConversations by viewModel.adminConversations.collectAsStateWithLifecycle()
    val adminSelectedConversationId by viewModel.adminSelectedConversationId.collectAsStateWithLifecycle()
    val adminActiveChatMessages by viewModel.adminActiveChatMessages.collectAsStateWithLifecycle()

    val language by viewModel.language.collectAsStateWithLifecycle()
    val darkModeOverride by viewModel.darkModeOverride.collectAsStateWithLifecycle()
    val currentUserProfile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val userRole by viewModel.userRole.collectAsStateWithLifecycle()
    val isAuthBusy by viewModel.isAuthBusy.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(if (initialOpenAdminMessages) "admin" else "home") }
    var selectedProductId by remember { mutableStateOf(initialSelectedProductId) }
    var buyNowItems by remember { mutableStateOf<List<CartItem>?>(null) }
    var showSupportChat by remember { mutableStateOf(initialOpenChat) }
    var chatInitialProduct by remember { mutableStateOf<Furniture?>(null) }
    var chatInitialOrderNumber by remember { mutableStateOf<String?>(null) }
    var adminInitialTab by remember { mutableIntStateOf(if (initialOpenAdminMessages) 2 else 0) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Zote") }
    var onlyFavorites by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.attemptAutoSignIn(context)
    }

    // Lifecycle-aware automatic silent refresh every 30 seconds while active
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(30_000L)
                viewModel.refreshNow(manual = false)
            }
        }
    }

    LaunchedEffect(initialSelectedProductId) {
        if (initialSelectedProductId != null) {
            selectedProductId = initialSelectedProductId
            currentTab = "home"
        }
    }

    val selectedProduct = remember(products, selectedProductId) {
        selectedProductId?.let { id -> products.find { it.id == id } }
    }
    val favoriteProducts = remember(products) {
        products.filter { it.isFavorite }
    }
    val totalCartCount = remember(cartItems) {
        cartItems.sumOf { it.quantity }
    }
    val customerUnreadChatCount = customerConversation?.unreadByCustomerCount ?: 0
    val adminUnreadChatCount = remember(adminConversations) {
        adminConversations.sumOf { it.unreadByAdminCount }
    }
    val isSignedIn = userRole != UserRole.GUEST

    val isInSecondaryFlow = selectedProduct != null || buyNowItems != null || showSupportChat

    if (buyNowItems != null) {
        BackHandler { buyNowItems = null }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && !isInSecondaryFlow) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight().testTag("navigation_rail")
                ) {
                    NavigationRailItem(
                        selected = currentTab == "home",
                        onClick = { currentTab = "home" },
                        icon = { Icon(if (currentTab == "home") Icons.Filled.Storefront else Icons.Outlined.Storefront, contentDescription = strings.navHome) },
                        label = { Text(strings.navHome, maxLines = 1) },
                        modifier = Modifier.testTag("nav_home")
                    )
                    NavigationRailItem(
                        selected = currentTab == "cart",
                        onClick = { currentTab = "cart" },
                        icon = {
                            BadgedBox(badge = { if (totalCartCount > 0) Badge { Text("$totalCartCount") } }) {
                                Icon(if (currentTab == "cart") Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart, contentDescription = strings.navCart)
                            }
                        },
                        label = { Text(strings.navCart, maxLines = 1) },
                        modifier = Modifier.testTag("nav_cart")
                    )
                    NavigationRailItem(
                        selected = currentTab == "orders",
                        onClick = { currentTab = "orders" },
                        icon = { Icon(if (currentTab == "orders") Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong, contentDescription = strings.navOrders) },
                        label = { Text(strings.navOrders, maxLines = 1) },
                        modifier = Modifier.testTag("nav_orders")
                    )
                    NavigationRailItem(
                        selected = currentTab == "account",
                        onClick = { currentTab = "account" },
                        icon = {
                            BadgedBox(badge = { if (customerUnreadChatCount > 0) Badge { Text("$customerUnreadChatCount") } }) {
                                Icon(if (currentTab == "account") Icons.Filled.Person else Icons.Outlined.Person, contentDescription = strings.navAccount)
                            }
                        },
                        label = { Text(strings.navAccount, maxLines = 1) },
                        modifier = Modifier.testTag("nav_account")
                    )
                    NavigationRailItem(
                        selected = currentTab == "admin",
                        onClick = { currentTab = "admin" },
                        icon = {
                            BadgedBox(badge = { if (adminUnreadChatCount > 0) Badge { Text("$adminUnreadChatCount") } }) {
                                Icon(if (currentTab == "admin") Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings, contentDescription = strings.navAdmin)
                            }
                        },
                        label = { Text(strings.navAdmin, maxLines = 1) },
                        modifier = Modifier.testTag("nav_admin")
                    )
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    if (!useNavigationRail && !isInSecondaryFlow) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.testTag("bottom_nav_bar")
                        ) {
                            NavigationBarItem(
                                selected = currentTab == "home",
                                onClick = { currentTab = "home" },
                                icon = {
                                    Icon(
                                        if (currentTab == "home") Icons.Filled.Storefront else Icons.Outlined.Storefront,
                                        contentDescription = strings.navHome
                                    )
                                },
                                label = {
                                    Text(
                                        strings.navHome,
                                        fontWeight = if (currentTab == "home") FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_home")
                            )

                            NavigationBarItem(
                                selected = currentTab == "cart",
                                onClick = { currentTab = "cart" },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (totalCartCount > 0) {
                                                Badge { Text("$totalCartCount") }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            if (currentTab == "cart") Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart,
                                            contentDescription = strings.navCart
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        strings.navCart,
                                        fontWeight = if (currentTab == "cart") FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_cart")
                            )

                            NavigationBarItem(
                                selected = currentTab == "orders",
                                onClick = { currentTab = "orders" },
                                icon = {
                                    Icon(
                                        if (currentTab == "orders") Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong,
                                        contentDescription = strings.navOrders
                                    )
                                },
                                label = {
                                    Text(
                                        strings.navOrders,
                                        fontWeight = if (currentTab == "orders") FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_orders")
                            )

                            NavigationBarItem(
                                selected = currentTab == "account",
                                onClick = { currentTab = "account" },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (customerUnreadChatCount > 0) {
                                                Badge { Text("$customerUnreadChatCount") }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            if (currentTab == "account") Icons.Filled.Person else Icons.Outlined.Person,
                                            contentDescription = strings.navAccount
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        strings.navAccount,
                                        fontWeight = if (currentTab == "account") FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_account")
                            )

                            NavigationBarItem(
                                selected = currentTab == "admin",
                                onClick = { currentTab = "admin" },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (adminUnreadChatCount > 0) {
                                                Badge { Text("$adminUnreadChatCount") }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            if (currentTab == "admin") Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings,
                                            contentDescription = strings.navAdmin
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        strings.navAdmin,
                                        fontWeight = if (currentTab == "admin") FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_admin")
                            )
                        }
                    }
                }
            ) { paddingValues ->
                when {
                    showSupportChat -> {
                        ChatScreen(
                            onBack = {
                                showSupportChat = false
                                chatInitialProduct = null
                                chatInitialOrderNumber = null
                            },
                            messages = customerMessages,
                            userRole = userRole,
                            isAuthBusy = isAuthBusy,
                            initialProduct = chatInitialProduct,
                            initialOrderNumber = chatInitialOrderNumber,
                            onSignInWithGoogle = { viewModel.signInWithGoogle(context) },
                            onSendMessage = { text, imageUri, msgType, prodId, prodName, prodPrice, dims, orderNum, onSucc, onErr ->
                                viewModel.sendCustomerChatMessage(
                                    text = text,
                                    imageUri = imageUri,
                                    messageType = msgType,
                                    productId = prodId,
                                    productName = prodName,
                                    productPrice = prodPrice,
                                    customDimensions = dims,
                                    relatedOrderNumber = orderNum,
                                    onSuccess = onSucc,
                                    onError = onErr
                                )
                            },
                            onMarkRead = { viewModel.markCustomerChatRead() },
                            onChatOpenChanged = { viewModel.setCustomerChatOpen(it) },
                            modifier = Modifier.fillMaxSize().padding(paddingValues)
                        )
                    }

                    buyNowItems != null -> {
                        CartCheckoutScreen(
                            cartItems = buyNowItems!!,
                            userProfile = currentUserProfile,
                            isSignedIn = isSignedIn,
                            isAuthBusy = isAuthBusy,
                            showCheckoutDirectly = true,
                            onBack = { buyNowItems = null },
                            onBrowseShop = {
                                buyNowItems = null
                                currentTab = "home"
                            },
                            onUpdateQuantity = { prodId, newQty ->
                                buyNowItems = buyNowItems?.map {
                                    if (it.productId == prodId) it.copy(quantity = newQty.coerceAtLeast(1)) else it
                                }
                            },
                            onRemoveItem = { prodId ->
                                val updated = buyNowItems?.filterNot { it.productId == prodId }.orEmpty()
                                buyNowItems = if (updated.isEmpty()) null else updated
                            },
                            onSignInWithGoogle = { viewModel.signInWithGoogle(context) },
                            onPlaceOrder = { cName, cPhone, cAddress, pMethod, notes, customMfg, onSucc, onErr ->
                                viewModel.placeOrder(
                                    customerName = cName,
                                    customerPhone = cPhone,
                                    deliveryAddress = cAddress,
                                    paymentMethod = pMethod,
                                    notes = notes,
                                    needsCustomManufacturing = customMfg,
                                    itemsOverride = buyNowItems,
                                    onSuccess = onSucc,
                                    onError = onErr
                                )
                            },
                            onOrderPlacedNavigateToOrders = {
                                buyNowItems = null
                                selectedProductId = null
                                currentTab = "orders"
                            },
                            modifier = Modifier.fillMaxSize().padding(paddingValues)
                        )
                    }

                    selectedProduct != null -> {
                        ProductDetailsScreen(
                            product = selectedProduct,
                            reviews = reviews,
                            isSignedIn = isSignedIn,
                            cartCount = totalCartCount,
                            onBack = { selectedProductId = null },
                            onToggleFavorite = { id ->
                                viewModel.toggleFavorite(id) { favNow ->
                                    val msg = if (favNow) strings.addedToWishlistToast else strings.removedFromWishlistToast
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onAddToCart = { prod, qty ->
                                viewModel.addToCart(prod, qty) {
                                    Toast.makeText(context, strings.addedToCartToast, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onBuyNow = { prod, qty ->
                                buyNowItems = listOf(
                                    CartItem(
                                        productId = prod.id,
                                        productName = prod.name,
                                        category = prod.category,
                                        unitPrice = prod.price,
                                        quantity = qty.coerceAtLeast(1),
                                        imagePath = prod.imagePath,
                                        iconEmoji = prod.iconEmoji,
                                        woodType = prod.woodType,
                                        dimensions = prod.dimensions
                                    )
                                )
                            },
                            onOpenCart = {
                                selectedProductId = null
                                currentTab = "cart"
                            },
                            onSubmitReview = { rating, comment, onSucc, onErr ->
                                viewModel.submitReview(selectedProduct, rating, comment, onSucc, onErr)
                            },
                            onSignInRequested = { viewModel.signInWithGoogle(context) },
                            downloadUrl = appDistributionConfig.getEffectiveDownloadUrl(),
                            onAskSellerChat = { prod ->
                                chatInitialProduct = prod
                                chatInitialOrderNumber = null
                                showSupportChat = true
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    currentTab == "home" -> {
                        HomeScreen(
                            products = products,
                            promotions = promotions,
                            cartCount = totalCartCount,
                            currentLanguage = language,
                            isRefreshing = isRefreshing,
                            search = searchQuery,
                            category = selectedCategory,
                            onlyFavorites = onlyFavorites,
                            latestAnnouncement = latestAnnouncement,
                            newProductAlert = newProductAlert,
                            appDistributionConfig = appDistributionConfig,
                            isUpdateAvailable = isSoftwareUpdateAvailable,
                            onDismissAlert = { viewModel.dismissNewProductAlert() },
                            onRefresh = { viewModel.refreshNow(manual = true) },
                            onToggleLanguage = {
                                val next = if (language == AppLanguage.SWAHILI) AppLanguage.ENGLISH else AppLanguage.SWAHILI
                                viewModel.setLanguage(next)
                            },
                            onOpenCart = { currentTab = "cart" },
                            onSearchChange = { searchQuery = it },
                            onCategoryChange = { selectedCategory = it },
                            onToggleFavoritesFilter = { onlyFavorites = !onlyFavorites },
                            onSelectProduct = { product -> selectedProductId = product.id },
                            onToggleFavorite = { id ->
                                viewModel.toggleFavorite(id) { favNow ->
                                    val msg = if (favNow) strings.addedToWishlistToast else strings.removedFromWishlistToast
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onAddToCart = { prod ->
                                viewModel.addToCart(prod, 1) {
                                    Toast.makeText(context, strings.addedToCartToast, Toast.LENGTH_SHORT).show()
                                }
                            },
                            unreadChatCount = customerUnreadChatCount,
                            onOpenChat = {
                                chatInitialProduct = null
                                chatInitialOrderNumber = null
                                showSupportChat = true
                            },
                            modifier = Modifier.fillMaxSize().padding(paddingValues)
                        )
                    }

                    currentTab == "cart" -> {
                        CartCheckoutScreen(
                            cartItems = cartItems,
                            userProfile = currentUserProfile,
                            isSignedIn = isSignedIn,
                            isAuthBusy = isAuthBusy,
                            showCheckoutDirectly = false,
                            onBrowseShop = { currentTab = "home" },
                            onUpdateQuantity = { prodId, newQty -> viewModel.updateCartQuantity(prodId, newQty) },
                            onRemoveItem = { prodId -> viewModel.removeFromCart(prodId) },
                            onSignInWithGoogle = { viewModel.signInWithGoogle(context) },
                            onPlaceOrder = { cName, cPhone, cAddress, pMethod, notes, customMfg, onSucc, onErr ->
                                viewModel.placeOrder(
                                    customerName = cName,
                                    customerPhone = cPhone,
                                    deliveryAddress = cAddress,
                                    paymentMethod = pMethod,
                                    notes = notes,
                                    needsCustomManufacturing = customMfg,
                                    onSuccess = onSucc,
                                    onError = onErr
                                )
                            },
                            onOrderPlacedNavigateToOrders = { currentTab = "orders" },
                            modifier = Modifier.fillMaxSize().padding(paddingValues)
                        )
                    }

                    currentTab == "orders" -> {
                        OrdersAndTrackingScreen(
                            orders = customerOrders,
                            isSignedIn = isSignedIn,
                            isAuthBusy = isAuthBusy,
                            isRefreshing = isRefreshing,
                            onRefresh = { viewModel.refreshNow(manual = true) },
                            onSignInWithGoogle = { viewModel.signInWithGoogle(context) },
                            onBrowseShop = { currentTab = "home" },
                            onAskAboutOrderChat = { order ->
                                chatInitialProduct = null
                                chatInitialOrderNumber = order.orderNumber
                                showSupportChat = true
                            },
                            modifier = Modifier.fillMaxSize().padding(paddingValues)
                        )
                    }

                    currentTab == "account" -> {
                        CustomerAccountScreen(
                            userProfile = currentUserProfile,
                            userRole = userRole,
                            isAuthBusy = isAuthBusy,
                            authError = authError,
                            favoriteProducts = favoriteProducts,
                            currentLanguage = language,
                            darkModeOverride = darkModeOverride,
                            appDistributionConfig = appDistributionConfig,
                            isUpdateAvailable = isSoftwareUpdateAvailable,
                            onSignInWithGoogle = { viewModel.signInWithGoogle(context) },
                            onSignOut = { viewModel.signOut(context) },
                            onSaveProfile = { name, phone, address, onSucc, onErr ->
                                viewModel.updateCustomerProfile(name, phone, address, onSucc, onErr)
                            },
                            onSetLanguage = { viewModel.setLanguage(it) },
                            onSetDarkMode = { viewModel.setDarkMode(it) },
                            onSelectProduct = { prod -> selectedProductId = prod.id },
                            onOpenChatSupport = {
                                chatInitialProduct = null
                                chatInitialOrderNumber = null
                                showSupportChat = true
                            },
                            onOpenAdminDashboard = {
                                adminInitialTab = 0
                                currentTab = "admin"
                            },
                            onOpenFullWishlist = {
                                onlyFavorites = true
                                selectedCategory = "Zote"
                                currentTab = "home"
                            },
                            unreadChatCount = customerUnreadChatCount,
                            modifier = Modifier.fillMaxSize().padding(paddingValues)
                        )
                    }

                    currentTab == "admin" -> {
                        AdminScreen(
                            userRole = userRole,
                            userProfile = currentUserProfile,
                            isAuthBusy = isAuthBusy,
                            authError = authError,
                            products = products,
                            orders = adminOrders,
                            promotions = promotions,
                            customers = customerAccounts,
                            salesReport = salesReport,
                            onSignInWithGoogle = { viewModel.signInWithGoogle(context) },
                            onSignOut = { viewModel.signOut(context) },
                            onBackToShop = { currentTab = "home" },
                            onAddProduct = { name, cat, price, desc, wood, dims, emoji, uri, stock, origPrice, featured, onSucc, onErr ->
                                viewModel.addProduct(name, cat, price, desc, wood, dims, emoji, uri, stock, origPrice, featured, onSucc, onErr)
                            },
                            onUpdateProduct = { id, name, cat, price, desc, wood, dims, emoji, newUri, keepOld, stock, origPrice, featured, onSucc, onErr ->
                                viewModel.updateProduct(id, name, cat, price, desc, wood, dims, emoji, newUri, keepOld, stock, origPrice, featured, onSucc, onErr)
                            },
                            onDeleteProduct = { id ->
                                if (selectedProductId == id) selectedProductId = null
                                viewModel.deleteProduct(id) {}
                            },
                            onResetDefaults = { viewModel.resetCatalog {} },
                            onUpdateOrderStatus = { orderId, status, notes, onSucc, onErr ->
                                viewModel.updateOrderStatus(orderId, status, notes, onSucc, onErr)
                            },
                            onCreatePromotion = { tSw, tEn, sSw, sEn, badge, disc, cat, accent, onSucc, onErr ->
                                viewModel.createPromotion(tSw, tEn, sSw, sEn, badge, disc, cat, accent, onSucc, onErr)
                            },
                            onTogglePromotionActive = { promoId, active ->
                                viewModel.togglePromotionActive(promoId, active)
                            },
                            onDeletePromotion = { promoId ->
                                viewModel.deletePromotion(promoId)
                            },
                            onSetCustomerActive = { uid, active ->
                                viewModel.setCustomerActiveStatus(uid, active)
                            },
                            onPublishAnnouncement = { title, message, targetProductId, onSucc, onErr ->
                                viewModel.publishAnnouncement(title, message, targetProductId, onSucc, onErr)
                            },
                            onSyncAllToFirestore = { onSucc, onErr ->
                                viewModel.syncAllLocalProductsToFirestore(onSucc, onErr)
                            },
                            appDistributionConfig = appDistributionConfig,
                            onUpdateAppDistributionConfig = { downUrl, playUrl, vCode, vName, notes, isApk, onSucc, onErr ->
                                viewModel.updateAppDistributionConfig(downUrl, playUrl, vCode, vName, notes, isApk, onSucc, onErr)
                            },
                            chatConversations = adminConversations,
                            selectedConversationId = adminSelectedConversationId,
                            activeChatMessages = adminActiveChatMessages,
                            initialTab = adminInitialTab,
                            onSelectConversation = { customerId ->
                                viewModel.selectAdminConversation(customerId)
                            },
                            onSendChatReply = { customerId, customerName, text, imageUri, onSucc, onErr ->
                                viewModel.sendAdminChatReply(customerId, customerName, text, imageUri, onSucc, onErr)
                            },
                            onMarkChatRead = { customerId ->
                                viewModel.markAdminChatRead(customerId)
                            },
                            onToggleConversationArchived = { customerId, archived ->
                                viewModel.toggleConversationArchived(customerId, archived)
                            },
                            modifier = Modifier.fillMaxSize().padding(paddingValues)
                        )
                    }
                }
            }
        }
    }
}
