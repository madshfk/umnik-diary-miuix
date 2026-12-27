package com.madshfk.diary.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import java.io.File

/** Запуск системного установщика APK (через FileProvider). */
fun launchApkInstaller(context: Context, path: String) {
    val appContext = context.applicationContext
    val file = File(path)
    if (!file.exists()) return
    try {
        if (!appContext.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(settings)
            return
        }
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    } catch (_: Exception) {
        // Не удалось открыть установщик — пользователь может скачать APK вручную.
    }
}

@Composable
fun UpdateDialog(state: UiState, vm: DiaryViewModel) {
    val info = state.updateInfo ?: return
    if (!state.showUpdateDialog) return
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = vm::dismissUpdate,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(
                    text = "Доступно обновление ${info.version}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Установлена версия ${com.madshfk.diary.data.AppInfo.VERSION}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (info.notes.isNotBlank()) {
                    Text(
                        text = "Что нового:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = info.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.updateDownloading) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { state.updateProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Скачивание… ${(state.updateProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                state.updateError?.let { err ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Ошибка: $err",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                val installed = state.downloadedApkPath
                if (installed != null && !state.updateDownloading) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "APK скачан. Если установка не открылась сама, нажмите «Установить».",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (state.downloadedApkPath != null && !state.updateDownloading) {
                TextButton(onClick = {
                    val path = state.downloadedApkPath
                    if (path != null) launchApkInstaller(context, path)
                }) {
                    Text("Установить")
                }
            } else {
                TextButton(
                    onClick = vm::downloadAndInstallUpdate,
                    enabled = !state.updateDownloading
                ) {
                    Text(if (state.updateDownloading) "Скачивание…" else "Скачать и установить")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = vm::dismissUpdate) {
                Text("Позже")
            }
        }
    )
}
