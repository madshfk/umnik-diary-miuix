package com.madshfk.diary

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.madshfk.diary.data.ApiException
import com.madshfk.diary.data.AppInfo
import com.madshfk.diary.data.AppearanceSettings
import com.madshfk.diary.data.AuthExpiredException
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
import com.madshfk.diary.data.homeworkKey
import com.madshfk.diary.data.mondayOf
import com.madshfk.diary.data.periodKeyOf
import com.madshfk.diary.ui.cacheUpdatedText
import com.madshfk.diary.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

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
    val appearance: AppearanceSettings = AppearanceSettings()
) {
    val currentParticipant: Participant?
        get() = participants.firstOrNull { it.guid == selectedGuid }
}

class DiaryViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = DiaryRepository(app)
    private val store = SessionStore(app)
    private val settingsStore = SettingsStore(app)
    private val homeworkStore = HomeworkStore(app)
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    private val clockFormatter = DateTimeFormatter.ofPattern("HH:mm")

    private fun errorWithTime(message: String): String =
        "${LocalTime.now().format(clockFormatter)} · $message"

    init {
        val cookie = store.cookie
        val participants = store.loadParticipants()
        val guid = store.selectedGuid ?: participants.firstOrNull()?.guid
        val appearance = settingsStore.load()
        if (!cookie.isNullOrBlank() && guid != null && participants.isNotEmpty()) {
            homeworkStore.activeGuid = guid
            _state.value = UiState(
                loggedIn = true,
                participants = participants,
                selectedGuid = guid,
                appearance = appearance,
                homeworkStatuses = homeworkStore.loadStatuses(guid),
                storedLessons = homeworkStore.loadLessons(guid),
                marksHistory = homeworkStore.loadMarksHistory(guid)
            )
            loadDiary()
        } else {
            _state.value = UiState(appearance = appearance)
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
                marksHistory = homeworkStore.loadMarksHistory(guid)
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

    fun setHeaderSize(id: String) = updateAppearance { it.copy(headerSize = id) }

    fun setHeaderScrim(value: Float) = updateAppearance {
        it.copy(headerScrim = value.coerceIn(0.2f, 1f))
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
            headerSize = "normal",
            headerScrim = 0.82f,
            blurTopHeight = 16f,
            blurBottomHeight = 10f,
            cardCorner = 22f,
            cardSpacing = 1f,
            cardOpacity = 1f,
            dockLabels = true,
            animations = true
        )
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
            appendLine("Умник Дневник ${AppInfo.VERSION}")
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
                appearance = appearance
            )
            syncBackground(getApplication<Application>())
        }
    }
}
