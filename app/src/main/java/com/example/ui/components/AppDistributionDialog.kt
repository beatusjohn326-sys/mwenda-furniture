package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.firestore.AppDistributionConfig
import com.example.ui.theme.ArtisanGold
import com.example.ui.theme.WoodBrownPrimary
import com.example.util.ShareHelper

@Composable
fun AppDistributionDialog(
    config: AppDistributionConfig,
    isUpdateAvailable: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val effectiveUrl = config.getEffectiveDownloadUrl()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(24.dp))
                .testTag("app_distribution_dialog"),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header Bar with close icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mwenda_app_icon),
                            contentDescription = "Mwenda Logo",
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column {
                            Text(
                                "MWENDA FURNITURE",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = WoodBrownPrimary
                            )
                            Text(
                                "Usambazaji & Masasisho ya App",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Funga")
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                ) {
                    // Current Version & Update Status Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUpdateAvailable)
                                ArtisanGold.copy(alpha = 0.18f)
                            else
                                WoodBrownPrimary.copy(alpha = 0.08f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "Toleo Lililosakinishwa:",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = WoodBrownPrimary
                                    )
                                }

                                if (isUpdateAvailable) {
                                    Badge(
                                        containerColor = ArtisanGold,
                                        contentColor = Color.Black
                                    ) {
                                        Text(
                                            "Toleo Jipya: v${config.latestVersionName}",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF2E7D32),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "Iko Sasa",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF2E7D32)
                                        )
                                    }
                                }
                            }

                            if (isUpdateAvailable && config.releaseNotes.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Maboresho ya Toleo Jipya:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WoodBrownPrimary
                                )
                                Text(
                                    config.releaseNotes,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Distinction: Content Updates vs Application Updates Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "Mifumo Yetu ya Masasisho",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = WoodBrownPrimary
                            )
                            Spacer(Modifier.height(8.dp))

                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Outlined.Sync,
                                    contentDescription = null,
                                    tint = WoodBrownPrimary,
                                    modifier = Modifier.size(20.dp).padding(top = 2.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "1. Masasisho ya Bidhaa & Bei (Online):",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        "Fundi Mwenda akiongeza samani mpya, picha au akibadili bei, katalogi yako inasasishwa mara moja kiotomatiki bila kuhitaji kupakua tena APK.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Outlined.Security,
                                    contentDescription = null,
                                    tint = ArtisanGold,
                                    modifier = Modifier.size(20.dp).padding(top = 2.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "2. Masasisho ya Programu ya App (Software):",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        "Maboresho makubwa ya mfumo yakitoka, unapakua APK mpya na kusakinisha juu ya hii iliyopo. Data zako na bidhaa ulizohifadhi hazitapotea.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Step-by-Step Installation Guide
                    Text(
                        "Mwongozo wa Kupakua na Kusakinisha",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = WoodBrownPrimary
                    )
                    Spacer(Modifier.height(8.dp))

                    InstallationStepRow(
                        stepNumber = "1",
                        title = "Pakua Faili ya APK",
                        description = "Bofya kitufe cha 'Fungua Ukurasa wa Kupakua' hapa chini kupata APK halisi iliyosainiwa ya Mwenda Furniture."
                    )

                    InstallationStepRow(
                        stepNumber = "2",
                        title = "Ruhusu Usakinishaji Salama",
                        description = "Android ikionyesha 'File might be harmful', gusa 'Download anyway'. Kisha wezesha 'Allow from this source' kwenye simu yako."
                    )

                    InstallationStepRow(
                        stepNumber = "3",
                        title = "Sakinisha na Ufungue",
                        description = "Fungua faili iliyopakuliwa na uchague 'Install'. Furahia kuona na kuagiza samani bora za mbao!"
                    )

                    Spacer(Modifier.height(10.dp))

                    // Official Download and Web URLs Box
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "🌐 Tovuti Rasmi ya Samani:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                effectiveUrl,
                                fontSize = 11.sp,
                                color = WoodBrownPrimary,
                                fontWeight = FontWeight.Medium
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Text(
                                "📥 Link ya Moja kwa Moja ya APK:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                ShareHelper.getApkDirectUrl(effectiveUrl),
                                fontSize = 11.sp,
                                color = WoodBrownPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Bottom Action Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            ShareHelper.openDownloadPage(context, ShareHelper.getApkDirectUrl(effectiveUrl))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("dialog_open_download_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = WoodBrownPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isUpdateAvailable) "Pakua Toleo Jipya la APK" else "Pakua Faili ya APK Moja kwa Moja",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ShareHelper.shareApp(context, effectiveUrl)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("dialog_share_app_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sambaza App", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    val text = "Habari Mwenda Furniture! Ninahitaji msaada wa kusakinisha app au kupata faili ya APK."
                                    val url = "https://wa.me/255746916874?text=${Uri.encode(text)}"
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } catch (_: Exception) {}
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("dialog_whatsapp_help_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Msaada WhatsApp", fontSize = 11.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstallationStepRow(
    stepNumber: String,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(WoodBrownPrimary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                stepNumber,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
