package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.LocalAppStrings
import com.example.model.Furniture
import com.example.model.ProductReview
import com.example.ui.components.FurnitureImageBox
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary
import com.example.util.ShareHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsScreen(
    product: Furniture,
    reviews: List<ProductReview>,
    isSignedIn: Boolean,
    cartCount: Int,
    onBack: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddToCart: (Furniture, Int) -> Unit,
    onBuyNow: (Furniture, Int) -> Unit,
    onOpenCart: () -> Unit,
    onSubmitReview: (rating: Int, comment: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onSignInRequested: () -> Unit,
    downloadUrl: String = ShareHelper.DEFAULT_DOWNLOAD_URL,
    onAskSellerChat: (Furniture) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    var showReviewDialog by remember { mutableStateOf(false) }

    val productReviews = remember(reviews, product.id) {
        reviews.filter { it.productId == product.id }
    }
    val displayRating = remember(productReviews, product.averageRating) {
        if (productReviews.isNotEmpty()) {
            productReviews.sumOf { it.rating }.toDouble() / productReviews.size.toDouble()
        } else {
            product.averageRating
        }
    }

    BackHandler {
        onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(product.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("details_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                    }
                },
                actions = {
                    IconButton(onClick = onOpenCart, modifier = Modifier.testTag("details_cart_btn")) {
                        BadgedBox(
                            badge = {
                                if (cartCount > 0) {
                                    Badge(containerColor = Color(0xFFD32F2F)) {
                                        Text(cartCount.toString(), color = Color.White, fontSize = 10.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.ShoppingCart, contentDescription = strings.navCart)
                        }
                    }

                    IconButton(
                        onClick = { onToggleFavorite(product.id) },
                        modifier = Modifier.testTag("details_fav_btn")
                    ) {
                        Icon(
                            if (product.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = strings.navWishlist,
                            tint = if (product.isFavorite) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = { ShareHelper.shareProduct(context, product, downloadUrl) },
                        modifier = Modifier.testTag("details_share_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = strings.shareBtn)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedIconButton(
                        onClick = { onAskSellerChat(product) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("details_ask_seller_btn")
                    ) {
                        Icon(Icons.Default.Forum, contentDescription = strings.chatAskSellerBtn, tint = WoodBrownPrimary)
                    }

                    OutlinedIconButton(
                        onClick = {
                            val msg = "Habari Mwenda Furniture! Ninapenda kuagiza: ${product.name}\nBei: ${product.formattedPrice()}\nAina ya Mbao: ${product.woodType}\nVipimo: ${product.dimensions}"
                            openWhatsApp(context, msg)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("order_whatsapp_btn")
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = strings.orderWhatsAppBtn, tint = Color(0xFF25D366))
                    }

                    OutlinedButton(
                        onClick = {
                            onAddToCart(product, quantity)
                            Toast.makeText(context, strings.addedToCartToast, Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("details_add_to_cart_btn")
                    ) {
                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addToCartBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = { onBuyNow(product, quantity) },
                        colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("details_buy_now_btn")
                    ) {
                        Text(strings.buyNowBtn, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Product Hero Image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                FurnitureImageBox(
                    product = product,
                    modifier = Modifier.fillMaxSize(),
                    emojiFontSize = 84
                )
                if (product.hasDiscount()) {
                    Surface(
                        color = Color(0xFFD32F2F),
                        shape = RoundedCornerShape(bottomEnd = 14.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            "-${product.discountPercent()}%",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Category, Timber & Stock Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SuggestionChip(
                    onClick = {},
                    label = { Text(strings.categoryLabel(product.category)) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )

                val stockBadgeColor = if (product.stockQuantity > 0) Color(0xFF2E7D32) else Color(0xFF795548)
                SuggestionChip(
                    onClick = {},
                    label = {
                        Text(
                            if (product.stockQuantity > 0) "${product.stockQuantity} ${strings.unitsLeft}" else strings.outOfStockLabel
                        )
                    },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = stockBadgeColor.copy(alpha = 0.14f),
                        labelColor = stockBadgeColor
                    )
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = product.name,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = product.formattedPrice(),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = WoodBrownPrimary
                )
                if (product.hasDiscount()) {
                    Text(
                        text = product.formattedOriginalPrice(),
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Star Rating & Quantity Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(18.dp))
                    Text(
                        String.format(Locale.US, "%.1f", displayRating),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        "(${productReviews.size} ${strings.reviewsTitle.split(" ").last()})",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Quantity Stepper
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 4.dp)
                ) {
                    IconButton(
                        onClick = { if (quantity > 1) quantity-- },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease")
                    }
                    Text(
                        quantity.toString(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(
                        onClick = { if (quantity < 20) quantity++ },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase")
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Specs Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        strings.specsTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    SpecRow(label = strings.woodTypeLabel, value = product.woodType)
                    SpecRow(label = strings.dimensionsLabel, value = product.dimensions)
                    SpecRow(
                        label = strings.stockAvailableLabel,
                        value = if (product.stockQuantity > 0) "${product.stockQuantity} ${strings.unitsLeft}" else strings.outOfStockLabel
                    )
                    SpecRow(label = strings.brandWorks, value = "Ikuti, Mbeya (FCPT)")
                    SpecRow(label = strings.leadTimeLabel, value = strings.leadTimeValue)
                    SpecRow(label = strings.durabilityLabel, value = strings.durabilityValue)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Description
            Text(
                text = strings.productDescriptionTitle,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = product.description.ifBlank {
                    "Samani hii imetengenezwa kwa umakini wa hali ya juu na mafundi wenye uzoefu wa Mwenda Furniture."
                },
                fontSize = 14.5.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(16.dp))

            // Quick Contact & Share Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { openDialer(context, "+255746916874") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("call_fundi_btn")
                ) {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.callBtn, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { ShareHelper.shareProduct(context, product, downloadUrl) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.shareBtn, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(18.dp))

            // Ratings & Reviews Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${strings.reviewsTitle} (${productReviews.size})",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        if (isSignedIn) {
                            showReviewDialog = true
                        } else {
                            Toast.makeText(context, strings.signInToReviewMsg, Toast.LENGTH_LONG).show()
                            onSignInRequested()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("write_review_btn")
                ) {
                    Icon(Icons.Default.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.writeReviewBtn, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(8.dp))

            if (productReviews.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        strings.noReviewsYet,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                productReviews.forEach { review ->
                    ReviewCard(review = review)
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            // Custom Order Callout
            Card(
                onClick = { onAskSellerChat(product) },
                modifier = Modifier.fillMaxWidth().testTag("details_custom_order_chat_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = ArtisanGold, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.customOrderTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(strings.chatAskSellerBtn, fontSize = 12.sp, color = WoodBrownPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = WoodBrownPrimary)
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showReviewDialog) {
        WriteReviewDialog(
            onDismiss = { showReviewDialog = false },
            onSubmit = { rating, comment, onDone, onError ->
                onSubmitReview(
                    rating,
                    comment,
                    {
                        onDone()
                        showReviewDialog = false
                        Toast.makeText(context, strings.reviewSubmittedToast, Toast.LENGTH_SHORT).show()
                    },
                    onError
                )
            }
        )
    }
}

@Composable
private fun ReviewCard(review: ProductReview) {
    val dateLabel = remember(review.createdAtMillis) {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(review.createdAtMillis))
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(review.userName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(dateLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row {
                repeat(5) { idx ->
                    Icon(
                        if (idx < review.rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = Color(0xFFFFB300),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(review.comment, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun WriteReviewDialog(
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, comment: String, onDone: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.reviewDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.reviewRatingPrompt, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$star stars",
                                tint = Color(0xFFFFB300),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it; errorMsg = "" },
                    placeholder = { Text(strings.reviewCommentHint) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("review_comment_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                if (errorMsg.isNotEmpty()) {
                    Text(errorMsg, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (comment.isBlank()) {
                        errorMsg = strings.reviewCommentHint
                        return@Button
                    }
                    isSaving = true
                    onSubmit(
                        rating,
                        comment,
                        { isSaving = false },
                        { err -> isSaving = false; errorMsg = err }
                    )
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary)
            ) {
                Text(strings.submitReviewBtn, color = Color.White)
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
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
