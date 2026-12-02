package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthManager
import com.example.data.FurnitureRepository
import com.example.data.MigrationResult
import com.example.data.backup.BackupSummary
import com.example.data.firestore.AnnouncementItem
import com.example.data.firestore.AppDistributionConfig
import com.example.data.firestore.FirestoreCatalogService
import com.example.data.firestore.FirestoreChatService
import com.example.data.firestore.FirestoreEcommerceService
import com.example.data.local.FurnitureDatabase
import com.example.data.preferences.PreferencesManager
import com.example.data.storage.ImageStorageManager
import com.example.localization.AppLanguage
import com.example.model.CartItem
import com.example.model.ChatConversation
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.Furniture
import com.example.model.FurnitureOrder
import com.example.model.OrderStatus
import com.example.model.ProductReview
import com.example.model.Promotion
import com.example.model.SalesReportSummary
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FurnitureViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesManager = PreferencesManager(application)
    private val repository: FurnitureRepository

    val products: StateFlow<List<Furniture>>
    val cartItems: StateFlow<List<CartItem>>
    val latestAnnouncement: StateFlow<AnnouncementItem?>
    val newProductAlert: StateFlow<Furniture?>
    val appDistributionConfig: StateFlow<AppDistributionConfig>
    val isSoftwareUpdateAvailable: StateFlow<Boolean>
    val promotions: StateFlow<List<Promotion>>
    val reviews: StateFlow<List<ProductReview>>
    val customerOrders: StateFlow<List<FurnitureOrder>>
    val adminOrders: StateFlow<List<FurnitureOrder>>
    val customerAccounts: StateFlow<List<UserProfile>>
    val customerConversation: StateFlow<ChatConversation?>
    val customerMessages: StateFlow<List<ChatMessage>>
    val adminConversations: StateFlow<List<ChatConversation>>
    val adminActiveChatMessages: StateFlow<List<ChatMessage>>

    val language: StateFlow<AppLanguage> = preferencesManager.selectedLanguage
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppLanguage.SWAHILI)

    val darkModeOverride: StateFlow<Boolean?> = preferencesManager.isDarkMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _currentUserProfile = MutableStateFlow<UserProfile?>(null)
    val currentUserProfile: StateFlow<UserProfile?> = _currentUserProfile.asStateFlow()

    private val _userRole = MutableStateFlow(UserRole.GUEST)
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    private val _isAuthBusy = MutableStateFlow(false)
    val isAuthBusy: StateFlow<Boolean> = _isAuthBusy.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _lastSyncMillis = MutableStateFlow(System.currentTimeMillis())
    val lastSyncMillis: StateFlow<Long> = _lastSyncMillis.asStateFlow()

    private val _adminSelectedConversationId = MutableStateFlow<String?>(null)
    val adminSelectedConversationId: StateFlow<String?> = _adminSelectedConversationId.asStateFlow()

    val salesReport: StateFlow<SalesReportSummary>

    private var userSyncJobs: List<Job> = emptyList()
    private val authListener: FirebaseAuth.AuthStateListener

    init {
        val database = FurnitureDatabase.getDatabase(application, viewModelScope)
        val imageStorageManager = ImageStorageManager(application)
        val firestoreService = try {
            FirestoreCatalogService(application)
        } catch (_: Exception) {
            null
        }
        val ecommerceService = try {
            FirestoreEcommerceService(application)
        } catch (_: Exception) {
            null
        }
        val chatService = try {
            FirestoreChatService(application)
        } catch (_: Exception) {
            null
        }

        repository = FurnitureRepository(
            dao = database.furnitureDao(),
            imageStorageManager = imageStorageManager,
            firestoreService = firestoreService,
            context = application,
            ecommerceService = ecommerceService,
            localCartDao = database.localCartDao(),
            localWishlistDao = database.localWishlistDao(),
            chatService = chatService
        )

        products = repository.allProducts
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        cartItems = repository.cartItems
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        latestAnnouncement = repository.latestAnnouncement
        newProductAlert = repository.newProductAlert
        appDistributionConfig = repository.appDistributionConfig
        isSoftwareUpdateAvailable = repository.isSoftwareUpdateAvailable
        promotions = repository.promotions
        reviews = repository.reviews
        customerOrders = repository.customerOrders
        adminOrders = repository.adminOrders
        customerAccounts = repository.customerAccounts
        customerConversation = repository.customerConversation
        customerMessages = repository.customerMessages
        adminConversations = repository.adminConversations

        @OptIn(ExperimentalCoroutinesApi::class)
        adminActiveChatMessages = _adminSelectedConversationId
            .flatMapLatest { convId ->
                if (convId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeChatMessages(convId)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        salesReport = combine(adminOrders, products, customerAccounts) { orders, prods, users ->
            repository.computeSalesReport(orders, prods, users)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SalesReportSummary())

        authListener = FirebaseAuth.AuthStateListener { auth ->
            val firebaseUser = auth.currentUser
            if (firebaseUser == null) {
                userSyncJobs.forEach { it.cancel() }
                userSyncJobs = emptyList()
                _currentUserProfile.value = null
                _userRole.value = UserRole.GUEST
                _adminSelectedConversationId.value = null
                repository.setActiveAdminChatCustomerId(null)
            } else {
                viewModelScope.launch(Dispatchers.IO) {
                    val profile = repository.resolveAndSyncUser(firebaseUser, language.value.code)
                    _currentUserProfile.value = profile
                    val resolvedRole = profile?.role ?: AuthManager.resolveBaseRole(firebaseUser, false)
                    _userRole.value = resolvedRole
                    userSyncJobs.forEach { it.cancel() }
                    userSyncJobs = repository.startUserScopedRealtimeSync(
                        scope = viewModelScope,
                        uid = firebaseUser.uid,
                        role = resolvedRole
                    )
                }
            }
        }

        try {
            Firebase.auth.addAuthStateListener(authListener)
        } catch (_: Exception) {
        }

        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureInitialData()
            repository.startRealtimeSync(viewModelScope)
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            Firebase.auth.removeAuthStateListener(authListener)
        } catch (_: Exception) {
        }
    }

    // --- SETTINGS ---

    fun setLanguage(newLanguage: AppLanguage) {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesManager.setLanguage(newLanguage)
            val profile = _currentUserProfile.value
            if (profile != null) {
                repository.updateUserProfile(
                    uid = profile.uid,
                    displayName = profile.displayName,
                    phone = profile.phone,
                    deliveryAddress = profile.deliveryAddress,
                    preferredLanguage = newLanguage.code
                )
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesManager.setDarkMode(enabled)
        }
    }

    // --- AUTHENTICATION ---

    fun signInWithGoogle(activityContext: Context, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            val res = AuthManager.signInWithGoogle(activityContext)
            res.fold(
                onSuccess = { user ->
                    val profile = repository.resolveAndSyncUser(user, language.value.code)
                    _currentUserProfile.value = profile
                    _userRole.value = profile?.role ?: AuthManager.resolveBaseRole(user, false)
                    _isAuthBusy.value = false
                    onComplete(true)
                },
                onFailure = { err ->
                    _isAuthBusy.value = false
                    if (err !is androidx.credentials.exceptions.GetCredentialCancellationException) {
                        _authError.value = err.localizedMessage ?: "Sign-in failed"
                    }
                    onComplete(false)
                }
            )
        }
    }

    fun attemptAutoSignIn(activityContext: Context) {
        viewModelScope.launch {
            if (Firebase.auth.currentUser == null) {
                AuthManager.attemptAutoSignIn(activityContext)
            }
        }
    }

    fun signOut(activityContext: Context) {
        viewModelScope.launch {
            AuthManager.signOut(activityContext)
            _currentUserProfile.value = null
            _userRole.value = UserRole.GUEST
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun updateCustomerProfile(
        displayName: String,
        phone: String,
        deliveryAddress: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val current = _currentUserProfile.value
        if (current == null) {
            onError("Sign in required")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.updateUserProfile(
                uid = current.uid,
                displayName = displayName,
                phone = phone,
                deliveryAddress = deliveryAddress,
                preferredLanguage = language.value.code
            )
            withContext(Dispatchers.Main) {
                res.fold(
                    onSuccess = {
                        _currentUserProfile.value = current.copy(
                            displayName = displayName.trim(),
                            phone = phone.trim(),
                            deliveryAddress = deliveryAddress.trim()
                        )
                        onSuccess()
                    },
                    onFailure = { onError(it.localizedMessage ?: "Profile update failed") }
                )
            }
        }
    }

    // --- REFRESH ---

    fun refreshNow(manual: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            if (manual) _isRefreshing.value = true
            val uid = _currentUserProfile.value?.uid ?: try { Firebase.auth.currentUser?.uid } catch (_: Exception) { null }
            val isAdmin = _userRole.value == UserRole.ADMIN
            repository.silentRefresh(uid, isAdmin)
            _lastSyncMillis.value = System.currentTimeMillis()
            if (manual) _isRefreshing.value = false
        }
    }

    fun dismissNewProductAlert() {
        repository.dismissNewProductAlert()
    }

    // --- CART & WISHLIST ---

    fun addToCart(product: Furniture, quantity: Int = 1, onDone: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addToCart(product, quantity)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun updateCartQuantity(productId: Long, quantity: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateCartQuantity(productId, quantity)
        }
    }

    fun removeFromCart(productId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.removeFromCart(productId)
        }
    }

    fun toggleFavorite(id: Long, onToggled: (Boolean) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val nowFav = repository.toggleFavorite(id)
            withContext(Dispatchers.Main) { onToggled(nowFav) }
        }
    }

    // --- CHECKOUT & ORDERS ---

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        paymentMethod: String,
        notes: String,
        needsCustomManufacturing: Boolean,
        itemsOverride: List<CartItem>? = null,
        onSuccess: (FurnitureOrder) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val itemsToOrder = itemsOverride ?: cartItems.value
            val email = _currentUserProfile.value?.email.orEmpty()
            val res = repository.placeOrder(
                customerName = customerName,
                customerEmail = email,
                customerPhone = customerPhone,
                deliveryAddress = deliveryAddress,
                items = itemsToOrder,
                deliveryFee = 0L,
                paymentMethod = paymentMethod,
                notes = notes,
                needsCustomManufacturing = needsCustomManufacturing
            )
            // Also keep profile contact fields saved for next checkout
            val profile = _currentUserProfile.value
            if (res.isSuccess && profile != null) {
                repository.updateUserProfile(
                    uid = profile.uid,
                    displayName = customerName.ifBlank { profile.displayName },
                    phone = customerPhone,
                    deliveryAddress = deliveryAddress,
                    preferredLanguage = language.value.code
                )
            }
            withContext(Dispatchers.Main) {
                res.fold(
                    onSuccess = { onSuccess(it) },
                    onFailure = { onError(it.localizedMessage ?: "Failed to place order") }
                )
            }
        }
    }

    fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        statusNotes: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.updateOrderStatus(orderId, newStatus, statusNotes)
            withContext(Dispatchers.Main) {
                res.fold(
                    onSuccess = { onSuccess() },
                    onFailure = { onError(it.localizedMessage ?: "Status update failed") }
                )
            }
        }
    }

    // --- REVIEWS ---

    fun submitReview(
        product: Furniture,
        rating: Int,
        comment: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val reviewerName = _currentUserProfile.value?.displayName
            ?: try { Firebase.auth.currentUser?.displayName } catch (_: Exception) { null }
            ?: "Mteja wa Mwenda"
        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.submitReview(product, reviewerName, rating, comment)
            withContext(Dispatchers.Main) {
                res.fold(
                    onSuccess = { onSuccess() },
                    onFailure = { onError(it.localizedMessage ?: "Failed to submit review") }
                )
            }
        }
    }

    // --- PROMOTIONS (ADMIN) ---

    fun createPromotion(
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
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.createPromotion(
                titleSw, titleEn, subtitleSw, subtitleEn, badgeText, discountPercent, targetCategory, accentColorKey
            )
            withContext(Dispatchers.Main) {
                res.fold(
                    onSuccess = { onSuccess() },
                    onFailure = { onError(it.localizedMessage ?: "Failed to add promotion") }
                )
            }
        }
    }

    fun togglePromotionActive(promoId: String, isActive: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.togglePromotionActive(promoId, isActive)
        }
    }

    fun deletePromotion(promoId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePromotion(promoId)
        }
    }

    fun setCustomerActiveStatus(uid: String, isActive: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setCustomerActiveStatus(uid, isActive)
        }
    }

    // --- ADMIN CATALOG MANAGEMENT ---

    fun addProduct(
        name: String,
        category: String,
        price: Long,
        description: String,
        woodType: String,
        dimensions: String,
        iconEmoji: String,
        imageUri: Uri?,
        stockQuantity: Int = 8,
        originalPrice: Long = 0L,
        isFeatured: Boolean = false,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.addProduct(
                name = name,
                category = category,
                price = price,
                description = description,
                woodType = woodType,
                dimensions = dimensions,
                iconEmoji = iconEmoji,
                sourceImageUri = imageUri,
                stockQuantity = stockQuantity,
                originalPrice = originalPrice,
                isFeatured = isFeatured
            )
            withContext(Dispatchers.Main) {
                result.fold(
                    onSuccess = { onSuccess() },
                    onFailure = { onError(it.localizedMessage ?: "Kosa la kuongeza bidhaa") }
                )
            }
        }
    }

    fun updateProduct(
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
        stockQuantity: Int? = null,
        originalPrice: Long? = null,
        isFeatured: Boolean? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.updateProduct(
                id = id,
                name = name,
                category = category,
                price = price,
                description = description,
                woodType = woodType,
                dimensions = dimensions,
                iconEmoji = iconEmoji,
                newImageUri = newImageUri,
                keepExistingImage = keepExistingImage,
                stockQuantity = stockQuantity,
                originalPrice = originalPrice,
                isFeatured = isFeatured
            )
            withContext(Dispatchers.Main) {
                result.fold(
                    onSuccess = { onSuccess() },
                    onFailure = { onError(it.localizedMessage ?: "Kosa la kusasisha bidhaa") }
                )
            }
        }
    }

    fun deleteProduct(id: Long, onComplete: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteProduct(id)
            withContext(Dispatchers.Main) { onComplete() }
        }
    }

    fun publishAnnouncement(
        title: String,
        message: String,
        targetProductId: String = "",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.publishAnnouncement(title, message, targetProductId)
            withContext(Dispatchers.Main) {
                result.fold(
                    onSuccess = { onSuccess() },
                    onFailure = { onError(it.localizedMessage ?: "Kosa la kutuma tangazo") }
                )
            }
        }
    }

    fun resetCatalog(onComplete: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetToDefaults()
            withContext(Dispatchers.Main) { onComplete() }
        }
    }

    fun updateAppDistributionConfig(
        downloadUrl: String,
        playStoreUrl: String,
        latestVersionCode: Long,
        latestVersionName: String,
        releaseNotes: String,
        isApkAvailable: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.updateAppDistributionConfig(
                downloadUrl = downloadUrl,
                playStoreUrl = playStoreUrl,
                latestVersionCode = latestVersionCode,
                latestVersionName = latestVersionName,
                releaseNotes = releaseNotes,
                isApkAvailable = isApkAvailable
            )
            withContext(Dispatchers.Main) {
                result.fold(
                    onSuccess = { onSuccess() },
                    onFailure = { err -> onError(err.localizedMessage ?: "Kosa la kusasisha taarifa za app.") }
                )
            }
        }
    }

    fun syncAllLocalProductsToFirestore(
        onSuccess: (MigrationResult) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.syncAllLocalProductsToFirestore()
            withContext(Dispatchers.Main) {
                result.fold(
                    onSuccess = { res -> onSuccess(res) },
                    onFailure = { err -> onError(err.localizedMessage ?: "Kosa la kusawazisha na Firestore.") }
                )
            }
        }
    }

    fun exportCatalogBackup(onResult: (BackupSummary) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val summary = repository.exportCatalogBackup()
            withContext(Dispatchers.Main) { onResult(summary) }
        }
    }

    // --- MWENDA CHAT MESSAGING ---

    fun setCustomerChatOpen(isOpen: Boolean) {
        repository.setCustomerChatOpen(isOpen)
    }

    fun selectAdminConversation(customerId: String?) {
        _adminSelectedConversationId.value = customerId
        repository.setActiveAdminChatCustomerId(customerId)
    }

    fun sendCustomerChatMessage(
        text: String,
        imageUri: Uri? = null,
        messageType: ChatMessageType = ChatMessageType.TEXT,
        productId: Long = 0L,
        productName: String = "",
        productPrice: Long = 0L,
        customDimensions: String = "",
        relatedOrderNumber: String = "",
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val profile = _currentUserProfile.value
        val firebaseUser = Firebase.auth.currentUser
        if (firebaseUser == null) {
            onError("Tafadhali ingia na Google kwanza ili kutuma ujumbe.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val encodedImage = if (imageUri != null) {
                val imgRes = repository.prepareChatImageData(imageUri)
                if (imgRes.isFailure) {
                    withContext(Dispatchers.Main) {
                        onError(imgRes.exceptionOrNull()?.localizedMessage ?: "Imeshindwa kusoma picha.")
                    }
                    return@launch
                }
                imgRes.getOrDefault("")
            } else {
                ""
            }
            val effectiveType = if (encodedImage.isNotBlank() && messageType == ChatMessageType.TEXT) {
                ChatMessageType.IMAGE
            } else {
                messageType
            }
            val res = repository.sendCustomerChatMessage(
                customerName = profile?.displayName?.ifBlank { null }
                    ?: firebaseUser.displayName
                    ?: "Mwenda Customer",
                customerEmail = profile?.email?.ifBlank { null } ?: firebaseUser.email.orEmpty(),
                customerPhone = profile?.phone.orEmpty(),
                text = text,
                imageData = encodedImage,
                messageType = effectiveType,
                productId = productId,
                productName = productName,
                productPrice = productPrice,
                customDimensions = customDimensions,
                relatedOrderNumber = relatedOrderNumber
            )
            withContext(Dispatchers.Main) {
                res.fold(
                    onSuccess = { onSuccess() },
                    onFailure = { err -> onError(err.localizedMessage ?: "Imeshindwa kutuma ujumbe.") }
                )
            }
        }
    }

    fun sendAdminChatReply(
        customerId: String,
        customerName: String,
        text: String,
        imageUri: Uri? = null,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val adminName = _currentUserProfile.value?.displayName?.ifBlank { null }
            ?: Firebase.auth.currentUser?.displayName
            ?: "Mwenda Furniture"
        viewModelScope.launch(Dispatchers.IO) {
            val encodedImage = if (imageUri != null) {
                val imgRes = repository.prepareChatImageData(imageUri)
                if (imgRes.isFailure) {
                    withContext(Dispatchers.Main) {
                        onError(imgRes.exceptionOrNull()?.localizedMessage ?: "Imeshindwa kusoma picha.")
                    }
                    return@launch
                }
                imgRes.getOrDefault("")
            } else {
                ""
            }
            val effectiveType = if (encodedImage.isNotBlank()) ChatMessageType.IMAGE else ChatMessageType.TEXT
            val res = repository.sendAdminChatReply(
                customerId = customerId,
                customerName = customerName,
                adminName = adminName,
                text = text,
                imageData = encodedImage,
                messageType = effectiveType
            )
            withContext(Dispatchers.Main) {
                res.fold(
                    onSuccess = { onSuccess() },
                    onFailure = { err -> onError(err.localizedMessage ?: "Imeshindwa kutuma jibu.") }
                )
            }
        }
    }

    fun markCustomerChatRead() {
        val uid = Firebase.auth.currentUser?.uid ?: return
        val conv = customerConversation.value
        val msgs = customerMessages.value
        viewModelScope.launch(Dispatchers.IO) {
            repository.markCustomerChatRead(
                customerId = uid,
                messages = msgs,
                hasUnreadCounter = (conv?.unreadByCustomerCount ?: 0) > 0
            )
        }
    }

    fun markAdminChatRead(customerId: String) {
        val conv = adminConversations.value.firstOrNull { it.customerId == customerId }
        val msgs = adminActiveChatMessages.value
        viewModelScope.launch(Dispatchers.IO) {
            repository.markAdminChatRead(
                customerId = customerId,
                messages = msgs,
                hasUnreadCounter = (conv?.unreadByAdminCount ?: 0) > 0
            )
        }
    }

    fun toggleConversationArchived(
        customerId: String,
        archived: Boolean,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.setConversationArchived(customerId, archived)
            if (res.isFailure) {
                withContext(Dispatchers.Main) {
                    onError(res.exceptionOrNull()?.localizedMessage ?: "Imeshindwa kuhifadhi mazungumzo.")
                }
            }
        }
    }
}
