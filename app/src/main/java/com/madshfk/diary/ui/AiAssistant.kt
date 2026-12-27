package com.madshfk.diary.ui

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * Плавающая кнопка ИИ-помощника (перетаскивается пальцем, позиция запоминается)
 * и полноэкранный чат в духе Expressive Keyboard: крупный заголовок, круглая
 * кнопка закрытия, подсказки-чипы, пузыри сообщений и капсульная строка ввода.
 * Если ИИ выключен в настройках, ничего не показывается.
 */
@Composable
fun AiAssistantHost(
    state: UiState,
    vm: DiaryViewModel,
    modifier: Modifier = Modifier
) {
    val appearance = state.appearance
    if (!appearance.aiEnabled) return
    val hasKey = appearance.aiApiKey.isNotBlank()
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
        if (!panelOpen && ready) {
            val interaction = remember { MutableInteractionSource() }
            val buttonScale by animateFloatAsState(
                targetValue = if (dragging) 1.1f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "aiFabScale"
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                    .size(fabSize)
                    .graphicsLayer {
                        scaleX = buttonScale
                        scaleY = buttonScale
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
                    .clickable(
                        interactionSource = interaction,
                        indication = null
                    ) {
                        tap()
                        panelMode = if (hasKey) "chat" else "key"
                        panelOpen = true
                    }
                    .semantics {
                        role = Role.Button
                        contentDescription = "ИИ-помощник"
                    },
                contentAlignment = Alignment.Center
            ) {
                if (glass) {
                    GlassSurface(
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape,
                        material = NavigationGlassMaterial.RegularMedium,
                        navigationSurfaceColor = MiuixTheme.colorScheme.primary,
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                            AiEyes()
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MiuixTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                            AiEyes()
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = panelOpen,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.96f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(tween(140))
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
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun AiEyes() {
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
    Canvas(Modifier.fillMaxSize()) {
        val eyeW = size.width * 0.17f
        val eyeH = size.height * 0.36f * eyeScale.coerceAtLeast(0.06f)
        val cy = size.height * 0.5f
        val dark = Color.Black
        listOf(size.width * 0.34f, size.width * 0.66f).forEach { cx ->
            drawRoundRect(
                color = dark,
                topLeft = Offset(cx - eyeW / 2f, cy - eyeH / 2f),
                size = Size(eyeW, eyeH),
                cornerRadius = CornerRadius(eyeW / 2f, eyeW / 2f)
            )
        }
    }
}

@Composable
private fun AiFullscreen(
    state: UiState,
    vm: DiaryViewModel,
    mode: String,
    onChangeMode: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = useGlasmioGlass(LocalAppearance.current)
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
                    modifier = Modifier.fillMaxSize(),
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
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MiuixTheme.colorScheme.background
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
                    else "Ваш API · ${state.appearance.aiModel}",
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
        Button(
            onClick = {
                if (key.isBlank()) {
                    showError = true
                } else {
                    vm.setAiSettings(key, baseUrl, model)
                    onSaved()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            minHeight = 48.dp,
            colors = ButtonDefaults.buttonColorsPrimary()
        ) {
            Text(
                text = "Сохранить и начать",
                style = MiuixTheme.textStyles.button,
                color = MiuixTheme.colorScheme.onPrimary
            )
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
    val listState = rememberLazyListState()
    val messages = state.aiMessages
    val totalItems = messages.size + (if (state.aiBusy) 1 else 0) + (if (state.aiError != null) 1 else 0)
    val canSend = input.isNotBlank() && !state.aiBusy
    val glass = useGlasmioGlass(LocalAppearance.current)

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
                    Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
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
                    text = "Спросите про домашнее задание, уроки, даты или просто пообщайтесь.",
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
                        "Кратко объясни новую тему",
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
                itemsIndexed(messages) { _, msg ->
                    val user = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (user) Arrangement.End else Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 300.dp)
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
        if (messages.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                DiaryFilterChip(
                    selected = false,
                    onClick = vm::clearAiMessages,
                    label = {
                        Text("Очистить чат", style = MiuixTheme.textStyles.footnote2)
                    }
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (glass) {
                GlassSurface(
                    modifier = Modifier.weight(1f),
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
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    material = NavigationGlassMaterial.RegularMedium,
                    navigationSurfaceColor = if (canSend) MiuixTheme.colorScheme.primary else null,
                    enabled = canSend,
                    onClick = if (canSend) ({ send() }) else null,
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
                    onClick = { send() },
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
}
