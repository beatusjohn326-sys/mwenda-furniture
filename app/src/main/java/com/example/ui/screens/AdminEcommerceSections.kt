package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.Furniture
import com.example.model.FurnitureOrder
import com.example.model.OrderStatus
import com.example.model.Promotion
import com.example.model.SalesReportSummary
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.formatTsh
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminOverviewReportsSection(
    report: SalesReportSummary,
    orders: List<FurnitureOrder>,
    products: List<Furniture>,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val lowStockProducts = remember(products) { products.filter { it.stockQuantity <= 2 } }
    val recentOrders = remember(orders) { orders.take(5) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_overview_section"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = strings.salesReportTitle,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = WoodBrownPrimary
            )
        }

        // KPI Row 1
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = strings.totalRevenueLabel,
                    value = report.formattedRevenue(),
                    icon = Icons.Default.Payments,
                    accentColor = Color(0xFF2E7D32),
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = strings.totalOrdersLabel,
                    value = report.totalOrders.toString(),
                    icon = Icons.Default.ReceiptLong,
                    accentColor = WoodBrownPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // KPI Row 2
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = strings.activeOrdersLabel,
                    value = report.activeOrders.toString(),
                    icon = Icons.Default.LocalShipping,
                    accentColor = Color(0xFFD84315),
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = strings.deliveredOrdersLabel,
                    value = report.deliveredOrders.toString(),
                    icon = Icons.Default.TaskAlt,
                    accentColor = Color(0xFF1565C0),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // KPI Row 3
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = strings.totalCustomersLabel,
                    value = report.totalCustomers.toString(),
                    icon = Icons.Default.People,
                    accentColor = ArtisanGold,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = strings.lowStockProductsLabel,
                    value = lowStockProducts.size.toString(),
                    icon = Icons.Default.Inventory2,
                    accentColor = if (lowStockProducts.isNotEmpty()) MaterialTheme.colorScheme.error else Color(0xFF2E7D32),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Top Selling Products
        if (report.topSellingProducts.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.topProductsLabel,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = WoodBrownPrimary
                        )
                        report.topSellingProducts.forEachIndexed { idx, (name, qty) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. $name",
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$qty ${strings.soldLabel}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WoodBrownPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Revenue by Category
        if (report.revenueByCategory.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (strings.language == AppLanguage.SWAHILI) "Mauzo kwa Kategoria" else "Revenue by Category",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = WoodBrownPrimary
                        )
                        report.revenueByCategory.entries.sortedByDescending { it.value }.forEach { (cat, rev) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(strings.categoryLabel(cat), fontSize = 13.sp)
                                Text(formatTsh(rev), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF2E7D32))
                            }
                        }
                    }
                }
            }
        }

        // Low stock alerts
        if (lowStockProducts.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${strings.lowStockProductsLabel} (${lowStockProducts.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                        lowStockProducts.take(6).forEach { prod ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${prod.iconEmoji} ${prod.name}", fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                                Text(
                                    text = "${prod.stockQuantity} ${strings.unitsLeft}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent orders quick summary
        if (recentOrders.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (strings.language == AppLanguage.SWAHILI) "Oda za Hivi Karibuni" else "Recent Orders",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = WoodBrownPrimary
                        )
                        recentOrders.forEach { order ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${order.orderNumber} • ${order.customerName}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(strings.orderStatusLabel(order.status), fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(order.formattedTotal(), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WoodBrownPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Text(
                text = value,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AdminOrdersManagementSection(
    orders: List<FurnitureOrder>,
    onUpdateOrderStatus: (
        orderId: String,
        newStatus: OrderStatus,
        statusNotes: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var filterMode by remember { mutableStateOf("ALL") }
    var editingOrder by remember { mutableStateOf<FurnitureOrder?>(null) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    val filteredOrders = remember(orders, filterMode) {
        when (filterMode) {
            "ACTIVE" -> orders.filter { it.status != OrderStatus.DELIVERED && it.status != OrderStatus.CANCELLED }
            "DELIVERED" -> orders.filter { it.status == OrderStatus.DELIVERED }
            "CANCELLED" -> orders.filter { it.status == OrderStatus.CANCELLED }
            else -> orders
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_orders_section")
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                "ALL" to (if (strings.language == AppLanguage.SWAHILI) "Zote (${orders.size})" else "All (${orders.size})"),
                "ACTIVE" to strings.activeOrdersLabel,
                "DELIVERED" to strings.deliveredOrdersLabel,
                "CANCELLED" to strings.orderStatusLabel(OrderStatus.CANCELLED)
            )
            items(filters) { (key, label) ->
                FilterChip(
                    selected = filterMode == key,
                    onClick = { filterMode = key },
                    label = { Text(label, fontSize = 12.sp) }
                )
            }
        }

        if (!feedbackBanner.isNullOrBlank()) {
            Surface(
                color = ArtisanGold.copy(alpha = 0.2f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = feedbackBanner!!,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = strings.noOrdersTitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    AdminOrderCard(
                        order = order,
                        onAdvanceNext = {
                            val next = order.status.nextStage()
                            if (next != null) {
                                onUpdateOrderStatus(
                                    order.id,
                                    next,
                                    order.statusNotes,
                                    { feedbackBanner = "${order.orderNumber} -> ${strings.orderStatusLabel(next)}" },
                                    { err -> feedbackBanner = err }
                                )
                            }
                        },
                        onEditStatus = { editingOrder = order }
                    )
                }
            }
        }
    }

    if (editingOrder != null) {
        UpdateOrderStatusDialog(
            order = editingOrder!!,
            onDismiss = { editingOrder = null },
            onConfirm = { newStatus, note ->
                val targetId = editingOrder!!.id
                val targetNum = editingOrder!!.orderNumber
                onUpdateOrderStatus(
                    targetId,
                    newStatus,
                    note,
                    {
                        feedbackBanner = "$targetNum -> ${strings.orderStatusLabel(newStatus)}"
                        editingOrder = null
                    },
                    { err ->
                        feedbackBanner = err
                        editingOrder = null
                    }
                )
            }
        )
    }
}

@Composable
private fun AdminOrderCard(
    order: FurnitureOrder,
    onAdvanceNext: () -> Unit,
    onEditStatus: () -> Unit
) {
    val strings = LocalAppStrings.current
    val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
    val nextStage = order.status.nextStage()

    Card(
        shape = RoundedCornerShape(16.dp),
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
                    Text(order.orderNumber, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = WoodBrownPrimary)
                    Text(dateFormat.format(Date(order.createdAtMillis)), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AssistChip(
                    onClick = onEditStatus,
                    label = { Text(strings.orderStatusLabel(order.status), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
            }

            Text("👤 ${order.customerName} • 📞 ${order.customerPhone}", fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            Text("📍 ${order.deliveryAddress}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("💳 ${order.paymentMethod}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (order.needsCustomManufacturing) {
                Surface(color = ArtisanGold.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "🛠️ ${strings.customManufacturingSwitch}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider()

            order.items.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${item.iconEmoji} ${item.productName} ×${item.quantity}", fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                    Text(formatTsh(item.lineTotal), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (order.notes.isNotBlank()) {
                Text("📝 ${order.notes}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.totalLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(order.formattedTotal(), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = WoodBrownPrimary)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (nextStage != null) {
                    Button(
                        onClick = onAdvanceNext,
                        colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text(
                            text = "${strings.advanceNextStageBtn}: ${strings.orderStatusLabel(nextStage)}",
                            fontSize = 11.5.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = onEditStatus,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Text(strings.updateOrderStatusBtn, fontSize = 11.5.sp)
                }
            }
        }
    }
}

@Composable
private fun UpdateOrderStatusDialog(
    order: FurnitureOrder,
    onDismiss: () -> Unit,
    onConfirm: (OrderStatus, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedStatus by remember(order) { mutableStateOf(order.status) }
    var note by remember(order) { mutableStateOf(order.statusNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.updateOrderStatusBtn}: ${order.orderNumber}", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (OrderStatus.WORKFLOW_STEPS + OrderStatus.CANCELLED).forEach { status ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedStatus == status,
                            onClick = { selectedStatus = status }
                        )
                        Text(strings.orderStatusLabel(status), fontSize = 13.sp)
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.statusNoteHint) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedStatus, note) },
                colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary)
            ) {
                Text(strings.saveProfileBtn, color = Color.White)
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
fun AdminPromotionsSection(
    promotions: List<Promotion>,
    onCreatePromotion: (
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
    ) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    onDeletePromotion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var titleSw by remember { mutableStateOf("") }
    var titleEn by remember { mutableStateOf("") }
    var subtitleSw by remember { mutableStateOf("") }
    var subtitleEn by remember { mutableStateOf("") }
    var badgeText by remember { mutableStateOf("OFA MOTO") }
    var discountText by remember { mutableStateOf("15") }
    var targetCategory by remember { mutableStateOf("Zote") }
    var accentKey by remember { mutableStateOf("gold") }
    var isSaving by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val categories = listOf("Zote", "Vitanda", "Makabati", "Sofa", "Meza", "Viti", "Milango", "Ofisi")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_promotions_section"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.promotionsTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = WoodBrownPrimary)

                    OutlinedTextField(
                        value = titleSw,
                        onValueChange = { titleSw = it },
                        label = { Text(strings.promoTitleSwHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it },
                        label = { Text(strings.promoTitleEnHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = subtitleSw,
                        onValueChange = { subtitleSw = it },
                        label = { Text(strings.promoSubtitleSwHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = subtitleEn,
                        onValueChange = { subtitleEn = it },
                        label = { Text(strings.promoSubtitleEnHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = badgeText,
                            onValueChange = { badgeText = it },
                            label = { Text(strings.promoBadgeHint) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = discountText,
                            onValueChange = { if (it.all(Char::isDigit)) discountText = it },
                            label = { Text(strings.promoDiscountHint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = targetCategory == cat,
                                onClick = { targetCategory = cat },
                                label = { Text(strings.categoryLabel(cat), fontSize = 11.5.sp) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("gold" to "Gold", "wood" to "Wood", "crimson" to "Flash Red").forEach { (key, label) ->
                            FilterChip(
                                selected = accentKey == key,
                                onClick = { accentKey = key },
                                label = { Text(label, fontSize = 11.5.sp) }
                            )
                        }
                    }

                    if (!statusMsg.isNullOrBlank()) {
                        Text(statusMsg!!, fontSize = 12.sp, color = WoodBrownPrimary, fontWeight = FontWeight.Medium)
                    }

                    Button(
                        onClick = {
                            if (titleSw.isBlank() && titleEn.isBlank()) {
                                statusMsg = "Please enter promotion title."
                                return@Button
                            }
                            isSaving = true
                            onCreatePromotion(
                                titleSw.ifBlank { titleEn },
                                titleEn.ifBlank { titleSw },
                                subtitleSw,
                                subtitleEn,
                                badgeText.ifBlank { "OFA" },
                                discountText.toIntOrNull() ?: 0,
                                targetCategory,
                                accentKey,
                                {
                                    isSaving = false
                                    statusMsg = "Saved!"
                                    titleSw = ""
                                    titleEn = ""
                                    subtitleSw = ""
                                    subtitleEn = ""
                                },
                                { err ->
                                    isSaving = false
                                    statusMsg = err
                                }
                            )
                        },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(strings.addPromotionBtn, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(promotions, key = { it.id }) { promo ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.language == AppLanguage.SWAHILI) promo.titleSw else promo.titleEn,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${promo.badgeText} • ${promo.discountPercent}% • ${strings.categoryLabel(promo.targetCategory)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = promo.isActive,
                        onCheckedChange = { onToggleActive(promo.id, it) }
                    )
                    IconButton(onClick = { onDeletePromotion(promo.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCustomersSection(
    customers: List<UserProfile>,
    orders: List<FurnitureOrder>,
    onToggleActive: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_customers_section"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "${strings.customersTitle} (${customers.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = WoodBrownPrimary
            )
        }

        if (customers.isEmpty()) {
            item {
                Text(
                    text = if (strings.language == AppLanguage.SWAHILI)
                        "Hakuna akaunti za wateja bado. Wateja wakijiunga na Google Sign-In wataonekana hapa."
                    else
                        "No customer accounts synced yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }
        }

        items(customers, key = { it.uid }) { user ->
            val userOrders = remember(orders, user.uid) { orders.filter { it.customerId == user.uid } }
            val userSpent = remember(userOrders) {
                userOrders.filter { it.status != OrderStatus.CANCELLED }.sumOf { it.totalAmount }
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = user.displayName.ifBlank { user.email },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Surface(
                                color = if (user.role == UserRole.ADMIN) ArtisanGold.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = user.role.key,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (user.email.isNotBlank()) {
                            Text(user.email, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (user.phone.isNotBlank()) {
                            Text("📞 ${user.phone}", fontSize = 12.sp)
                        }
                        if (user.deliveryAddress.isNotBlank()) {
                            Text("📍 ${user.deliveryAddress}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "${userOrders.size} ${strings.navOrders} • ${formatTsh(userSpent)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WoodBrownPrimary
                        )
                    }

                    if (user.role != UserRole.ADMIN) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Switch(
                                checked = user.isActive,
                                onCheckedChange = { onToggleActive(user.uid, it) }
                            )
                            Text(
                                text = if (user.isActive) strings.activeLabel else strings.inactiveLabel,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
