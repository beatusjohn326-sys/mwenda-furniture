package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.storage.ImageStorageManager
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.Furniture
import com.example.model.Promotion
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary
import java.util.Locale

@Composable
fun FurnitureImageBox(
    product: Furniture,
    modifier: Modifier = Modifier,
    emojiFontSize: Int = 42
) {
    val context = LocalContext.current
    val imageStorage = remember { ImageStorageManager(context) }
    val resolvedImageFile = remember(product.imagePath, product.name) {
        imageStorage.resolveImageFile(product.imagePath, product.name)
    }
    val hasValidLocalFile = resolvedImageFile != null && resolvedImageFile.exists() && resolvedImageFile.length() > 0

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (hasValidLocalFile) {
            AsyncImage(
                model = resolvedImageFile,
                contentDescription = product.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (
            product.imagePath.startsWith("http://") ||
            product.imagePath.startsWith("https://") ||
            product.imagePath.startsWith("content://")
        ) {
            AsyncImage(
                model = product.imagePath,
                contentDescription = product.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(product.iconEmoji.ifBlank { "🪑" }, fontSize = emojiFontSize.sp)
            }
        }
    }
}

@Composable
fun StorefrontSearchBar(
    search: String,
    cartCount: Int,
    currentLanguage: AppLanguage,
    isRefreshing: Boolean,
    onSearchChange: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_text_field"),
                    placeholder = {
                        Text(
                            strings.searchPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = strings.searchPlaceholder,
                            tint = WoodBrownPrimary
                        )
                    },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = strings.clearSearch)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = WoodBrownPrimary
                    )
                )

                // Language quick switcher pill (SW / EN)
                FilledTonalButton(
                    onClick = onToggleLanguage,
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("top_language_toggle_btn")
                ) {
                    Icon(
                        Icons.Default.Language,
                        contentDescription = strings.languageSettingTitle,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        currentLanguage.shortLabel,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                // Cart Icon with Live Count Badge
                IconButton(
                    onClick = onOpenCart,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("top_cart_btn")
                ) {
                    BadgedBox(
                        badge = {
                            if (cartCount > 0) {
                                Badge(
                                    containerColor = Color(0xFFD32F2F),
                                    contentColor = Color.White
                                ) {
                                    Text(if (cartCount > 99) "99+" else cartCount.toString(), fontSize = 10.sp)
                                }
                            }
                        }
                    ) {
                        Icon(
                            Icons.Outlined.ShoppingCart,
                            contentDescription = strings.navCart,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (isRefreshing) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = ArtisanGold
                )
            }
        }
    }
}

