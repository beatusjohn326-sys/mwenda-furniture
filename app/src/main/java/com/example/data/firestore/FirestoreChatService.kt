package com.example.data.firestore

import android.content.Context
import com.example.R
import com.example.model.ChatConversation
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.ChatSenderRole
import com.example.model.MessageDeliveryStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreChatService(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth: FirebaseAuth get() = Firebase.auth

    private fun requireUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Authentication required")
    }

    fun observeCustomerConversation(customerId: String): Flow<ChatConversation?> {
        return db.collection("conversations")
            .document(customerId)
            .snapshots()
            .map { doc ->
                if (!doc.exists()) {
                    null
                } else {
                    doc.toObject(
                        FirestoreChatConversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toChatConversation()
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e as Exception, OperationType.GET, "conversations/$customerId")
                emit(null)
            }
    }

    fun observeAllConversationsForAdmin(): Flow<List<ChatConversation>> {
        return db.collection("conversations")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreChatConversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toChatConversation()
                }.sortedByDescending { it.lastMessageAtMillis }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e as Exception, OperationType.LIST, "conversations")
                emit(emptyList())
            }
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> {
        return db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val isPending = doc.metadata.hasPendingWrites()
                    doc.toObject(
                        FirestoreChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toChatMessage(isPendingWrite = isPending)
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(
                    e as Exception,
                    OperationType.LIST,
                    "conversations/$conversationId/messages"
                )
                emit(emptyList())
            }
    }

    suspend fun sendCustomerMessage(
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
    ): Result<String> {
        return try {
            val uid = requireUid()
            val cleanText = text.trim().take(2000)
            val cleanImage = imageData.trim()
            if (cleanText.isEmpty() && cleanImage.isEmpty()) {
                return Result.failure(IllegalArgumentException("Message text or image is required"))
            }
            if (cleanImage.length > 500_000) {
                return Result.failure(IllegalArgumentException("Image attachment is too large"))
            }

            val safeName = customerName.trim().take(120).ifBlank { "Mwenda Customer" }
            val safeEmail = customerEmail.trim().take(200)
            val safePhone = customerPhone.trim().take(40)
            val safeProductName = productName.trim().take(120)
            val safeDimensions = customDimensions.trim().take(300)
            val safeOrderNumber = relatedOrderNumber.trim().take(60)
            val preview = buildLastMessagePreview(
                text = cleanText,
                imageData = cleanImage,
                messageType = messageType,
                productName = safeProductName
            )

            val convRef = db.collection("conversations").document(uid)
            val msgRef = convRef.collection("messages").document()
            val existingConv = convRef.get().await()

            val msgPayload = mutableMapOf<String, Any>(
                "customerId" to uid,
                "senderId" to uid,
                "senderName" to safeName,
                "senderRole" to ChatSenderRole.CUSTOMER.key,
                "messageType" to messageType.key,
                "deliveryStatus" to MessageDeliveryStatus.DELIVERED.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanText.isNotEmpty()) msgPayload["text"] = cleanText
            if (cleanImage.isNotEmpty()) msgPayload["imageData"] = cleanImage
            if (productId > 0L) msgPayload["productId"] = productId
            if (safeProductName.isNotEmpty()) msgPayload["productName"] = safeProductName
            if (productPrice > 0L) msgPayload["productPrice"] = productPrice
            if (safeDimensions.isNotEmpty()) msgPayload["customDimensions"] = safeDimensions

            val batch = db.batch()
            batch.set(msgRef, msgPayload)

            if (!existingConv.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "customerId" to uid,
                    "customerName" to safeName,
                    "lastMessageText" to preview,
                    "lastMessageType" to messageType.key,
                    "lastSenderRole" to ChatSenderRole.CUSTOMER.key,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadByCustomerCount" to 0L,
                    "unreadByAdminCount" to 1L,
                    "customerLastReadAt" to FieldValue.serverTimestamp(),
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEmail.isNotEmpty()) createPayload["customerEmail"] = safeEmail
                if (safePhone.isNotEmpty()) createPayload["customerPhone"] = safePhone
                if (productId > 0L) createPayload["relatedProductId"] = productId
                if (safeProductName.isNotEmpty()) createPayload["relatedProductName"] = safeProductName
                if (safeOrderNumber.isNotEmpty()) createPayload["relatedOrderNumber"] = safeOrderNumber
                batch.set(convRef, createPayload)
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "customerName" to safeName,
                    "lastMessageText" to preview,
                    "lastMessageType" to messageType.key,
                    "lastSenderRole" to ChatSenderRole.CUSTOMER.key,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadByAdminCount" to FieldValue.increment(1L),
                    "customerLastReadAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEmail.isNotEmpty()) updatePayload["customerEmail"] = safeEmail
                if (safePhone.isNotEmpty()) updatePayload["customerPhone"] = safePhone
                if (productId > 0L) updatePayload["relatedProductId"] = productId
                if (safeProductName.isNotEmpty()) updatePayload["relatedProductName"] = safeProductName
                if (safeOrderNumber.isNotEmpty()) updatePayload["relatedOrderNumber"] = safeOrderNumber
                batch.update(convRef, updatePayload)
            }

            batch.commit().await()
            Result.success(msgRef.id)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun sendAdminReply(
        customerId: String,
        customerName: String,
        adminName: String,
        text: String,
        imageData: String = "",
        messageType: ChatMessageType = ChatMessageType.TEXT
    ): Result<String> {
        return try {
            val adminUid = requireUid()
            val cleanCustomerId = customerId.trim()
            if (cleanCustomerId.isEmpty()) {
                return Result.failure(IllegalArgumentException("Customer ID is required"))
            }
            val cleanText = text.trim().take(2000)
            val cleanImage = imageData.trim()
            if (cleanText.isEmpty() && cleanImage.isEmpty()) {
                return Result.failure(IllegalArgumentException("Reply text or image is required"))
            }
            if (cleanImage.length > 500_000) {
                return Result.failure(IllegalArgumentException("Image attachment is too large"))
            }

            val safeAdminName = adminName.trim().take(120).ifBlank { "Mwenda Furniture" }
            val safeCustomerName = customerName.trim().take(120).ifBlank { "Mwenda Customer" }
            val preview = buildLastMessagePreview(
                text = cleanText,
                imageData = cleanImage,
                messageType = messageType,
                productName = ""
            )

            val convRef = db.collection("conversations").document(cleanCustomerId)
            val msgRef = convRef.collection("messages").document()
            val existingConv = convRef.get().await()

            val msgPayload = mutableMapOf<String, Any>(
                "customerId" to cleanCustomerId,
                "senderId" to adminUid,
                "senderName" to safeAdminName,
                "senderRole" to ChatSenderRole.ADMIN.key,
                "messageType" to messageType.key,
                "deliveryStatus" to MessageDeliveryStatus.DELIVERED.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanText.isNotEmpty()) msgPayload["text"] = cleanText
            if (cleanImage.isNotEmpty()) msgPayload["imageData"] = cleanImage

            val batch = db.batch()
            batch.set(msgRef, msgPayload)

            if (!existingConv.exists()) {
                val createPayload = mapOf(
                    "customerId" to cleanCustomerId,
                    "customerName" to safeCustomerName,
                    "lastMessageText" to preview,
                    "lastMessageType" to messageType.key,
                    "lastSenderRole" to ChatSenderRole.ADMIN.key,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadByCustomerCount" to 1L,
                    "unreadByAdminCount" to 0L,
                    "adminLastReadAt" to FieldValue.serverTimestamp(),
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(convRef, createPayload)
            } else {
                val updatePayload = mapOf(
                    "lastMessageText" to preview,
                    "lastMessageType" to messageType.key,
                    "lastSenderRole" to ChatSenderRole.ADMIN.key,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadByCustomerCount" to FieldValue.increment(1L),
                    "unreadByAdminCount" to 0L,
                    "adminLastReadAt" to FieldValue.serverTimestamp(),
                    "archived" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.update(convRef, updatePayload)
            }

            batch.commit().await()
            Result.success(msgRef.id)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, "conversations/$customerId/messages")
            Result.failure(e)
        }
    }

    suspend fun markConversationReadByCustomer(
        customerId: String,
        messages: List<ChatMessage>,
        hasUnreadCounter: Boolean
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            if (uid != customerId) return Result.success(Unit)
            val toMark = messages.filter {
                it.senderRole == ChatSenderRole.ADMIN &&
                    it.deliveryStatus != MessageDeliveryStatus.READ &&
                    it.id.isNotBlank()
            }.take(450)
            if (!hasUnreadCounter && toMark.isEmpty()) return Result.success(Unit)

            val convRef = db.collection("conversations").document(customerId)
            val batch = db.batch()
            if (hasUnreadCounter) {
                batch.update(
                    convRef,
                    mapOf(
                        "unreadByCustomerCount" to 0L,
                        "customerLastReadAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            toMark.forEach { msg ->
                val msgRef = convRef.collection("messages").document(msg.id)
                batch.update(
                    msgRef,
                    mapOf(
                        "deliveryStatus" to MessageDeliveryStatus.READ.key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$customerId")
            Result.failure(e)
        }
    }

    suspend fun markConversationReadByAdmin(
        customerId: String,
        messages: List<ChatMessage>,
        hasUnreadCounter: Boolean
    ): Result<Unit> {
        return try {
            requireUid()
            val toMark = messages.filter {
                it.senderRole == ChatSenderRole.CUSTOMER &&
                    it.deliveryStatus != MessageDeliveryStatus.READ &&
                    it.id.isNotBlank()
            }.take(450)
            if (!hasUnreadCounter && toMark.isEmpty()) return Result.success(Unit)

            val convRef = db.collection("conversations").document(customerId)
            val batch = db.batch()
            if (hasUnreadCounter) {
                batch.update(
                    convRef,
                    mapOf(
                        "unreadByAdminCount" to 0L,
                        "adminLastReadAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            toMark.forEach { msg ->
                val msgRef = convRef.collection("messages").document(msg.id)
                batch.update(
                    msgRef,
                    mapOf(
                        "deliveryStatus" to MessageDeliveryStatus.READ.key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$customerId")
            Result.failure(e)
        }
    }

    suspend fun setConversationArchived(customerId: String, archived: Boolean): Result<Unit> {
        return try {
            requireUid()
            db.collection("conversations")
                .document(customerId)
                .update(
                    mapOf(
                        "archived" to archived,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$customerId")
            Result.failure(e)
        }
    }

    private fun buildLastMessagePreview(
        text: String,
        imageData: String,
        messageType: ChatMessageType,
        productName: String
    ): String {
        return when {
            text.isNotBlank() -> text.take(1000)
            messageType == ChatMessageType.PRODUCT_INQUIRY && productName.isNotBlank() ->
                "Swali kuhusu $productName".take(1000)
            imageData.isNotBlank() -> "📷 Picha ya kumbukumbu"
            else -> "Ujumbe"
        }
    }
}
