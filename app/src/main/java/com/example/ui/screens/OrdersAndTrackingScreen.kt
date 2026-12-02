package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.example.model.FurnitureOrder
import com.example.model.OrderStatus
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersAndTrackingScreen(
    orders: List<FurnitureOrder>,
    isSignedIn: Boolean,
    isAuthBusy: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onBrowseShop: () -> Unit,
    onAskAboutOrderChat: (FurnitureOrder) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(strings.ordersTitle, fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        if (!isSignedIn) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = ArtisanGold, modifier = Modifier.size(72.dp))
                Spacer(Modifier.height(14.dp))
                Text(strings.ordersTitle, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Spacer(Modifier.height(6.dp))
                Text(strings.signInToViewOrders, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onSignInWithGoogle,
                    enabled = !isAuthBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = ArtisanGold)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isAuthBusy) strings.signingInProgress else strings.signInWithGoogleBtn,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            return
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (orders.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .testTag("empty_orders_view"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = ArtisanGold, modifier = Modifier.size(68.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(strings.noOrdersTitle, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(strings.noOrdersSubtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = onBrowseShop,
                        colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(strings.browseFurnitureBtn, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("customer_orders_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(orders, key = { it.id.ifBlank { it.orderNumber } }) { order ->
                        OrderTrackingCard(
                            order = order,
                            onAskAboutOrderChat = onAskAboutOrderChat
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OrderTrackingCard(
    order: FurnitureOrder,
    onAskAboutOrderChat: (FurnitureOrder) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(true) }
    val dateLabel = remember(order.createdAtMillis) {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(order.createdAtMillis))
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${strings.orderNumberPrefix}${order.orderNumber}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = WoodBrownPrimary
                    )
                    Text(dateLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                val statusColor = when (order.status) {
                    OrderStatus.DELIVERED -> Color(0xFF2E7D32)
                    OrderStatus.CANCELLED -> MaterialTheme.colorScheme.error
                    OrderStatus.OUT_FOR_DELIVERY, OrderStatus.READY_FOR_DELIVERY -> Color(0xFF0277BD)
                    else -> ArtisanGold
                }
                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        strings.orderStatusLabel(order.status),
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Items preview
            order.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${item.iconEmoji} ${item.productName} x${item.quantity}",
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${order.totalAmount.let { "" }}${com.example.model.formatTsh(item.lineTotal)}", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${strings.totalLabel}: ${order.formattedTotal()}", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = WoodBrownPrimary)
                TextButton(onClick = { expanded = !expanded }) {
                    Text(strings.orderTrackingTitle, fontSize = 12.sp)
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (expanded) {
                OrderSevenStepTimeline(currentStatus = order.status)
                if (order.statusNotes.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            order.statusNotes,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAskAboutOrderChat(order) },
                    colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("order_ask_chat_btn_${order.orderNumber}")
                ) {
                    Icon(Icons.Default.Forum, contentDescription = null, tint = ArtisanGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.chatAskAboutOrderBtn, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = {
                        val msg = "Habari Mwenda Furniture! Ninaulizia oda yangu #${order.orderNumber} (${strings.orderStatusLabel(order.status)})."
                        openWhatsApp(context, msg)
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = strings.orderWhatsAppBtn, tint = Color(0xFF25D366), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.orderWhatsAppBtn, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun OrderSevenStepTimeline(
    currentStatus: OrderStatus,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OrderStatus.WORKFLOW_STEPS.forEachIndexed { idx, step ->
            val isCompleted = currentStatus != OrderStatus.CANCELLED && currentStatus.stepIndex >= step.stepIndex
            val isCurrent = currentStatus == step
            val dotColor = when {
                isCurrent -> WoodBrownPrimary
                isCompleted -> Color(0xFF2E7D32)
                else -> Color.Gray.copy(alpha = 0.35f)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            if (isCurrent) Icons.Default.LocalShipping else Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Text("${idx + 1}", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = strings.orderStatusLabel(step),
                    fontSize = 12.5.sp,
                    fontWeight = if (isCurrent) FontWeight.ExtraBold else if (isCompleted) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isCompleted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
