package com.madshfk.diary.data

data class BellTime(val begin: String, val end: String)

/** Сокращённое расписание звонков (1–8 уроки). */
object ShortenedBellSchedule {
    private val times = mapOf(
        1 to BellTime("09:00", "09:30"),
        2 to BellTime("09:40", "10:10"),
        3 to BellTime("10:25", "10:55"),
        4 to BellTime("11:10", "11:40"),
        5 to BellTime("11:50", "12:20"),
        6 to BellTime("12:30", "13:00"),
        7 to BellTime("13:10", "13:40"),
        8 to BellTime("13:50", "14:20")
    )

    fun forNumber(number: Int?): BellTime? = number?.let { times[it] }
}

fun effectiveLessonTime(
    number: Int?,
    timeBegin: String?,
    timeEnd: String?,
    shortened: Boolean
): Pair<String?, String?> {
    if (shortened) {
        val bell = ShortenedBellSchedule.forNumber(number)
        if (bell != null) return bell.begin to bell.end
    }
    return timeBegin?.take(5) to timeEnd?.take(5)
}
