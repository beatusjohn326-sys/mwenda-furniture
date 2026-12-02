package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.LocalAppStrings
import com.example.model.CartItem
import com.example.model.Furniture
import com.example.model.FurnitureOrder
import com.example.model.UserProfile
import com.example.model.formatTsh
import com.example.ui.components.FurnitureImageBox
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItem>,
    userProfile: UserProfile?,
    isSignedIn: Boolean,
    isAuthBusy: Boolean,
    showCheckoutDirectly: Boolean = false,
    onBack: (() -> Unit)? = null,
    onBrowseShop: () -> Unit,
    onUpdateQuantity: (Long, Int) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onSignInWithGoogle: () -> Unit,
    onPlaceOrder: (
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        paymentMethod: String,
        notes: String,
        needsCustomManufacturing: Boolean,
        onSuccess: (FurnitureOrder) -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onOrderPlacedNavigateToOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var isCheckoutStep by remember(showCheckoutDirectly) { mutableStateOf(showCheckoutDirectly) }
    var placedOrder by remember { mutableStateOf<FurnitureOrder?>(null) }

    val subtotal = remember(cartItems) { cartItems.sumOf { it.lineTotal } }

    if (isCheckoutStep && placedOrder == null) {
        BackHandler {
            isCheckoutStep = false
        }
    } else if (onBack != null) {
        BackHandler {
            onBack()
        }
    }

    if (placedOrder != null) {
        OrderPlacedSuccessView(
            order = placedOrder!!,
            onViewOrders = {
                placedOrder = null
                isCheckoutStep = false
                onOrderPlacedNavigateToOrders()
            },
            onContinueShopping = {
                placedOrder = null
                isCheckoutStep = false
                onBrowseShop()
            },
            modifier = modifier
        )
        return
    }

    if (isCheckoutStep && cartItems.isNotEmpty()) {
        CheckoutFormView(
            cartItems = cartItems,
            subtotal = subtotal,
            userProfile = userProfile,
            isSignedIn = isSignedIn,
            isAuthBusy = isAuthBusy,
            onBackToCart = { isCheckoutStep = false },
            onSignInWithGoogle = onSignInWithGoogle,
            onPlaceOrder = { name, phone, address, payment, notes, customMfg, onErr ->
                onPlaceOrder(
                    name, phone, address, payment, notes, customMfg,
                    { order -> placedOrder = order },
                    onErr
                )
            },
            modifier = modifier
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "${strings.cartTitle} (${cartItems.sumOf { it.quantity }})",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            if (cartItems.isNotEmpty()) {
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.subtotalLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                            Text(formatTsh(subtotal), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = WoodBrownPrimary)
                        }
                        Button(
                            onClick = { isCheckoutStep = true },
                            colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("proceed_checkout_btn")
                        ) {
                            Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.proceedCheckoutBtn, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        if (cartItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(28.dp)
                    .testTag("empty_cart_view"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Outlined.ShoppingBag,
                    contentDescription = null,
                    tint = ArtisanGold,
                    modifier = Modifier.size(72.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    strings.emptyCartTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    strings.emptyCartSubtitle,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onBrowseShop,
                    colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(strings.browseFurnitureBtn, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("cart_items_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(cartItems, key = { it.productId }) { item ->
                    CartItemRow(
                        item = item,
                        onUpdateQuantity = { q -> onUpdateQuantity(item.productId, q) },
                        onRemove = { onRemoveItem(item.productId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItem,
    onUpdateQuantity: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val previewFurniture = remember(item) {
        Furniture(
            id = item.productId,
            name = item.productName,
            category = item.category,
            price = item.unitPrice,
            description = "",
            imagePath = item.imagePath,
            iconEmoji = item.iconEmoji,
            woodType = item.woodType,
            dimensions = item.dimensions
        )
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FurnitureImageBox(
                product = previewFurniture,
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(12.dp)),
                emojiFontSize = 32
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.productName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${item.woodType} • ${item.dimensions}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    item.formattedLineTotal(),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = WoodBrownPrimary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    IconButton(onClick = { onUpdateQuantity(item.quantity - 1) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Remove, contentDescription = "Minus", modifier = Modifier.size(16.dp))
                    }
                    Text(item.quantity.toString(), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
                    IconButton(onClick = { onUpdateQuantity(item.quantity + 1) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Plus", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutFormView(
    cartItems: List<CartItem>,
    subtotal: Long,
    userProfile: UserProfile?,
    isSignedIn: Boolean,
    isAuthBusy: Boolean,
    onBackToCart: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onPlaceOrder: (
        name: String,
        phone: String,
        address: String,
        payment: String,
        notes: String,
        customMfg: Boolean,
        onError: (String) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var fullName by remember(userProfile) { mutableStateOf(userProfile?.displayName.orEmpty()) }
    var phone by remember(userProfile) { mutableStateOf(userProfile?.phone.orEmpty()) }
    var address by remember(userProfile) { mutableStateOf(userProfile?.deliveryAddress.orEmpty()) }
    var notes by remember { mutableStateOf("") }
    var needsCustomMfg by remember { mutableStateOf(false) }

    val paymentOptions = listOf(strings.paymentMpesa, strings.paymentCod, strings.paymentPickup)
    var selectedPayment by remember { mutableStateOf(paymentOptions.first()) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.checkoutTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackToCart) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isSignedIn) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ArtisanGold.copy(alpha = 0.16f)),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.signInRequiredToOrder, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Button(
                            onClick = onSignInWithGoogle,
                            enabled = !isAuthBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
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
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; errorMsg = "" },
                label = { Text(strings.fullNameLabel) },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("checkout_name_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; errorMsg = "" },
                label = { Text(strings.phoneInputLabel) },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input")
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it; errorMsg = "" },
                label = { Text(strings.deliveryAddressLabel) },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("checkout_address_input")
            )

            Text(strings.paymentMethodLabel, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            paymentOptions.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedPayment = option }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = selectedPayment == option, onClick = { selectedPayment = option })
                    Spacer(Modifier.width(6.dp))
                    Text(option, fontSize = 13.5.sp)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { needsCustomMfg = !needsCustomMfg }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(strings.customManufacturingSwitch, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Switch(checked = needsCustomMfg, onCheckedChange = { needsCustomMfg = it })
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.orderNotesLabel) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Order Summary Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${strings.subtotalLabel} (${cartItems.sumOf { it.quantity }})", fontSize = 13.sp)
                        Text(formatTsh(subtotal), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.deliveryFeeLabel, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(strings.deliveryFeeFreeOrWorkshop, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.totalLabel, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text(formatTsh(subtotal), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = WoodBrownPrimary)
                    }
                }
            }

            if (errorMsg.isNotEmpty()) {
                Text(errorMsg, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }

            Button(
                onClick = {
                    if (!isSignedIn) {
                        errorMsg = strings.signInRequiredToOrder
                        return@Button
                    }
                    if (fullName.isBlank() || phone.trim().length < 6 || address.trim().length < 3) {
                        errorMsg = strings.invalidCheckoutFields
                        return@Button
                    }
                    isSubmitting = true
                    errorMsg = ""
                    onPlaceOrder(
                        fullName.trim(),
                        phone.trim(),
                        address.trim(),
                        selectedPayment,
                        notes.trim(),
                        needsCustomMfg
                    ) { err ->
                        isSubmitting = false
                        errorMsg = err
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("place_order_btn")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.placingOrderProgress, color = Color.White)
                } else {
                    Text(strings.placeOrderBtn, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun OrderPlacedSuccessView(
    order: FurnitureOrder,
    onViewOrders: () -> Unit,
    onContinueShopping: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF2E7D32),
            modifier = Modifier.size(80.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text(strings.orderSuccessTitle, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Text("${strings.orderNumberPrefix}${order.orderNumber}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ArtisanGold)
        Spacer(Modifier.height(8.dp))
        Text(strings.orderSuccessMessage, fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onViewOrders,
            colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(strings.viewMyOrdersBtn, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onContinueShopping,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(strings.browseFurnitureBtn)
        }
    }
}
