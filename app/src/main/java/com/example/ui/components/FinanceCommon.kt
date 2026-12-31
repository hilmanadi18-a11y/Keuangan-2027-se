package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppTextConfig
import com.example.data.FinanceFormat
import com.example.data.SyncState
import com.example.data.SyncStatus
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber600
import com.example.ui.theme.Amber800
import com.example.ui.theme.Blue700
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.GreenBadgeBorder
import com.example.ui.theme.GreenBadgeBg
import com.example.ui.theme.GreenBadgeText
import com.example.ui.theme.Indigo200
import com.example.ui.theme.Indigo50
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Indigo700
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose800
import com.example.ui.theme.RoseBadgeBg
import com.example.ui.theme.RoseBadgeBorder
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.TabularStyle
import com.example.ui.theme.YellowBadgeBg
import com.example.ui.theme.YellowBadgeBorder

@Composable
fun StatusBadge(
    statusText: String,
    modifier: Modifier = Modifier
) {
    val (bg, fg, border) = when {
        statusText.startsWith("HIJAU") -> Triple(GreenBadgeBg, GreenBadgeText, GreenBadgeBorder)
        statusText.startsWith("KUNING") -> Triple(YellowBadgeBg, Amber800, YellowBadgeBorder)
        statusText.startsWith("MERAH") -> Triple(RoseBadgeBg, Rose800, RoseBadgeBorder)
        statusText == "Investasi/Simpanan" -> Triple(Indigo50, Indigo700, Indigo200)
        statusText == "Pemasukan" -> Triple(GreenBadgeBg, GreenBadgeText, GreenBadgeBorder)
        statusText == "Pengeluaran" -> Triple(RoseBadgeBg, Rose800, RoseBadgeBorder)
        else -> Triple(Slate100, Slate600, Slate200)
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (icon != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = TabularStyle.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 22.sp
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun AppHeaderBar(
    activeYear: String,
    activeMonth: String,
    startDate: String?,
    availableMonths: List<String>,
    userEmail: String?,
    textConfig: AppTextConfig = AppTextConfig(),
    syncStatus: SyncStatus = SyncStatus(),
    onSelectMonth: (String) -> Unit,
    onOpenStorage: () -> Unit,
    onOpenEditAll: () -> Unit,
    onSyncNow: () -> Unit = {},
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onOpenFreshStart: () -> Unit,
    onOpenResetExcel: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var monthExpanded by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 0.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Brand mark
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Emerald50)
                        .border(1.dp, Emerald200, RoundedCornerShape(11.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = stringResource(R.string.cd_app_logo),
                        tint = Emerald700,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = textConfig.headerTitleWithYear(activeYear),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val (dotColor, statusText, statusColor) = when (syncStatus.state) {
                        SyncState.SYNCED -> Triple(Emerald500, "Tersinkron", Emerald700)
                        SyncState.SYNCING -> Triple(Amber500, "Sinkron...", Amber800)
                        SyncState.OFFLINE -> Triple(Slate400, "Offline", Slate500)
                        SyncState.ERROR -> Triple(Rose500, "Gagal", Rose600)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = "$statusText · ${textConfig.headerSubtitle(startDate)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor.takeIf { syncStatus.state != SyncState.SYNCED }
                                ?: MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Month selector (2026 & 2027)
                Box {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Slate100,
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { monthExpanded = true }
                            .testTag("month_selector_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = textConfig.displayMonth(activeMonth),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = stringResource(R.string.cd_select_month),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = monthExpanded,
                        onDismissRequest = { monthExpanded = false }
                    ) {
                        availableMonths.forEach { month ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = textConfig.displayMonth(month),
                                        fontWeight = if (month == activeMonth) FontWeight.Bold else FontWeight.Normal,
                                        color = if (month == activeMonth) Emerald600 else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    monthExpanded = false
                                    onSelectMonth(month)
                                }
                            )
                        }
                        if (textConfig.extraMonths.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                text = "Periode Kustom",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                            textConfig.extraMonths.forEach { customM ->
                                DropdownMenuItem(
                                    text = { Text(customM, color = Indigo700) },
                                    onClick = {
                                        monthExpanded = false
                                        onOpenEditAll()
                                    }
                                )
                            }
                        }
                    }
                }

            // Save / Archive button
            IconButton(
                onClick = onOpenStorage,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Emerald600)
                    .testTag("header_save_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = stringResource(R.string.cd_save_archive),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Overflow Menu
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("header_menu_button")
                ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.cd_menu),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        HorizontalDivider()
                    }
                    DropdownMenuItem(
                        text = { Text("Edit Semua Teks & Fitur", color = Indigo700, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null, tint = Indigo600) },
                        onClick = {
                            menuExpanded = false
                            onOpenEditAll()
                        },
                        modifier = Modifier.testTag("menu_edit_all_features")
                    )
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text("Sinkronkan Sekarang", fontWeight = FontWeight.Medium)
                                Text(
                                    text = syncStatus.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        leadingIcon = { Icon(Icons.Rounded.Sync, contentDescription = null, tint = Emerald600) },
                        onClick = {
                            menuExpanded = false
                            onSyncNow()
                        },
                        modifier = Modifier.testTag("menu_sync_now")
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Simpan & Arsip Catatan", color = Emerald700, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.Rounded.Save, contentDescription = null, tint = Emerald600) },
                        onClick = {
                            menuExpanded = false
                            onOpenStorage()
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Ekspor Transaksi (CSV)") },
                        leadingIcon = { Icon(Icons.Rounded.TableChart, contentDescription = null, tint = Emerald600) },
                        onClick = {
                            menuExpanded = false
                            onExportCsv()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Backup Data (JSON)") },
                        leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null, tint = Blue700) },
                        onClick = {
                            menuExpanded = false
                            onExportJson()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Pulihkan Data (JSON)") },
                        leadingIcon = { Icon(Icons.Rounded.Upload, contentDescription = null, tint = Indigo600) },
                        onClick = {
                            menuExpanded = false
                            onImportJson()
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Mulai Baru (Reset Bersih)", color = Amber800, fontWeight = FontWeight.Medium) },
                        leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Amber600) },
                        onClick = {
                            menuExpanded = false
                            onOpenFreshStart()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Reset ke Data Awal Excel", color = Rose600) },
                        leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = Rose600) },
                        onClick = {
                            menuExpanded = false
                            onOpenResetExcel()
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_sign_out)) },
                        leadingIcon = { Icon(Icons.Rounded.Logout, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSignOut()
                        }
                    )
                }
            }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
        }
    }
}
