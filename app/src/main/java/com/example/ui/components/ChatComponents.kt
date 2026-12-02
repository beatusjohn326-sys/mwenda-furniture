package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.storage.ImageStorageManager
import com.example.localization.LocalAppStrings
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.MessageDeliveryStatus
import com.example.model.formatTsh
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatChatTimestamp(millis: Long): String {
    if (millis <= 0L) return ""
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = millis }
    val sameDay = now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    val pattern = if (sameDay) "HH:mm" else "dd MMM, HH:mm"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
}

@Composable
fun ChatImageContent(
    imageData: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val storage = remember(context) { ImageStorageManager(context) }
    val decodedFile = remember(imageData) {
        if (imageData.startsWith("data:image/")) {
            storage.decodeBase64ToFile(imageData, "chat_${imageData.hashCode()}")
        } else {
            storage.resolveImageFile(imageData, "chat")
        }
    }

    when {
        decodedFile != null && decodedFile.exists() && decodedFile.length() > 0L -> {
            AsyncImage(
                model = decodedFile,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        imageData.startsWith("http://") || imageData.startsWith("https://") -> {
            AsyncImage(
                model = imageData,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        else -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Image,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ChatMessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    onImageClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }
    val bubbleColor = if (isMine) WoodBrownPrimary else MaterialTheme.colorScheme.surface
    val textColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val metaColor = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = bubbleShape,
            color = bubbleColor,
            border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = if (isMine) 2.dp else 1.dp,
            modifier = Modifier
                .widthIn(min = 96.dp, max = 310.dp)
                .testTag("chat_bubble_${message.id}")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isMine && message.senderName.isNotBlank()) {
                    Text(
                        text = message.senderName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArtisanGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Product inquiry context card inside bubble
                if (message.productName.isNotBlank() || message.messageType == ChatMessageType.PRODUCT_INQUIRY) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Chair,
                                contentDescription = null,
                                tint = ArtisanGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = message.productName.ifBlank { strings.navHome },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (message.productPrice > 0L) {
                                    Text(
                                        text = formatTsh(message.productPrice),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isMine) Color(0xFFFFE082) else WoodBrownPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Custom furniture dimensions callout
                if (message.customDimensions.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isMine) Color.White.copy(alpha = 0.14f) else ArtisanGold.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Straighten,
                                contentDescription = null,
                                tint = ArtisanGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = message.customDimensions,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor
                            )
                        }
                    }
                }

                // Attached photo
                if (message.imageData.isNotBlank()) {
                    ChatImageContent(
                        imageData = message.imageData,
                        contentDescription = strings.chatAttachedPhotoLabel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 210.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onImageClick(message.imageData) }
                    )
                }

                // Message text
                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        color = textColor
                    )
                }

                // Timestamp & Delivery receipt indicator
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatChatTimestamp(message.createdAtMillis),
                        fontSize = 10.sp,
                        color = metaColor
                    )
                    if (isMine) {
                        val (icon, tint, statusDesc) = when (message.deliveryStatus) {
                            MessageDeliveryStatus.SENT -> Triple(
                                Icons.Default.Done,
                                metaColor,
                                strings.chatStatusSent
                            )
                            MessageDeliveryStatus.DELIVERED -> Triple(
                                Icons.Default.DoneAll,
                                metaColor,
                                strings.chatStatusDelivered
                            )
                            MessageDeliveryStatus.READ -> Triple(
                                Icons.Default.DoneAll,
                                Color(0xFFFFD54F),
                                strings.chatStatusRead
                            )
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = statusDesc,
                            tint = tint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImagePreviewDialog(
    imageData: String,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable { onDismiss() }
                .padding(16.dp)
        ) {
            ChatImageContent(
                imageData = imageData,
                contentDescription = strings.chatAttachedPhotoLabel,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp)
                    .size(48.dp)
            ) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.2f)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = strings.backLabel,
                        tint = Color.White,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CustomMeasurementsDialog(
    initialProductName: String = "",
    onDismiss: () -> Unit,
    onSubmit: (dimensions: String, notes: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var dimensions by remember { mutableStateOf("") }
    var notes by remember {
        mutableStateOf(
            if (initialProductName.isNotBlank()) "$initialProductName — " else ""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .widthIn(max = 460.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Straighten, contentDescription = null, tint = ArtisanGold)
                Text(strings.chatCustomSpecDialogTitle, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dimensions,
                    onValueChange = { dimensions = it },
                    label = { Text(strings.chatCustomDimensionsLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_spec_dimensions_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.chatCustomWoodNotesLabel) },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_spec_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (dimensions.isNotBlank() || notes.isNotBlank()) {
                        onSubmit(dimensions.trim(), notes.trim())
                    }
                },
                enabled = dimensions.isNotBlank() || notes.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                modifier = Modifier.testTag("custom_spec_submit_btn")
            ) {
                Text(strings.chatSendSpecsBtn, color = Color.White, fontWeight = FontWeight.Bold)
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
fun ChatComposerBar(
    messageText: String,
    onMessageChange: (String) -> Unit,
    selectedImageUri: Uri?,
    onPickImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onOpenCustomSpecs: (() -> Unit)? = null,
    onSend: () -> Unit,
    isSending: Boolean,
    enabled: Boolean = true,
    placeholder: String,
    inputTestTag: String = "chat_message_input",
    sendTestTag: String = "chat_send_btn",
    attachTestTag: String = "chat_attach_photo_btn"
) {
    val strings = LocalAppStrings.current
    Surface(
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selectedImageUri != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = strings.chatAttachedPhotoLabel,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = strings.chatAttachedPhotoLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onRemoveImage,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = strings.clearSearch)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onPickImage,
                    enabled = enabled && !isSending,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(attachTestTag)
                ) {
                    Icon(
                        Icons.Default.AddPhotoAlternate,
                        contentDescription = strings.chatAttachPhotoBtn,
                        tint = WoodBrownPrimary
                    )
                }

                if (onOpenCustomSpecs != null) {
                    IconButton(
                        onClick = onOpenCustomSpecs,
                        enabled = enabled && !isSending,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_custom_specs_btn")
                    ) {
                        Icon(
                            Icons.Default.Straighten,
                            contentDescription = strings.chatCustomSpecsBtn,
                            tint = ArtisanGold
                        )
                    }
                }

                OutlinedTextField(
                    value = messageText,
                    onValueChange = onMessageChange,
                    placeholder = {
                        Text(
                            text = placeholder,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    enabled = enabled && !isSending,
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(inputTestTag)
                )

                val canSend = enabled && !isSending && (messageText.isNotBlank() || selectedImageUri != null)
                FilledIconButton(
                    onClick = onSend,
                    enabled = canSend,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = WoodBrownPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(sendTestTag)
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = strings.chatSendBtn
                        )
                    }
                }
            }
        }
    }
}
