package com.madshfk.diary.ui

import top.yukonga.miuix.kmp.theme.MiuixTheme
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import com.madshfk.diary.data.AppInfo

@Composable
fun ProfileHeaderOverlay() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Профиль",
            style = headerTextStyle(),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ProfileScreen(state: UiState, vm: DiaryViewModel, topInset: Dp = 0.dp) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val refreshSource = remember { MutableInteractionSource() }
    val logoutSource = remember { MutableInteractionSource() }
    val settingsSource = remember { MutableInteractionSource() }
    val diagSource = remember { MutableInteractionSource() }
    val briefSource = remember { MutableInteractionSource() }
    val siteSource = remember { MutableInteractionSource() }
    val updateSource = remember { MutableInteractionSource() }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            Spacer(Modifier.height(topInset + 8.dp))

            val p = state.currentParticipant
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = p?.name?.takeIf { it.isNotBlank() } ?: "Ученик",
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold
                )
                val grade = p?.grade
                if (!grade.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text("$grade класс", style = MiuixTheme.textStyles.body2)
                }
                val school = p?.school
                if (!school.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = school,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
            }

            if (state.participants.size > 1) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Ученик",
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                state.participants.forEach { item ->
                    val selected = item.guid == state.selectedGuid
                    ExpressiveCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        onClick = { vm.selectParticipant(item.guid) },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selected,
                                onClick = { vm.selectParticipant(item.guid) }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = item.name.takeIf { it.isNotBlank() } ?: "Ученик",
                                    style = MiuixTheme.textStyles.body2,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val sub = listOf(item.grade, item.school)
                                    .filter { it.isNotBlank() }
                                    .joinToString(", ")
                                if (sub.isNotEmpty()) {
                                    Text(
                                        text = sub,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = vm::refresh,
                    modifier = Modifier.weight(1f).pressScale(refreshSource),
                    interactionSource = refreshSource
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Обновить")
                }
                OutlinedButton(
                    onClick = { vm.logout() },
                    modifier = Modifier.weight(1f).pressScale(logoutSource),
                    interactionSource = logoutSource
                ) {
                    Text("Выйти")
                }
            }

            Spacer(Modifier.height(10.dp))
            FilledTonalButton(
                onClick = { vm.selectTab(3) },
                modifier = Modifier.fillMaxWidth().pressScale(settingsSource),
                interactionSource = settingsSource
            ) {
                Text("Оформление и настройки")
            }

            Spacer(Modifier.height(10.dp))
            FilledTonalButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://one.umnik-zo.ru"))
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().pressScale(siteSource),
                interactionSource = siteSource
            ) {
                Text("Открыть сайт дневника")
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { vm.checkForUpdate(false) },
                enabled = !state.updateChecking,
                modifier = Modifier.fillMaxWidth().pressScale(updateSource),
                interactionSource = updateSource
            ) {
                Text(if (state.updateChecking) "Проверка обновлений…" else "Проверить обновления")
            }

            Spacer(Modifier.height(16.dp))
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Text(
                    text = "Если дневник пустой",
                    style = MiuixTheme.textStyles.subtitle,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Соберите диагностику и пришлите текст в чат — по нему видно, что вернул сервер.",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = vm::loadDiagnostics,
                    enabled = !state.diagnosticsLoading,
                    modifier = Modifier.fillMaxWidth().pressScale(diagSource),
                    interactionSource = diagSource
                ) {
                    Text(if (state.diagnosticsLoading) "Сбор данных…" else "Показать диагностику")
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(vm.buildBriefDiagnostics()))
                        Toast.makeText(context, "Краткая диагностика скопирована", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().pressScale(briefSource),
                    interactionSource = briefSource
                ) {
                    Text("Скопировать диагностику")
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Данные загружаются с one.umnik-zo.ru. Сессия хранится только на этом устройстве.",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Версия ${AppInfo.VERSION}",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
            Spacer(Modifier.height(LocalBottomInset.current))
        }

        val diag = state.diagnostics
        if (diag != null) {
            WindowDialog(
                show = true,
                onDismissRequest = vm::clearDiagnostics,
                title = "Диагностика",
                backgroundColor = quickDialogColor()
            ) {
                Column {
                    SelectionContainer {
                        Text(
                            text = diag,
                            style = MiuixTheme.textStyles.footnote1,
                            modifier = Modifier
                                .heightIn(max = 420.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        DiaryTextButton(onClick = {
                            clipboard.setText(AnnotatedString(diag))
                            Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("Копировать")
                        }
                        Spacer(Modifier.width(4.dp))
                        DiaryTextButton(onClick = vm::clearDiagnostics) {
                            Text("Закрыть")
                        }
                    }
                }
            }
        }
    }
}
