package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.example.data.firestore.AnnouncementItem
import com.example.data.firestore.AppDistributionConfig
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.Furniture
import com.example.model.Promotion
import com.example.ui.components.AliExpressProductCard
import com.example.ui.components.AppDistributionDialog
import com.example.ui.components.CategoryQuickGrid
import com.example.ui.components.FlashDealMiniCard
import com.example.ui.components.PromotionalCarousel
import com.example.ui.components.StorefrontSearchBar
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary
import com.example.util.ShareHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    products: List<Furniture>,
    promotions: List<Promotion>,
    cartCount: Int,
    currentLanguage: AppLanguage,
    isRefreshing: Boolean,
    search: String,
    category: String,
    onlyFavorites: Boolean,
    latestAnnouncement: AnnouncementItem? = null,
    newProductAlert: Furniture? = null,
    appDistributionConfig: AppDistributionConfig = AppDistributionConfig(),
    isUpdateAvailable: Boolean = false,
    onDismissAlert: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    onOpenCart: () -> Unit = {},
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onToggleFavoritesFilter: () -> Unit,
    onSelectProduct: (Furniture) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddToCart: (Furniture) -> Unit,
    unreadChatCount: Int = 0,
    onOpenChat: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var showDistributionDialog by remember { mutableStateOf(false) }
    val categories = listOf("Zote", "Vitanda", "Makabati", "Sofa", "Meza", "Viti", "Milango", "Ofisi")

    var sortOrder by remember { mutableStateOf("newest") }
    var showSortMenu by remember { mutableStateOf(false) }

    val flashDeals = remember(products) {
        val discounted = products.filter { it.hasDiscount() || it.isFeatured }
        if (discounted.isNotEmpty()) discounted.take(8) else products.take(6)
    }

    val filtered = remember(products, search, category, onlyFavorites, sortOrder) {
        val list = products.filter { product ->
            val matchesCategory = category == "Zote" || product.category.equals(category, ignoreCase = true)
            val matchesSearch = search.isBlank() ||
                product.name.contains(search, ignoreCase = true) ||
                product.description.contains(search, ignoreCase = true) ||
                product.woodType.contains(search, ignoreCase = true) ||
                product.category.contains(search, ignoreCase = true)
            val matchesFav = !onlyFavorites || product.isFavorite
            matchesCategory && matchesSearch && matchesFav
        }

        when (sortOrder) {
            "price_low" -> list.sortedBy { it.price }
            "price_high" -> list.sortedByDescending { it.price }
            "name" -> list.sortedBy { it.name }
            "rating" -> list.sortedByDescending { it.averageRating }
            else -> list
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Sticky AliExpress-style Search Header with Cart Badge & Language Toggle
        StorefrontSearchBar(
            search = search,
            cartCount = cartCount,
            currentLanguage = currentLanguage,
            isRefreshing = isRefreshing,
            onSearchChange = onSearchChange,
            onToggleLanguage = onToggleLanguage,
            onOpenCart = onOpenCart
        )

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = if (maxWidth >= 680.dp) 3 else 2
                val chunkedProducts = remember(filtered, columns) { filtered.chunked(columns) }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_screen_column"),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    // Preserved Workshop Hero Header Banner
                    item {
                        WorkshopHeroHeader(
                            unreadChatCount = unreadChatCount,
                            onCall = { openDialer(context, "+255746916874") },
                            onWhatsApp = { openWhatsApp(context, "Habari Mwenda Furniture! Nimetembelea app yenu na ninapenda kuulizia samani.") },
                            onOpenChat = onOpenChat,
                            onLocation = { openMap(context) },
                            onShareApp = { ShareHelper.shareApp(context, appDistributionConfig.getEffectiveDownloadUrl()) },
                            onOpenDistribution = { showDistributionDialog = true }
                        )
                    }

                    // Software Version Update Banner
                    if (isUpdateAvailable) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clickable { showDistributionDialog = true }
                                    .testTag("update_available_banner"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = ArtisanGold.copy(alpha = 0.2f)),
                                border = CardDefaults.outlinedCardBorder()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.SystemUpdate,
                                        contentDescription = null,
                                        tint = WoodBrownPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${strings.updateBannerTitlePrefix} (v${appDistributionConfig.latestVersionName})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = WoodBrownPrimary
                                        )
                                        Text(
                                            strings.updateBannerDesc,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = { showDistributionDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(strings.installBtn, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Live Real-Time Announcement Alert Banner
                    if (latestAnnouncement != null && latestAnnouncement.title.isNotBlank()) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = ArtisanGold.copy(alpha = 0.15f)),
                                border = CardDefaults.outlinedCardBorder()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Campaign,
                                        contentDescription = null,
                                        tint = WoodBrownPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${strings.announcementPrefix} ${latestAnnouncement.title}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = WoodBrownPrimary
                                        )
                                        Text(
                                            text = latestAnnouncement.message,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // New Product Broadcast Banner
                    if (newProductAlert != null) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = WoodBrownPrimary.copy(alpha = 0.1f)),
                                border = CardDefaults.outlinedCardBorder()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(newProductAlert.iconEmoji, fontSize = 28.sp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            strings.newProductAlertTitle,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = WoodBrownPrimary
                                        )
                                        Text(
                                            "${newProductAlert.name} (${newProductAlert.formattedPrice()})",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    TextButton(onClick = {
                                        onSelectProduct(newProductAlert)
                                        onDismissAlert()
                                    }) {
                                        Text(strings.viewBtn, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    IconButton(onClick = onDismissAlert, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = strings.cancelBtn, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    // AliExpress-style Promotional Banners Carousel
                    item {
                        Spacer(Modifier.height(6.dp))
                        PromotionalCarousel(
                            promotions = promotions,
                            onSelectCategory = onCategoryChange
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    // Category Quick Pills
                    item {
                        CategoryQuickGrid(
                            categories = categories,
                            selectedCategory = category,
                            onSelectCategory = onCategoryChange
                        )
                        Spacer(Modifier.height(14.dp))
                    }

                    // Flash Deals / Highlight Strip (when unfiltered)
                    if (search.isBlank() && category == "Zote" && !onlyFavorites && flashDeals.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color(0xFFD32F2F), modifier = Modifier.size(20.dp))
                                    Text(
                                        strings.flashDealsTitle,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    strings.flashDealsSubtitle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(flashDeals, key = { "flash_${it.id}" }) { deal ->
                                    FlashDealMiniCard(
                                        product = deal,
                                        onClick = { onSelectProduct(deal) },
                                        onAddToCart = {
                                            onAddToCart(deal)
                                            Toast.makeText(context, strings.addedToCartToast, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }
                    }

                    // Filter & Sort Toolbar
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = onlyFavorites,
                                onClick = onToggleFavoritesFilter,
                                label = {
                                    Text(if (onlyFavorites) strings.filterFavoritesOnly else strings.filterShowFavorites)
                                },
                                leadingIcon = {
                                    Icon(
                                        if (onlyFavorites) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("filter_favorites_chip")
                            )

                            Box {
                                OutlinedButton(
                                    onClick = { showSortMenu = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Sort,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = when (sortOrder) {
                                            "price_low" -> strings.sortPriceLow
                                            "price_high" -> strings.sortPriceHigh
                                            "name" -> strings.sortNameAsc
                                            "rating" -> strings.sortTopRated
                                            else -> strings.sortLabel
                                        },
                                        fontSize = 12.sp
                                    )
                                }

                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(strings.sortNewest) },
                                        onClick = { sortOrder = "newest"; showSortMenu = false }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.sortPriceLow) },
                                        onClick = { sortOrder = "price_low"; showSortMenu = false }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.sortPriceHigh) },
                                        onClick = { sortOrder = "price_high"; showSortMenu = false }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.sortTopRated) },
                                        onClick = { sortOrder = "rating"; showSortMenu = false }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.sortNameAsc) },
                                        onClick = { sortOrder = "name"; showSortMenu = false }
                                    )
                                }
                            }
                        }
                    }

                    // Catalog Header
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (category == "Zote") "${strings.allFurnitureTitle} (${filtered.size})"
                                else "${strings.categoryLabel(category)} (${filtered.size})",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Text(
                                strings.autoRefreshActive,
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Empty state or Adaptive Multi-Column E-Commerce Product Grid
                    if (filtered.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("🪵", fontSize = 48.sp)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        strings.noProductsFound,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = WoodBrownPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        strings.tryAdjustingFilter,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    OutlinedButton(onClick = {
                                        onSearchChange("")
                                        onCategoryChange("Zote")
                                    }) {
                                        Text(strings.showAllFurnitureBtn)
                                    }
                                }
                            }
                        }
                    } else {
                        items(chunkedProducts, key = { row -> row.joinToString("_") { it.id.toString() } }) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { product ->
                                    AliExpressProductCard(
                                        product = product,
                                        onClick = { onSelectProduct(product) },
                                        onToggleFavorite = { onToggleFavorite(product.id) },
                                        onAddToCart = {
                                            onAddToCart(product)
                                            Toast.makeText(context, strings.addedToCartToast, Toast.LENGTH_SHORT).show()
                                        },
                                        onShareProduct = {
                                            ShareHelper.shareProduct(context, product, appDistributionConfig.getEffectiveDownloadUrl())
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDistributionDialog) {
        AppDistributionDialog(
            config = appDistributionConfig,
            isUpdateAvailable = isUpdateAvailable,
            onDismiss = { showDistributionDialog = false }
        )
    }
}

@Composable
fun WorkshopHeroHeader(
    unreadChatCount: Int = 0,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onOpenChat: () -> Unit = {},
    onLocation: () -> Unit,
    onShareApp: () -> Unit,
    onOpenDistribution: () -> Unit
) {
    val strings = LocalAppStrings.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("workshop_hero_header"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = WoodBrownPrimary),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.brandWorks,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = strings.slogan,
                        color = ArtisanGold,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.heroSubtitle,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp
                    )
                }

                Spacer(Modifier.width(10.dp))

                Image(
                    painter = painterResource(id = R.drawable.mwenda_app_icon),
                    contentDescription = "Mwenda Furniture Works Logo",
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = strings.heroDescription,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onLocation() }
                    .padding(vertical = 4.dp)
            ) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = ArtisanGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = strings.locationShort,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(10.dp))

            Surface(
                onClick = onOpenDistribution,
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.15f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("hero_distribution_guide_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Default.InstallMobile,
                            contentDescription = null,
                            tint = ArtisanGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            strings.heroInstallGuide,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenChat,
                    colors = ButtonDefaults.buttonColors(containerColor = ArtisanGold),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("hero_mwenda_chat_btn")
                ) {
                    Icon(
                        Icons.Default.Forum,
                        contentDescription = strings.chatSectionTitle,
                        tint = Color(0xFF2C1504),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.chatSectionTitle,
                        color = Color(0xFF2C1504),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (unreadChatCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        Badge(containerColor = Color(0xFFD32F2F)) {
                            Text(unreadChatCount.toString(), color = Color.White, fontSize = 10.sp)
                        }
                    }
                }

                OutlinedButton(
                    onClick = onWhatsApp,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White,
                        containerColor = Color(0xFF25D366).copy(alpha = 0.22f)
                    ),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = androidx.compose.ui.graphics.SolidColor(Color(0xFF69F0AE).copy(alpha = 0.65f))
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("hero_whatsapp_btn")
                ) {
                    Icon(
                        Icons.Default.Chat,
                        contentDescription = "WhatsApp",
                        tint = Color(0xFF69F0AE),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.heroOrderWhatsApp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCall,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.10f)
                        ),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = androidx.compose.ui.graphics.SolidColor(Color.White.copy(alpha = 0.6f))
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hero_call_btn")
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = strings.heroCallNow, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.heroCallNow, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onShareApp,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.10f)
                        ),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = androidx.compose.ui.graphics.SolidColor(Color.White.copy(alpha = 0.6f))
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hero_share_app_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = strings.heroShareApp, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.heroShareApp, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

fun openWhatsApp(context: Context, message: String) {
    try {
        val encoded = Uri.encode(message)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/255746916874?text=$encoded"))
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Haikuweza kufungua WhatsApp: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun openDialer(context: Context, phone: String) {
    try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Haikuweza kupiga simu: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun openMap(context: Context) {
    try {
        val gmmIntentUri = Uri.parse("geo:0,0?q=Ikuti,+Mbeya,+Tanzania")
        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
        context.startActivity(mapIntent)
    } catch (_: Exception) {
        try {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=Ikuti,+Mbeya,+Tanzania"))
            context.startActivity(webIntent)
        } catch (_: Exception) {
        }
    }
}
