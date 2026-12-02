package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.auth.AuthManager
import com.example.data.backup.BackupSummary
import com.example.data.backup.CatalogBackupManager
import com.example.data.firestore.AnnouncementItem
import com.example.data.firestore.AppDistributionConfig
import com.example.data.firestore.FirestoreCatalogService
import com.example.data.firestore.FirestoreChatService
import com.example.data.firestore.FirestoreEcommerceService
import com.example.data.local.FurnitureDao
import com.example.data.local.FurnitureDatabase
import com.example.data.local.FurnitureEntity
import com.example.data.local.LocalCartDao
import com.example.data.local.LocalCartItemEntity
import com.example.data.local.LocalWishlistDao
import com.example.data.local.LocalWishlistEntity
import com.example.data.storage.ImageStorageManager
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
import com.example.util.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MigrationResult(
    val totalProcessed: Int,
    val imagesUploaded: Int,
    val failureCount: Int,
    val failureDetails: List<String>
)

class FurnitureRepository(
    private val dao: FurnitureDao,
    private val imageStorageManager: ImageStorageManager,
    private val firestoreService: FirestoreCatalogService? = null,
    private val context: Context? = null,
    private val ecommerceService: FirestoreEcommerceService? = null,
    private val localCartDao: LocalCartDao? = null,
    private val localWishlistDao: LocalWishlistDao? = null,
    private val chatService: FirestoreChatService? = null
) {
    private val backupManager: CatalogBackupManager? = context?.let { CatalogBackupManager(it, dao) }

    val allProducts: Flow<List<Furniture>> = dao.getAllProducts()
        .map { list -> list.map { it.toFurniture() } }
        .flowOn(Dispatchers.IO)

    val cartItems: Flow<List<CartItem>> = (localCartDao?.observeCartItems() ?: flowOf(emptyList()))
        .map { list -> list.map { it.toCartItem() } }
        .flowOn(Dispatchers.IO)

    private val _latestAnnouncement = MutableStateFlow<AnnouncementItem?>(null)
    val latestAnnouncement = _latestAnnouncement.asStateFlow()

    private val _newProductAlert = MutableStateFlow<Furniture?>(null)
    val newProductAlert = _newProductAlert.asStateFlow()

    private val _appDistributionConfig = MutableStateFlow(AppDistributionConfig())
    val appDistributionConfig = _appDistributionConfig.asStateFlow()

    private val _isSoftwareUpdateAvailable = MutableStateFlow(false)
    val isSoftwareUpdateAvailable = _isSoftwareUpdateAvailable.asStateFlow()

    private val _promotions = MutableStateFlow<List<Promotion>>(emptyList())
    val promotions = _promotions.asStateFlow()

    private val _reviews = MutableStateFlow<List<ProductReview>>(emptyList())
    val reviews = _reviews.asStateFlow()

    private val _customerOrders = MutableStateFlow<List<FurnitureOrder>>(emptyList())
    val customerOrders = _customerOrders.asStateFlow()

    private val _adminOrders = MutableStateFlow<List<FurnitureOrder>>(emptyList())
    val adminOrders = _adminOrders.asStateFlow()

    private val _customerAccounts = MutableStateFlow<List<UserProfile>>(emptyList())
    val customerAccounts = _customerAccounts.asStateFlow()

    private val _customerConversation = MutableStateFlow<ChatConversation?>(null)
    val customerConversation = _customerConversation.asStateFlow()

    private val _customerMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val customerMessages = _customerMessages.asStateFlow()

    private val _adminConversations = MutableStateFlow<List<ChatConversation>>(emptyList())
    val adminConversations = _adminConversations.asStateFlow()

    @Volatile
    private var isCustomerChatOpen: Boolean = false

    @Volatile
    private var activeAdminChatCustomerId: String? = null

    fun setCustomerChatOpen(isOpen: Boolean) {
        isCustomerChatOpen = isOpen
    }

    fun setActiveAdminChatCustomerId(customerId: String?) {
        activeAdminChatCustomerId = customerId
    }

    fun dismissNewProductAlert() {
        _newProductAlert.value = null
    }

    suspend fun ensureInitialData() = withContext(Dispatchers.IO) {
        try {
            val count = dao.getProductCount()
            if (count < 40) {
                FurnitureDatabase.seedDefaultCatalog(dao)
            }
            backupManager?.exportCatalogBackup()
        } catch (e: Exception) {
            Log.e("FurnitureRepository", "Kosa la kuangalia data za awali: ${e.message}", e)
        }
    }

    fun startRealtimeSync(scope: CoroutineScope) {
        if (firestoreService != null) {
            // 1. Synchronize remote furniture catalog with local Room DB
            scope.launch(Dispatchers.IO) {
                firestoreService.observeFurniture()
                    .catch { e ->
                        Log.w("FurnitureRepository", "Ufuatiliaji wa Firestore umesitishwa: ${e.message}")
                    }
                    .collect { remoteItems ->
                        applyRemoteFurnitureSnapshot(remoteItems, notifyNew = true)
                    }
            }

            // 2. Synchronize remote announcements and notify users
            scope.launch(Dispatchers.IO) {
                firestoreService.observeAnnouncements()
                    .catch { e ->
                        Log.w("FurnitureRepository", "Ufuatiliaji wa matangazo ya Firestore umesitishwa: ${e.message}")
                    }
                    .collect { announcements ->
                        val latest = announcements.maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
                        if (latest != null && latest.id != _latestAnnouncement.value?.id) {
                            val prevAnnouncement = _latestAnnouncement.value
                            _latestAnnouncement.value = latest

                            if (prevAnnouncement != null && context != null) {
                                val prodId = latest.targetProductId.toLongOrNull()
                                NotificationHelper.showNotification(
                                    context = context,
                                    title = "Tangazo: ${latest.title}",
                                    message = latest.message,
                                    productId = prodId
                                )
                            }
                        }
                    }
            }

            // 3. Synchronize app distribution and version updates
            scope.launch(Dispatchers.IO) {
                firestoreService.observeAppDistributionConfig()
                    .catch { e ->
                        Log.w("FurnitureRepository", "Ufuatiliaji wa app config umesitishwa: ${e.message}")
                    }
                    .collect { config ->
                        if (config != null) {
                            _appDistributionConfig.value = config
                            val currentVersionCode = com.example.BuildConfig.VERSION_CODE.toLong()
                            val updateAvailable = config.latestVersionCode > currentVersionCode
                            _isSoftwareUpdateAvailable.value = updateAvailable

                            if (updateAvailable && context != null) {
                                NotificationHelper.showNotification(
                                    context = context,
                                    title = "Sasisho la App: v${config.latestVersionName}",
                                    message = "Toleo jipya la Mwenda Furniture linapatikana: ${config.releaseNotes}. Gusa kusakinisha.",
                                    productId = null
                                )
                            }
                        }
                    }
            }
        }

        if (ecommerceService != null) {
            // 4. Observe public promotions
            scope.launch(Dispatchers.IO) {
                ecommerceService.observePromotions()
                    .catch { e -> Log.w("FurnitureRepository", "Promotions stream stopped: ${e.message}") }
                    .collect { _promotions.value = it }
            }

            // 5. Observe public product reviews
            scope.launch(Dispatchers.IO) {
                ecommerceService.observeReviews()
                    .catch { e -> Log.w("FurnitureRepository", "Reviews stream stopped: ${e.message}") }
                    .collect { _reviews.value = it }
            }
        }
    }

    fun startUserScopedRealtimeSync(
        scope: CoroutineScope,
        uid: String?,
        role: UserRole
    ): List<kotlinx.coroutines.Job> {
        val jobs = mutableListOf<kotlinx.coroutines.Job>()
        if (ecommerceService == null || uid.isNullOrBlank()) {
            _customerOrders.value = emptyList()
            _adminOrders.value = emptyList()
            _customerAccounts.value = emptyList()
            return jobs
        }

        // Observe customer's own orders
        jobs += scope.launch(Dispatchers.IO) {
            ecommerceService.observeCustomerOrders(uid)
                .catch { e -> Log.w("FurnitureRepository", "Customer orders stream error: ${e.message}") }
                .collect { _customerOrders.value = it }
        }

        // Observe remote cart and merge with local cart
        jobs += scope.launch(Dispatchers.IO) {
            ecommerceService.observeRemoteCart(uid)
                .catch { e -> Log.w("FurnitureRepository", "Remote cart stream error: ${e.message}") }
                .collect { remoteCart ->
                    if (localCartDao != null && remoteCart.isNotEmpty()) {
                        for (item in remoteCart) {
                            val local = localCartDao.getCartItem(item.productId)
                            if (local == null) {
                                localCartDao.upsertCartItem(
                                    LocalCartItemEntity(
                                        productId = item.productId,
                                        productName = item.productName,
                                        category = item.category,
                                        unitPrice = item.unitPrice,
                                        quantity = item.quantity,
                                        imagePath = item.imagePath,
                                        iconEmoji = item.iconEmoji,
                                        woodType = item.woodType,
                                        dimensions = item.dimensions
                                    )
                                )
                            }
                        }
                    }
                }
        }

        if (role == UserRole.ADMIN) {
            jobs += scope.launch(Dispatchers.IO) {
                ecommerceService.observeAllOrdersForAdmin()
                    .catch { e -> Log.w("FurnitureRepository", "Admin orders stream error: ${e.message}") }
                    .collect { _adminOrders.value = it }
            }

            jobs += scope.launch(Dispatchers.IO) {
                ecommerceService.observeAllCustomersForAdmin()
                    .catch { e -> Log.w("FurnitureRepository", "Admin customers stream error: ${e.message}") }
                    .collect { _customerAccounts.value = it }
            }
        } else {
            _adminOrders.value = emptyList()
            _customerAccounts.value = emptyList()
        }

        // Mwenda Chat real-time streams
        if (chatService != null) {
            var customerChatHydrated = false
            var lastCustomerUnread = 0

            jobs += scope.launch(Dispatchers.IO) {
                chatService.observeCustomerConversation(uid)
                    .catch { e -> Log.w("FurnitureRepository", "Customer conversation stream error: ${e.message}") }
                    .collect { conv ->
                        val newUnread = conv?.unreadByCustomerCount ?: 0
                        if (customerChatHydrated &&
                            newUnread > lastCustomerUnread &&
                            !isCustomerChatOpen &&
                            context != null
                        ) {
                            NotificationHelper.showNotification(
                                context = context,
                                title = "Mwenda Furniture • Ujumbe Mpya",
                                message = conv?.lastMessageText?.ifBlank { "Umepewa jibu jipya kutoka Mwenda Furniture." }
                                    ?: "Umepewa jibu jipya kutoka Mwenda Furniture.",
                                openChat = true,
                                notificationId = 71001
                            )
                        }
                        lastCustomerUnread = newUnread
                        customerChatHydrated = true
                        _customerConversation.value = conv
                    }
            }

            jobs += scope.launch(Dispatchers.IO) {
                chatService.observeMessages(uid)
                    .catch { e -> Log.w("FurnitureRepository", "Customer chat messages stream error: ${e.message}") }
                    .collect { _customerMessages.value = it }
            }

            if (role == UserRole.ADMIN) {
                var adminChatsHydrated = false
                var previousUnreadByCustomer = emptyMap<String, Int>()
                jobs += scope.launch(Dispatchers.IO) {
                    chatService.observeAllConversationsForAdmin()
                        .catch { e -> Log.w("FurnitureRepository", "Admin conversations stream error: ${e.message}") }
                        .collect { list ->
                            if (adminChatsHydrated && context != null) {
                                val updatedThread = list.firstOrNull { conv ->
                                    val prev = previousUnreadByCustomer[conv.customerId] ?: 0
                                    conv.unreadByAdminCount > prev &&
                                        conv.customerId != activeAdminChatCustomerId
                                }
                                if (updatedThread != null) {
                                    NotificationHelper.showNotification(
                                        context = context,
                                        title = "Ujumbe kutoka ${updatedThread.customerName}",
                                        message = updatedThread.lastMessageText.ifBlank { "Ujumbe mpya wa mteja" },
                                        openAdminMessages = true,
                                        notificationId = 72000 + (updatedThread.customerId.hashCode() and 0xFF)
                                    )
                                }
                            }
                            previousUnreadByCustomer = list.associate { it.customerId to it.unreadByAdminCount }
                            adminChatsHydrated = true
                            _adminConversations.value = list
                        }
                }
            } else {
                _adminConversations.value = emptyList()
            }
        } else {
            _customerConversation.value = null
            _customerMessages.value = emptyList()
            _adminConversations.value = emptyList()
        }

        return jobs
    }

    suspend fun silentRefresh(uid: String?, isAdmin: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firestoreService?.fetchFurnitureOnce()?.onSuccess { items ->
                applyRemoteFurnitureSnapshot(items, notifyNew = false)
            }
            ecommerceService?.fetchPromotionsOnce()?.onSuccess { promos ->
                _promotions.value = promos
            }
            if (!uid.isNullOrBlank() && ecommerceService != null) {
                ecommerceService.fetchOrdersOnce(uid, isAdmin = false).onSuccess {
                    _customerOrders.value = it
                }
                if (isAdmin) {
                    ecommerceService.fetchOrdersOnce(uid, isAdmin = true).onSuccess {
                        _adminOrders.value = it
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("FurnitureRepository", "Silent refresh warning: ${e.message}")
            Result.failure(e)
        }
    }

    private suspend fun applyRemoteFurnitureSnapshot(
        remoteItems: List<com.example.data.firestore.FirestoreFurnitureItem>,
        notifyNew: Boolean
    ) {
        try {
            if (remoteItems.isNotEmpty()) {
                val remoteNames = remoteItems.map { it.name.trim() }.toSet()
                val localItems = dao.getAllProductsList()

                for (local in localItems) {
                    if (local.name.trim() !in remoteNames) {
                        dao.deleteProductById(local.id)
                        if (local.imagePath.isNotBlank() && imageStorageManager.isInternalStorageImage(local.imagePath)) {
                            imageStorageManager.deleteImageFile(local.imagePath)
                        }
                    }
                }

                for (remote in remoteItems) {
                    val existing = dao.getProductByName(remote.name)
                    val localFile = imageStorageManager.resolveImageFile(remote.imagePath, remote.name)
                    val finalPath = localFile?.absolutePath ?: remote.imagePath

                    if (existing == null) {
                        val entity = FurnitureEntity(
                            name = remote.name,
                            category = remote.category,
                            price = remote.price,
                            description = remote.description,
                            imagePath = finalPath,
                            woodType = remote.woodType,
                            dimensions = remote.dimensions,
                            iconEmoji = remote.iconEmoji,
                            isFavorite = remote.isFavorite,
                            createdAt = remote.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            stockQuantity = remote.stockQuantity,
                            originalPrice = remote.originalPrice,
                            isFeatured = remote.isFeatured,
                            soldCount = remote.soldCount,
                            averageRating = remote.averageRating,
                            reviewCount = remote.reviewCount
                        )
                        val newId = dao.insertProduct(entity)

                        if (notifyNew && localItems.isNotEmpty() && context != null) {
                            val furniture = entity.copy(id = newId).toFurniture()
                            _newProductAlert.value = furniture
                            NotificationHelper.showNotification(
                                context = context,
                                title = "Samani Mpya: ${furniture.name}",
                                message = "Mwenda Furniture imeongeza ${furniture.name} (${furniture.formattedPrice()}). Gusa kuona picha na maelezo.",
                                productId = newId
                            )
                        }
                    } else {
                        val updated = existing.copy(
                            category = remote.category,
                            price = remote.price,
                            description = remote.description,
                            woodType = remote.woodType,
                            dimensions = remote.dimensions,
                            iconEmoji = remote.iconEmoji,
                            stockQuantity = remote.stockQuantity,
                            originalPrice = remote.originalPrice,
                            isFeatured = remote.isFeatured,
                            soldCount = remote.soldCount,
                            averageRating = remote.averageRating,
                            reviewCount = remote.reviewCount,
                            imagePath = if (finalPath.isNotBlank()) finalPath else existing.imagePath
                        )
                        dao.updateProduct(updated)
                    }
                }
            } else if (notifyNew && Firebase.auth.currentUser != null) {
                val user = Firebase.auth.currentUser
                if (AuthManager.isBootstrappedAdmin(user)) {
                    val localCount = dao.getProductCount()
                    if (localCount > 0) {
                        syncAllLocalProductsToFirestore()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("FurnitureRepository", "Kosa wakati wa kusawazisha katalogi ya Firestore: ${e.message}", e)
        }
    }

    // --- PRODUCT CRUD ---

    suspend fun addProduct(
        name: String,
        category: String,
        price: Long,
        description: String,
        woodType: String,
        dimensions: String,
        iconEmoji: String,
        sourceImageUri: Uri?,
        stockQuantity: Int = 8,
        originalPrice: Long = 0L,
        isFeatured: Boolean = false
    ): Result<Long> = withContext(Dispatchers.IO) {
        var savedImagePath = ""
        try {
            if (sourceImageUri != null) {
                val saveResult = imageStorageManager.saveImageFromUri(sourceImageUri)
                if (saveResult.isFailure) {
                    return@withContext Result.failure(
                        saveResult.exceptionOrNull() ?: Exception("Imeshindwa kuhifadhi picha.")
                    )
                }
                savedImagePath = saveResult.getOrThrow()
            }

            val entity = FurnitureEntity(
                name = name.trim(),
                category = category,
                price = price,
                description = description.trim(),
                imagePath = savedImagePath,
                woodType = woodType.ifBlank { "Mbao ya Mninga" },
                dimensions = dimensions.ifBlank { "Vipimo vya Kawaida" },
                iconEmoji = iconEmoji,
                isFavorite = false,
                createdAt = System.currentTimeMillis(),
                stockQuantity = stockQuantity.coerceAtLeast(0),
                originalPrice = originalPrice.coerceAtLeast(0L),
                isFeatured = isFeatured
            )

            val insertedId = dao.insertProduct(entity)

            if (firestoreService != null && Firebase.auth.currentUser != null) {
                try {
                    val remoteImagePath = imageStorageManager.ensureRemoteImagePath(entity.imagePath)
                    firestoreService.createFurniture(
                        name = entity.name,
                        category = entity.category,
                        price = entity.price,
                        description = entity.description,
                        imagePath = remoteImagePath,
                        woodType = entity.woodType,
                        dimensions = entity.dimensions,
                        iconEmoji = entity.iconEmoji,
                        isFavorite = false,
                        stockQuantity = entity.stockQuantity,
                        originalPrice = entity.originalPrice,
                        isFeatured = entity.isFeatured
                    )
                } catch (e: Exception) {
                    Log.w("FurnitureRepository", "Firestore sync alert: ${e.message}")
                }
            }

            backupManager?.exportCatalogBackup()
            Result.success(insertedId)
        } catch (e: Exception) {
            Log.e("FurnitureRepository", "Kosa wakati wa kuongeza bidhaa: ${e.message}", e)
            if (savedImagePath.isNotBlank()) {
                imageStorageManager.deleteImageFile(savedImagePath)
            }
            Result.failure(e)
        }
    }

    suspend fun updateProduct(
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
        isFeatured: Boolean? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var newlySavedImagePath = ""
        try {
            val existing = dao.getProductById(id)
                ?: return@withContext Result.failure(Exception("Bidhaa haikupatikana kwa ajili ya marekebisho."))

            val oldImagePath = existing.imagePath
            val finalImagePath = when {
                newImageUri != null -> {
                    val saveResult = imageStorageManager.saveImageFromUri(newImageUri)
                    if (saveResult.isFailure) {
                        return@withContext Result.failure(
                            saveResult.exceptionOrNull() ?: Exception("Imeshindwa kuhifadhi picha mpya.")
                        )
                    }
                    newlySavedImagePath = saveResult.getOrThrow()
                    newlySavedImagePath
                }
                keepExistingImage -> oldImagePath
                else -> ""
            }

            val updatedEntity = existing.copy(
                name = name.trim(),
                category = category,
                price = price,
                description = description.trim(),
                imagePath = finalImagePath,
                woodType = woodType.ifBlank { existing.woodType },
                dimensions = dimensions.ifBlank { existing.dimensions },
                iconEmoji = iconEmoji,
                stockQuantity = stockQuantity ?: existing.stockQuantity,
                originalPrice = originalPrice ?: existing.originalPrice,
                isFeatured = isFeatured ?: existing.isFeatured
            )

            dao.updateProduct(updatedEntity)

            if (firestoreService != null && Firebase.auth.currentUser != null) {
                try {
                    val remoteImagePath = imageStorageManager.ensureRemoteImagePath(updatedEntity.imagePath)
                    firestoreService.updateFurnitureByName(
                        name = updatedEntity.name,
                        category = updatedEntity.category,
                        price = updatedEntity.price,
                        description = updatedEntity.description,
                        imagePath = remoteImagePath,
                        woodType = updatedEntity.woodType,
                        dimensions = updatedEntity.dimensions,
                        iconEmoji = updatedEntity.iconEmoji,
                        isFavorite = updatedEntity.isFavorite,
                        stockQuantity = updatedEntity.stockQuantity,
                        originalPrice = updatedEntity.originalPrice,
                        isFeatured = updatedEntity.isFeatured
                    )
                } catch (e: Exception) {
                    Log.w("FurnitureRepository", "Firestore update alert: ${e.message}")
                }
            }

            if (oldImagePath.isNotBlank() && oldImagePath != finalImagePath) {
                val usageCount = dao.countProductsWithImagePath(oldImagePath)
                if (usageCount == 0 && imageStorageManager.isInternalStorageImage(oldImagePath)) {
                    imageStorageManager.deleteImageFile(oldImagePath)
                }
            }

            backupManager?.exportCatalogBackup()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FurnitureRepository", "Kosa wakati wa kusasisha bidhaa: ${e.message}", e)
            if (newlySavedImagePath.isNotBlank()) {
                imageStorageManager.deleteImageFile(newlySavedImagePath)
            }
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(id: Long): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val product = dao.getProductById(id)
                ?: return@withContext Result.failure(Exception("Bidhaa haikupatikana."))

            val productName = product.name
            val imagePath = product.imagePath
            dao.deleteProductById(id)

            if (firestoreService != null && Firebase.auth.currentUser != null) {
                try {
                    firestoreService.deleteFurnitureByName(productName)
                } catch (e: Exception) {
                    Log.w("FurnitureRepository", "Firestore delete alert: ${e.message}")
                }
            }

            if (imagePath.isNotBlank()) {
                val remainingUsage = dao.countProductsWithImagePath(imagePath)
                if (remainingUsage == 0 && imageStorageManager.isInternalStorageImage(imagePath)) {
                    imageStorageManager.deleteImageFile(imagePath)
                }
            }

            backupManager?.exportCatalogBackup()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FurnitureRepository", "Kosa wakati wa kufuta bidhaa: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun syncAllLocalProductsToFirestore(): Result<MigrationResult> = withContext(Dispatchers.IO) {
        if (firestoreService == null) return@withContext Result.failure(Exception("Huduma ya Firestore haipatikani kwenye mfumo."))
        if (Firebase.auth.currentUser == null) return@withContext Result.failure(Exception("Lazima uwe umeingia kama Admin kupitia Google Sign-In ili kusawazisha na Cloud Firestore."))

        try {
            backupManager?.exportCatalogBackup()

            val localProducts = dao.getAllProductsList()
            var count = 0
            var imagesCount = 0
            val failureList = mutableListOf<String>()

            for (product in localProducts) {
                try {
                    val remotePayload = imageStorageManager.ensureRemoteImagePathForFurniture(
                        name = product.name,
                        category = product.category,
                        price = product.price,
                        woodType = product.woodType,
                        dimensions = product.dimensions,
                        iconEmoji = product.iconEmoji,
                        imagePath = product.imagePath
                    )
                    if (remotePayload.isNotBlank()) {
                        imagesCount++
                    }

                    val remoteDocId = firestoreService.findDocIdByName(product.name)
                    if (remoteDocId == null) {
                        firestoreService.createFurniture(
                            name = product.name,
                            category = product.category,
                            price = product.price,
                            description = product.description,
                            imagePath = remotePayload,
                            woodType = product.woodType,
                            dimensions = product.dimensions,
                            iconEmoji = product.iconEmoji,
                            isFavorite = product.isFavorite,
                            stockQuantity = product.stockQuantity,
                            originalPrice = product.originalPrice,
                            isFeatured = product.isFeatured,
                            soldCount = product.soldCount,
                            averageRating = product.averageRating,
                            reviewCount = product.reviewCount
                        ).getOrThrow()
                        count++
                    } else {
                        firestoreService.updateFurniture(
                            docId = remoteDocId,
                            name = product.name,
                            category = product.category,
                            price = product.price,
                            description = product.description,
                            imagePath = remotePayload,
                            woodType = product.woodType,
                            dimensions = product.dimensions,
                            iconEmoji = product.iconEmoji,
                            isFavorite = product.isFavorite,
                            stockQuantity = product.stockQuantity,
                            originalPrice = product.originalPrice,
                            isFeatured = product.isFeatured
                        ).getOrThrow()
                        count++
                    }
                } catch (e: Exception) {
                    failureList.add("${product.name}: ${e.message}")
                }
            }
            Result.success(
                MigrationResult(
                    totalProcessed = count,
                    imagesUploaded = imagesCount,
                    failureCount = failureList.size,
                    failureDetails = failureList
                )
            )
        } catch (e: Exception) {
            Log.e("FurnitureRepository", "Kosa la kusawazisha na Firestore: ${e.message}", e)
            Result.failure(e)
        }
    }

    // --- CART & WISHLIST ---

    suspend fun addToCart(product: Furniture, quantity: Int = 1): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cartDao = localCartDao ?: return@withContext Result.success(Unit)
            val existing = cartDao.getCartItem(product.id)
            val newQty = ((existing?.quantity ?: 0) + quantity).coerceIn(1, 100)
            val entity = LocalCartItemEntity(
                productId = product.id,
                productName = product.name,
                category = product.category,
                unitPrice = product.price,
                quantity = newQty,
                imagePath = product.imagePath,
                iconEmoji = product.iconEmoji,
                woodType = product.woodType,
                dimensions = product.dimensions,
                updatedAt = System.currentTimeMillis()
            )
            cartDao.upsertCartItem(entity)

            val uid = Firebase.auth.currentUser?.uid
            if (uid != null && ecommerceService != null) {
                ecommerceService.upsertRemoteCartItem(uid, entity.toCartItem())
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(productId: Long, quantity: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cartDao = localCartDao ?: return@withContext Result.success(Unit)
            if (quantity <= 0) {
                return@withContext removeFromCart(productId)
            }
            cartDao.updateQuantity(productId, quantity.coerceIn(1, 100))
            val uid = Firebase.auth.currentUser?.uid
            if (uid != null && ecommerceService != null) {
                val updated = cartDao.getCartItem(productId)
                if (updated != null) {
                    ecommerceService.upsertRemoteCartItem(uid, updated.toCartItem())
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(productId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            localCartDao?.removeCartItem(productId)
            val uid = Firebase.auth.currentUser?.uid
            if (uid != null && ecommerceService != null) {
                ecommerceService.removeRemoteCartItem(uid, productId)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearCart(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            localCartDao?.clearCart()
            val uid = Firebase.auth.currentUser?.uid
            if (uid != null && ecommerceService != null) {
                ecommerceService.clearRemoteCart(uid)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(id: Long): Boolean = withContext(Dispatchers.IO) {
        try {
            val product = dao.getProductById(id) ?: return@withContext false
            val next = !product.isFavorite
            dao.updateFavorite(id, next)
            if (next) {
                localWishlistDao?.upsertWishlist(LocalWishlistEntity(productId = id, productName = product.name))
            } else {
                localWishlistDao?.removeWishlist(id)
            }
            next
        } catch (e: Exception) {
            Log.e("FurnitureRepository", "Kosa la favorite: ${e.message}", e)
            false
        }
    }

    // --- ORDERS ---

    suspend fun placeOrder(
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        deliveryAddress: String,
        items: List<CartItem>,
        deliveryFee: Long,
        paymentMethod: String,
        notes: String,
        needsCustomManufacturing: Boolean
    ): Result<FurnitureOrder> = withContext(Dispatchers.IO) {
        val service = ecommerceService
            ?: return@withContext Result.failure(IllegalStateException("Firestore service unavailable"))
        val res = service.placeOrder(
            customerName = customerName,
            customerEmail = customerEmail,
            customerPhone = customerPhone,
            deliveryAddress = deliveryAddress,
            cartItems = items,
            deliveryFee = deliveryFee,
            paymentMethod = paymentMethod,
            notes = notes,
            needsCustomManufacturing = needsCustomManufacturing
        )
        if (res.isSuccess) {
            for (ordered in items) {
                val existing = dao.getProductById(ordered.productId)
                if (existing != null) {
                    val updatedStock = (existing.stockQuantity - ordered.quantity).coerceAtLeast(0)
                    dao.updateProduct(
                        existing.copy(
                            stockQuantity = updatedStock,
                            soldCount = existing.soldCount + ordered.quantity
                        )
                    )
                }
            }
            clearCart()
        }
        res
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        statusNotes: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val service = ecommerceService
            ?: return@withContext Result.failure(IllegalStateException("Firestore service unavailable"))
        service.updateOrderStatus(orderId, newStatus, statusNotes)
    }

    // --- PROMOTIONS & REVIEWS ---

    suspend fun createPromotion(
        titleSw: String,
        titleEn: String,
        subtitleSw: String,
        subtitleEn: String,
        badgeText: String,
        discountPercent: Int,
        targetCategory: String,
        accentColorKey: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val service = ecommerceService
            ?: return@withContext Result.failure(IllegalStateException("Firestore service unavailable"))
        service.createPromotion(titleSw, titleEn, subtitleSw, subtitleEn, badgeText, discountPercent, targetCategory, accentColorKey)
    }

    suspend fun togglePromotionActive(promoId: String, isActive: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val service = ecommerceService
            ?: return@withContext Result.failure(IllegalStateException("Firestore service unavailable"))
        service.togglePromotionActive(promoId, isActive)
    }

    suspend fun deletePromotion(promoId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val service = ecommerceService
            ?: return@withContext Result.failure(IllegalStateException("Firestore service unavailable"))
        service.deletePromotion(promoId)
    }

    suspend fun submitReview(
        product: Furniture,
        userName: String,
        rating: Int,
        comment: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val service = ecommerceService
            ?: return@withContext Result.failure(IllegalStateException("Firestore service unavailable"))
        val res = service.submitReview(product.id, product.name, userName, rating, comment)
        if (res.isSuccess) {
            val productReviews = _reviews.value.filter { it.productId == product.id }
            val newCount = productReviews.size + 1
            val newAvg = ((productReviews.sumOf { it.rating } + rating).toDouble() / newCount.toDouble())
            dao.updateRatingStats(product.id, newAvg, newCount)
        }
        res
    }

    // --- USER PROFILE & ROLE ---

    suspend fun resolveAndSyncUser(user: FirebaseUser?, preferredLanguage: String): UserProfile? = withContext(Dispatchers.IO) {
        if (user == null) return@withContext null
        val service = ecommerceService
        if (service != null) {
            val res = service.syncSignedInUserProfile(user, preferredLanguage)
            res.getOrNull() ?: UserProfile(
                uid = user.uid,
                displayName = user.displayName ?: "Mwenda User",
                email = user.email ?: "",
                role = AuthManager.resolveBaseRole(user, false),
                preferredLanguage = preferredLanguage
            )
        } else {
            UserProfile(
                uid = user.uid,
                displayName = user.displayName ?: "Mwenda User",
                email = user.email ?: "",
                role = AuthManager.resolveBaseRole(user, false),
                preferredLanguage = preferredLanguage
            )
        }
    }

    suspend fun updateUserProfile(
        uid: String,
        displayName: String,
        phone: String,
        deliveryAddress: String,
        preferredLanguage: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val service = ecommerceService
            ?: return@withContext Result.failure(IllegalStateException("Firestore service unavailable"))
        service.updateUserProfile(uid, displayName, phone, deliveryAddress, preferredLanguage)
    }

    suspend fun setCustomerActiveStatus(uid: String, isActive: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val service = ecommerceService
            ?: return@withContext Result.failure(IllegalStateException("Firestore service unavailable"))
        service.setCustomerActiveStatus(uid, isActive)
    }

    fun computeSalesReport(
        orders: List<FurnitureOrder>,
        products: List<Furniture>,
        customers: List<UserProfile>
    ): SalesReportSummary {
        val validOrders = orders.filter { it.status != OrderStatus.CANCELLED }
        val totalRevenue = validOrders.sumOf { it.totalAmount }
        val delivered = orders.count { it.status == OrderStatus.DELIVERED }
        val cancelled = orders.count { it.status == OrderStatus.CANCELLED }
        val active = orders.count { it.status != OrderStatus.DELIVERED && it.status != OrderStatus.CANCELLED }
        val lowStock = products.count { it.stockQuantity <= 2 }

        val productQtyMap = mutableMapOf<String, Int>()
        val categoryRevMap = mutableMapOf<String, Long>()
        for (order in validOrders) {
            for (item in order.items) {
                productQtyMap[item.productName] = (productQtyMap[item.productName] ?: 0) + item.quantity
                val cat = item.category.ifBlank { "Nyingine" }
                categoryRevMap[cat] = (categoryRevMap[cat] ?: 0L) + item.lineTotal
            }
        }
        val topProducts = productQtyMap.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }

        return SalesReportSummary(
            totalRevenue = totalRevenue,
            totalOrders = orders.size,
            activeOrders = active,
            deliveredOrders = delivered,
            cancelledOrders = cancelled,
            totalCustomers = customers.count { it.role == UserRole.CUSTOMER },
            lowStockCount = lowStock,
            topSellingProducts = topProducts,
            revenueByCategory = categoryRevMap
        )
    }

    // --- BACKUP, ANNOUNCEMENTS & APP CONFIG ---

    suspend fun exportCatalogBackup(): BackupSummary = withContext(Dispatchers.IO) {
        backupManager?.exportCatalogBackup() ?: BackupSummary(
            totalProducts = dao.getProductCount(),
            productsWithImages = 0,
            backupFilePath = "",
            timestamp = "",
            isSuccessful = false,
            message = "Huduma ya backup haipatikani."
        )
    }

    suspend fun restoreCatalogBackup(): Result<Int> = withContext(Dispatchers.IO) {
        backupManager?.restoreCatalogBackup() ?: Result.failure(Exception("Huduma ya backup haipatikani."))
    }

    suspend fun publishAnnouncement(title: String, message: String, targetProductId: String = ""): Result<String> {
        return if (firestoreService != null && Firebase.auth.currentUser != null) {
            firestoreService.publishAnnouncement(title, message, targetProductId)
        } else {
            Result.failure(Exception("Lazima uwe umeingia kama Admin kupitia Google Sign-In kutuma tangazo."))
        }
    }

    suspend fun resetToDefaults() = withContext(Dispatchers.IO) {
        try {
            dao.clearAll()
            FurnitureDatabase.seedDefaultCatalog(dao)
        } catch (e: Exception) {
            Log.e("FurnitureRepository", "Kosa la kurejesha data: ${e.message}", e)
        }
    }

    suspend fun updateAppDistributionConfig(
        downloadUrl: String,
        playStoreUrl: String,
        latestVersionCode: Long,
        latestVersionName: String,
        releaseNotes: String,
        isApkAvailable: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (firestoreService != null && Firebase.auth.currentUser != null) {
            val result = firestoreService.updateAppDistributionConfig(
                downloadUrl = downloadUrl,
                playStoreUrl = playStoreUrl,
                latestVersionCode = latestVersionCode,
                latestVersionName = latestVersionName,
                releaseNotes = releaseNotes,
                isApkAvailable = isApkAvailable
            )
            if (result.isSuccess) {
                _appDistributionConfig.value = AppDistributionConfig(
                    downloadUrl = downloadUrl,
                    playStoreUrl = playStoreUrl,
                    latestVersionCode = latestVersionCode,
                    latestVersionName = latestVersionName,
                    releaseNotes = releaseNotes,
                    isApkAvailable = isApkAvailable
                )
            }
            result
        } else {
            Result.failure(Exception("Lazima uwe umeingia kama Admin kupitia Google Sign-In kusasisha taarifa za app."))
        }
    }

    // --- MWENDA CHAT MESSAGING ---

    fun observeChatMessages(conversationId: String): Flow<List<ChatMessage>> {
        val service = chatService ?: return flowOf(emptyList())
        if (conversationId.isBlank()) return flowOf(emptyList())
        return service.observeMessages(conversationId)
    }

    suspend fun prepareChatImageData(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        imageStorageManager.processAndEncodeImage(uri)
    }

    suspend fun sendCustomerChatMessage(
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        text: String,
        imageData: String = "",
        messageType: ChatMessageType = ChatMessageType.TEXT,
        productId: Long = 0L,
        productName: String = "",
        productPrice: Long = 0L,
        customDimensions: String = "",
        relatedOrderNumber: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val service = chatService
            ?: return@withContext Result.failure(IllegalStateException("Huduma ya Mwenda Chat haipatikani"))
        service.sendCustomerMessage(
            customerName = customerName,
            customerEmail = customerEmail,
            customerPhone = customerPhone,
            text = text,
            imageData = imageData,
            messageType = messageType,
            productId = productId,
            productName = productName,
            productPrice = productPrice,
            customDimensions = customDimensions,
            relatedOrderNumber = relatedOrderNumber
        )
    }

    suspend fun sendAdminChatReply(
        customerId: String,
        customerName: String,
        adminName: String,
        text: String,
        imageData: String = "",
        messageType: ChatMessageType = ChatMessageType.TEXT
    ): Result<String> = withContext(Dispatchers.IO) {
        val service = chatService
            ?: return@withContext Result.failure(IllegalStateException("Huduma ya Mwenda Chat haipatikani"))
        service.sendAdminReply(
            customerId = customerId,
            customerName = customerName,
            adminName = adminName,
            text = text,
            imageData = imageData,
            messageType = messageType
        )
    }

    suspend fun markCustomerChatRead(
        customerId: String,
        messages: List<ChatMessage>,
        hasUnreadCounter: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val service = chatService ?: return@withContext Result.success(Unit)
        service.markConversationReadByCustomer(customerId, messages, hasUnreadCounter)
    }

    suspend fun markAdminChatRead(
        customerId: String,
        messages: List<ChatMessage>,
        hasUnreadCounter: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val service = chatService ?: return@withContext Result.success(Unit)
        service.markConversationReadByAdmin(customerId, messages, hasUnreadCounter)
    }

    suspend fun setConversationArchived(
        customerId: String,
        archived: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val service = chatService
            ?: return@withContext Result.failure(IllegalStateException("Huduma ya Mwenda Chat haipatikani"))
        service.setConversationArchived(customerId, archived)
    }
}
