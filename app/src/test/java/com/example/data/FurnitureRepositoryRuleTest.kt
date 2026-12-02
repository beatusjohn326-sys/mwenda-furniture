package com.example.data

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.firestore.FirestoreCatalogService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FurnitureRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun createFurniture_authenticatedAdmin_createsDocument(): Unit = runBlocking {
        signInTestUser(ADMIN_EMAIL)
        val service = FirestoreCatalogService(firestore)

        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            service.createFurniture(
                name = "Kitanda cha Mninga 6x6",
                category = "Vitanda",
                price = 600000L,
                description = "Kitanda cha kifahari",
                imagePath = "/storage/kitanda.jpg",
                woodType = "Mninga",
                dimensions = "6x6 ft",
                iconEmoji = "🛏️",
                isFavorite = false
            )
        }

        assertTrue("Expected creation to succeed", result.isSuccess)
        val docId = result.getOrNull()
        assertNotNull(docId)
        assertTrue(docId!!.isNotBlank())
    }

    @Test
    fun observeFurniture_unauthenticatedUser_canReadPublicCatalog(): Unit = runBlocking {
        signInTestUser(ADMIN_EMAIL)
        val service = FirestoreCatalogService(firestore)
        val docId = withTimeout(DEFAULT_TIMEOUT_MS) {
            service.createFurniture(
                name = "Sofa la Ngozi",
                category = "Sofa",
                price = 850000L,
                description = "Sofa zuri sana",
                imagePath = "",
                woodType = "Mkongo",
                dimensions = "Seti ya 5",
                iconEmoji = "🛋️",
                isFavorite = false
            ).getOrThrow()
        }

        // Simulate customer not signed in
        auth.signOut()
        val customerService = FirestoreCatalogService(firestore)

        val items = withTimeout(FLOW_TIMEOUT_MS) {
            customerService.observeFurniture().first { list ->
                list.any { it.id == docId }
            }
        }
        assertTrue("Expected to find created furniture in public catalog", items.any { it.id == docId })
    }

    @Test
    fun createFurniture_unauthenticatedUser_fails(): Unit = runBlocking {
        auth.signOut()
        val service = FirestoreCatalogService(firestore)

        val result = service.createFurniture(
            name = "Meza ya Hacker",
            category = "Meza",
            price = 100000L,
            description = "Hacked",
            imagePath = "",
            woodType = "Pine",
            dimensions = "1x1",
            iconEmoji = "🪵",
            isFavorite = false
        )
        assertTrue("Expected unauthenticated write to fail", result.isFailure)
    }

    @Test
    fun publishAnnouncement_authenticatedAdmin_succeeds(): Unit = runBlocking {
        signInTestUser(ADMIN_EMAIL)
        val service = FirestoreCatalogService(firestore)

        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            service.publishAnnouncement(
                title = "Karibu Msimu Mpya",
                message = "Tuna ofa kubwa za samani za mninga!",
                targetProductId = ""
            )
        }
        assertTrue("Expected announcement to succeed", result.isSuccess)
        val announcementId = result.getOrNull()
        assertNotNull(announcementId)
        assertTrue(announcementId!!.isNotBlank())
    }

    private companion object {
        const val ADMIN_EMAIL = "admin.mwenda@test.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 6000L
    }
}
