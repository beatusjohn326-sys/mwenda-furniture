package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.LocalAppStrings
import com.example.model.ChatConversation
import com.example.model.ChatMessage
import com.example.model.ChatSenderRole
import com.example.model.FurnitureOrder
import com.example.ui.components.ChatComposerBar
import com.example.ui.components.ChatMessageBubble
import com.example.ui.components.ImagePreviewDialog
import com.example.ui.components.formatChatTimestamp
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary

@Composable
fun AdminMessagesSection(
    conversations: List<ChatConversation>,
    selectedConversationId: String?,
    activeMessages: List<ChatMessage>,
    orders: List<FurnitureOrder>,
    onSelectConversation: (String?) -> Unit,
    onSendReply: (
        customerId: String,
        customerName: String,
        text: String,
        imageUri: Uri?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onMarkRead: (customerId: String) -> Unit,
    onToggleArchive: (customerId: String, archived: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }
    var previewImageData by remember { mutableStateOf<String?>(null) }

    val activeCount = remember(conversations) { conversations.count { !it.archived } }
    val archivedCount = remember(conversations) { conversations.count { it.archived } }

    val filteredConversations = remember(conversations, searchQuery, showArchived) {
        conversations.filter { conv ->
            val matchesArchive = conv.archived == showArchived
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                conv.customerName.contains(q, ignoreCase = true) ||
                conv.customerEmail.contains(q, ignoreCase = true) ||
                conv.customerPhone.contains(q, ignoreCase = true) ||
                conv.lastMessageText.contains(q, ignoreCase = true) ||
                conv.relatedOrderNumber.contains(q, ignoreCase = true) ||
                conv.relatedProductName.contains(q, ignoreCase = true)
            matchesArchive && matchesQuery
        }
    }

    val selectedConversation = remember(conversations, selectedConversationId) {
        selectedConversationId?.let { id -> conversations.firstOrNull { it.customerId == id } }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_messages_section")
    ) {
        val isSplitPane = maxWidth >= 840.dp

        if (isSplitPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                ConversationListPane(
                    conversations = filteredConversations,
                    activeCount = activeCount,
                    archivedCount = archivedCount,
                    searchQuery = searchQuery,
                    showArchived = showArchived,
                    selectedConversationId = selectedConversationId,
                    onSearchChange = { searchQuery = it },
                    onShowArchivedChange = { showArchived = it },
                    onSelectConversation = { conv -> onSelectConversation(conv.customerId) },
                    onToggleArchive = onToggleArchive,
                    modifier = Modifier.weight(0.38f).fillMaxHeight()
                )
                VerticalDivider()
                Box(modifier = Modifier.weight(0.62f).fillMaxHeight()) {
                    if (selectedConversation != null) {
                        AdminConversationDetailPane(
                            conversation = selectedConversation,
                            messages = activeMessages,
                            customerOrders = orders.filter { it.customerId == selectedConversation.customerId },
                            showBackButton = false,
                            onBack = {},
                            onSendReply = onSendReply,
                            onMarkRead = { onMarkRead(selectedConversation.customerId) },
                            onToggleArchive = {
                                onToggleArchive(selectedConversation.customerId, !selectedConversation.archived)
                            },
                            onImageClick = { previewImageData = it }
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.Forum,
                                    contentDescription = null,
                                    tint = ArtisanGold,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    strings.adminTabMessages,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = WoodBrownPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    strings.adminNoChatsDesc,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (selectedConversation != null) {
                BackHandler { onSelectConversation(null) }
                AdminConversationDetailPane(
                    conversation = selectedConversation,
                    messages = activeMessages,
                    customerOrders = orders.filter { it.customerId == selectedConversation.customerId },
                    showBackButton = true,
                    onBack = { onSelectConversation(null) },
                    onSendReply = onSendReply,
                    onMarkRead = { onMarkRead(selectedConversation.customerId) },
                    onToggleArchive = {
                        onToggleArchive(selectedConversation.customerId, !selectedConversation.archived)
                    },
                    onImageClick = { previewImageData = it }
                )
            } else {
                ConversationListPane(
                    conversations = filteredConversations,
                    activeCount = activeCount,
                    archivedCount = archivedCount,
                    searchQuery = searchQuery,
                    showArchived = showArchived,
                    selectedConversationId = selectedConversationId,
                    onSearchChange = { searchQuery = it },
                    onShowArchivedChange = { showArchived = it },
                    onSelectConversation = { conv -> onSelectConversation(conv.customerId) },
                    onToggleArchive = onToggleArchive,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (previewImageData != null) {
        ImagePreviewDialog(
            imageData = previewImageData!!,
            onDismiss = { previewImageData = null }
        )
    }
}

@Composable
private fun ConversationListPane(
    conversations: List<ChatConversation>,
    activeCount: Int,
    archivedCount: Int,
    searchQuery: String,
    showArchived: Boolean,
    selectedConversationId: String?,
    onSearchChange: (String) -> Unit,
    onShowArchivedChange: (Boolean) -> Unit,
    onSelectConversation: (ChatConversation) -> Unit,
    onToggleArchive: (customerId: String, archived: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    strings.adminMessagesSearchHint,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = strings.clearSearch)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_chat_search_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showArchived,
                onClick = { onShowArchivedChange(false) },
                label = { Text("${strings.adminFilterActiveChats} ($activeCount)", fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                    if (!showArchived) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier.testTag("admin_filter_active_chats")
            )
            FilterChip(
                selected = showArchived,
                onClick = { onShowArchivedChange(true) },
                label = { Text("${strings.adminFilterArchivedChats} ($archivedCount)", fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                    if (showArchived) Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier.testTag("admin_filter_archived_chats")
            )
        }

        if (conversations.isEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("admin_empty_chats_card")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.MarkChatRead,
                        contentDescription = null,
                        tint = ArtisanGold,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(strings.adminNoChatsTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        strings.adminNoChatsDesc,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("admin_conversations_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(conversations, key = { it.customerId }) { conv ->
                    val isSelected = conv.customerId == selectedConversationId
                    ConversationRowCard(
                        conversation = conv,
                        isSelected = isSelected,
                        onClick = { onSelectConversation(conv) },
                        onToggleArchive = { onToggleArchive(conv.customerId, !conv.archived) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationRowCard(
    conversation: ChatConversation,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleArchive: () -> Unit
) {
    val strings = LocalAppStrings.current
    val initial = conversation.customerName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) WoodBrownPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
        ),
        border = if (isSelected) BorderStroke(1.5.dp, WoodBrownPrimary) else CardDefaults.outlinedCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("admin_conversation_card_${conversation.customerId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (conversation.unreadByAdminCount > 0) WoodBrownPrimary else ArtisanGold.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = if (conversation.unreadByAdminCount > 0) Color.White else WoodBrownPrimary
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversation.customerName.ifBlank { "Mwenda Customer" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = formatChatTimestamp(conversation.lastMessageAtMillis),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (conversation.customerPhone.isNotBlank() || conversation.customerEmail.isNotBlank()) {
                    Text(
                        text = conversation.customerPhone.ifBlank { conversation.customerEmail },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val senderTag = if (conversation.lastSenderRole == ChatSenderRole.ADMIN) "You: " else ""
                    Text(
                        text = "$senderTag${conversation.lastMessageText}",
                        fontSize = 12.5.sp,
                        fontWeight = if (conversation.unreadByAdminCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (conversation.unreadByAdminCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (conversation.unreadByAdminCount > 0) {
                        Badge(
                            containerColor = Color(0xFFD32F2F),
                            contentColor = Color.White,
                            modifier = Modifier.testTag("admin_unread_badge_${conversation.customerId}")
                        ) {
                            Text(conversation.unreadByAdminCount.toString(), fontSize = 10.sp)
                        }
                    }
                }

                if (conversation.relatedProductName.isNotBlank() || conversation.relatedOrderNumber.isNotBlank()) {
                    Text(
                        text = buildString {
                            if (conversation.relatedProductName.isNotBlank()) {
                                append("🪑 ${conversation.relatedProductName}")
                            }
                            if (conversation.relatedOrderNumber.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append("#${conversation.relatedOrderNumber}")
                            }
                        },
                        fontSize = 11.sp,
                        color = WoodBrownPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onToggleArchive,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("admin_archive_btn_${conversation.customerId}")
            ) {
                Icon(
                    imageVector = if (conversation.archived) Icons.Default.Unarchive else Icons.Default.Archive,
                    contentDescription = if (conversation.archived) strings.adminUnarchiveChat else strings.adminArchiveChat,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AdminConversationDetailPane(
    conversation: ChatConversation,
    messages: List<ChatMessage>,
    customerOrders: List<FurnitureOrder>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSendReply: (
        customerId: String,
        customerName: String,
        text: String,
        imageUri: Uri?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onMarkRead: () -> Unit,
    onToggleArchive: () -> Unit,
    onImageClick: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var replyText by remember(conversation.customerId) { mutableStateOf("") }
    var selectedImageUri by remember(conversation.customerId) { mutableStateOf<Uri?>(null) }
    var isSending by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    LaunchedEffect(conversation.customerId, messages.size) {
        onMarkRead()
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val quickReplies = remember(strings) {
        listOf(
            strings.adminQuickReplyReady,
            strings.adminQuickReplyQuote
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_chat_detail_pane")
    ) {
        // Customer Context Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(48.dp).testTag("admin_chat_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conversation.customerName.ifBlank { "Mwenda Customer" },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            color = WoodBrownPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val contactLine = listOfNotNull(
                            conversation.customerPhone.takeIf { it.isNotBlank() },
                            conversation.customerEmail.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (contactLine.isNotBlank()) {
                            Text(
                                text = contactLine,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleArchive,
                        modifier = Modifier.size(48.dp).testTag("admin_detail_archive_btn")
                    ) {
                        Icon(
                            if (conversation.archived) Icons.Default.Unarchive else Icons.Default.Archive,
                            contentDescription = if (conversation.archived) strings.adminUnarchiveChat else strings.adminArchiveChat,
                            tint = WoodBrownPrimary
                        )
                    }
                }

                if (customerOrders.isNotEmpty()) {
                    val latestOrder = customerOrders.first()
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ArtisanGold.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = WoodBrownPrimary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${strings.adminCustomerOrdersCount} ${customerOrders.size} • #${latestOrder.orderNumber} (${strings.orderStatusLabel(latestOrder.status)})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = WoodBrownPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .testTag("admin_chat_messages_list"),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(messages, key = { it.id.ifBlank { "${it.createdAtMillis}_${it.text.hashCode()}" } }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    isMine = msg.senderRole == ChatSenderRole.ADMIN,
                    onImageClick = onImageClick
                )
            }
        }

        // Quick Reply Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            items(quickReplies) { quick ->
                SuggestionChip(
                    onClick = { replyText = quick },
                    label = {
                        Text(quick, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.5.sp)
                    },
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }

        ChatComposerBar(
            messageText = replyText,
            onMessageChange = { replyText = it },
            selectedImageUri = selectedImageUri,
            onPickImage = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemoveImage = { selectedImageUri = null },
            onOpenCustomSpecs = null,
            onSend = {
                if (!isSending && (replyText.isNotBlank() || selectedImageUri != null)) {
                    isSending = true
                    onSendReply(
                        conversation.customerId,
                        conversation.customerName,
                        replyText.trim(),
                        selectedImageUri,
                        {
                            isSending = false
                            replyText = ""
                            selectedImageUri = null
                        },
                        { err ->
                            isSending = false
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        }
                    )
                }
            },
            isSending = isSending,
            placeholder = strings.adminReplyPlaceholder,
            inputTestTag = "admin_chat_reply_input",
            sendTestTag = "admin_chat_send_btn",
            attachTestTag = "admin_chat_attach_photo_btn"
        )
    }
}
