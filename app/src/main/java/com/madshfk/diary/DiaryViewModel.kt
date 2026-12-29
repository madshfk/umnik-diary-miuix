package com.madshfk.diary

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.widget.Toast
import androidx.compose.ui.geometry.Rect
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.madshfk.diary.data.AiChat
import com.madshfk.diary.data.AiChatData
import com.madshfk.diary.data.AiChatStore
import com.madshfk.diary.data.ApiException
import com.madshfk.diary.data.AppInfo
import com.madshfk.diary.data.AppearanceSettings
import com.madshfk.diary.data.AuthExpiredException
import com.madshfk.diary.data.BackupCodec
import com.madshfk.diary.data.DiaryRepository
import com.madshfk.diary.data.DiaryWeek
import com.madshfk.diary.data.EduPeriod
import com.madshfk.diary.data.HomeworkStatus
import com.madshfk.diary.data.HomeworkStore
import com.madshfk.diary.data.Lesson
import com.madshfk.diary.data.LocalLesson
import com.madshfk.diary.data.MarksPeriodSummary
import com.madshfk.diary.data.Participant
import com.madshfk.diary.data.SessionStore
import com.madshfk.diary.data.SettingsStore
import com.madshfk.diary.data.SubjectMarks
import com.madshfk.diary.data.dayNoteKey
import com.madshfk.diary.data.homeworkKey
import com.madshfk.diary.data.lessonNoteKey
import com.madshfk.diary.data.mondayOf
import com.madshfk.diary.data.periodKeyOf
import com.madshfk.diary.ui.cacheUpdatedText
import com.madshfk.diary.ui.launchApkInstaller
import com.madshfk.diary.widget.WidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class SearchDayResult(
    val date: LocalDate,
    val lessons: List<Lesson>,
    val dayNote: String? = null,
    val matchedDate: Boolean = false
)

data class UpdateInfo(
    val version: String,
    val notes: String,
    val apkUrl: String,
    val pageUrl: String
)

data class AiMessage(
    val role: String,
    val content: String
)

data class UiState(
    val loggedIn: Boolean = false,
    val loginBusy: Boolean = false,
    val loginError: String? = null,
    val loginMessage: String? = null,
    val participants: List<Participant> = emptyList(),
    val selectedGuid: String? = null,
    val tab: Int = 0,
    val weekStart: LocalDate = mondayOf(LocalDate.now()),
    val selectedDate: LocalDate = LocalDate.now(),
    val diary: DiaryWeek? = null,
    val diaryLoading: Boolean = false,
    val diaryError: String? = null,
    val diaryFetchedAt: Long? = null,
    val diaryOffline: Boolean = false,
    val diaryOfflineMessage: String? = null,
    val periods: List<EduPeriod> = emptyList(),
    val selectedPeriod: EduPeriod? = null,
    val marks: List<SubjectMarks> = emptyList(),
    val marksFromCache: Boolean = false,
    val marksLoading: Boolean = false,
    val marksError: String? = null,
    val marksLoadedFor: String? = null,
    val marksFetchedAt: Long? = null,
    val marksOffline: Boolean = false,
    val marksOfflineMessage: String? = null,
    val marksHistory: List<MarksPeriodSummary> = emptyList(),
    val lastNetworkError: String? = null,
    val homeworkStatuses: Map<String, String> = emptyMap(),
    val storedLessons: List<LocalLesson> = emptyList(),
    val diagnostics: String? = null,
    val diagnosticsLoading: Boolean = false,
    val appearance: AppearanceSettings = AppearanceSettings(),
    val notes: Map<String, String> = emptyMap(),
    val searchOpen: Boolean = false,
    val searchQuery: String = "",
    val searchRange: String = "month",
    val searchLoading: Boolean = false,
    val searchDone: Int = 0,
    val searchTotal: Int = 0,
    val searchError: String? = null,
    val searchResults: List<SearchDayResult> = emptyList(),
    // 1.3.0: обновления
    val updateInfo: UpdateInfo? = null,
    val showUpdateDialog: Boolean = false,
    val updateChecking: Boolean = false,
    val updateDownloading: Boolean = false,
    val updateProgress: Float = 0f,
    val updateError: String? = null,
    val downloadedApkPath: String? = null,
    // 1.3.0: ИИ-помощник
    val aiMessages: List<AiMessage> = emptyList(),
    val aiChats: List<AiChat> = emptyList(),
    val aiActiveChatId: String? = null,
    val aiMemory: List<String> = emptyList(),
    val aiBusy: Boolean = false,
    val aiError: String? = null,
    // Диалог подтверждения необратимого действия, запрошенного ИИ.
    val aiConfirmTitle: String? = null,
    val aiConfirmText: String? = null,
    val aiPendingAction: String? = null,
    // 1.3.0: открытие заметки дня из дока
    val noteRequestId: Int = 0,
    val noteRequestAnchor: Rect? = null
) {
    val currentParticipant: Participant?
        get() = participants.firstOrNull { it.guid == selectedGuid }
}

class DiaryViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = DiaryRepository(app)
    private val store = SessionStore(app)
    private val settingsStore = SettingsStore(app)
    private val homeworkStore = HomeworkStore(app)
    private val aiChatStore = AiChatStore(app)
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    private val clockFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private var searchJob: Job? = null
    private var aiJob: Job? = null

    private fun errorWithTime(message: String): String =
        "${LocalTime.now().format(clockFormatter)} · $message"

    init {
        val cookie = store.cookie
        val participants = store.loadParticipants()
        val guid = store.selectedGuid ?: participants.firstOrNull()?.guid
        val appearance = settingsStore.load()
        val aiData = aiChatStore.load()
        val aiMemory = aiChatStore.loadMemory()
        val aiActiveId = aiData.activeId
        val aiHistory = aiData.chats.firstOrNull { it.id == aiActiveId }?.messages ?: emptyList()
        if (!cookie.isNullOrBlank() && guid != null && participants.isNotEmpty()) {
            homeworkStore.activeGuid = guid
            _state.value = UiState(
                loggedIn = true,
                participants = participants,
                selectedGuid = guid,
                appearance = appearance,
                homeworkStatuses = homeworkStore.loadStatuses(guid),
                storedLessons = homeworkStore.loadLessons(guid),
                marksHistory = homeworkStore.loadMarksHistory(guid),
                notes = homeworkStore.loadNotes(guid),
                aiMessages = aiHistory,
                aiChats = aiData.chats,
                aiActiveChatId = aiActiveId,
                aiMemory = aiMemory
            )
            loadDiary()
        } else {
            _state.value = UiState(
                appearance = appearance,
                aiMessages = aiHistory,
                aiChats = aiData.chats,
                aiActiveChatId = aiActiveId,
                aiMemory = aiMemory
            )
        }
        // Тихая проверка обновлений при запуске.
        viewModelScope.launch {
            delay(1800)
            checkForUpdate(silent = true)
        }
    }

    fun loginWithCookie(cookie: String) {
        if (_state.value.loginBusy) return
        _state.update { it.copy(loginBusy = true, loginError = null, loginMessage = null) }
        viewModelScope.launch {
            try {
                val participants = withContext(Dispatchers.IO) { repo.fetchParticipants(cookie) }
                val selected = participants.first().guid
                store.cookie = cookie
                store.saveParticipants(participants)
                store.selectedGuid = selected
                homeworkStore.activeGuid = selected
                _state.update {
                    it.copy(
                        loggedIn = true,
                        loginBusy = false,
                        loginError = null,
                        loginMessage = null,
                        participants = participants,
                        selectedGuid = selected,
                        tab = 0,
                        weekStart = mondayOf(LocalDate.now()),
                        selectedDate = LocalDate.now(),
                        diary = null,
                        diaryLoading = false,
                        diaryError = null,
                        diaryFetchedAt = null,
                        diaryOffline = false,
                        diaryOfflineMessage = null,
                        periods = emptyList(),
                        selectedPeriod = null,
                        marks = emptyList(),
                        marksFromCache = false,
                        marksLoading = false,
                        marksError = null,
                        marksLoadedFor = null,
                        marksFetchedAt = null,
                        marksOffline = false,
                        marksOfflineMessage = null,
                        lastNetworkError = null,
                        homeworkStatuses = homeworkStore.loadStatuses(selected),
                        storedLessons = homeworkStore.loadLessons(selected),
                        marksHistory = homeworkStore.loadMarksHistory(selected),
                        notes = homeworkStore.loadNotes(selected),
                        diagnostics = null,
                        diagnosticsLoading = false
                    )
                }
                syncBackground(getApplication<Application>())
                loadDiary()
            } catch (e: AuthExpiredException) {
                _state.update {
                    it.copy(
                        loginBusy = false,
                        loginError = "Вход не завершён. Войдите в аккаунт и дождитесь возврата на сайт дневника."
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(loginBusy = false, loginError = e.message ?: "Не удалось войти")
                }
            }
        }
    }

    fun clearLoginError() {
        _state.update { it.copy(loginError = null) }
    }

    private fun loadDiary() {
        val s = _state.value
        val cookie = store.cookie ?: return
        val guid = s.selectedGuid ?: return
        val week = s.weekStart
        _state.update { it.copy(diaryLoading = true, diaryError = null) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { repo.fetchDiary(cookie, guid, week) }
                val stored = withContext(Dispatchers.IO) {
                    if (result.days.isNotEmpty()) {
                        homeworkStore.saveWeekLessons(guid, week, result.days)
                    }
                    homeworkStore.loadLessons(guid)
                }
                val accepted = _state.value.selectedGuid == guid && _state.value.weekStart == week
                if (accepted) {
                    _state.update { st ->
                        if (st.selectedGuid != guid || st.weekStart != week) return@update st
                        val selectable = selectablePeriods(result.periods).ifEmpty { result.periods }
                        val current = chooseCurrentPeriod(selectable)
                        val keepPeriod = st.selectedPeriod?.takeIf { p ->
                            selectable.any {
                                it.name == p.name && it.dateBegin == p.dateBegin && it.dateEnd == p.dateEnd
                            }
                        }
                        val chosenPeriod = keepPeriod ?: current
                        st.copy(
                            diary = result,
                            diaryLoading = false,
                            diaryError = null,
                            diaryFetchedAt = result.fetchedAt,
                            diaryOffline = result.offline,
                            diaryOfflineMessage = result.offlineMessage,
                            storedLessons = stored,
                            periods = selectable,
                            selectedPeriod = chosenPeriod,
                            marksLoadedFor = if (chosenPeriod != st.selectedPeriod) null else st.marksLoadedFor
                        )
                    }
                }
                syncBackground(getApplication<Application>())
                val st = _state.value
                if (st.tab == 1 && st.marksLoadedFor != periodKey(st.selectedPeriod)) loadMarks()
            } catch (e: AuthExpiredException) {
                sessionExpired()
            } catch (e: Exception) {
                val message = e.message ?: "Ошибка загрузки"
                _state.update { st ->
                    if (st.selectedGuid != guid || st.weekStart != week) return@update st
                    st.copy(
                        diaryLoading = false,
                        diaryError = message,
                        lastNetworkError = errorWithTime(message)
                    )
                }
            }
        }
    }

    private fun selectablePeriods(all: List<EduPeriod>): List<EduPeriod> {
        val sub = all.filter { it.parentGuid.isNotEmpty() }
        val base = sub.ifEmpty { all }
        return base.distinctBy { Triple(it.name, it.dateBegin, it.dateEnd) }
    }

    private fun chooseCurrentPeriod(periods: List<EduPeriod>): EduPeriod? {
        if (periods.isEmpty()) return null
        val today = LocalDate.now()
        periods.firstOrNull { p ->
            val b = p.beginDate()
            val e = p.endDate()
            b != null && e != null && !today.isBefore(b) && !today.isAfter(e)
        }?.let { return it }
        return periods
            .filter { p -> p.beginDate()?.let { !it.isAfter(today) } == true }
            .maxByOrNull { it.beginDate() ?: LocalDate.MIN }
            ?: periods.first()
    }

    private fun periodKey(p: EduPeriod?): String? = periodKeyOf(p)

    fun prevWeek() = shiftWeek(-7)

    fun nextWeek() = shiftWeek(7)

    fun prevDay() = selectDate(_state.value.selectedDate.minusDays(1))

    fun nextDay() = selectDate(_state.value.selectedDate.plusDays(1))

    private fun shiftWeek(delta: Long) {
        _state.update { st ->
            val newStart = st.weekStart.plusDays(delta)
            val target = st.selectedDate.plusDays(delta)
            val newSelected = target.coerceIn(newStart, newStart.plusDays(6))
            st.copy(
                weekStart = newStart,
                selectedDate = newSelected,
                diary = null,
                diaryError = null,
                diaryLoading = true,
                diaryFetchedAt = null,
                diaryOffline = false,
                diaryOfflineMessage = null
            )
        }
        loadDiary()
    }

    fun goToday() {
        val today = LocalDate.now()
        val monday = mondayOf(today)
        val st = _state.value
        if (st.weekStart == monday && st.diary != null) {
            _state.update { it.copy(selectedDate = today) }
            return
        }
        _state.update {
            it.copy(
                weekStart = monday,
                selectedDate = today,
                diary = null,
                diaryError = null,
                diaryLoading = true,
                diaryFetchedAt = null,
                diaryOffline = false,
                diaryOfflineMessage = null
            )
        }
        loadDiary()
    }

    fun selectDate(date: LocalDate) {
        val mon = mondayOf(date)
        if (mon == _state.value.weekStart) {
            _state.update { it.copy(selectedDate = date) }
        } else {
            _state.update {
                it.copy(
                    weekStart = mon,
                    selectedDate = date,
                    diary = null,
                    diaryError = null,
                    diaryLoading = true,
                    diaryFetchedAt = null,
                    diaryOffline = false,
                    diaryOfflineMessage = null
                )
            }
            loadDiary()
        }
    }

    fun selectTab(index: Int) {
        _state.update { it.copy(tab = index) }
        if (index == 1) {
            val st = _state.value
            if (st.selectedPeriod != null && st.marksLoadedFor != periodKey(st.selectedPeriod)) {
                loadMarks()
            }
        }
    }

    fun selectPeriod(period: EduPeriod) {
        if (periodKey(period) == periodKey(_state.value.selectedPeriod)) return
        _state.update {
            it.copy(
                selectedPeriod = period,
                marks = emptyList(),
                marksFromCache = false,
                marksError = null,
                marksLoadedFor = null,
                marksFetchedAt = null,
                marksOffline = false,
                marksOfflineMessage = null
            )
        }
        loadMarks()
    }

    fun loadMarks() {
        val s = _state.value
        val cookie = store.cookie ?: return
        val guid = s.selectedGuid ?: return
        val period = s.selectedPeriod ?: return
        val key = periodKey(period) ?: return
        _state.update { it.copy(marksLoading = true, marksError = null) }
        viewModelScope.launch {
            try {
                val res = withContext(Dispatchers.IO) { repo.fetchMarks(cookie, guid, period) }
                val history = withContext(Dispatchers.IO) {
                    if (res.subjects.isNotEmpty()) {
                        homeworkStore.saveMarksPeriod(
                            guid = guid,
                            period = period,
                            subjects = res.subjects,
                            updatedAt = res.fetchedAt ?: System.currentTimeMillis()
                        )
                    }
                    homeworkStore.loadMarksHistory(guid)
                }
                val accepted = periodKey(_state.value.selectedPeriod) == key && _state.value.selectedGuid == guid
                if (accepted) {
                    _state.update { st ->
                        if (periodKey(st.selectedPeriod) != key || st.selectedGuid != guid) {
                            return@update st
                        }
                        st.copy(
                            marks = res.subjects,
                            marksFromCache = res.fromCache,
                            marksLoading = false,
                            marksLoadedFor = key,
                            marksError = null,
                            marksFetchedAt = res.fetchedAt,
                            marksOffline = res.offline,
                            marksOfflineMessage = res.offlineMessage,
                            marksHistory = history
                        )
                    }
                }
                syncBackground(getApplication<Application>())
            } catch (e: AuthExpiredException) {
                sessionExpired()
            } catch (e: Exception) {
                val message = e.message ?: "Ошибка загрузки оценок"
                _state.update { st ->
                    if (periodKey(st.selectedPeriod) != key || st.selectedGuid != guid) {
                        return@update st
                    }
                    st.copy(
                        marksLoading = false,
                        marksError = message,
                        lastNetworkError = errorWithTime(message)
                    )
                }
            }
        }
    }

    fun selectParticipant(guid: String) {
        if (guid == _state.value.selectedGuid) return
        store.selectedGuid = guid
        homeworkStore.activeGuid = guid
        _state.update {
            it.copy(
                selectedGuid = guid,
                tab = 0,
                diary = null,
                diaryError = null,
                diaryLoading = true,
                diaryFetchedAt = null,
                diaryOffline = false,
                diaryOfflineMessage = null,
                periods = emptyList(),
                selectedPeriod = null,
                marks = emptyList(),
                marksFromCache = false,
                marksError = null,
                marksLoadedFor = null,
                marksFetchedAt = null,
                marksOffline = false,
                marksOfflineMessage = null,
                homeworkStatuses = homeworkStore.loadStatuses(guid),
                storedLessons = homeworkStore.loadLessons(guid),
                marksHistory = homeworkStore.loadMarksHistory(guid),
                notes = homeworkStore.loadNotes(guid),
                searchResults = emptyList(),
                searchOpen = false
            )
        }
        syncBackground(getApplication<Application>())
        loadDiary()
    }

    fun refresh() {
        loadDiary()
        val st = _state.value
        if (st.tab == 1 && st.selectedPeriod != null) loadMarks()
    }

    fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        val next = transform(_state.value.appearance)
        settingsStore.save(next)
        _state.update { it.copy(appearance = next) }
    }

    fun setPalette(id: String) = updateAppearance { it.copy(palette = id) }

    fun setWallpaper(id: String) = updateAppearance { it.copy(wallpaper = id) }

    fun setBlurStrength(value: Float) = updateAppearance { it.copy(blurStrength = value.coerceIn(0f, 1f)) }

    fun setBlurTop(enabled: Boolean) = updateAppearance { it.copy(blurTop = enabled) }

    fun setBlurBottom(enabled: Boolean) = updateAppearance { it.copy(blurBottom = enabled) }

    fun setCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching { saveCustomWallpaperFile(uri) }.getOrDefault(false)
            }
            if (saved) {
                updateAppearance {
                    it.copy(
                        wallpaper = "custom",
                        customWallpaperVersion = System.currentTimeMillis()
                    )
                }
            } else {
                Toast.makeText(
                    getApplication(),
                    "Не удалось загрузить фото",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun saveCustomWallpaperFile(uri: Uri): Boolean {
        val app = getApplication<Application>()
        val bitmap = decodeWallpaper(app, uri) ?: return false
        val dir = File(app.filesDir, "wallpapers").apply { mkdirs() }
        val out = File(dir, "custom_wallpaper.jpg")
        val ok = FileOutputStream(out).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        bitmap.recycle()
        return ok && out.exists() && out.length() > 0L
    }

    private fun decodeWallpaper(app: Application, uri: Uri): Bitmap? {
        val maxDim = 1600
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(app.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val largest = maxOf(w, h)
                    if (largest > maxDim) {
                        val scale = maxDim.toFloat() / largest
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                app.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                var sample = 1
                while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                app.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    fun setQuickMode(enabled: Boolean) = updateAppearance { it.copy(quickMode = enabled) }

    fun setCompactMode(enabled: Boolean) = updateAppearance { it.copy(compactMode = enabled) }

    fun setAccent(id: String) = updateAppearance { it.copy(accent = id) }

    fun setCustomAccent(color: Int) = updateAppearance {
        it.copy(accent = "custom", customAccent = color)
    }

    fun setThemeMode(mode: String) = updateAppearance { it.copy(themeMode = mode) }

    fun setHeaderScale(value: Float) = updateAppearance {
        it.copy(headerScale = value.coerceIn(0.2f, 1.4f))
    }

    fun setHeaderScrim(value: Float) = updateAppearance {
        it.copy(headerScrim = value.coerceIn(0f, 1f))
    }

    // ---- 1.3.0: оформление, док, размытие карточек, ИИ ----

    fun setDesignMode(mode: String) = updateAppearance {
        it.copy(designMode = if (mode == "glasmio") "glasmio" else "miuix")
    }

    fun setDockItems(items: List<String>) {
        val cleaned = LinkedHashSet<String>()
        items.forEach { id ->
            if (id in com.madshfk.diary.data.dockItemIds && cleaned.size < 4) cleaned.add(id)
        }
        val value = if (cleaned.isEmpty()) com.madshfk.diary.data.DEFAULT_DOCK_ITEMS
        else cleaned.joinToString(",")
        updateAppearance { it.copy(dockItems = value) }
    }

    fun setCardBlurEnabled(enabled: Boolean) = updateAppearance { it.copy(cardBlurEnabled = enabled) }

    fun setGlasmioDockTransparency(value: Float) = updateAppearance {
        it.copy(glasmioDockTransparency = value.coerceIn(0f, 1f))
    }

    fun setGlasmioDockBlur(value: Float) = updateAppearance {
        it.copy(glasmioDockBlur = value.coerceIn(0f, 1f))
    }

    fun setAiEnabled(enabled: Boolean) = updateAppearance { it.copy(aiEnabled = enabled) }

    fun setAiFabPosition(x: Float, y: Float) = updateAppearance {
        it.copy(
            aiFabX = x.coerceIn(0f, 1f),
            aiFabY = y.coerceIn(0f, 1f)
        )
    }

    fun setAiSquint(enabled: Boolean) = updateAppearance { it.copy(aiSquint = enabled) }

    fun setAiThinking(level: String) = updateAppearance {
        it.copy(aiThinking = normalizeThinkingLevel(level))
    }

    fun setAiSettings(apiKey: String, baseUrl: String, model: String) = updateAppearance {
        it.copy(
            aiApiKey = apiKey.trim(),
            aiBaseUrl = baseUrl.trim().ifBlank { "https://api.openai.com/v1" },
            aiModel = model.trim().ifBlank { "gpt-4o-mini" }
        )
    }

    private fun aiChatTitle(messages: List<AiMessage>): String {
        val line = messages.firstOrNull { it.role == "user" }?.content
            ?.trim()
            ?.lineSequence()
            ?.firstOrNull { it.isNotBlank() }
            ?.trim()
            .orEmpty()
        return line.take(AiChatStore.MAX_TITLE_CHARS).ifBlank { "Новый чат" }
    }

    private fun updateAiMessages(transform: (List<AiMessage>) -> List<AiMessage>) {
        val s = _state.value
        val next = transform(s.aiMessages).takeLast(AiChatStore.MAX_STORED_MESSAGES)
        var activeId = s.aiActiveChatId
        val chats = s.aiChats.toMutableList()
        if (next.isEmpty()) {
            if (activeId != null) chats.removeAll { it.id == activeId }
            activeId = null
        } else {
            val index = chats.indexOfFirst { it.id == activeId }
            val existing = chats.getOrNull(index)
            val chatId = activeId ?: UUID.randomUUID().toString()
            val updated = AiChat(
                id = chatId,
                title = existing?.title?.takeIf { it.isNotBlank() } ?: aiChatTitle(next),
                updatedAt = System.currentTimeMillis(),
                messages = next
            )
            if (index >= 0) chats[index] = updated else chats.add(0, updated)
            activeId = chatId
        }
        val sorted = chats
            .filter { it.messages.isNotEmpty() }
            .sortedByDescending { it.updatedAt }
            .take(AiChatStore.MAX_STORED_CHATS)
        val finalActive = activeId?.takeIf { id -> sorted.any { it.id == id } }
        aiChatStore.save(AiChatData(finalActive, sorted))
        _state.update {
            it.copy(
                aiMessages = if (finalActive == null) emptyList() else next,
                aiChats = sorted,
                aiActiveChatId = finalActive
            )
        }
    }

    private fun appendAiMessage(chatId: String?, message: AiMessage) {
        val s = _state.value
        if (chatId == null) return
        val index = s.aiChats.indexOfFirst { it.id == chatId }
        if (index < 0) return
        val messages = (s.aiChats[index].messages + message).takeLast(AiChatStore.MAX_STORED_MESSAGES)
        val updated = s.aiChats[index].copy(
            messages = messages,
            updatedAt = System.currentTimeMillis(),
            title = s.aiChats[index].title.ifBlank { aiChatTitle(messages) }
        )
        val chats = s.aiChats.toMutableList().apply { set(index, updated) }
            .sortedByDescending { it.updatedAt }
            .take(AiChatStore.MAX_STORED_CHATS)
        aiChatStore.save(AiChatData(s.aiActiveChatId?.takeIf { id -> chats.any { it.id == id } } ?: chats.firstOrNull()?.id, chats))
        _state.update {
            it.copy(
                aiChats = chats,
                aiMessages = if (it.aiActiveChatId == chatId) messages else it.aiMessages
            )
        }
    }

    fun deleteAiMessage(index: Int) {
        val current = _state.value.aiMessages
        if (index !in current.indices) return
        updateAiMessages { list -> list.filterIndexed { i, _ -> i != index } }
    }

    fun newAiChat() {
        if (_state.value.aiBusy) return
        aiChatStore.save(AiChatData(null, _state.value.aiChats))
        _state.update {
            it.copy(
                aiActiveChatId = null,
                aiMessages = emptyList(),
                aiError = null,
                aiConfirmTitle = null,
                aiConfirmText = null,
                aiPendingAction = null
            )
        }
    }

    fun selectAiChat(id: String) {
        if (_state.value.aiBusy) return
        val chat = _state.value.aiChats.firstOrNull { it.id == id } ?: return
        aiChatStore.save(AiChatData(id, _state.value.aiChats))
        _state.update {
            it.copy(
                aiActiveChatId = id,
                aiMessages = chat.messages.takeLast(AiChatStore.MAX_STORED_MESSAGES),
                aiError = null,
                aiConfirmTitle = null,
                aiConfirmText = null,
                aiPendingAction = null
            )
        }
    }

    fun deleteAiChat(id: String) {
        if (_state.value.aiBusy) return
        val s = _state.value
        val remaining = s.aiChats.filterNot { it.id == id }
        val wasActive = s.aiActiveChatId == id
        val nextActive = if (wasActive) remaining.firstOrNull()?.id else s.aiActiveChatId
        aiChatStore.save(AiChatData(nextActive, remaining))
        val activeMessages = remaining.firstOrNull { it.id == nextActive }?.messages ?: emptyList()
        _state.update {
            it.copy(
                aiChats = remaining,
                aiActiveChatId = nextActive,
                aiMessages = if (wasActive) activeMessages else it.aiMessages,
                aiError = if (wasActive) null else it.aiError
            )
        }
    }

    fun clearAiMessages() {
        aiJob?.cancel()
        aiJob = null
        aiChatStore.save(AiChatData(null, emptyList()))
        _state.update {
            it.copy(
                aiMessages = emptyList(),
                aiChats = emptyList(),
                aiActiveChatId = null,
                aiBusy = false,
                aiError = null,
                aiConfirmTitle = null,
                aiConfirmText = null,
                aiPendingAction = null
            )
        }
    }

    /** Запрос очистки всей истории чатов — с диалогом подтверждения. */
    fun requestClearAiHistory() {
        _state.update {
            it.copy(
                aiConfirmTitle = "Очистить историю чатов?",
                aiConfirmText = "Все чаты и переписка с ИИ-помощником будут удалены без возможности восстановления.",
                aiPendingAction = "{\"name\":\"clear_ai_history\",\"args\":{}}"
            )
        }
    }

    fun requestClearAiMemory() {
        _state.update {
            it.copy(
                aiConfirmTitle = "Очистить память ИИ?",
                aiConfirmText = "Сохранённые факты о вас и ваших предпочтениях будут удалены без возможности восстановления.",
                aiPendingAction = "{\"name\":\"clear_ai_memory\",\"args\":{}}"
            )
        }
    }

    fun addAiMemory(raw: String): String {
        val text = raw.replace(Regex("\\s+"), " ").trim().take(AiChatStore.MAX_MEMORY_CHARS)
        if (text.isEmpty()) return "Не указан факт"
        val current = _state.value.aiMemory
        if (current.any { it.equals(text, ignoreCase = true) }) return "Это уже есть в памяти"
        val next = (current + text).takeLast(AiChatStore.MAX_MEMORY_ITEMS)
        aiChatStore.saveMemory(next)
        _state.update { it.copy(aiMemory = next) }
        return "✓ Запомнил: $text"
    }

    fun clearAiMemory() {
        aiChatStore.saveMemory(emptyList())
        _state.update { it.copy(aiMemory = emptyList()) }
    }

    fun cancelAiAction() {
        _state.update { it.copy(aiConfirmTitle = null, aiConfirmText = null, aiPendingAction = null) }
    }

    fun confirmAiAction() {
        val raw = _state.value.aiPendingAction ?: return
        _state.update { it.copy(aiConfirmTitle = null, aiConfirmText = null, aiPendingAction = null) }
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val call = AiActionCall(obj.optString("name"), obj.optJSONObject("args") ?: JSONObject())
        val result = when (call.name) {
            "clear_ai_history" -> {
                clearAiMessages()
                "История чатов очищена"
            }
            "clear_ai_memory" -> {
                clearAiMemory()
                "Память ИИ очищена"
            }
            "logout" -> {
                logout()
                "Вы вышли из дневника"
            }
            "reset_appearance" -> {
                resetAdvancedAppearance()
                "Расширенные настройки сброшены"
            }
            else -> "Действие не выполнено"
        }
        Toast.makeText(getApplication(), result, Toast.LENGTH_SHORT).show()
    }

    private fun normalizeAiUrl(base: String): String {
        var url = base.trim().trimEnd('/')
        if (url.isEmpty()) url = "https://api.openai.com/v1"
        if (url.endsWith("/chat/completions")) return url
        return if (url.endsWith("/v1")) "$url/chat/completions" else "$url/v1/chat/completions"
    }

    private fun aiContext(): String {
        val s = _state.value
        val today = LocalDate.now()
        val sb = StringBuilder()
        val p = s.currentParticipant
        sb.appendLine("Сегодня: $today (${shortDayName(today)}), время ${LocalTime.now().format(clockFormatter)}.")
        if (p != null) sb.appendLine("Ученик: ${p.name}, класс ${p.grade}.")
        val lessons = s.diary?.days?.get(today)?.takeIf { s.diary?.days?.containsKey(today) == true }
        if (!lessons.isNullOrEmpty()) {
            sb.appendLine("Уроки сегодня:")
            lessons.forEach { l ->
                val hw = l.homework?.takeIf { it.isNotBlank() }?.let { " ДЗ: $it" } ?: ""
                val mark = l.marks.takeIf { it.isNotEmpty() }?.let { " Оценки: ${it.joinToString(",")}" } ?: ""
                sb.appendLine("- ${l.number ?: ""} ${l.subject} (${l.timeBegin ?: ""}-${l.timeEnd ?: ""})$hw$mark")
            }
        } else {
            sb.appendLine("Уроков на сегодня в кэше нет.")
        }
        val note = s.notes[dayNoteKey(today)]
        if (!note.isNullOrBlank()) sb.appendLine("Заметка дня: $note")
        val overdue = s.storedLessons.filter { item ->
            val hw = item.homework
            hw != null && hw.isNotBlank() && item.date.isBefore(today) &&
                (s.homeworkStatuses[homeworkKey(s.selectedGuid, item.date, item.number, item.subject)]
                    ?: HomeworkStatus.TODO) != HomeworkStatus.DONE
        }.take(8)
        if (overdue.isNotEmpty()) {
            sb.appendLine("Невыполненные задания на прошлые даты:")
            overdue.forEach { sb.appendLine("- ${it.date} ${it.subject}: ${it.homework}") }
        }
        return sb.toString()
    }

    private fun shortDayName(date: LocalDate): String = when (date.dayOfWeek) {
        java.time.DayOfWeek.MONDAY -> "понедельник"
        java.time.DayOfWeek.TUESDAY -> "вторник"
        java.time.DayOfWeek.WEDNESDAY -> "среда"
        java.time.DayOfWeek.THURSDAY -> "четверг"
        java.time.DayOfWeek.FRIDAY -> "пятница"
        java.time.DayOfWeek.SATURDAY -> "суббота"
        java.time.DayOfWeek.SUNDAY -> "воскресенье"
    }

    private fun onOffLabel(value: Boolean): String = if (value) "вкл" else "выкл"

    private fun aiSystemPrompt(): String {
        val s = _state.value
        val a = s.appearance
        val tabName = when (s.tab) {
            0 -> "Дневник"
            1 -> "Оценки"
            2 -> "Профиль"
            else -> "Настройки"
        }
        val sb = StringBuilder()
        sb.appendLine("Ты — встроенный ИИ-помощник и инструктор Android-дневника ученика «weer diary». Отвечай кратко, по-русски и по делу.")
        sb.appendLine("Ты умеешь управлять приложением: открывать экраны и менять настройки. Если просят что-то сделать в приложении — выполни это действием, а не только словами. Если спрашивают, где что находится, — называй точные экраны и разделы.")
        sb.appendLine()
        sb.appendLine("Устройство приложения:")
        sb.appendLine("- Нижний док (до 4 иконок): вкладки «Дневник», «Оценки», «Профиль», «Настройки», а также «Поиск» и «Заметка дня».")
        sb.appendLine("- «Дневник»: расписание по дням и неделям, оценки за день, домашка (отметки «выполнено»/«делаю»), заметка дня, поиск по датам и предметам, свёрнутая панель шапки.")
        sb.appendLine("- «Оценки»: сводка оценок по предметам и учебным периодам.")
        sb.appendLine("- «Профиль»: ученик и класс, смена профиля, диагностика, выход из аккаунта.")
        sb.appendLine("- «Настройки»: Оформление (палитра, обои, тема, дизайн Miuix/Glasmio, размытие, карточки, док), Учёба и отклик (сокращённые уроки, вибрация), ИИ-помощник (ключ, адрес API, модель, история чатов, память), Уведомления и напоминания, Резервная копия (экспорт/импорт), Обновления, Расширенные настройки.")
        sb.appendLine("- Плавающая кнопка ИИ перетаскивается пальцем; долгое нажатие жмурит её и делает почти прозрачной, повторное — возвращает. В чате есть новый чат, история чатов с удалением и очисткой, выбор уровня мышления, удаление сообщений и очистка памяти ИИ.")
        sb.appendLine()
        sb.appendLine("Как выполнять действия: добавь в самый конец ответа блок строго такого вида (тег actions, внутри JSON-массив):")
        sb.appendLine("```actions")
        sb.appendLine("[{\"name\":\"open_tab\",\"args\":{\"tab\":\"settings\"}}]")
        sb.appendLine("```")
        sb.appendLine("Обычный текст пиши до блока. В одном блоке можно до 4 действий. Не выдумывай действий, которых нет в списке. Не пиши, что действие выполнено, если не добавил его в блок.")
        sb.appendLine("Действия с пометкой «ТРЕБУЕТ ПОДТВЕРЖДЕНИЯ» (очистка истории чатов, очистка памяти ИИ, выход из аккаунта, сброс оформления) выполняются только после диалога подтверждения — предупреди пользователя. Остальные действия выполняются сразу; экран откроется, когда пользователь закроет чат.")
        sb.appendLine("Безопасность: API-ключ, адрес и модель API, пароль и сессия дневника — секреты. Ты их не видишь, не показываешь и не меняешь. Если просят изменить или назвать ключ/пароль — вежливо откажи и подскажи сделать это вручную (ключ, адрес и модель: Настройки → ИИ-помощник или форма «Ключ» в чате; вход в дневник — на экране входа). Никогда не выводи секреты в переписку.")
        sb.appendLine()
        sb.appendLine("Долговременная память о пользователе:")
        sb.appendLine("Используй сохранённые факты, не выдумывай их. Если пользователь сообщает важный устойчивый факт о себе или предпочтениях, сохрани его действием remember_memory с кратким текстом. Никогда не сохраняй в память секреты, пароли, API-ключи и другую чувствительную информацию.")
        if (s.aiMemory.isEmpty()) {
            sb.appendLine("- Пока память пуста.")
        } else {
            s.aiMemory.forEach { sb.appendLine("- $it") }
        }
        sb.appendLine()
        sb.appendLine(AiAgent.toolDocs)
        sb.appendLine()
        sb.appendLine("Текущее состояние приложения:")
        sb.appendLine("- Открыт экран: «$tabName»; выбранная дата: ${s.selectedDate}.")
        sb.appendLine("- Дизайн: ${if (a.designMode == "glasmio") "Glasmio" else "Miuix"}; тема: ${a.themeMode}; палитра: ${a.palette}; акцент: ${a.accent}; обои: ${a.wallpaper}.")
        sb.appendLine("- Шапка: ${(a.headerScale * 100).roundToInt()}%; плотность карточек: ${a.cardDensity}; компактный режим: ${onOffLabel(a.compactMode)}; быстрый режим: ${onOffLabel(a.quickMode)}.")
        sb.appendLine("- Масштаб интерфейса: ${a.uiScale}; шрифт: ${a.fontScale}; размытие: ${a.blurStrength}; затемнение шапки: ${a.headerScrim}; скругление карточек: ${a.cardCorner}.")
        sb.appendLine("- Стеклянные карточки: ${onOffLabel(a.cardBlurEnabled)}; подписи дока: ${onOffLabel(a.dockLabels)}; анимации: ${onOffLabel(a.animations)}; состав дока: ${a.dockItems}.")
        sb.appendLine("- Вибрация: ${onOffLabel(a.hapticsEnabled)} (сила ${a.hapticStrength}); сокращённые уроки: ${onOffLabel(a.shortenedLessons)}; напоминания: ${onOffLabel(a.remindersEnabled)}.")
        sb.appendLine("- ИИ-помощник включён: ${onOffLabel(a.aiEnabled)}; уровень мышления: ${thinkingLevelTitle(a.aiThinking)}.")
        sb.appendLine()
        sb.appendLine("Данные дневника (только для справки, без секретов):")
        sb.append(aiContext())
        return sb.toString()
    }

    private fun handleAiAnswer(answer: String, chatId: String?) {
        val (visible, calls) = AiAgent.extractActions(answer)
        val notes = ArrayList<String>()
        var confirmTitle: String? = null
        var confirmText: String? = null
        var pendingRaw: String? = null
        calls.take(4).forEach { call ->
            val confirm = AiAgent.confirmInfo(call)
            if (confirm != null) {
                if (pendingRaw == null) {
                    pendingRaw = JSONObject().put("name", call.name).put("args", call.args).toString()
                    confirmTitle = confirm.first
                    confirmText = confirm.second
                }
            } else {
                notes.add(runAiAction(call))
            }
        }
        val text = buildString {
            if (visible.isNotBlank()) append(visible.trim())
            if (notes.isNotEmpty()) {
                if (isNotEmpty()) append("\n\n")
                append(notes.joinToString("\n"))
            }
            if (pendingRaw != null) {
                if (isNotEmpty()) append("\n\n")
                append("Подтвердите действие в диалоге.")
            }
            if (isEmpty()) append("Готово.")
        }
        appendAiMessage(chatId, AiMessage("assistant", text.take(AiChatStore.MAX_MESSAGE_CHARS)))
        _state.update {
            it.copy(
                aiBusy = false,
                aiError = null,
                aiConfirmTitle = confirmTitle ?: it.aiConfirmTitle,
                aiConfirmText = confirmText ?: it.aiConfirmText,
                aiPendingAction = pendingRaw ?: it.aiPendingAction
            )
        }
    }

    private fun runAiAction(call: AiActionCall): String {
        return try {
            when (call.name) {
                "open_tab" -> {
                    val tab = call.str("tab")?.lowercase(Locale.ROOT) ?: "diary"
                    val index = when (tab) {
                        "diary", "дневник", "0" -> 0
                        "marks", "оценки", "1" -> 1
                        "profile", "профиль", "2" -> 2
                        "settings", "настройки", "3" -> 3
                        else -> -1
                    }
                    if (index < 0) return "Не удалось открыть экран: $tab"
                    if (_state.value.searchOpen) closeSearch()
                    selectTab(index)
                    val name = when (index) {
                        0 -> "Дневник"
                        1 -> "Оценки"
                        2 -> "Профиль"
                        else -> "Настройки"
                    }
                    "✓ Открыл экран «$name»"
                }
                "go_today" -> {
                    selectTab(0)
                    goToday()
                    "✓ Открыл сегодняшний день"
                }
                "select_date" -> {
                    val rawDate = call.str("date") ?: return "Не указана дата"
                    val date = runCatching { LocalDate.parse(rawDate) }.getOrNull()
                        ?: return "Неверный формат даты: $rawDate"
                    selectTab(0)
                    selectDate(date)
                    "✓ Открыл дату $date"
                }
                "set_theme_mode" -> {
                    val mode = call.str("mode")?.lowercase(Locale.ROOT)
                    if (mode !in setOf("system", "light", "dark", "oled")) return "Неизвестная тема: $mode"
                    setThemeMode(mode!!)
                    "✓ Тема оформления изменена"
                }
                "set_palette" -> {
                    val id = call.str("palette")?.lowercase(Locale.ROOT)
                    if (id !in setOf("dynamic", "blue", "violet", "green", "orange", "rose", "mono")) {
                        return "Неизвестная палитра: $id"
                    }
                    setPalette(id!!)
                    "✓ Палитра изменена"
                }
                "set_accent" -> {
                    val id = call.str("accent")?.lowercase(Locale.ROOT)
                    if (id !in setOf("auto", "blue", "violet", "green", "orange", "rose", "teal")) {
                        return "Неизвестный акцент: $id"
                    }
                    setAccent(id!!)
                    "✓ Акцентный цвет изменён"
                }
                "set_wallpaper" -> {
                    val id = call.str("wallpaper")?.lowercase(Locale.ROOT)
                    if (id !in setOf("default", "aurora", "sunset", "ocean", "forest", "lavender", "graphite")) {
                        return "Неизвестные обои: $id"
                    }
                    setWallpaper(id!!)
                    "✓ Обои изменены"
                }
                "set_design_mode" -> {
                    val mode = call.str("mode")?.lowercase(Locale.ROOT)
                    if (mode !in setOf("miuix", "glasmio")) return "Неизвестный дизайн: $mode"
                    setDesignMode(mode!!)
                    "✓ Дизайн переключён"
                }
                "set_header_size" -> {
                    val size = call.str("size")?.lowercase(Locale.ROOT)
                    val scale = when (size) {
                        "small" -> 0.86f
                        "normal" -> 1f
                        "large" -> 1.2f
                        null -> call.floatOrNull() ?: call.floatOrNull("size")
                        else -> size.toFloatOrNull()
                    } ?: return "Неизвестный размер шапки: ${size ?: call.floatOrNull()}"
                    setHeaderScale(scale)
                    "✓ Размер шапки изменён"
                }
                "set_card_density" -> {
                    val density = call.str("density")?.lowercase(Locale.ROOT)
                    if (density !in setOf("compact", "normal", "spacious")) return "Неизвестная плотность карточек: $density"
                    setCardDensity(density!!)
                    "✓ Плотность карточек изменена"
                }
                "set_ui_scale" -> {
                    val v = call.floatOrNull() ?: return "Не указан масштаб"
                    setUiScale(v)
                    "✓ Масштаб интерфейса изменён"
                }
                "set_font_scale" -> {
                    val v = call.floatOrNull() ?: return "Не указан размер шрифта"
                    setFontScale(v)
                    "✓ Размер шрифта изменён"
                }
                "set_blur_strength" -> {
                    val v = call.floatOrNull() ?: return "Не указана сила размытия"
                    setBlurStrength(v)
                    "✓ Сила размытия изменена"
                }
                "set_header_scrim" -> {
                    val v = call.floatOrNull() ?: return "Не указано затемнение шапки"
                    setHeaderScrim(v)
                    "✓ Затемнение шапки изменено"
                }
                "set_card_corner" -> {
                    val v = call.floatOrNull() ?: return "Не указано скругление карточек"
                    setCardCorner(v)
                    "✓ Скругление карточек изменено"
                }
                "set_compact_mode" -> {
                    val enabled = call.boolOrNull() ?: return "Не указано значение"
                    setCompactMode(enabled)
                    "✓ Компактный режим: ${onOffLabel(enabled)}"
                }
                "set_quick_mode" -> {
                    val enabled = call.boolOrNull() ?: return "Не указано значение"
                    setQuickMode(enabled)
                    "✓ Быстрый режим: ${onOffLabel(enabled)}"
                }
                "set_animations" -> {
                    val enabled = call.boolOrNull() ?: return "Не указано значение"
                    setAnimations(enabled)
                    "✓ Анимации: ${onOffLabel(enabled)}"
                }
                "set_haptics" -> {
                    val enabled = call.boolOrNull() ?: return "Не указано значение"
                    setHapticsEnabled(enabled)
                    "✓ Вибрация: ${onOffLabel(enabled)}"
                }
                "set_dock_labels" -> {
                    val enabled = call.boolOrNull() ?: return "Не указано значение"
                    setDockLabels(enabled)
                    "✓ Подписи дока: ${onOffLabel(enabled)}"
                }
                "set_shortened_lessons" -> {
                    val enabled = call.boolOrNull() ?: return "Не указано значение"
                    setShortenedLessons(enabled)
                    "✓ Сокращённые уроки: ${onOffLabel(enabled)}"
                }
                "set_reminders" -> {
                    val enabled = call.boolOrNull() ?: return "Не указано значение"
                    setRemindersEnabled(enabled)
                    "✓ Напоминания: ${onOffLabel(enabled)}"
                }
                "set_card_blur" -> {
                    val enabled = call.boolOrNull() ?: return "Не указано значение"
                    setCardBlurEnabled(enabled)
                    "✓ Стеклянные карточки: ${onOffLabel(enabled)}"
                }
                "set_dock_items" -> {
                    val items = call.strList("items")
                    if (items.isEmpty()) return "Не указан состав дока"
                    setDockItems(items)
                    "✓ Состав дока изменён"
                }
                "set_ai_enabled" -> {
                    val enabled = call.boolOrNull() ?: return "Не указано значение"
                    setAiEnabled(enabled)
                    "✓ ИИ-помощник: ${onOffLabel(enabled)}"
                }
                "set_ai_thinking" -> {
                    val level = normalizeThinkingLevel(call.str("level"))
                    setAiThinking(level)
                    "✓ Уровень мышления: ${thinkingLevelTitle(level)}"
                }
                "remember_memory" -> {
                    val text = call.str("text") ?: call.str("fact") ?: call.str("value")
                        ?: return "Не указан факт для памяти"
                    addAiMemory(text)
                }
                "reset_appearance", "clear_ai_history", "clear_ai_memory", "logout" ->
                    "Это действие требует подтверждения"
                else -> "Неизвестное действие: ${call.name}"
            }
        } catch (e: Exception) {
            "Не удалось выполнить ${call.name}: ${e.message ?: "ошибка"}"
        }
    }

    fun sendAiMessage(raw: String) {
        val text = raw.trim()
        if (text.isEmpty() || _state.value.aiBusy) return
        val settings = _state.value.appearance
        val key = settings.aiApiKey.trim()
        if (key.isEmpty()) {
            _state.update { it.copy(aiError = "Сначала укажите API-ключ") }
            return
        }
        val userMsg = AiMessage("user", text.take(AiChatStore.MAX_MESSAGE_CHARS))
        updateAiMessages { it + userMsg }
        val chatId = _state.value.aiActiveChatId
        _state.update { it.copy(aiBusy = true, aiError = null) }
        val history = _state.value.aiMessages.takeLast(AiChatStore.MAX_CONTEXT_MESSAGES)
        val url = normalizeAiUrl(settings.aiBaseUrl)
        val model = settings.aiModel.trim().ifBlank { "gpt-4o-mini" }
        val thinking = normalizeThinkingLevel(settings.aiThinking)
        aiJob = viewModelScope.launch {
            try {
                val answer = withContext(Dispatchers.IO) {
                    val system = aiSystemPrompt()
                    val messages = JSONArray()
                    messages.put(JSONObject().put("role", "system").put("content", system))
                    history.forEach { m ->
                        messages.put(JSONObject().put("role", m.role).put("content", m.content))
                    }
                    val body = JSONObject()
                        .put("model", model)
                        .put("messages", messages)
                        .put("temperature", 0.5)
                        .put("reasoning_effort", thinking)
                    val client = OkHttpClient.Builder()
                        .connectTimeout(25, TimeUnit.SECONDS)
                        .readTimeout(90, TimeUnit.SECONDS)
                        .writeTimeout(30, TimeUnit.SECONDS)
                        .build()
                    fun post(payload: JSONObject): Pair<Int, String> {
                        val request = Request.Builder()
                            .url(url)
                            .header("Authorization", "Bearer $key")
                            .header("Accept", "application/json")
                            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                            .build()
                        client.newCall(request).execute().use { response ->
                            return response.code to response.body?.string().orEmpty()
                        }
                    }
                    var payload = body
                    var result = post(payload)
                    var attempts = 0
                    // Некоторые модели/провайдеры не принимают reasoning_effort или temperature —
                    // повторяем запрос без неподдерживаемого параметра.
                    while (result.first == 400 && attempts < 2) {
                        val lower = result.second.lowercase(Locale.ROOT)
                        var changed = false
                        if (payload.has("reasoning_effort") &&
                            (lower.contains("reasoning_effort") || lower.contains("reasoning effort"))
                        ) {
                            payload.remove("reasoning_effort")
                            changed = true
                        }
                        if (payload.has("temperature") && lower.contains("temperature")) {
                            payload.remove("temperature")
                            changed = true
                        }
                        if (!changed) break
                        attempts++
                        result = post(payload)
                    }
                    val code = result.first
                    val rawBody = result.second
                    if (code !in 200..299) {
                        val detail = runCatching {
                            JSONObject(rawBody).optJSONObject("error")?.optString("message")
                        }.getOrNull()
                        throw IllegalStateException(
                            "Ошибка API $code" + (detail?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: "")
                        )
                    }
                    val json = JSONObject(rawBody)
                    val content = json.optJSONArray("choices")?.optJSONObject(0)
                        ?.optJSONObject("message")?.optString("content")
                        ?.takeIf { it.isNotBlank() }
                    content ?: throw IllegalStateException("Пустой ответ модели")
                }
                handleAiAnswer(answer, chatId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        aiBusy = false,
                        aiError = e.message ?: "Не удалось получить ответ"
                    )
                }
            }
        }
    }

    fun requestDayNote(anchor: Rect? = null) {
        _state.update {
            it.copy(noteRequestId = it.noteRequestId + 1, noteRequestAnchor = anchor)
        }
    }

    fun openTodayNote() {
        goToday()
        selectTab(0)
        requestDayNote()
    }

    // ---- 1.3.0: автообновление ----

    fun checkForUpdate(silent: Boolean = false) {
        if (_state.value.updateChecking) return
        _state.update { it.copy(updateChecking = true, updateError = null) }
        viewModelScope.launch {
            try {
                val info = withContext(Dispatchers.IO) {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(15, TimeUnit.SECONDS)
                        .readTimeout(25, TimeUnit.SECONDS)
                        .build()
                    val request = Request.Builder()
                        .url("https://api.github.com/repos/madshfk/umnik-diary-miuix/releases/latest")
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "weer-diary")
                        .build()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) throw IllegalStateException("GitHub API ${response.code}")
                        val json = JSONObject(response.body?.string().orEmpty())
                        val tag = json.optString("tag_name").trim().removePrefix("v")
                        val notes = json.optString("body").trim()
                        val pageUrl = json.optString("html_url")
                        var apkUrl = ""
                        val assets = json.optJSONArray("assets")
                        if (assets != null) {
                            for (i in 0 until assets.length()) {
                                val a = assets.optJSONObject(i) ?: continue
                                val name = a.optString("name")
                                if (name == "umnik-diary-miuix.apk" || (apkUrl.isEmpty() && name.endsWith(".apk"))) {
                                    apkUrl = a.optString("browser_download_url")
                                }
                            }
                        }
                        UpdateInfo(tag, notes, apkUrl, pageUrl)
                    }
                }
                val newer = compareVersions(info.version, AppInfo.VERSION) > 0 && info.apkUrl.isNotBlank()
                _state.update {
                    it.copy(
                        updateChecking = false,
                        updateInfo = if (newer) info else it.updateInfo,
                        showUpdateDialog = if (newer) true else it.showUpdateDialog
                    )
                }
                if (!newer && !silent) {
                    Toast.makeText(
                        getApplication(),
                        "У вас последняя версия ${AppInfo.VERSION}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(updateChecking = false, updateError = e.message) }
                if (!silent) {
                    Toast.makeText(
                        getApplication(),
                        "Не удалось проверить обновления: ${e.message ?: "ошибка сети"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun compareVersions(a: String, b: String): Int {
        val pa = a.split('.').map { it.toIntOrNull() ?: 0 }
        val pb = b.split('.').map { it.toIntOrNull() ?: 0 }
        val n = maxOf(pa.size, pb.size)
        for (i in 0 until n) {
            val d = (pa.getOrElse(i) { 0 }).compareTo(pb.getOrElse(i) { 0 })
            if (d != 0) return d
        }
        return 0
    }

    fun downloadAndInstallUpdate() {
        val info = _state.value.updateInfo ?: return
        if (_state.value.updateDownloading) return
        val apkUrl = info.apkUrl.ifBlank { info.pageUrl }
        _state.update {
            it.copy(
                updateDownloading = true,
                updateProgress = 0f,
                updateError = null
            )
        }
        viewModelScope.launch {
            try {
                val path = withContext(Dispatchers.IO) {
                    val app = getApplication<Application>()
                    val dir = File(app.cacheDir, "update").apply { mkdirs() }
                    val out = File(dir, "umnik-diary-miuix-${info.version}.apk")
                    val client = OkHttpClient.Builder()
                        .connectTimeout(20, TimeUnit.SECONDS)
                        .readTimeout(120, TimeUnit.SECONDS)
                        .build()
                    val request = Request.Builder().url(apkUrl).build()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
                        val body = response.body ?: throw IllegalStateException("Пустой ответ")
                        val total = body.contentLength()
                        body.byteStream().use { input ->
                            FileOutputStream(out).use { fos ->
                                val buf = ByteArray(64 * 1024)
                                var done = 0L
                                while (true) {
                                    val read = input.read(buf)
                                    if (read <= 0) break
                                    fos.write(buf, 0, read)
                                    done += read
                                    if (total > 0) {
                                        val progress = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                        _state.update { it.copy(updateProgress = progress) }
                                    }
                                }
                            }
                        }
                    }
                    if (!out.exists() || out.length() < 1000L) throw IllegalStateException("Файл не скачался")
                    out.absolutePath
                }
                _state.update {
                    it.copy(
                        updateDownloading = false,
                        updateProgress = 1f,
                        downloadedApkPath = path
                    )
                }
                launchApkInstaller(getApplication(), path)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        updateDownloading = false,
                        updateError = e.message ?: "Не удалось скачать обновление"
                    )
                }
            }
        }
    }

    fun installDownloadedUpdate() {
        val path = _state.value.downloadedApkPath ?: return
        launchApkInstaller(getApplication(), path)
    }

    fun dismissUpdate() {
        _state.update { it.copy(showUpdateDialog = false) }
    }

    fun setBlurTopHeight(value: Float) = updateAppearance {
        it.copy(blurTopHeight = value.coerceIn(0f, 40f))
    }

    fun setBlurBottomHeight(value: Float) = updateAppearance {
        it.copy(blurBottomHeight = value.coerceIn(4f, 40f))
    }

    fun setCardCorner(value: Float) = updateAppearance {
        it.copy(cardCorner = value.coerceIn(8f, 36f))
    }

    fun setCardSpacing(value: Float) = updateAppearance {
        it.copy(cardSpacing = value.coerceIn(0.6f, 1.8f))
    }

    fun setCardOpacity(value: Float) = updateAppearance {
        it.copy(cardOpacity = value.coerceIn(0.55f, 1f))
    }

    fun setDockLabels(enabled: Boolean) = updateAppearance { it.copy(dockLabels = enabled) }

    fun setAnimations(enabled: Boolean) = updateAppearance { it.copy(animations = enabled) }

    fun resetAdvancedAppearance() = updateAppearance {
        it.copy(
            themeMode = "system",
            headerScale = 1f,
            headerScrim = 0.82f,
            blurTopHeight = 16f,
            blurBottomHeight = 10f,
            cardCorner = 22f,
            cardSpacing = 1f,
            cardOpacity = 1f,
            dockLabels = true,
            animations = true,
            uiScale = 1f,
            shortenedLessons = false,
            hapticsEnabled = true,
            hapticStrength = 0.5f,
            cardBlurEnabled = false,
            glasmioDockTransparency = 0.5f,
            glasmioDockBlur = 0.25f
        )
    }

    fun setUiScale(value: Float) = updateAppearance {
        it.copy(uiScale = value.coerceIn(0.75f, 1.4f))
    }

    fun setShortenedLessons(enabled: Boolean) {
        updateAppearance { it.copy(shortenedLessons = enabled) }
        syncBackground(getApplication<Application>())
    }

    fun setHapticsEnabled(enabled: Boolean) = updateAppearance { it.copy(hapticsEnabled = enabled) }

    fun setHapticStrength(value: Float) = updateAppearance {
        it.copy(hapticStrength = value.coerceIn(0f, 1f))
    }

    // ---- Notes ----

    fun setNote(key: String, text: String) {
        val guid = _state.value.selectedGuid ?: return
        val updated = _state.value.notes.toMutableMap()
        // Keep the raw text (including spaces while typing), drop only empty notes.
        if (text.isBlank()) updated.remove(key) else updated[key] = text
        homeworkStore.saveNotes(guid, updated)
        _state.update { st -> if (st.selectedGuid == guid) st.copy(notes = updated) else st }
    }

    // ---- Backup ----

    fun exportBackupText(): String = BackupCodec.export(getApplication())

    fun importBackupText(text: String): Boolean {
        val ok = BackupCodec.import(getApplication(), text)
        if (!ok) return false
        val appearance = settingsStore.load()
        val guid = _state.value.selectedGuid
        val notes = if (guid != null) homeworkStore.loadNotes(guid) else emptyMap()
        val statuses = if (guid != null) homeworkStore.loadStatuses(guid) else emptyMap()
        val stored = if (guid != null) homeworkStore.loadLessons(guid) else emptyList()
        val history = if (guid != null) homeworkStore.loadMarksHistory(guid) else emptyList()
        _state.update {
            it.copy(
                appearance = appearance,
                notes = notes,
                homeworkStatuses = statuses,
                storedLessons = stored,
                marksHistory = history
            )
        }
        syncBackground(getApplication<Application>())
        return true
    }

    // ---- Search ----

    fun openSearch() = _state.update { it.copy(searchOpen = true) }

    fun closeSearch() {
        searchJob?.cancel()
        _state.update { it.copy(searchOpen = false, searchLoading = false) }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun setSearchRange(range: String) {
        if (_state.value.searchRange == range) return
        _state.update { it.copy(searchRange = range) }
    }

    fun runSearch() {
        val s = _state.value
        val q = s.searchQuery.trim()
        val guid = s.selectedGuid
        val cookie = store.cookie
        searchJob?.cancel()
        if (q.isEmpty() || guid == null) {
            _state.update {
                it.copy(
                    searchLoading = false,
                    searchResults = emptyList(),
                    searchDone = 0,
                    searchTotal = 0,
                    searchError = null
                )
            }
            return
        }
        val today = LocalDate.now()
        val exactDate = parseSearchDate(q, today)
        val rangeStart: LocalDate
        val rangeEnd: LocalDate
        val weeks: List<LocalDate>
        if (exactDate != null) {
            rangeStart = exactDate
            rangeEnd = exactDate
            weeks = listOf(mondayOf(exactDate))
        } else {
            when (s.searchRange) {
                "week" -> {
                    rangeStart = s.weekStart
                    rangeEnd = s.weekStart.plusDays(6)
                }
                "all" -> {
                    rangeEnd = s.weekStart.plusDays(6)
                    val sept = LocalDate.of(today.year, 9, 1)
                    val yearStart = if (today.isBefore(sept)) LocalDate.of(today.year - 1, 9, 1) else sept
                    rangeStart = minOf(yearStart, rangeEnd.minusWeeks(12))
                }
                else -> {
                    val base = s.selectedDate
                    rangeStart = base.withDayOfMonth(1)
                    rangeEnd = base.withDayOfMonth(base.lengthOfMonth())
                }
            }
            val first = mondayOf(rangeStart)
            val last = mondayOf(rangeEnd)
            val list = ArrayList<LocalDate>()
            var w = last
            while (!w.isBefore(first)) {
                list.add(w)
                w = w.minusWeeks(1)
            }
            weeks = list
        }
        _state.update {
            it.copy(
                searchLoading = true,
                searchError = null,
                searchResults = emptyList(),
                searchDone = 0,
                searchTotal = weeks.size
            )
        }
        searchJob = viewModelScope.launch {
            try {
                val weekResults = withContext(Dispatchers.IO) {
                    val sem = Semaphore(4)
                    weeks.map { week ->
                        async {
                            sem.withPermit {
                                val loaded = runCatching {
                                    val cached = repo.readCachedWeek(guid, week)
                                    if (cached != null && cached.days.isNotEmpty()) cached
                                    else if (!cookie.isNullOrBlank()) {
                                        runCatching { repo.fetchDiary(cookie, guid, week) }.getOrNull() ?: cached
                                    } else cached
                                }.getOrNull()
                                _state.update { st ->
                                    st.copy(searchDone = (st.searchDone + 1).coerceAtMost(st.searchTotal))
                                }
                                week to (loaded?.days ?: emptyMap())
                            }
                        }
                    }.awaitAll()
                }
                if (_state.value.searchQuery.trim() != q) return@launch
                val notes = _state.value.notes
                val needle = q.lowercase(Locale.ROOT)
                val results = mutableListOf<SearchDayResult>()
                for ((week, days) in weekResults) {
                    if (exactDate != null) {
                        if (mondayOf(exactDate) == week) {
                            val lessons = days[exactDate].orEmpty()
                            val note = notes[dayNoteKey(exactDate)]
                            if (lessons.isNotEmpty() || !note.isNullOrBlank()) {
                                results.add(
                                    SearchDayResult(
                                        date = exactDate,
                                        lessons = lessons,
                                        dayNote = note,
                                        matchedDate = true
                                    )
                                )
                            }
                        }
                    } else {
                        val from = maxOf(week, rangeStart)
                        val to = minOf(week.plusDays(6), rangeEnd)
                        var d = from
                        while (!d.isAfter(to)) {
                            val lessons = days[d].orEmpty()
                            val dayNote = notes[dayNoteKey(d)]
                            val matched = lessons.filter { l ->
                                val note = notes[lessonNoteKey(d, l.number, l.subject)]
                                    ?.lowercase(Locale.ROOT).orEmpty()
                                l.subject.lowercase(Locale.ROOT).contains(needle) ||
                                    l.homework?.lowercase(Locale.ROOT)?.contains(needle) == true ||
                                    l.topic?.lowercase(Locale.ROOT)?.contains(needle) == true ||
                                    l.teacher?.lowercase(Locale.ROOT)?.contains(needle) == true ||
                                    note.contains(needle)
                            }
                            if (matched.isNotEmpty()) {
                                results.add(SearchDayResult(d, matched, dayNote, false))
                            } else if (dayNote?.lowercase(Locale.ROOT)?.contains(needle) == true) {
                                results.add(SearchDayResult(d, lessons, dayNote, false))
                            }
                            d = d.plusDays(1)
                        }
                    }
                }
                results.sortWith(compareByDescending<SearchDayResult> { it.date })
                _state.update {
                    it.copy(searchLoading = false, searchResults = results, searchDone = it.searchTotal)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        searchLoading = false,
                        searchError = e.message ?: "Ошибка поиска"
                    )
                }
            }
        }
    }

    private fun parseSearchDate(raw: String, today: LocalDate): LocalDate? {
        val q = raw.trim().lowercase(Locale.ROOT)
            .replace(",", " ")
            .replace(Regex("\\s+"), " ")
        val num = Regex("""^(\d{1,2})[./-](\d{1,2})(?:[./-](\d{2,4}))?$""").find(q)
        if (num != null) {
            val d = num.groupValues[1].toIntOrNull() ?: return null
            val m = num.groupValues[2].toIntOrNull() ?: return null
            val yRaw = num.groupValues[3]
            val y = if (yRaw.isNotBlank()) {
                val v = yRaw.toIntOrNull() ?: return null
                if (v < 100) 2000 + v else v
            } else null
            return buildSearchDate(y, m, d, today)
        }
        val w = Regex("""^(\d{1,2})\s+([а-яё]+)(?:\s+(\d{4}))?$""").find(q)
        if (w != null) {
            val d = w.groupValues[1].toIntOrNull() ?: return null
            val m = monthFromWord(w.groupValues[2]) ?: return null
            val y = w.groupValues[3].toIntOrNull()
            return buildSearchDate(y, m, d, today)
        }
        return null
    }

    private fun buildSearchDate(year: Int?, month: Int, day: Int, today: LocalDate): LocalDate? {
        if (month !in 1..12 || day !in 1..31) return null
        return try {
            if (year != null) {
                LocalDate.of(year, month, day)
            } else {
                var d = LocalDate.of(today.year, month, day)
                if (d.isAfter(today.plusDays(31))) d = d.minusYears(1)
                d
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun monthFromWord(word: String): Int? {
        val w = word.take(4)
        return when {
            w.startsWith("янв") -> 1
            w.startsWith("фев") -> 2
            w.startsWith("мар") -> 3
            w.startsWith("апр") -> 4
            word.startsWith("ма") -> 5
            w.startsWith("июн") -> 6
            w.startsWith("июл") -> 7
            w.startsWith("авг") -> 8
            w.startsWith("сен") -> 9
            w.startsWith("окт") -> 10
            w.startsWith("ноя") -> 11
            w.startsWith("дек") -> 12
            else -> null
        }
    }

    fun setFontScale(value: Float) = updateAppearance { it.copy(fontScale = value.coerceIn(0.8f, 1.4f)) }

    fun setCardDensity(id: String) = updateAppearance { it.copy(cardDensity = id) }

    fun setRemindersEnabled(enabled: Boolean) {
        updateAppearance { it.copy(remindersEnabled = enabled) }
        runCatching { ReminderScheduler.update(getApplication<Application>()) }
    }

    // ---- Local homework statuses ----

    fun setHomeworkDone(date: LocalDate, lesson: Lesson, done: Boolean) =
        setHomeworkDone(date, lesson.number, lesson.subject, done)

    fun setHomeworkDone(date: LocalDate, number: Int?, subject: String, done: Boolean) {
        val status = if (done) HomeworkStatus.DONE else HomeworkStatus.TODO
        applyHomeworkStatus(date, number, subject, status)
    }

    fun toggleHomeworkDone(date: LocalDate, lesson: Lesson) {
        val guid = _state.value.selectedGuid ?: return
        val key = homeworkKey(guid, date, lesson)
        val current = _state.value.homeworkStatuses[key] ?: HomeworkStatus.TODO
        setHomeworkDone(date, lesson, current != HomeworkStatus.DONE)
    }

    fun toggleHomeworkDoing(date: LocalDate, lesson: Lesson) =
        toggleHomeworkDoing(date, lesson.number, lesson.subject)

    fun toggleHomeworkDoing(date: LocalDate, number: Int?, subject: String) {
        val guid = _state.value.selectedGuid ?: return
        val key = homeworkKey(guid, date, number, subject)
        val current = _state.value.homeworkStatuses[key] ?: HomeworkStatus.TODO
        val next = if (current == HomeworkStatus.DOING) HomeworkStatus.TODO else HomeworkStatus.DOING
        applyHomeworkStatus(date, number, subject, next)
    }

    private fun applyHomeworkStatus(date: LocalDate, number: Int?, subject: String, status: String) {
        val guid = _state.value.selectedGuid ?: return
        val key = homeworkKey(guid, date, number, subject)
        val updated = _state.value.homeworkStatuses.toMutableMap()
        if (status == HomeworkStatus.TODO) updated.remove(key) else updated[key] = status
        homeworkStore.saveStatuses(guid, updated)
        _state.update {
            if (it.selectedGuid == guid) it.copy(homeworkStatuses = updated) else it
        }
        syncBackground(getApplication<Application>())
    }

    private fun syncBackground(app: Application) {
        runCatching { ReminderScheduler.update(app) }
        runCatching { WidgetUpdater.updateAll(app) }
    }

    fun loadDiagnostics() {
        val s = _state.value
        _state.update { it.copy(diagnosticsLoading = true) }
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    repo.collectDiagnostics(s.selectedGuid, s.weekStart, s.selectedDate)
                }.getOrElse { "Не удалось собрать диагностику: ${it.message}" }
            }
            _state.update { it.copy(diagnostics = text, diagnosticsLoading = false) }
        }
    }

    fun buildBriefDiagnostics(): String {
        val s = _state.value
        val p = s.currentParticipant
        val diaryState = when {
            s.diary != null -> {
                val source = if (s.diaryOffline || s.diary?.fromCache == true) "из кэша" else "с сервера"
                "$source · ${cacheUpdatedText(s.diaryFetchedAt)}"
            }
            s.diaryLoading -> "загрузка"
            else -> "нет данных"
        }
        val marksState = when {
            s.marks.isNotEmpty() -> {
                val source = if (s.marksOffline || s.marksFromCache) "из кэша" else "с сервера"
                "$source · ${cacheUpdatedText(s.marksFetchedAt)}"
            }
            s.marksLoading -> "загрузка"
            else -> "нет данных"
        }
        return buildString {
            appendLine("weer diary ${AppInfo.VERSION}")
            appendLine("Ученик: ${p?.name?.takeIf { it.isNotBlank() } ?: "—"}${p?.grade?.takeIf { it.isNotBlank() }?.let { ", $it класс" } ?: ""}")
            appendLine("Дневник: $diaryState")
            appendLine("Оценки: период ${s.selectedPeriod?.name ?: "—"} · $marksState")
            appendLine("Кэш уроков: ${s.storedLessons.size} · отмечено ДЗ: ${s.homeworkStatuses.size}")
            appendLine("Напоминания: ${if (s.appearance.remindersEnabled) "вкл" else "выкл"}")
            appendLine("Последняя ошибка сети: ${s.lastNetworkError ?: "нет"}")
            s.diaryOfflineMessage?.takeIf { it.isNotBlank() }?.let { appendLine("Офлайн (дневник): $it") }
            s.marksOfflineMessage?.takeIf { it.isNotBlank() }?.let { appendLine("Офлайн (оценки): $it") }
        }.trim()
    }

    fun clearDiagnostics() {
        _state.update { it.copy(diagnostics = null) }
    }

    private fun sessionExpired() {
        logout("Сессия истекла. Войдите снова.")
    }

    fun logout(message: String? = null) {
        val appearance = _state.value.appearance
        store.clear()
        homeworkStore.activeGuid = null
        viewModelScope.launch {
            runCatching {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
            }
            _state.value = UiState(
                loggedIn = false,
                loginMessage = message,
                appearance = appearance,
                aiMessages = _state.value.aiMessages
            )
            syncBackground(getApplication<Application>())
        }
    }
}
