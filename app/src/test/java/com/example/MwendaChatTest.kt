package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.data.firestore.FirestoreChatConversation
import com.example.data.firestore.FirestoreChatMessage
import com.example.localization.EnglishStrings
import com.example.localization.LocalAppStrings
import com.example.localization.SwahiliStrings
import com.example.model.ChatConversation
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.ChatSenderRole
import com.example.model.Furniture
import com.example.model.FurnitureOrder
import com.example.model.MessageDeliveryStatus
import com.example.model.OrderStatus
import com.example.model.UserRole
import com.example.ui.screens.AdminMessagesSection
import com.example.ui.screens.ChatScreen
import com.example.ui.theme.MwendaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MwendaChatTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleMessages = listOf(
        ChatMessage(
            id = "m1",
            customerId = "cust_1",
            senderId = "cust_1",
            senderName = "Asha Juma",
            senderRole = ChatSenderRole.CUSTOMER,
            text = "Habari! Nataka kitanda cha Mninga 6x6",
            messageType = ChatMessageType.PRODUCT_INQUIRY,
            productId = 1L,
            productName = "Kitanda cha Mninga 6x6",
            productPrice = 850000L,
            deliveryStatus = MessageDeliveryStatus.READ,
            createdAtMillis = System.currentTimeMillis() - 60_000L
        ),
        ChatMessage(
            id = "m2",
            customerId = "cust_1",
            senderId = "admin_1",
            senderName = "Mwenda Furniture Works",
            senderRole = ChatSenderRole.ADMIN,
            text = "Karibu! Kitanda kipo tayari warshani Mbeya.",
            messageType = ChatMessageType.TEXT,
            deliveryStatus = MessageDeliveryStatus.DELIVERED,
            createdAtMillis = System.currentTimeMillis() - 10_000L
        )
    )

    private val sampleConversations = listOf(
        ChatConversation(
            customerId = "cust_1",
            customerName = "Asha Juma",
            customerEmail = "asha@example.com",
            customerPhone = "+255712000111",
            lastMessageText = "Habari! Nataka kitanda cha Mninga 6x6",
            lastSenderRole = ChatSenderRole.CUSTOMER,
            unreadByAdminCount = 2,
            archived = false,
            relatedProductId = 1L,
            relatedProductName = "Kitanda cha Mninga 6x6",
            relatedOrderNumber = "MWD-2026-101"
        ),
        ChatConversation(
            customerId = "cust_2",
            customerName = "Baraka Kilasi",
            customerEmail = "baraka@example.com",
            customerPhone = "+255755222333",
            lastMessageText = "Asante nimepokea sofa",
            lastSenderRole = ChatSenderRole.CUSTOMER,
            unreadByAdminCount = 0,
            archived = true
        )
    )

    @Test
    fun `chat screen shows sign in prompt for guest`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
                MwendaTheme {
                    ChatScreen(
                        onBack = {},
                        userRole = UserRole.GUEST
                    )
                }
            }
        }

        composeRule.onNodeWithTag("chat_google_signin_btn").assertIsDisplayed()
        composeRule.onNodeWithText("Sign in to start Mwenda Chat").assertIsDisplayed()
    }

    @Test
    fun `customer chat displays bubbles read receipts and sends text and custom specs`() {
        var sentText = ""
        var sentType = ChatMessageType.TEXT
        var sentDims = ""
        var markedRead = false

        val sampleProduct = Furniture(
            id = 5L,
            name = "Sofa ya Kisasa",
            category = "Sofa",
            price = 1200000L,
            description = "Sofa bora ya mbao ya Mninga"
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides SwahiliStrings) {
                MwendaTheme {
                    Box(modifier = Modifier.width(360.dp).height(760.dp)) {
                        ChatScreen(
                            onBack = {},
                            messages = sampleMessages,
                            userRole = UserRole.CUSTOMER,
                            initialProduct = sampleProduct,
                            onSendMessage = { text, _, type, _, _, _, dims, _, onSucc, _ ->
                                sentText = text
                                sentType = type
                                sentDims = dims
                                onSucc()
                            },
                            onMarkRead = { markedRead = true }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        assertTrue(markedRead)
        composeRule.onNodeWithTag("chat_bubble_m1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription(SwahiliStrings.chatStatusRead).assertIsDisplayed()
        composeRule.onNodeWithTag("chat_bubble_m2").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("chat_message_input").performTextInput("Naomba bei ya mwisho")
        composeRule.onNodeWithTag("chat_send_btn").performClick()

        assertEquals("Naomba bei ya mwisho", sentText)
        assertEquals(ChatMessageType.PRODUCT_INQUIRY, sentType)

        composeRule.onNodeWithTag("chat_custom_specs_btn").performClick()
        composeRule.onNodeWithTag("custom_spec_dimensions_input").performTextInput("6x6 ft, mbao mninga")
        composeRule.onNodeWithTag("custom_spec_notes_input").performTextInput("Rangi ya kahawia")
        composeRule.onNodeWithTag("custom_spec_submit_btn").performClick()

        assertEquals(ChatMessageType.CUSTOM_SPEC, sentType)
        assertEquals("6x6 ft, mbao mninga", sentDims)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `admin messages dashboard filters search archives and replies on tablet`() {
        var repliedCustomerId = ""
        var repliedText = ""
        var archivedToggle: Pair<String, Boolean>? = null

        val matchingOrders = listOf(
            FurnitureOrder(
                id = "ord_1",
                orderNumber = "MWD-2026-101",
                customerId = "cust_1",
                customerName = "Asha Juma",
                totalAmount = 850000L,
                status = OrderStatus.MANUFACTURING
            )
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
                MwendaTheme {
                    Box(modifier = Modifier.width(960.dp).height(760.dp)) {
                        AdminMessagesSection(
                            conversations = sampleConversations,
                            selectedConversationId = "cust_1",
                            activeMessages = sampleMessages,
                            orders = matchingOrders,
                            onSelectConversation = {},
                            onSendReply = { cid, _, text, _, onSucc, _ ->
                                repliedCustomerId = cid
                                repliedText = text
                                onSucc()
                            },
                            onMarkRead = {},
                            onToggleArchive = { cid, archived ->
                                archivedToggle = cid to archived
                            }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_conversation_card_cust_1").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_unread_badge_cust_1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("admin_chat_detail_pane").assertIsDisplayed()
        composeRule.onNodeWithText("Customer orders: 1 • #MWD-2026-101 (Manufacturing)").assertIsDisplayed()

        composeRule.onNodeWithTag("admin_chat_reply_input").performTextInput("Delivery starts tomorrow morning.")
        composeRule.onNodeWithTag("admin_chat_send_btn").performClick()
        assertEquals("cust_1", repliedCustomerId)
        assertEquals("Delivery starts tomorrow morning.", repliedText)

        composeRule.onNodeWithTag("admin_archive_btn_cust_1").performClick()
        assertEquals("cust_1" to true, archivedToggle)

        composeRule.onNodeWithTag("admin_filter_archived_chats").performClick()
        composeRule.onNodeWithTag("admin_conversation_card_cust_2").assertIsDisplayed()

        composeRule.onNodeWithTag("admin_chat_search_input").performTextInput("Kilasi")
        composeRule.onNodeWithTag("admin_conversation_card_cust_2").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp")
    fun `admin messages dashboard switches between list and detail on compact phone`() {
        var selectedId: String? = "cust_1"

        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
                MwendaTheme {
                    Box(modifier = Modifier.width(360.dp).height(700.dp)) {
                        AdminMessagesSection(
                            conversations = sampleConversations,
                            selectedConversationId = selectedId,
                            activeMessages = sampleMessages,
                            orders = emptyList(),
                            onSelectConversation = { selectedId = it },
                            onSendReply = { _, _, _, _, _, _ -> },
                            onMarkRead = {},
                            onToggleArchive = { _, _ -> }
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_chat_detail_pane").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_chat_back_btn").performClick()
        assertNull(selectedId)
    }

    @Test
    fun `firestore dto mapping preserves pending write status and archived flag`() {
        val pendingMsg = FirestoreChatMessage(
            id = "m_pending",
            customerId = "cust_1",
            senderId = "cust_1",
            senderName = "Asha",
            senderRole = "CUSTOMER",
            text = "Hello",
            deliveryStatus = "DELIVERED"
        ).toChatMessage(isPendingWrite = true)

        assertEquals(MessageDeliveryStatus.SENT, pendingMsg.deliveryStatus)

        val readMsg = FirestoreChatMessage(
            id = "m_read",
            customerId = "cust_1",
            senderId = "cust_1",
            senderName = "Asha",
            senderRole = "CUSTOMER",
            text = "Hello",
            deliveryStatus = "READ"
        ).toChatMessage(isPendingWrite = false)

        assertEquals(MessageDeliveryStatus.READ, readMsg.deliveryStatus)

        val conv = FirestoreChatConversation(
            id = "cust_1",
            customerId = "cust_1",
            customerName = "Asha",
            archived = true,
            unreadByAdminCount = 3
        ).toChatConversation()

        assertTrue(conv.archived)
        assertEquals(3, conv.unreadByAdminCount)
    }
}
