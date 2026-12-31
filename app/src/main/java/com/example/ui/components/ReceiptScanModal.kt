package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.FinanceConstants
import com.example.data.FinanceFormat
import com.example.data.ReceiptScanner
import com.example.data.ScanUiState
import com.example.data.ScannedTransaction
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.GreenBadgeBg
import com.example.ui.theme.GreenBadgeBorder
import com.example.ui.theme.GreenBadgeText
import com.example.ui.theme.Indigo200
import com.example.ui.theme.Indigo50
import com.example.ui.theme.Indigo700
import com.example.ui.theme.Rose50
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose700
import com.example.ui.theme.RoseBadgeBg
import com.example.ui.theme.RoseBadgeBorder
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.TabularStyle

@Composable
fun ReceiptScanModal(
    scanState: ScanUiState,
    autoSaveEnabled: Boolean,
    isBusy: Boolean,
    onToggleAutoSave: (Boolean) -> Unit,
    onImageSelected: (Uri) -> Unit,
    onConfirmSave: (ScannedTransaction) -> Unit,
    onEditScanned: (ScannedTransaction, String?) -> Unit,
    onResetScan: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            cameraPermissionDenied = false
            onImageSelected(uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            cameraPermissionDenied = false
            onImageSelected(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDenied = false
            val (_, uri) = ReceiptScanner.createCameraOutputUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionDenied = true
        }
    }

    fun launchCamera() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            cameraPermissionDenied = false
            val (_, uri) = ReceiptScanner.createCameraOutputUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = {
            if (scanState !is ScanUiState.Analyzing) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 0.dp
        ) {
            Column {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Emerald50)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                tint = Emerald700,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Scan Foto & Screenshot",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Otomatis baca nominal, tipe & kategori",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = scanState !is ScanUiState.Analyzing
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_modal)
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Auto-save switch card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Slate100,
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Emerald700,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Simpan Otomatis ke Total",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Langsung masuk tipe, kategori & total setelah terbaca",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = autoSaveEnabled,
                                onCheckedChange = onToggleAutoSave,
                                enabled = scanState !is ScanUiState.Analyzing,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Emerald600
                                ),
                                modifier = Modifier.testTag("scan_autosave_switch")
                            )
                        }
                    }

                    if (cameraPermissionDenied) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Rose50,
                            border = BorderStroke(1.dp, RoseBadgeBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Izin kamera ditolak. Anda tetap bisa memilih screenshot atau foto dari galeri.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Rose700,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    when (scanState) {
                        is ScanUiState.Idle -> {
                            ScanPickerActions(
                                onTakePhoto = { launchCamera() },
                                onPickGallery = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Emerald50.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, Emerald200),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Tip: Anda juga bisa langsung menekan Bagikan (Share) pada screenshot bukti transfer m-banking atau e-wallet lalu pilih Keuangan.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GreenBadgeText,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        is ScanUiState.Analyzing -> {
                            PreviewThumbnail(bitmap = scanState.preview)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Emerald50,
                                border = BorderStroke(1.dp, Emerald200),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = Emerald600,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Sedang Membaca Gambar...",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = GreenBadgeText
                                        )
                                        Text(
                                            text = scanState.progressMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Emerald700
                                        )
                                    }
                                }
                            }
                        }

                        is ScanUiState.Success -> {
                            val r = scanState.result
                            PreviewThumbnail(bitmap = scanState.preview, compact = true)

                            // Status banner
                            if (scanState.autoSaved) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = GreenBadgeBg,
                                    border = BorderStroke(1.dp, GreenBadgeBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Emerald700,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Otomatis masuk ke kategori & total jumlah (tersinkron ke semua perangkat)",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = GreenBadgeText
                                        )
                                    }
                                }
                            }

                            // Extracted result card
                            val isInc = r.jenis == FinanceConstants.JENIS_PEMASUKAN
                            val isSav = r.jenis == FinanceConstants.JENIS_INVESTASI
                            val typeBg = when {
                                isInc -> Emerald100
                                isSav -> Indigo50
                                else -> RoseBadgeBg
                            }
                            val typeColor = when {
                                isInc -> Emerald700
                                isSav -> Indigo700
                                else -> Rose700
                            }
                            val typeBorder = when {
                                isInc -> Emerald200
                                isSav -> Indigo200
                                else -> RoseBadgeBorder
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = typeBg,
                                            border = BorderStroke(1.dp, typeBorder)
                                        ) {
                                            Text(
                                                text = r.jenis,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = typeColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = "Akurasi: ${r.keyakinan}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate500
                                        )
                                    }
                                    Text(
                                        text = (if (isInc) "+" else if (isSav) "" else "-") + FinanceFormat.formatRp(r.nominal),
                                        style = TabularStyle.copy(
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = typeColor
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    DetailRow("Kategori", r.kategori)
                                    DetailRow("Sub-Kategori", r.sub)
                                    DetailRow("Keterangan", r.keterangan)
                                    DetailRow("Tanggal", FinanceFormat.formatDateId(r.tanggal))
                                    DetailRow("Metode", r.metode)
                                    if (r.ringkasan.isNotBlank()) {
                                        Text(
                                            text = r.ringkasan,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate600
                                        )
                                    }
                                }
                            }

                            if (scanState.autoSaved) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onEditScanned(r, scanState.savedTxId) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("scan_edit_saved_button")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Edit", fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = onResetScan,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("scan_again_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Scan Lagi", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Button(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600, contentColor = Color.White),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("scan_done_button")
                                ) {
                                    Text("Selesai", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onEditScanned(r, null) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ubah Detail")
                                    }
                                    Button(
                                        onClick = { onConfirmSave(r) },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600, contentColor = Color.White),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("scan_confirm_save_button")
                                    ) {
                                        Text("Simpan ke Total", fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = onResetScan,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Scan Foto Lain")
                                }
                            }
                        }

                        is ScanUiState.Error -> {
                            PreviewThumbnail(bitmap = scanState.preview, compact = true)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = RoseBadgeBg,
                                border = BorderStroke(1.dp, RoseBadgeBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = Rose600,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Gagal Membaca Transaksi",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Rose700
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = scanState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Rose700
                                        )
                                    }
                                }
                            }
                            ScanPickerActions(
                                onTakePhoto = { launchCamera() },
                                onPickGallery = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanPickerActions(
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = onTakePhoto,
            shape = RoundedCornerShape(16.dp),
            color = Emerald50,
            border = BorderStroke(1.dp, Emerald200),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 112.dp)
                .testTag("scan_camera_button")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Emerald600)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = stringResource(R.string.cd_take_photo),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Foto Struk",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = GreenBadgeText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Kamera langsung",
                    style = MaterialTheme.typography.labelSmall,
                    color = Emerald700,
                    textAlign = TextAlign.Center
                )
            }
        }

        Surface(
            onClick = onPickGallery,
            shape = RoundedCornerShape(16.dp),
            color = Indigo50,
            border = BorderStroke(1.dp, Indigo200),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 112.dp)
                .testTag("scan_gallery_button")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Indigo700)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = stringResource(R.string.cd_pick_screenshot),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Screenshot",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Indigo700,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Pilih dari galeri",
                    style = MaterialTheme.typography.labelSmall,
                    color = Indigo700.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PreviewThumbnail(
    bitmap: Bitmap?,
    compact: Boolean = false
) {
    if (bitmap == null) return
    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = Slate100,
        modifier = Modifier.fillMaxWidth()
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Pratinjau foto atau screenshot transaksi",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 140.dp else 210.dp)
                .padding(6.dp)
                .clip(RoundedCornerShape(10.dp))
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Slate500,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
