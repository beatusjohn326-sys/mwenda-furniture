package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.firestore.AppDistributionConfig
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.Furniture
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.AppDistributionDialog
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerAccountScreen(
    userProfile: UserProfile?,
    userRole: UserRole,
    isAuthBusy: Boolean,
    authError: String?,
    favoriteProducts: List<Furniture>,
    currentLanguage: AppLanguage,
    darkModeOverride: Boolean?,
    appDistributionConfig: AppDistributionConfig,
    isUpdateAvailable: Boolean,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onSaveProfile: (name: String, phone: String, address: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSelectProduct: (Furniture) -> Unit,
    onOpenChatSupport: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenFullWishlist: () -> Unit = {},
    unreadChatCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = darkModeOverride ?: systemDark

    var showDistributionDialog by remember { mutableStateOf(false) }
    var displayName by remember(userProfile) { mutableStateOf(userProfile?.displayName.orEmpty()) }
    var phone by remember(userProfile) { mutableStateOf(userProfile?.phone.orEmpty()) }
    var address by remember(userProfile) { mutableStateOf(userProfile?.deliveryAddress.orEmpty()) }
    var isSavingProfile by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(strings.accountTitle, fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("customer_account_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Account & Role Header Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = WoodBrownPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(ArtisanGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (userRole == UserRole.ADMIN) Icons.Default.AdminPanelSettings else Icons.Default.Person,
                                    contentDescription = null,
                                    tint = Color(0xFF2C1504),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userProfile?.displayName?.ifBlank { strings.guestUserLabel } ?: strings.guestUserLabel,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                                if (userProfile != null && userProfile.email.isNotBlank()) {
                                    Text(userProfile.email, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                } else {
                                    Text(strings.guestSubtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                }
                                if (userProfile != null) {
                                    Spacer(Modifier.height(4.dp))
                                    Surface(
                                        color = Color.White.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (userRole == UserRole.ADMIN) strings.roleAdminBadge else strings.roleCustomerBadge,
                                            color = ArtisanGold,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.5.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (!authError.isNullOrBlank()) {
                            Text(authError, color = Color(0xFFFFCDD2), fontSize = 12.sp)
                        }

                        if (userProfile == null) {
                            Button(
                                onClick = onSignInWithGoogle,
                                enabled = !isAuthBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = ArtisanGold),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("customer_google_signin_btn")
                            ) {
                                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = Color(0xFF2C1504))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isAuthBusy) strings.signingInProgress else strings.signInWithGoogleBtn,
                                    color = Color(0xFF2C1504),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                    softWrap = true
                                )
                            }
                        } else {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val stackVertically = maxWidth < 400.dp
                                val responsiveFontSize = if (maxWidth < 300.dp) 13.sp else 14.sp
                                val responsivePadding = if (maxWidth < 300.dp) {
                                    PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                } else {
                                    PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                }

                                if (stackVertically) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (userRole == UserRole.ADMIN) {
                                            Button(
                                                onClick = onOpenAdminDashboard,
                                                colors = ButtonDefaults.buttonColors(containerColor = ArtisanGold),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = responsivePadding,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("open_admin_dashboard_btn")
                                            ) {
                                                Box(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = strings.openAdminDashboardBtn,
                                                        color = Color(0xFF2C1504),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = responsiveFontSize,
                                                        lineHeight = 18.sp,
                                                        textAlign = TextAlign.Center,
                                                        softWrap = true
                                                    )
                                                }
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = onSignOut,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            contentPadding = responsivePadding,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("customer_signout_btn")
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.ExitToApp,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = strings.signOutBtn,
                                                    fontSize = responsiveFontSize,
                                                    lineHeight = 18.sp,
                                                    textAlign = TextAlign.Center,
                                                    softWrap = true
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (userRole == UserRole.ADMIN) {
                                            Button(
                                                onClick = onOpenAdminDashboard,
                                                colors = ButtonDefaults.buttonColors(containerColor = ArtisanGold),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = responsivePadding,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("open_admin_dashboard_btn")
                                            ) {
                                                Box(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = strings.openAdminDashboardBtn,
                                                        color = Color(0xFF2C1504),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = responsiveFontSize,
                                                        lineHeight = 18.sp,
                                                        textAlign = TextAlign.Center,
                                                        softWrap = true
                                                    )
                                                }
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = onSignOut,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            contentPadding = responsivePadding,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("customer_signout_btn")
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.ExitToApp,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = strings.signOutBtn,
                                                    fontSize = responsiveFontSize,
                                                    lineHeight = 18.sp,
                                                    textAlign = TextAlign.Center,
                                                    softWrap = true
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Profile Delivery Info Editor (when signed in)
            if (userProfile != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(strings.profileDetailsTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WoodBrownPrimary)
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text(strings.fullNameLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text(strings.phoneInputLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text(strings.deliveryAddressLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    isSavingProfile = true
                                    onSaveProfile(
                                        displayName,
                                        phone,
                                        address,
                                        {
                                            isSavingProfile = false
                                            Toast.makeText(context, strings.profileSavedToast, Toast.LENGTH_SHORT).show()
                                        },
                                        { err ->
                                            isSavingProfile = false
                                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                },
                                enabled = !isSavingProfile,
                                colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = strings.saveProfileBtn,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    softWrap = true
                                )
                            }
                        }
                    }
                }
            }

            // Wishlist Quick Access Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${strings.wishlistTitle} (${favoriteProducts.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = WoodBrownPrimary
                            )
                            if (favoriteProducts.isNotEmpty()) {
                                TextButton(onClick = onOpenFullWishlist) {
                                    Text(strings.viewBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (favoriteProducts.isEmpty()) {
                            Text(strings.emptyWishlistSubtitle, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            favoriteProducts.take(5).forEach { fav ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectProduct(fav) }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${fav.iconEmoji} ${fav.name}", fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                    Text(fav.formattedPrice(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WoodBrownPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // App Settings: Language Selector & Dark Theme
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(strings.settingsTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WoodBrownPrimary)

                        Text(strings.languageSettingTitle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilterChip(
                                selected = currentLanguage == AppLanguage.SWAHILI,
                                onClick = { onSetLanguage(AppLanguage.SWAHILI) },
                                label = { Text(strings.languageSwahili, fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    if (currentLanguage == AppLanguage.SWAHILI) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("lang_swahili_chip")
                            )
                            FilterChip(
                                selected = currentLanguage == AppLanguage.ENGLISH,
                                onClick = { onSetLanguage(AppLanguage.ENGLISH) },
                                label = { Text(strings.languageEnglish, fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    if (currentLanguage == AppLanguage.ENGLISH) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("lang_english_chip")
                            )
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.darkModeSettingTitle, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                Text(strings.darkModeSubtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = effectiveDark, onCheckedChange = onSetDarkMode)
                        }
                    }
                }
            }

            // Mwenda Works Support & App Distribution Shortcuts
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        ListItem(
                            headlineContent = { Text(strings.chatSectionTitle, fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text(strings.chatSubtitle, fontSize = 12.sp) },
                            leadingContent = {
                                BadgedBox(
                                    badge = {
                                        if (unreadChatCount > 0) {
                                            Badge(containerColor = Color(0xFFD32F2F)) {
                                                Text(unreadChatCount.toString(), color = Color.White, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = strings.chatSectionTitle, tint = WoodBrownPrimary)
                                }
                            },
                            trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
                            modifier = Modifier
                                .clickable { onOpenChatSupport() }
                                .testTag("account_mwenda_chat_item")
                        )
                        HorizontalDivider()
                        ListItem(
                            headlineContent = { Text(strings.appUpdatesTitle, fontWeight = FontWeight.SemiBold) },
                            supportingContent = {
                                Text(
                                    if (isUpdateAvailable) "${strings.updateBannerTitlePrefix}: v${appDistributionConfig.latestVersionName}" else strings.autoRefreshActive,
                                    fontSize = 12.sp
                                )
                            },
                            leadingContent = { Icon(Icons.Default.InstallMobile, contentDescription = null, tint = ArtisanGold) },
                            trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
                            modifier = Modifier.clickable { showDistributionDialog = true }
                        )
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
