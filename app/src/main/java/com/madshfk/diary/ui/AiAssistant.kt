package com.madshfk.diary.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.dp
import com.madshfk.diary.DiaryViewModel
import com.madshfk.diary.UiState
import io.github.neoruaa.glasmio.glass.GlassSurface
import kotlinx.coroutines.launch

/**
 * Плавающая кнопка ИИ-помощника (цвет акцента, чёрные мигающие глазки) и выезжающая снизу панель:
 * переписка при наличии ключа или форма ввода API-ключа, если ключ не задан.
 */
@Composable
fun AiAssistantHost(
    state: UiState,
    vm: DiaryViewModel,
    modifier: Modifier = Modifier
) {
    val appearance = state.appearance
    val hasKey = appearance.aiApiKey.isNotBlank()
    var panelOpen by remember { mutableStateOf(false) }
    var panelMode by remember { mutableStateOf("chat") }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current

    fun closePanel() {
        keyboard?.hide()
        focus.clearFocus()
        panelOpen = false
    }

    BackHandler(enabled = panelOpen) { closePanel() }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = panelOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.38f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { closePanel() }
            )
        }

        AnimatedVisibility(
            visible = panelOpen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding(),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            AiPanel(
                state = state,
                vm = vm,
                panelMode = panelMode,
                onChangeMode = { mode ->
                    keyboard?.hide()
                    focus.clearFocus()
                    panelMode = mode
                },
                onClose = ::closePanel,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Плавающая кнопка над доком; пока панель открыта, она скрыта.
        if (!panelOpen) {
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val tap = rememberTapHaptic()
            val buttonScale by animateFloatAsState(
                targetValue = if (pressed) 0.9f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "aiButtonScale"
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = LocalBottomInset.current - 4.dp)
                    .size(56.dp)
                    .graphicsLayer {
                        scaleX = buttonScale
                        scaleY = buttonScale
                    }
                    .shadow(10.dp, CircleShape)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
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
                AiEyes()
            }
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
private fun AiPanel(
    state: UiState,
    vm: DiaryViewModel,
    panelMode: String,
    onChangeMode: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = state.appearance
    val glass = useGlasmioGlass(appearance)
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    // Смещение панели при свайпе вниз по ручке.
    var dragY by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { dragY = 0f }
    val closeThresholdPx = with(density) { 110.dp.toPx() }
    val dragState = rememberDraggableState { delta ->
        dragY = (dragY + delta).coerceAtLeast(0f)
    }
    val onDragStopped: (Float) -> Unit = { velocity ->
        if (dragY > closeThresholdPx || velocity > 900f) {
            keyboard?.hide()
            focus.clearFocus()
            // dragY не сбрасываем: exit-анимация стартует с текущей позиции пальца.
            onClose()
        } else {
            scope.launch {
                animate(
                    initialValue = dragY,
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { value, _ -> dragY = value }
            }
        }
    }

    val panelShape: Shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    val panelModifier = modifier
        .fillMaxWidth()
        .fillMaxHeight(0.76f)
        .graphicsLayer { translationY = dragY }
        .shadow(18.dp, panelShape)

    val panelContent: @Composable () -> Unit = {
        AiPanelBody(
            state = state,
            vm = vm,
            panelMode = panelMode,
            onChangeMode = onChangeMode,
            onClose = onClose,
            dragState = dragState,
            onDragStopped = onDragStopped,
            modifier = Modifier.fillMaxSize()
        )
    }

    if (glass) {
        GlassSurface(
            modifier = panelModifier,
            shape = panelShape,
            contentAlignment = Alignment.TopStart
        ) {
            panelContent()
        }
    } else {
        Surface(
            modifier = panelModifier,
            shape = panelShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp
        ) {
            panelContent()
        }
    }
}

@Composable
private fun AiPanelBody(
    state: UiState,
    vm: DiaryViewModel,
    panelMode: String,
    onChangeMode: (String) -> Unit,
    onClose: () -> Unit,
    dragState: androidx.compose.foundation.gestures.DraggableState,
    onDragStopped: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    Column(modifier = modifier) {
        // Зона перетаскивания: потяните вниз, чтобы закрыть панель.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity -> onDragStopped(velocity) }
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "ИИ-помощник",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (panelMode == "key") "Подключите свой API"
                    else "Ваш API · ${state.appearance.aiModel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (panelMode == "chat") {
                TextButton(onClick = {
                    keyboard?.hide()
                    focus.clearFocus()
                    onChangeMode("key")
                }) {
                    Text("Ключ")
                }
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Закрыть")
            }
        }
        if (panelMode == "key") {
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
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Помощник работает только через ваш API-ключ. Ключ не встроен в приложение и хранится только на этом устройстве.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = key,
            onValueChange = {
                key = it
                showError = false
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("API-ключ") },
            placeholder = { Text("sk-…") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(16.dp),
            isError = showError && key.isBlank()
        )
        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Адрес API") },
            placeholder = { Text("https://api.openai.com/v1") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )
        OutlinedTextField(
            value = model,
            onValueChange = { model = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Модель") },
            placeholder = { Text("gpt-4o-mini") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )
        if (showError && key.isBlank()) {
            Text(
                text = "Без ключа помощник не сможет отвечать",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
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
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Сохранить и начать")
        }
        state.aiError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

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
    LaunchedEffect(totalItems, messages.size, state.aiBusy) {
        if (totalItems > 0) {
            runCatching { listState.animateScrollToItem(totalItems - 1) }
        }
    }
    if (state.appearance.aiApiKey.isBlank()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "API-ключ не указан",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Помощник работает только через ваш ключ API.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = onNeedKey, shape = RoundedCornerShape(14.dp)) {
                Text("Ввести ключ")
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
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = "Спросите про домашнее задание, уроки, даты или просто пообщайтесь.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    if (user) RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
                                    else RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                                )
                                .background(
                                    if (user) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (user) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (state.aiBusy) {
                    item {
                        Row(horizontalArrangement = Arrangement.Start) {
                            Text(
                                text = "Думаю…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                state.aiError?.let { err ->
                    item {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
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
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = vm::clearAiMessages) {
                    Text("Очистить переписку", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Спросите что-нибудь…") },
                maxLines = 4,
                shape = RoundedCornerShape(22.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (input.isNotBlank() && !state.aiBusy) {
                            vm.sendAiMessage(input)
                            input = ""
                        }
                    }
                )
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (input.isNotBlank() && !state.aiBusy) {
                        vm.sendAiMessage(input)
                        input = ""
                    }
                },
                enabled = input.isNotBlank() && !state.aiBusy,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (input.isNotBlank() && !state.aiBusy) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
            ) {
                Icon(
                    Icons.Default.Send,
                    contentDescription = "Отправить",
                    tint = if (input.isNotBlank() && !state.aiBusy) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
