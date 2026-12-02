package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.FurnitureRepository
import com.example.data.local.FurnitureDatabase
import com.example.data.local.FurnitureEntity
import com.example.data.storage.ImageStorageManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.example.util.ShareHelper
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: FurnitureDatabase
    private lateinit var imageStorageManager: ImageStorageManager
    private lateinit var repository: FurnitureRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, FurnitureDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        imageStorageManager = ImageStorageManager(context)
        repository = FurnitureRepository(
            dao = database.furnitureDao(),
            imageStorageManager = imageStorageManager,
            firestoreService = null,
            context = context,
            ecommerceService = null,
            localCartDao = database.localCartDao(),
            localWishlistDao = database.localWishlistDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `read string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Mwenda Furniture", appName)
    }

    @Test
    fun `verify product sharing message contains full details and NO app download link or apk instructions`() {
        val testProduct = com.example.model.Furniture(
            id = 1,
            name = "Kitanda cha Kisasa",
            category = "Vitanda",
            price = 300000L,
            description = "Kitanda imara cha mninga 5x6 ft.",
            imagePath = "",
            woodType = "Mbao ya Mninga",
            dimensions = "5x6 ft"
        )

        val productMessage = ShareHelper.buildProductShareMessage(testProduct)

        // Must include all furniture product info
        assertTrue("Must include MWENDA FURNITURE WORKS", productMessage.contains("MWENDA FURNITURE WORKS"))
        assertTrue("Must include Product Name", productMessage.contains("Kitanda cha Kisasa"))
        assertTrue("Must include TZS price", productMessage.contains("TZS 300,000"))
        assertTrue("Must include description", productMessage.contains("Kitanda imara cha mninga"))
        assertTrue("Must include dimensions", productMessage.contains("5x6 ft"))
        assertTrue("Must include material", productMessage.contains("Mbao ya Mninga"))
        assertTrue("Must include contact phone", productMessage.contains("+255 746 916 874"))
        assertTrue("Must include location", productMessage.contains("Mbeya"))

        // CRITICAL: Must NEVER include download links, APK files, or app installation instructions
        assertFalse("Must NOT include download link", productMessage.contains("http://", ignoreCase = true))
        assertFalse("Must NOT include https link", productMessage.contains("https://", ignoreCase = true))
        assertFalse("Must NOT include apk download link", productMessage.contains(".apk", ignoreCase = true))
        assertFalse("Must NOT include Pakua App", productMessage.contains("Pakua", ignoreCase = true))
        assertFalse("Must NOT include Download App", productMessage.contains("Download", ignoreCase = true))
        assertFalse("Must NOT include Sakinisha", productMessage.contains("Sakinisha", ignoreCase = true))
        assertFalse("Must NOT include AI Studio links", productMessage.contains("ais-dev", ignoreCase = true))
        assertFalse("Must NOT include karakana", productMessage.contains("karakana", ignoreCase = true))
    }

    @Test
    fun `verify app sharing message contains download link and NO product details`() {
        val testDownloadUrl = "https://example.com/download/MwendaFurniture.apk"
        val appMessage = ShareHelper.buildAppShareMessage(testDownloadUrl)

        assertTrue("Must include MWENDA FURNITURE APP header", appMessage.contains("MWENDA FURNITURE APP"))
        assertTrue("Must include Karibu Mwenda Furniture Works", appMessage.contains("Karibu Mwenda Furniture Works!"))
        assertTrue("Must include download URL", appMessage.contains(testDownloadUrl))

        // Must NOT include individual product fields
        assertFalse("Must not include individual product name", appMessage.contains("Kitanda cha Kisasa"))
        assertFalse("Must not include price tag", appMessage.contains("💰 Bei:"))
        assertFalse("Must not include dimensions tag", appMessage.contains("📏 Vipimo:"))
        assertFalse("Must not include material tag", appMessage.contains("🪵 Material:"))
        assertFalse("Must not contain karakana", appMessage.contains("karakana", ignoreCase = true))

        // When blank, falls back to the preferred Mwenda Furniture Works URL
        val defaultMessage = ShareHelper.buildAppShareMessage("")
        assertTrue("Must include Mwenda Furniture Works link", defaultMessage.contains("https://mwenda-furniture-works.pages.dev"))

        // Verify direct APK URL resolution across hosting platforms
        assertEquals(
            "https://mwenda-furniture-works.pages.dev/MwendaFurniture.apk",
            ShareHelper.getApkDirectUrl("https://mwenda-furniture-works.pages.dev")
        )
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjK",
            ShareHelper.getApkDirectUrl("https://drive.google.com/file/d/1AbCdEfGhIjK/view?usp=sharing")
        )
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.aistudio.mwendafurniture.vckpxm",
            ShareHelper.getApkDirectUrl("https://play.google.com/store/apps/details?id=com.aistudio.mwendafurniture.vckpxm")
        )
        assertEquals(
            "https://example.com/custom/app-release.apk",
            ShareHelper.getApkDirectUrl("https://example.com/custom/app-release.apk")
        )
    }

    @Test
    fun `seed catalog and verify persistent Room entities`() = runBlocking {
        repository.ensureInitialData()
        val products = repository.allProducts.first()
        assertTrue("Catalog should contain default items", products.isNotEmpty())
        assertEquals(42, products.size)
    }

    @Test
    fun `export catalog backup generates valid JSON backup with 42 items`() = runBlocking {
        repository.ensureInitialData()
        val backupSummary = repository.exportCatalogBackup()
        assertTrue(backupSummary.isSuccessful)
        assertEquals(42, backupSummary.totalProducts)
        val backupFile = File(backupSummary.backupFilePath)
        assertTrue(backupFile.exists())
        assertTrue(backupFile.length() > 0)
    }

    @Test
    fun `verify four updated furniture prices match exact requirements`() = runBlocking {
        repository.ensureInitialData()
        val products = repository.allProducts.first()
        
        val kitanda = products.find { it.name == "Kitanda cha Kisasa" }
        assertNotNull("Kitanda cha Kisasa must exist", kitanda)
        assertEquals(300000L, kitanda?.price)

        val kabati = products.find { it.name == "Kabati la Nguo Milango Miwili" }
        assertNotNull("Kabati la Nguo Milango Miwili must exist", kabati)
        assertEquals(230000L, kabati?.price)

        val kusomea = products.find { it.name == "Kiti na Meza vya Kusomea" }
        assertNotNull("Kiti na Meza vya Kusomea must exist", kusomea)
        assertEquals(35000L, kusomea?.price)

        val gesi = products.find { it.name == "Meza ya Gesi" }
        assertNotNull("Meza ya Gesi must exist", gesi)
        assertEquals(40000L, gesi?.price)
    }

    @Test
    fun `add product without image inserts into Room`() = runBlocking {
        val result = repository.addProduct(
            name = "Meza ya Kisasa",
            category = "Meza",
            price = 250000L,
            description = "Meza ya kisasa ya mbao",
            woodType = "Mninga",
            dimensions = "1.5m x 0.8m",
            iconEmoji = "🪵",
            sourceImageUri = null
        )

        assertTrue(result.isSuccess)
        val insertedId = result.getOrThrow()
        val entity = database.furnitureDao().getProductById(insertedId)
        assertNotNull(entity)
        assertEquals("Meza ya Kisasa", entity?.name)
        assertEquals(250000L, entity?.price)
        assertEquals("", entity?.imagePath)
    }

    @Test
    fun `delete product cleans up internal image when unused elsewhere`() = runBlocking {
        // Create a dummy image file in internal storage
        val imagesDir = File(context.filesDir, "furniture_images")
        imagesDir.mkdirs()
        val dummyImage = File(imagesDir, "test_furniture.jpg")
        dummyImage.writeText("fake image bytes")
        assertTrue(dummyImage.exists())

        // Insert product with this image
        val entity = FurnitureEntity(
            name = "Kitanda cha Mtihani",
            category = "Vitanda",
            price = 400000L,
            description = "Mtihani",
            imagePath = dummyImage.absolutePath
        )
        val id = database.furnitureDao().insertProduct(entity)

        // Delete product
        val deleteResult = repository.deleteProduct(id)
        assertTrue(deleteResult.isSuccess)

        // Verify product deleted from Room
        assertNull(database.furnitureDao().getProductById(id))

        // Verify image file deleted from internal storage
        assertFalse(dummyImage.exists())
    }

    @Test
    fun `delete product preserves image if used by another product`() = runBlocking {
        val imagesDir = File(context.filesDir, "furniture_images")
        imagesDir.mkdirs()
        val sharedImage = File(imagesDir, "shared_furniture.jpg")
        sharedImage.writeText("shared image content")
        assertTrue(sharedImage.exists())

        val product1 = FurnitureEntity(name = "P1", category = "Sofa", price = 100L, description = "", imagePath = sharedImage.absolutePath)
        val product2 = FurnitureEntity(name = "P2", category = "Sofa", price = 200L, description = "", imagePath = sharedImage.absolutePath)

        val id1 = database.furnitureDao().insertProduct(product1)
        val id2 = database.furnitureDao().insertProduct(product2)

        // Delete product 1
        repository.deleteProduct(id1)

        // Product 2 still uses the image -> image file must NOT be deleted
        assertTrue(sharedImage.exists())
        assertNotNull(database.furnitureDao().getProductById(id2))

        // Now delete product 2 -> image file must now be deleted
        repository.deleteProduct(id2)
        assertFalse(sharedImage.exists())
    }

    @Test
    fun `update product allows editing text fields while keeping existing image`() = runBlocking {
        val imagesDir = File(context.filesDir, "furniture_images")
        imagesDir.mkdirs()
        val existingImage = File(imagesDir, "keep_image.jpg")
        existingImage.writeText("original image")

        val entity = FurnitureEntity(
            name = "Kabati la Zamani",
            category = "Makabati",
            price = 300000L,
            description = "Kabati",
            imagePath = existingImage.absolutePath
        )
        val id = database.furnitureDao().insertProduct(entity)

        // Update text fields with keepExistingImage = true
        val updateResult = repository.updateProduct(
            id = id,
            name = "Kabati Lililoboreshwa",
            category = "Makabati",
            price = 350000L,
            description = "Maelezo mapya",
            woodType = "Mninga Imara",
            dimensions = "2m x 2m",
            iconEmoji = "🚪",
            newImageUri = null,
            keepExistingImage = true
        )

        assertTrue(updateResult.isSuccess)
        val updated = database.furnitureDao().getProductById(id)
        assertNotNull(updated)
        assertEquals("Kabati Lililoboreshwa", updated?.name)
        assertEquals(350000L, updated?.price)
        assertEquals(existingImage.absolutePath, updated?.imagePath)
        assertTrue(existingImage.exists())
    }

    @Test
    fun `cart operations add update quantity and remove items cleanly`() = runBlocking {
        repository.ensureInitialData()
        val firstProduct = repository.allProducts.first().first()

        repository.addToCart(firstProduct, 2)
        val afterAdd = repository.cartItems.first()
        assertEquals(1, afterAdd.size)
        assertEquals(2, afterAdd.first().quantity)
        assertEquals(firstProduct.price * 2, afterAdd.first().lineTotal)

        repository.updateCartQuantity(firstProduct.id, 4)
        val afterUpdate = repository.cartItems.first()
        assertEquals(4, afterUpdate.first().quantity)

        repository.removeFromCart(firstProduct.id)
        val afterRemove = repository.cartItems.first()
        assertTrue(afterRemove.isEmpty())
    }

    @Test
    fun `toggleFavorite persists in Room and wishlist dao`() = runBlocking {
        repository.ensureInitialData()
        val prod = repository.allProducts.first().first()
        assertFalse(prod.isFavorite)

        val favNow = repository.toggleFavorite(prod.id)
        assertTrue(favNow)
        assertTrue(database.furnitureDao().getProductById(prod.id)?.isFavorite == true)

        val unfavNow = repository.toggleFavorite(prod.id)
        assertFalse(unfavNow)
        assertTrue(database.furnitureDao().getProductById(prod.id)?.isFavorite == false)
    }

    @Test
    fun `order status progresses through all 7 workflow stages`() {
        var current: com.example.model.OrderStatus? = com.example.model.OrderStatus.ORDER_PLACED
        val visited = mutableListOf<com.example.model.OrderStatus>()
        while (current != null) {
            visited.add(current)
            current = current.nextStage()
        }
        assertEquals(7, visited.size)
        assertEquals(com.example.model.OrderStatus.WORKFLOW_STEPS, visited)
        assertNull(com.example.model.OrderStatus.CANCELLED.nextStage())
    }

    @Test
    fun `furniture discount percentage and sales report compute accurately`() {
        val discounted = com.example.model.Furniture(
            id = 99L,
            name = "Sofa Ofa",
            category = "Sofa",
            price = 400000L,
            originalPrice = 500000L,
            description = "Sofa",
            stockQuantity = 1
        )
        assertTrue(discounted.hasDiscount())
        assertEquals(20, discounted.discountPercent())

        val orders = listOf(
            com.example.model.FurnitureOrder(
                id = "o1",
                orderNumber = "MWD-101",
                customerId = "u1",
                items = listOf(
                    com.example.model.OrderItem(
                        productId = 99L,
                        productName = "Sofa Ofa",
                        category = "Sofa",
                        unitPrice = 400000L,
                        quantity = 2
                    )
                ),
                subtotal = 800000L,
                totalAmount = 800000L,
                status = com.example.model.OrderStatus.DELIVERED
            ),
            com.example.model.FurnitureOrder(
                id = "o2",
                orderNumber = "MWD-102",
                customerId = "u2",
                totalAmount = 250000L,
                status = com.example.model.OrderStatus.CANCELLED
            )
        )
        val users = listOf(
            com.example.model.UserProfile(uid = "u1", role = com.example.model.UserRole.CUSTOMER),
            com.example.model.UserProfile(uid = "admin", role = com.example.model.UserRole.ADMIN)
        )

        val report = repository.computeSalesReport(orders, listOf(discounted), users)
        assertEquals(800000L, report.totalRevenue)
        assertEquals(2, report.totalOrders)
        assertEquals(1, report.deliveredOrders)
        assertEquals(1, report.cancelledOrders)
        assertEquals(0, report.activeOrders)
        assertEquals(1, report.totalCustomers)
        assertEquals(1, report.lowStockCount)
    }

    @Test
    fun `bilingual strings localize categories and order statuses for Swahili and English`() {
        val sw = com.example.localization.getStrings(com.example.localization.AppLanguage.SWAHILI)
        val en = com.example.localization.getStrings(com.example.localization.AppLanguage.ENGLISH)

        assertEquals("Vitanda", sw.categoryLabel("Vitanda"))
        assertEquals("Beds", en.categoryLabel("Vitanda"))
        assertEquals("Inatengenezwa", sw.orderStatusLabel(com.example.model.OrderStatus.MANUFACTURING))
        assertEquals("Manufacturing", en.orderStatusLabel(com.example.model.OrderStatus.MANUFACTURING))
    }
}
