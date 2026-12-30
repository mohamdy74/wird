package com.wird.quran.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wird.quran.data.remote.AppUpdater
import com.wird.quran.data.remote.UpdateUiState
import java.util.Locale

@Composable
fun UpdateDialog(
    state: UpdateUiState,
    onStartDownload: (com.wird.quran.data.remote.AppUpdateInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    when (state) {
        is UpdateUiState.Available -> {
            val sizeText = if (state.info.apkSizeBytes > 0L) {
                String.format(Locale.US, "%.1f ميجا", state.info.apkSizeBytes / 1_048_576.0)
            } else null

            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("تحديث جديد متاح — الإصدار ${state.info.versionName}") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (sizeText != null) {
                                "سيتم تنزيل وتثبيت التحديث داخل التطبيق مباشرة بدون الخروج لمتصفح ($sizeText)."
                            } else {
                                "سيتم تنزيل وتثبيت التحديث داخل التطبيق مباشرة بدون الخروج لمتصفح."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (state.info.releaseNotes.isNotBlank()) {
                            Text(
                                text = "ما الجديد:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = state.info.releaseNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onStartDownload(state.info) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("تحديث الآن")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("لاحقًا")
                    }
                }
            )
        }

        is UpdateUiState.Downloading -> {
            val pct = (state.progress * 100).toInt()
            val doneMb = String.format(Locale.US, "%.1f", state.downloadedBytes / 1_048_576.0)
            val totalMb = if (state.totalBytes > 0L) {
                String.format(Locale.US, " / %.1f ميجا", state.totalBytes / 1_048_576.0)
            } else " ميجا"

            AlertDialog(
                onDismissRequest = {},
                title = { Text("جاري تحميل التحديث ${state.info.versionName}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LinearProgressIndicator(
                            progress = { state.progress },
                            drawStopIndicator = {},
                            gapSize = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "$pct% — $doneMb$totalMb",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "التحميل يتم داخل التطبيق، لا تغلق التطبيق حتى يكتمل.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateUiState.ReadyToInstall -> {
            val needsPermission = !AppUpdater.canInstallPackages(context)
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("التحديث جاهز للتثبيت") },
                text = {
                    Text(
                        text = if (needsPermission) {
                            "اسمح لتطبيق وِرد بتثبيت التحديثات مرة واحدة، وبعدها ارجع واضغط تثبيت."
                        } else {
                            "اكتمل تنزيل الإصدار ${state.info.versionName} داخل التطبيق. اضغط تثبيت للمتابعة."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (needsPermission) {
                                AppUpdater.openInstallPermissionSettings(context)
                            } else {
                                AppUpdater.launchInAppInstaller(context, state.apkFile)
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (needsPermission) "السماح بالتثبيت" else "تثبيت التحديث")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("لاحقًا")
                    }
                }
            )
        }

        is UpdateUiState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("تعذّر التحديث") },
                text = { Text(state.messageAr, style = MaterialTheme.typography.bodyMedium) },
                confirmButton = {
                    if (state.info != null) {
                        Button(
                            onClick = { onStartDownload(state.info) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("إعادة المحاولة")
                        }
                    } else {
                        TextButton(onClick = onDismiss) { Text("حسنًا") }
                    }
                },
                dismissButton = {
                    if (state.info != null) {
                        TextButton(onClick = onDismiss) { Text("إلغاء") }
                    }
                }
            )
        }

        else -> Unit
    }
}