@Composable
fun PromotionalCarousel(
    promotions: List<Promotion>,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val activePromos = remember(promotions) {
        val active = promotions.filter { it.isActive }
        if (active.isNotEmpty()) active else listOf(
            Promotion(
                id = "default_workshop_1",
                titleSw = "Samani Halisi za Mninga & Mkongo",
                titleEn = "Authentic Mninga & Mkongo Furniture",
                subtitleSw = "Agiza vitanda, makabati na sofa imara moja kwa moja kutoka warshani Mbeya.",
                subtitleEn = "Order handcrafted beds, wardrobes & sofas directly from our Mbeya workshop.",
                badgeText = "MWENDA WORKS",
                discountPercent = 0,
                targetCategory = "Vitanda",
                isActive = true,
                accentColorKey = "mahogany"
            ),
            Promotion(
                id = "default_workshop_2",
                titleSw = "Oda Maalum kulingana na Vipimo Vyako",
                titleEn = "Custom Dimensions Built to Order",
                subtitleSw = "Chagua muundo na mbao unayopenda — uimara wa miaka mingi.",
                subtitleEn = "Built to Last. Made with Pride. Tailored to your space.",
                badgeText = "CUSTOM FIT",
                discountPercent = 10,
                targetCategory = "Sofa",
                isActive = true,
                accentColorKey = "gold"
            )
        )
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("promotions_carousel")
    ) {
        items(activePromos, key = { it.id }) { promo ->
            val gradientColors = when (promo.accentColorKey) {
                "crimson" -> listOf(Color(0xFF9C2518), Color(0xFFD84315))
                "emerald" -> listOf(Color(0xFF1B5E20), Color(0xFF2E7D32))
                "gold" -> listOf(Color(0xFF6B4423), Color(0xFFC99742))
                else -> listOf(WoodBrownPrimary, Color(0xFF8C5A32))
            }
            val title = if (strings.language == AppLanguage.SWAHILI) promo.titleSw else promo.titleEn
            val subtitle = if (strings.language == AppLanguage.SWAHILI) promo.subtitleSw else promo.subtitleEn

            Card(
                onClick = { onSelectCategory(promo.targetCategory.ifBlank { "Zote" }) },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .width(296.dp)
                    .height(132.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(gradientColors))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = promo.badgeText.ifBlank { "OFA" },
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (promo.discountPercent > 0) {
                                Surface(
                                    color = Color(0xFFFFD54F),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "-${promo.discountPercent}%",
                                        color = Color(0xFF2C1504),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                text = title,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitle.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    lineHeight = 16.sp,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryQuickGrid(
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.testTag("categories_row")
    ) {
        items(categories) { cat ->
            val selected = selectedCategory == cat
            val emoji = when (cat) {
                "Zote" -> "✨"
                "Vitanda" -> "🛏️"
                "Makabati" -> "🚪"
                "Sofa" -> "🛋️"
                "Meza" -> "🪵"
                "Viti" -> "🪑"
                "Milango" -> "🗝️"
                "Ofisi" -> "💼"
                else -> "🪑"
            }

            Surface(
                onClick = { onSelectCategory(cat) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) WoodBrownPrimary else MaterialTheme.colorScheme.surface,
                border = if (selected) null else CardDefaults.outlinedCardBorder(),
                tonalElevation = if (selected) 4.dp else 1.dp,
                modifier = Modifier.height(48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(emoji, fontSize = 16.sp)
                    Text(
                        text = strings.categoryLabel(cat),
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun FlashDealMiniCard(
    product: Furniture,
    onClick: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.width(156.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                FurnitureImageBox(
                    product = product,
                    modifier = Modifier.fillMaxSize(),
                    emojiFontSize = 40
                )
                if (product.hasDiscount()) {
                    Surface(
                        color = Color(0xFFD32F2F),
                        shape = RoundedCornerShape(bottomEnd = 10.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            "-${product.discountPercent()}%",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    product.name,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    product.formattedPrice(),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = Color(0xFFD32F2F)
                )
                if (product.hasDiscount()) {
                    Text(
                        product.formattedOriginalPrice(),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough
                    )
                }
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = onAddToCart,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                ) {
                    Text(strings.addToCartShort, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AliExpressProductCard(
    product: Furniture,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    onShareProduct: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Product Image Hero Box with Badges & Heart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                FurnitureImageBox(
                    product = product,
                    modifier = Modifier.fillMaxSize(),
                    emojiFontSize = 54
                )

                // Discount or Featured Badge
                if (product.hasDiscount()) {
                    Surface(
                        color = Color(0xFFD32F2F),
                        shape = RoundedCornerShape(bottomEnd = 12.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            "-${product.discountPercent()}%",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (product.isFeatured) {
                    Surface(
                        color = ArtisanGold,
                        shape = RoundedCornerShape(bottomEnd = 12.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            "TOP",
                            color = Color(0xFF2C1504),
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Wishlist Heart Overlay (48dp touch target)
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .testTag("favorite_btn_${product.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.38f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (product.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = strings.navWishlist,
                                tint = if (product.isFavorite) Color(0xFFFF5252) else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Stock indicator pill
                val stockColor = when {
                    product.stockQuantity <= 0 -> Color(0xFF616161)
                    product.stockQuantity <= 2 -> Color(0xFFE65100)
                    else -> Color(0xFF2E7D32)
                }
                val stockLabel = when {
                    product.stockQuantity <= 0 -> strings.outOfStockLabel
                    product.stockQuantity <= 2 -> strings.lowStockLabel
                    else -> strings.inStockLabel
                }
                Surface(
                    color = stockColor.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(topStart = 10.dp),
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Text(
                        stockLabel,
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = product.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    lineHeight = 17.sp,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${strings.categoryLabel(product.category)} • ${product.woodType}",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Rating + Sold row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFB300),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        String.format(Locale.US, "%.1f", product.averageRating),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (product.soldCount > 0) {
                        Text(
                            "• ${product.soldCount} ${strings.soldLabel}",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Price + Strike-through original price
                Column {
                    Text(
                        text = product.formattedPrice(),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = WoodBrownPrimary
                    )
                    if (product.hasDiscount()) {
                        Text(
                            text = product.formattedOriginalPrice(),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                // Quick Add to Cart & Share Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onAddToCart,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("add_cart_btn_${product.id}")
                    ) {
                        Text(
                            strings.addToCartShort,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = onShareProduct,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = strings.shareBtn,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}
