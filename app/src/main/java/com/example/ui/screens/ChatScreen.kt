package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.ChatSenderRole
import com.example.model.Furniture
import com.example.model.UserRole
import com.example.ui.components.ChatComposerBar
import com.example.ui.components.ChatMessageBubble
import com.example.ui.components.CustomMeasurementsDialog
import com.example.ui.components.ImagePreviewDialog
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary
import com.example.util.ShareHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onBack: (() -> Unit)? = null,
    messages: List<ChatMessage> = emptyList(),
    userRole: UserRole = UserRole.GUEST,
    isAuthBusy: Boolean = false,
    initialProduct: Furniture? = null,
    initialOrderNumber: String? = null,
    onSignInWithGoogle: () -> Unit = {},
    onSendMessage: (
        text: String,
        imageUri: Uri?,
        messageType: ChatMessageType,
        productId: Long,
        productName: String,
        productPrice: Long,
        customDimensions: String,
        relatedOrderNumber: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onMarkRead: () -> Unit = {},
    onChatOpenChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isSwahili = strings.language == AppLanguage.SWAHILI
    val isSignedIn = userRole != UserRole.GUEST

    var messageText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var attachedProduct by remember(initialProduct?.id) { mutableStateOf(initialProduct) }
    var attachedOrderNumber by remember(initialOrderNumber) { mutableStateOf(initialOrderNumber.orEmpty()) }
    var isSending by remember { mutableStateOf(false) }
    var showCustomSpecsDialog by remember { mutableStateOf(false) }
    var showWorkshopInfoDialog by remember { mutableStateOf(false) }
    var previewImageData by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    if (onBack != null) {
        BackHandler { onBack() }
    }

    DisposableEffect(Unit) {
        onChatOpenChanged(true)
        onDispose {
            onChatOpenChanged(false)
        }
    }

    LaunchedEffect(messages.size, isSignedIn) {
        if (isSignedIn) {
            onMarkRead()
            if (messages.isNotEmpty()) {
                listState.animateScrollToItem(messages.lastIndex)
            }
        }
    }

    val quickPrompts = remember(strings, attachedProduct, attachedOrderNumber) {
        buildList {
            if (attachedProduct != null) {
                add(
                    if (isSwahili) "Habari! Je, ${attachedProduct!!.name} bado ipo na bei yake ni ipi?"
                    else "Hello! Is ${attachedProduct!!.name} currently available?"
                )
            }
            if (attachedOrderNumber.isNotBlank()) {
                add(
                    if (isSwahili) "Habari! Ninaomba taarifa kuhusu oda yangu #$attachedOrderNumber."
                    else "Hello! Could I get an update on order #$attachedOrderNumber?"
                )
            }
            add(strings.chatQuickPromptPrice)
            add(strings.chatQuickPromptDelivery)
            add(strings.chatQuickPromptCustom)
            add(strings.chatQuickPromptAvailable)
        }.distinct()
    }

    fun dispatchMessage(
        textToSend: String,
        imageToSend: Uri? = selectedImageUri,
        type: ChatMessageType = ChatMessageType.TEXT,
        customDims: String = ""
    ) {
        if (isSending) return
        val prod = attachedProduct
        val orderNum = attachedOrderNumber
        val resolvedType = when {
            type != ChatMessageType.TEXT -> type
            imageToSend != null -> ChatMessageType.IMAGE
            prod != null -> ChatMessageType.PRODUCT_INQUIRY
            else -> ChatMessageType.TEXT
        }
        val finalText = if (orderNum.isNotBlank() && !textToSend.contains(orderNum)) {
            "[#$orderNum] $textToSend"
        } else {
            textToSend
        }
        isSending = true
        onSendMessage(
            finalText,
            imageToSend,
            resolvedType,
            prod?.id ?: 0L,
            prod?.name.orEmpty(),
            prod?.price ?: 0L,
            customDims,
            orderNum,
            {
                isSending = false
                messageText = ""
                selectedImageUri = null
                attachedProduct = null
                attachedOrderNumber = ""
            },
            { err ->
                isSending = false
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("chat_screen"),
        topBar = {
            Surface(
                color = WoodBrownPrimary,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(48.dp).testTag("chat_back_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backLabel,
                                tint = Color.White
                            )
                        }
                    }

                    Image(
                        painter = painterResource(id = R.drawable.mwenda_app_icon),
                        contentDescription = strings.chatSellerName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                    )

                    Spacer(Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.chatSellerName,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF69F0AE))
                            )
                            Text(
                                text = strings.chatLiveOnline,
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = { openDialer(context, "+255746916874") },
                        modifier = Modifier.size(48.dp).testTag("call_direct_btn")
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = strings.callBtn, tint = Color.White)
                    }

                    IconButton(
                        onClick = {
                            openWhatsApp(
                                context,
                                "Habari Mwenda Furniture! Ninapenda kuwasiliana na wewe moja kwa moja kuhusu samani."
                            )
                        },
                        modifier = Modifier.size(48.dp).testTag("whatsapp_chat_btn")
                    ) {
                        Icon(Icons.Default.Forum, contentDescription = strings.orderWhatsAppBtn, tint = Color(0xFF69F0AE))
                    }

                    IconButton(
                        onClick = { showWorkshopInfoDialog = true },
                        modifier = Modifier.size(48.dp).testTag("chat_workshop_info_btn")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = strings.chatWorkshopChannelsLabel, tint = ArtisanGold)
                    }
                }
            }
        },
        bottomBar = {
            if (isSignedIn) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (attachedProduct != null || attachedOrderNumber.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    if (attachedProduct != null) Icons.Default.Chair else Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = WoodBrownPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = attachedProduct?.name
                                            ?: "${strings.orderNumberPrefix}$attachedOrderNumber",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (attachedProduct != null) {
                                        Text(
                                            text = attachedProduct!!.formattedPrice(),
                                            fontSize = 11.sp,
                                            color = WoodBrownPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        attachedProduct = null
                                        attachedOrderNumber = ""
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = strings.clearSearch, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    ) {
                        items(quickPrompts) { prompt ->
                            SuggestionChip(
                                onClick = {
                                    if (messageText.isBlank()) {
                                        dispatchMessage(prompt)
                                    } else {
                                        messageText = prompt
                                    }
                                },
                                label = {
                                    Text(
                                        prompt,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 11.5.sp
                                    )
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                        }
                    }

                    ChatComposerBar(
                        messageText = messageText,
                        onMessageChange = { messageText = it },
                        selectedImageUri = selectedImageUri,
                        onPickImage = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemoveImage = { selectedImageUri = null },
                        onOpenCustomSpecs = { showCustomSpecsDialog = true },
                        onSend = {
                            if (messageText.isNotBlank() || selectedImageUri != null) {
                                dispatchMessage(messageText.trim())
                            }
                        },
                        isSending = isSending,
                        placeholder = strings.chatInputPlaceholder
                    )
                }
            }
        }
    ) { innerPadding ->
        if (!isSignedIn) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = ArtisanGold.copy(alpha = 0.2f),
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.QuestionAnswer,
                            contentDescription = null,
                            tint = WoodBrownPrimary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = strings.chatSignInPromptTitle,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = WoodBrownPrimary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.chatSignInPromptDesc,
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onSignInWithGoogle,
                    enabled = !isAuthBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .height(50.dp)
                        .testTag("chat_google_signin_btn")
                ) {
                    if (isAuthBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signingInProgress, color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = ArtisanGold)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signInWithGoogleBtn, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = { showWorkshopInfoDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.chatWorkshopChannelsLabel)
                }
            }
        } else if (messages.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
                    .testTag("chat_empty_state"),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = WoodBrownPrimary.copy(alpha = 0.1f),
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.ChatBubbleOutline,
                            contentDescription = null,
                            tint = WoodBrownPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = strings.chatEmptyTitle,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = WoodBrownPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.chatEmptyDesc,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(16.dp))
                FilledTonalButton(
                    onClick = { showCustomSpecsDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Straighten, contentDescription = null, tint = WoodBrownPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.chatCustomSpecsBtn, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 12.dp)
                    .testTag("chat_messages_list"),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(messages, key = { it.id.ifBlank { "${it.createdAtMillis}_${it.text.hashCode()}" } }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        isMine = msg.senderRole == ChatSenderRole.CUSTOMER,
                        onImageClick = { img -> previewImageData = img }
                    )
                }
            }
        }
    }

    if (showCustomSpecsDialog) {
        CustomMeasurementsDialog(
            initialProductName = attachedProduct?.name.orEmpty(),
            onDismiss = { showCustomSpecsDialog = false },
            onSubmit = { dimensions, notes ->
                showCustomSpecsDialog = false
                val msgBody = notes.ifBlank {
                    if (isSwahili) "Naomba utengenezaji kwa vipimo hivi maalum." else "Please quote custom manufacturing with these specs."
                }
                dispatchMessage(
                    textToSend = msgBody,
                    imageToSend = selectedImageUri,
                    type = ChatMessageType.CUSTOM_SPEC,
                    customDims = dimensions
                )
            }
        )
    }

    if (showWorkshopInfoDialog) {
        AlertDialog(
            onDismissRequest = { showWorkshopInfoDialog = false },
            title = {
                Text(strings.brandWorks, fontWeight = FontWeight.ExtraBold, color = WoodBrownPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.slogan, fontWeight = FontWeight.Bold, color = ArtisanGold, fontSize = 13.sp)
                    Text("📍 Ikuti, mkabala na kanisa la FCPT, Mbeya, Tanzania", fontSize = 13.sp)
                    Text(
                        if (isSwahili) "🕒 Jumatatu - Jumamosi: 8:00 Asubuhi - 6:30 Jioni"
                        else "🕒 Mon - Sat: 8:00 AM - 6:30 PM",
                        fontSize = 13.sp
                    )
                    Text("📞 +255 746 916 874", fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { openMap(context) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSwahili) "Fungua Ramani (Google Maps)" else "Open Google Maps")
                    }
                    OutlinedButton(
                        onClick = { ShareHelper.shareApp(context) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.shareBtn)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWorkshopInfoDialog = false }) {
                    Text(strings.backLabel, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (previewImageData != null) {
        ImagePreviewDialog(
            imageData = previewImageData!!,
            onDismiss = { previewImageData = null }
        )
    }
}
