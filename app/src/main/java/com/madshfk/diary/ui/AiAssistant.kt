package com.madshfk.diary.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import com.madshfk.diary.normalizeThinkingLevel
import com.madshfk.diary.thinkingLevelTitle
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.ListPopupDefaults
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.window.WindowListPopup
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Плавающая кнопка ИИ-помощника (перетаскивается пальцем, позиция запоминается)
 * и полноэкранный чат в духе Expressive Keyboard: крупный заголовок, круглая
 * кнопка закрытия, подсказки-чипы, пузыри сообщений и капсульная строка ввода.
 * В Miuix-режиме фон чата — полупрозрачное стекло с лёгким размытием приложения
 * под ним (backdrop приходит из MainScreen); в Glasmio — стеклянная панель.
 * Если ИИ выключен в настройках, ничего не показывается.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AiAssistantHost(
    state: UiState,
    vm: DiaryViewModel,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null
) {
    val appearance = state.appearance
    if (!appearance.aiEnabled) return
    val hasKey = appearance.aiApiKey.isNotBlank()
    val squint = appearance.aiSquint
    var panelOpen by remember { mutableStateOf(false) }
    var panelMode by remember { mutableStateOf("chat") }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val tap = rememberTapHaptic()
    val glass = useGlasmioGlass(appearance)

    fun closePanel() {
        keyboard?.hide()
        focus.clearFocus()
        panelOpen = false
    }

    BackHandler(enabled = panelOpen) { closePanel() }

    val density = LocalDensity.current
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val fabSize = 56.dp
    val fabSizePx = with(density) { fabSize.toPx() }
    val edgePx = with(density) { 6.dp.toPx() }
    val defaultRightPx = with(density) { 16.dp.toPx() }
    val defaultLiftPx = with(density) { 4.dp.toPx() }
    val bottomInsetPx = with(density) { LocalBottomInset.current.toPx() }
    var posX by remember { mutableFloatStateOf(Float.NaN) }
    var posY by remember { mutableFloatStateOf(Float.NaN) }
    var dragging by remember { mutableStateOf(false) }

    fun maxX() = (rootSize.width - fabSizePx - edgePx).coerceAtLeast(edgePx)
    fun maxY() = (rootSize.height - fabSizePx - edgePx).coerceAtLeast(edgePx)

    // Позиция кнопки: сохранённая нормированная (0..1) или по умолчанию — справа над доком.
    LaunchedEffect(rootSize, appearance.aiFabX, appearance.aiFabY) {
        if (rootSize.width > 0 && rootSize.height > 0) {
            val saved = appearance.aiFabX >= 0f && appearance.aiFabY >= 0f
            val availW = (rootSize.width - fabSizePx).coerceAtLeast(1f)
            val availH = (rootSize.height - fabSizePx).coerceAtLeast(1f)
            val rawX = if (saved) appearance.aiFabX * availW
            else rootSize.width - fabSizePx - defaultRightPx
            val rawY = if (saved) appearance.aiFabY * availH
            else rootSize.height - bottomInsetPx - fabSizePx + defaultLiftPx
            posX = rawX.coerceIn(edgePx, maxX())
            posY = rawY.coerceIn(edgePx, maxY())
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
    ) {
        val ready = rootSize.width > 0 && !posX.isNaN() && !posY.isNaN()
        AnimatedVisibility(
            visible = !panelOpen && ready,
            enter = fadeIn(tween(140)) + scaleIn(
                initialScale = 0.9f,
                animationSpec = folmeSpring(damping = 0.86f, response = 0.34f)
            ),
            exit = fadeOut(tween(110)) + scaleOut(
                targetScale = 0.9f,
                animationSpec = tween(110)
            )
        ) {
            val interaction = remember { MutableInteractionSource() }
            val buttonScale by animateFloatAsState(
                targetValue = if (dragging) 1.1f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "aiFabScale"
            )
            val fabAlpha by animateFloatAsState(
                targetValue = if (squint) 0.12f else 1f,
                animationSpec = tween(180),
                label = "aiFabAlpha"
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                    .size(fabSize)
                    .graphicsLayer {
                        scaleX = buttonScale
                        scaleY = buttonScale
                        alpha = fabAlpha
                    }
                    .pointerInput(rootSize, fabSizePx) {
                        detectDragGestures(
                            onDragStart = { dragging = true },
                            onDrag = { change, drag ->
                                change.consume()
                                posX = (posX + drag.x).coerceIn(edgePx, maxX())
                                posY = (posY + drag.y).coerceIn(edgePx, maxY())
                            },
                            onDragEnd = {
                                dragging = false
                                val availW = (rootSize.width - fabSizePx).coerceAtLeast(1f)
                                val availH = (rootSize.height - fabSizePx).coerceAtLeast(1f)
                                vm.setAiFabPosition(
                                    (posX / availW).coerceIn(0f, 1f),
                                    (posY / availH).coerceIn(0f, 1f)
                                )
                            },
                            onDragCancel = {
                                dragging = false
                                val availW = (rootSize.width - fabSizePx).coerceAtLeast(1f)
                                val availH = (rootSize.height - fabSizePx).coerceAtLeast(1f)
                                vm.setAiFabPosition(
                                    (posX / availW).coerceIn(0f, 1f),
                                    (posY / availH).coerceIn(0f, 1f)
                                )
                            }
                        )
                    }
                    .clip(CircleShape)
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = {
                            tap()
                            panelMode = if (hasKey) "chat" else "key"
                            panelOpen = true
                        },
                        onLongClick = {
                            tap()
                            vm.setAiSquint(!squint)
                        }
                    )
                    .semantics {
                        role = Role.Button
                        contentDescription = "ИИ-помощник"
                    },
                contentAlignment = Alignment.Center
            ) {
                if (glass) {
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxSize()
                            .quickGlass(CircleShape, appearance.quickMode),
                        shape = CircleShape,
                        material = NavigationGlassMaterial.RegularMedium,
                        navigationSurfaceColor = MiuixTheme.colorScheme.primary,
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AiEyes(squint = squint)
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MiuixTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AiEyes(squint = squint)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = panelOpen,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = folmeSpring(damping = 0.9f, response = 0.36f)
            ),
            exit = fadeOut(tween(140)) + scaleOut(
                targetScale = 0.97f,
                animationSpec = tween(140)
            )
        ) {
            AiFullscreen(
                state = state,
                vm = vm,
                mode = panelMode,
                onChangeMode = { mode ->
                    keyboard?.hide()
                    focus.clearFocus()
                    panelMode = mode
                },
                onClose = ::closePanel,
                backdrop = backdrop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Подтверждение необратимых действий, запрошенных ИИ (и очистки истории).
        val confirmTitle = state.aiConfirmTitle
        if (confirmTitle != null) {
            WindowDialog(
                show = true,
                onDismissRequest = vm::cancelAiAction,
                title = confirmTitle,
                summary = state.aiConfirmText,
                cornerRadius = 24.dp,
                backgroundColor = quickDialogColor()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = vm::cancelAiAction,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Отмена", style = MiuixTheme.textStyles.button)
                    }
                    DiaryButton(
                        onClick = vm::confirmAiAction,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Подтвердить", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
}

private fun gazeShiftFor(
    canvas: Size,
    centerInRoot: Offset,
    fingerInRoot: Offset?
): Offset {
    if (fingerInRoot == null || canvas.width <= 0f || canvas.height <= 0f) return Offset.Zero
    val radius = minOf(canvas.width, canvas.height) / 2f
    val padding = radius * 0.055f
    val eyeW = canvas.width * 0.18f
    val eyeH = canvas.height * 0.38f
    val halfW = eyeW / 2f
    val halfH = eyeH / 2f
    val baseOffset = canvas.width * 0.185f
    val dx = fingerInRoot.x - centerInRoot.x
    val dy = fingerInRoot.y - centerInRoot.y
    val len = hypot(dx, dy)
    if (len < 0.001f) return Offset.Zero
    val dirX = dx / len
    val dirY = dy / len
    val strength = (len / (radius * 1.5f)).coerceIn(0f, 1f)
    if (strength <= 0.001f) return Offset.Zero
    val maxShift = radius * 0.5f
    var lo = 0f
    var hi = 1f
    repeat(10) {
        val mid = (lo + hi) / 2f
        val sx = dirX * maxShift * mid * strength
        val sy = dirY * maxShift * mid * strength
        val fits = hypot(
            baseOffset + abs(sx) + halfW,
            abs(sy) + halfH
        ) <= radius - padding
        if (fits) lo = mid else hi = mid
    }
    return Offset(
        dirX * maxShift * lo * strength,
        dirY * maxShift * lo * strength
    )
}

@Composable
private fun AiEyes(squint: Boolean = false) {
    val squintScale by animateFloatAsState(
        targetValue = if (squint) 0.10f else 1f,
        animationSpec = tween(180),
        label = "aiSquint"
    )
    val transition = rememberInfiniteTransition(label = "aiBlink")
    val eyeScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4200
                1f at 0
                1f at 3650
                0.08f at 3780
                1f at 3920
                1f at 4200
            }
        ),
        label = "aiEyeScale"
    )
    val finger = LocalGazeTarget.current?.value
    var centerInRoot by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    val targetShift = remember(finger, centerInRoot, canvasSize) {
        gazeShiftFor(canvasSize, centerInRoot, finger)
    }
    val shiftX by animateFloatAsState(
        targetValue = targetShift.x,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "aiGazeX"
    )
    val shiftY by animateFloatAsState(
        targetValue = targetShift.y,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "aiGazeY"
    )
    Canvas(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                val width = coordinates.size.width.toFloat()
                val height = coordinates.size.height.toFloat()
                canvasSize = Size(width, height)
                centerInRoot = coordinates.localToRoot(Offset.Zero) + Offset(width / 2f, height / 2f)
            }
    ) {
        val eyeW = size.width * 0.18f
        val eyeH = size.height * 0.38f * eyeScale.coerceAtLeast(0.06f) * squintScale
        val cy = size.height * 0.5f + shiftY
        val dark = Color.Black
        listOf(size.width * 0.315f, size.width * 0.685f).forEach { cx ->
            drawRoundRect(
                color = dark,
                topLeft = Offset(cx + shiftX - eyeW / 2f, cy - eyeH / 2f),
                size = Size(eyeW, eyeH),
                cornerRadius = CornerRadius(eyeW / 2f, minOf(eyeW, eyeH) / 2f)
            )
        }
    }
}

/**
 * Фон окна переписки в Miuix: полупрозрачное стекло с лёгким размытием приложения под ним.
 * В быстром режиме или без поддержки шейдеров — просто мягкая полупрозрачная подложка.
 */
@Composable
private fun chatBackgroundModifier(backdrop: Backdrop?): Modifier {
    val appearance = LocalAppearance.current
    val base = MiuixTheme.colorScheme.background
    val canBlur = backdrop != null && !appearance.quickMode && isRuntimeShaderSupported()
    if (canBlur && backdrop != null) {
        val dark = LocalIsDarkTheme.current
        val strength = appearance.blurStrength.coerceIn(0f, 1f)
        return Modifier.glass(
            backdrop = backdrop,
            shape = GlassShape(0.dp),
            style = GlassDefaults.style(dark),
            material = GlassMaterial(
                blurRadius = (8f + 10f * strength).dp,
                first = GlassColorLayer(
                    color = base.copy(alpha = if (dark) 0.80f else 0.82f),
                    mode = GlassColorBlendMode.SrcOver
                )
            ),
            shading = false
        )
    }
    return Modifier.background(base.copy(alpha = if (backdrop == null) 1f else 0.96f))
}

@Composable
private fun AiFullscreen(
    state: UiState,
    vm: DiaryViewModel,
    mode: String,
    onChangeMode: (String) -> Unit,
    onClose: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier
) {
    val appearance = LocalAppearance.current
    val glass = useGlasmioGlass(appearance)
    if (glass) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.34f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(10.dp)
            ) {
                GlassSurface(
                    modifier = Modifier
                        .fillMaxSize()
                        .quickGlass(ContinuousRoundedRectangle(34.dp), appearance.quickMode),
                    shape = ContinuousRoundedRectangle(34.dp),
                    material = NavigationGlassMaterial.RegularLarge,
                    contentAlignment = Alignment.TopStart
                ) {
                    AiScreenBody(
                        state = state,
                        vm = vm,
                        mode = mode,
                        onChangeMode = onChangeMode,
                        onClose = onClose,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .then(chatBackgroundModifier(backdrop))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                AiScreenBody(
                    state = state,
                    vm = vm,
                    mode = mode,
                    onChangeMode = onChangeMode,
                    onClose = onClose,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun AiScreenBody(
    state: UiState,
    vm: DiaryViewModel,
    mode: String,
    onChangeMode: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 14.dp, top = 14.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "ИИ-помощник",
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (mode == "key") "Подключите свой API"
                    else "Ваш API · ${state.appearance.aiModel} · ${thinkingLevelTitle(state.appearance.aiThinking)}",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
            if (mode == "chat") {
                DiaryFilterChip(
                    selected = false,
                    onClick = { onChangeMode("key") },
                    label = {
                        Text("Ключ", style = MiuixTheme.textStyles.footnote1)
                    }
                )
                Spacer(Modifier.width(8.dp))
            }
            ExpressiveIconButton(
                onClick = onClose,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Закрыть",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (mode == "key") {
            AiKeyForm(
                state = state,
                vm = vm,
                onSaved = { onChangeMode("chat") },
                modifier = Modifier.weight(1f)
            )
        } else {
            AiChat(
                state = state,
                vm = vm,
                onNeedKey = { onChangeMode("key") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AiKeyForm(
    state: UiState,
    vm: DiaryViewModel,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = state.appearance
    var key by remember(appearance.aiApiKey) { mutableStateOf(appearance.aiApiKey) }
    var baseUrl by remember(appearance.aiBaseUrl) { mutableStateOf(appearance.aiBaseUrl) }
    var model by remember(appearance.aiModel) { mutableStateOf(appearance.aiModel) }
    var showError by remember { mutableStateOf(false) }
    var showGuide by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Помощник работает только через ваш API-ключ. Ключ не встроен в приложение и хранится только на этом устройстве.",
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
        TextField(
            value = key,
            onValueChange = {
                key = it
                showError = false
            },
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            label = "API-ключ",
            useLabelAsPlaceholder = true,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            colors = if (showError && key.isBlank()) {
                TextFieldDefaults.textFieldColors(
                    borderColor = MiuixTheme.colorScheme.error
                )
            } else {
                TextFieldDefaults.textFieldColors()
            }
        )
        TextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            label = "Адрес API",
            useLabelAsPlaceholder = true,
            singleLine = true
        )
        TextField(
            value = model,
            onValueChange = { model = it },
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            label = "Модель",
            useLabelAsPlaceholder = true,
            singleLine = true
        )
        if (showError && key.isBlank()) {
            Text(
                text = "Без ключа помощник не сможет отвечать",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.error
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showGuide = true },
                modifier = Modifier.weight(1f)
            ) {
                Text("Инструкция", style = MiuixTheme.textStyles.button)
            }
            DiaryButton(
                onClick = {
                    if (key.isBlank()) {
                        showError = true
                    } else {
                        vm.setAiSettings(key, baseUrl, model)
                        onSaved()
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Сохранить", style = MiuixTheme.textStyles.button)
            }
        }
        state.aiError?.let { err ->
            Text(
                text = err,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(12.dp))
    }
    AiInstructionDialog(
        show = showGuide,
        currentUrl = baseUrl,
        onDismiss = { showGuide = false },
        onApply = { url, mdl ->
            baseUrl = url
            model = mdl
        }
    )
}

@Composable
private fun DeleteMessageButton(onClick: () -> Unit) {
    val tap = rememberTapHaptic()
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null) {
                tap()
                onClick()
            }
            .semantics {
                role = Role.Button
                contentDescription = "Удалить сообщение"
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun ThinkingLevelButton(
    level: String,
    glass: Boolean,
    onSelect: (String) -> Unit
) {
    val tap = rememberTapHaptic()
    var show by remember { mutableStateOf(false) }
    val options = listOf(
        Triple("low", "Низкий", "Быстрее и короче"),
        Triple("medium", "Средний", "Баланс скорости и глубины"),
        Triple("high", "Высокий", "Глубже и дольше")
    )
    val current = normalizeThinkingLevel(level)
    val short = when (current) {
        "low" -> "Низ"
        "high" -> "Выс"
        else -> "Сред"
    }
    val open = {
        tap()
        show = true
    }
    val content: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "✦",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = short,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSecondaryContainer,
                maxLines = 1
            )
        }
    }
    Box(contentAlignment = Alignment.Center) {
        if (glass) {
            GlassSurface(
                modifier = Modifier
                    .size(48.dp)
                    .quickGlass(CircleShape, LocalAppearance.current.quickMode),
                shape = CircleShape,
                material = NavigationGlassMaterial.RegularMedium,
                onClick = open,
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        } else {
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .pressScale(interaction, pressedScale = 0.9f)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.secondaryContainer)
                    .clickable(interactionSource = interaction, indication = null) { open() }
                    .semantics {
                        role = Role.Button
                        contentDescription = "Уровень мышления: ${thinkingLevelTitle(current)}"
                    },
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
        WindowListPopup(
            show = show,
            popupPositionProvider = ListPopupDefaults.dropdownPositionProvider(verticalMargin = 8.dp),
            alignment = PopupPositionProvider.Align.Start,
            enableWindowDim = true,
            onDismissRequest = { show = false }
        ) {
            ListPopupColumn {
                options.forEachIndexed { index, (value, title, summary) ->
                    val selected = current == value
                    DropdownImpl(
                        item = DropdownItem(
                            text = title,
                            summary = summary,
                            selected = selected
                        ),
                        optionSize = options.size,
                        isSelected = selected,
                        index = index,
                        onSelectedIndexChange = {
                            tap()
                            onSelect(value)
                            show = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiChat(
    state: UiState,
    vm: DiaryViewModel,
    onNeedKey: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    var showHistory by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val messages = state.aiMessages
    val totalItems = messages.size + (if (state.aiBusy) 1 else 0) + (if (state.aiError != null) 1 else 0)
    val canSend = input.isNotBlank() && !state.aiBusy
    val appearance = LocalAppearance.current
    val glass = useGlasmioGlass(appearance)
    val quickGlass = appearance.quickMode
    val tap = rememberTapHaptic()

    fun send() {
        if (input.isNotBlank() && !state.aiBusy) {
            vm.sendAiMessage(input)
            input = ""
        }
    }

    LaunchedEffect(totalItems, messages.size, state.aiBusy) {
        if (totalItems > 0) {
            runCatching { listState.animateScrollToItem(totalItems - 1) }
        }
    }

    if (state.appearance.aiApiKey.isBlank()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "API-ключ не указан",
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Помощник работает только через ваш ключ API.",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onNeedKey,
                cornerRadius = 14.dp,
                colors = ButtonDefaults.buttonColorsPrimary()
            ) {
                Text(
                    text = "Ввести ключ",
                    style = MiuixTheme.textStyles.button,
                    color = MiuixTheme.colorScheme.onPrimary
                )
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (messages.isNotEmpty() || state.aiChats.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DiaryFilterChip(
                    selected = false,
                    onClick = vm::newAiChat,
                    label = {
                        Text("＋ Новый чат", style = MiuixTheme.textStyles.footnote2)
                    }
                )
                if (state.aiChats.isNotEmpty()) {
                    DiaryFilterChip(
                        selected = false,
                        onClick = { showHistory = true },
                        label = {
                            Text("История (${state.aiChats.size})", style = MiuixTheme.textStyles.footnote2)
                        }
                    )
                }
            }
        }
        if (messages.isEmpty() && !state.aiBusy) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AiEyes()
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Чем помочь?",
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Спросите про уроки и домашку, попросите открыть нужный экран или изменить настройки.",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Что задано на завтра?",
                        "Где включить тёмную тему?",
                        "Открой настройки",
                        "Составь план подготовки"
                    ).forEach { prompt ->
                        DiaryFilterChip(
                            selected = false,
                            onClick = { input = prompt },
                            label = {
                                Text(prompt, style = MiuixTheme.textStyles.footnote1)
                            }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(messages) { index, msg ->
                    val user = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (user) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (user) {
                            DeleteMessageButton(onClick = { vm.deleteAiMessage(index) })
                            Spacer(Modifier.width(2.dp))
                        }
                        Box(
                            modifier = Modifier
                                .widthIn(max = 290.dp)
                                .clip(
                                    if (user) RoundedCornerShape(22.dp, 22.dp, 8.dp, 22.dp)
                                    else RoundedCornerShape(22.dp, 22.dp, 22.dp, 8.dp)
                                )
                                .background(
                                    if (user) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.secondaryContainer
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = msg.content,
                                style = MiuixTheme.textStyles.body2,
                                color = if (user) MiuixTheme.colorScheme.onPrimary
                                else MiuixTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (!user) {
                            Spacer(Modifier.width(2.dp))
                            DeleteMessageButton(onClick = { vm.deleteAiMessage(index) })
                        }
                    }
                }
                if (state.aiBusy) {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                size = 18.dp,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Думаю…",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                            )
                        }
                    }
                }
                state.aiError?.let { err ->
                    item {
                        Text(
                            text = err,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }
        if (messages.isNotEmpty() || state.aiChats.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                DiaryFilterChip(
                    selected = false,
                    onClick = vm::requestClearAiHistory,
                    label = {
                        Text("Очистить историю", style = MiuixTheme.textStyles.footnote2)
                    }
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            ThinkingLevelButton(
                level = state.appearance.aiThinking,
                glass = glass,
                onSelect = vm::setAiThinking
            )
            Spacer(Modifier.width(8.dp))
            if (glass) {
                GlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .quickGlass(ContinuousRoundedRectangle(26.dp), quickGlass),
                    shape = ContinuousRoundedRectangle(26.dp),
                    material = NavigationGlassMaterial.RegularMedium,
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        textStyle = MiuixTheme.textStyles.body1.copy(
                            color = MiuixTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(onSend = { send() }),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (input.isEmpty()) {
                                    Text(
                                        text = "Спросите что-нибудь…",
                                        style = MiuixTheme.textStyles.body1,
                                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }
            } else {
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    cornerRadius = 26.dp,
                    label = "Спросите что-нибудь…",
                    useLabelAsPlaceholder = true,
                    singleLine = false,
                    maxLines = 4,
                    colors = TextFieldDefaults.textFieldColors(
                        backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                        labelColor = MiuixTheme.colorScheme.onSecondaryContainerVariant
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(onSend = { send() })
                )
            }
            Spacer(Modifier.width(8.dp))
            if (glass) {
                GlassSurface(
                    modifier = Modifier
                        .size(48.dp)
                        .quickGlass(CircleShape, quickGlass),
                    shape = CircleShape,
                    material = NavigationGlassMaterial.RegularMedium,
                    navigationSurfaceColor = if (canSend) MiuixTheme.colorScheme.primary else null,
                    enabled = canSend,
                    onClick = if (canSend) ({ tap(); send() }) else null,
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Отправить",
                        tint = if (canSend) MiuixTheme.colorScheme.onPrimary
                        else MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
            } else {
                IconButton(
                    onClick = {
                        tap()
                        send()
                    },
                    enabled = canSend,
                    modifier = Modifier.size(48.dp),
                    backgroundColor = if (canSend) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.secondaryContainer,
                    cornerRadius = 24.dp,
                    minWidth = 48.dp,
                    minHeight = 48.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Отправить",
                        tint = if (canSend) MiuixTheme.colorScheme.onPrimary
                        else MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
            }
        }
    }
    if (showHistory) {
        WindowDialog(
            show = true,
            onDismissRequest = { showHistory = false },
            title = "История чатов",
            summary = "Нажмите на чат, чтобы открыть его.",
            cornerRadius = 24.dp,
            backgroundColor = quickDialogColor()
        ) {
            Column(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    state.aiChats.forEach { chat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    vm.selectAiChat(chat.id)
                                    showHistory = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = chat.title,
                                    style = MiuixTheme.textStyles.body2,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${chat.messages.size} сообщений",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                )
                            }
                            DeleteMessageButton(onClick = { vm.deleteAiChat(chat.id) })
                        }
                    }
                }
                if (state.aiMemory.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Память ИИ: ${state.aiMemory.size}",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.weight(1f)
                        )
                        DiaryFilterChip(
                            selected = false,
                            onClick = {
                                showHistory = false
                                vm.requestClearAiMemory()
                            },
                            label = {
                                Text("Очистить память", style = MiuixTheme.textStyles.footnote2)
                            }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.aiChats.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                showHistory = false
                                vm.requestClearAiHistory()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Очистить историю")
                        }
                    }
                    DiaryButton(
                        onClick = { showHistory = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Закрыть")
                    }
                }
            }
        }
    }
}

// ---- Инструкция по настройке API ----

private data class AiGuide(
    val id: String,
    val title: String,
    val keySteps: String,
    val apiUrl: String,
    val model: String,
    val modelNote: String
)

private val aiGuides = listOf(
    AiGuide(
        id = "gemini",
        title = "Gemini",
        keySteps = "1) Откройте aistudio.google.com и войдите в Google-аккаунт.\n2) Нажмите «Get API key» → «Create API key».\n3) Скопируйте ключ (начинается на AIza…).",
        apiUrl = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
        model = "gemini-helium",
        modelNote = "Подойдут также gemini-4-neon, gemini-4-carbon, gemini-3.8-flash."
    ),
    AiGuide(
        id = "openai",
        title = "OpenAI",
        keySteps = "1) Откройте platform.openai.com и войдите.\n2) Раздел API keys → «Create new secret key».\n3) Скопируйте ключ (начинается на sk-…): он показывается один раз.",
        apiUrl = "https://api.openai.com/v1",
        model = "gpt-4o-mini",
        modelNote = "Можно указать другую доступную модель, например gpt-4.1-mini."
    ),
    AiGuide(
        id = "openrouter",
        title = "OpenRouter",
        keySteps = "1) Откройте openrouter.ai и войдите.\n2) Раздел Keys → «Create key».\n3) Скопируйте ключ (начинается на sk-or-…).",
        apiUrl = "https://openrouter.ai/api/v1",
        model = "google/gemini-3.8-flash",
        modelNote = "ID модели можно скопировать на openrouter.ai/models."
    ),
    AiGuide(
        id = "deepseek",
        title = "DeepSeek",
        keySteps = "1) Откройте platform.deepseek.com и войдите.\n2) Раздел API keys → «Create new API key».\n3) Скопируйте ключ (начинается на sk-…).",
        apiUrl = "https://api.deepseek.com/v1",
        model = "deepseek-chat",
        modelNote = "deepseek-reasoner — для более глубоких размышлений (медленнее)."
    )
)

@Composable
private fun GuideStep(number: String, title: String, body: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = body,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        }
    }
}

@Composable
private fun GuideCode(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 30.dp, top = 3.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MiuixTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        SelectionContainer {
            Text(
                text = text,
                style = MiuixTheme.textStyles.footnote1,
                fontFamily = FontFamily.Monospace,
                color = MiuixTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

/**
 * Компактное окно с пошаговой инструкцией: где взять ключ, что вписать в адрес и модель,
 * как проверить. Используется и в форме ввода ключа в чате, и в настройках.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiInstructionDialog(
    show: Boolean,
    currentUrl: String = "",
    onDismiss: () -> Unit,
    onApply: ((String, String) -> Unit)? = null
) {
    if (!show) return
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val initial = remember(currentUrl) {
        val u = currentUrl.lowercase()
        when {
            "generativelanguage" in u || "gemini" in u -> "gemini"
            "openrouter" in u -> "openrouter"
            "deepseek" in u -> "deepseek"
            "openai.com" in u -> "openai"
            else -> "gemini"
        }
    }
    var chosen by remember(show, initial) { mutableStateOf(initial) }
    val guide = aiGuides.firstOrNull { it.id == chosen } ?: aiGuides.first()
    WindowDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = "Как настроить ИИ",
        summary = "Ключ, адрес API и модель — по шагам",
        cornerRadius = 26.dp,
        maxWidth = 400.dp,
        backgroundColor = quickDialogColor()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 430.dp)
                .verticalScroll(rememberScrollState())
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                aiGuides.forEach { g ->
                    DiaryFilterChip(
                        selected = g.id == chosen,
                        onClick = { chosen = g.id },
                        label = { Text(g.title, style = MiuixTheme.textStyles.footnote2) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            GuideStep("1", "Получите API-ключ", guide.keySteps)
            GuideStep(
                "2",
                "Вставьте ключ",
                "В поле «API-ключ» вставьте скопированный ключ. Он хранится только на этом устройстве и не показывается в переписке."
            )
            GuideStep("3", "Адрес API", "Впишите этот адрес в поле «Адрес API»:")
            GuideCode(guide.apiUrl)
            GuideStep("4", "Модель", "Впишите это название в поле «Модель»:")
            GuideCode(guide.model)
            Text(
                text = guide.modelNote,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                modifier = Modifier.padding(start = 30.dp, bottom = 4.dp)
            )
            GuideStep("5", "Сохраните", "Нажмите «Сохранить». После этого окно настроек можно закрыть.")
            GuideStep(
                "6",
                "Проверьте",
                "Откройте чат с ИИ и спросите «Привет». Пришёл ответ — всё работает. Ошибка 401 — неверный ключ; 404 — проверьте адрес и модель; нет соединения — проверьте интернет."
            )
            Spacer(Modifier.height(8.dp))
            val applyPreset = onApply
            if (applyPreset != null) {
                DiaryButton(
                    onClick = {
                        applyPreset(guide.apiUrl, guide.model)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Подставить адрес и модель", style = MiuixTheme.textStyles.button)
                }
                Spacer(Modifier.height(6.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(guide.apiUrl))
                        Toast.makeText(context, "Адрес скопирован", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Копировать адрес", style = MiuixTheme.textStyles.footnote1)
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(guide.model))
                        Toast.makeText(context, "Модель скопирована", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Копировать модель", style = MiuixTheme.textStyles.footnote1)
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Понятно", style = MiuixTheme.textStyles.button)
            }
        }
    }
}
