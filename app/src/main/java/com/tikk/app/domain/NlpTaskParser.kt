package com.tikk.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

enum class NlpTokenType {
    DATE,
    TIME,
    RECURRENCE,
    PRIORITY,
    TAG
}

enum class NlpRecurrenceKind {
    DAILY,
    WEEKDAYS,
    WEEKLY,
    MONTHLY,
    YEARLY
}

data class NlpRecurrenceSpec(
    val kind: NlpRecurrenceKind,
    val interval: Int = 1,
    val daysOfWeek: Set<DayOfWeek> = emptySet()
)

data class NlpTimeDefaults(
    val morningHour: Int = 9,
    val afternoonHour: Int = 14,
    val eveningHour: Int = 18,
    val nightHour: Int = 21
)

data class NlpToken(
    val id: String,
    val type: NlpTokenType,
    val startIndex: Int,
    val endIndex: Int,
    val rawMatch: String,
    val displayLabel: String
)

data class NlpParseResult(
    val rawText: String,
    val cleanTitle: String,
    val tokens: List<NlpToken>,
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val priority: Int? = null,
    val tag: String? = null,
    val recurrence: NlpRecurrenceSpec? = null
)

/**
 * Pure Kotlin offline natural-language task parser supporting English and Hinglish.
 */
object NlpTaskParser {

    private val DAY_MAP: Map<String, DayOfWeek> = mapOf(
        "mon" to DayOfWeek.MONDAY, "monday" to DayOfWeek.MONDAY, "somvar" to DayOfWeek.MONDAY, "somwar" to DayOfWeek.MONDAY,
        "tue" to DayOfWeek.TUESDAY, "tues" to DayOfWeek.TUESDAY, "tuesday" to DayOfWeek.TUESDAY, "mangalvar" to DayOfWeek.TUESDAY, "mangalwar" to DayOfWeek.TUESDAY,
        "wed" to DayOfWeek.WEDNESDAY, "wednesday" to DayOfWeek.WEDNESDAY, "budhvar" to DayOfWeek.WEDNESDAY, "budhwar" to DayOfWeek.WEDNESDAY,
        "thu" to DayOfWeek.THURSDAY, "thur" to DayOfWeek.THURSDAY, "thurs" to DayOfWeek.THURSDAY, "thursday" to DayOfWeek.THURSDAY,
        "guruvar" to DayOfWeek.THURSDAY, "guruwar" to DayOfWeek.THURSDAY, "veervar" to DayOfWeek.THURSDAY, "veerwar" to DayOfWeek.THURSDAY,
        "fri" to DayOfWeek.FRIDAY, "friday" to DayOfWeek.FRIDAY, "shukravar" to DayOfWeek.FRIDAY, "shukrawar" to DayOfWeek.FRIDAY,
        "sat" to DayOfWeek.SATURDAY, "saturday" to DayOfWeek.SATURDAY, "shanivar" to DayOfWeek.SATURDAY, "shaniwar" to DayOfWeek.SATURDAY,
        "sun" to DayOfWeek.SUNDAY, "sunday" to DayOfWeek.SUNDAY, "ravivar" to DayOfWeek.SUNDAY, "raviwar" to DayOfWeek.SUNDAY
    )

    private val MONTH_MAP: Map<String, Month> = mapOf(
        "jan" to Month.JANUARY, "january" to Month.JANUARY,
        "feb" to Month.FEBRUARY, "february" to Month.FEBRUARY,
        "mar" to Month.MARCH, "march" to Month.MARCH,
        "apr" to Month.APRIL, "april" to Month.APRIL,
        "may" to Month.MAY,
        "jun" to Month.JUNE, "june" to Month.JUNE,
        "jul" to Month.JULY, "july" to Month.JULY,
        "aug" to Month.AUGUST, "august" to Month.AUGUST,
        "sep" to Month.SEPTEMBER, "sept" to Month.SEPTEMBER, "september" to Month.SEPTEMBER,
        "oct" to Month.OCTOBER, "october" to Month.OCTOBER,
        "nov" to Month.NOVEMBER, "november" to Month.NOVEMBER,
        "dec" to Month.DECEMBER, "december" to Month.DECEMBER
    )

    private val TAG_REGEX = Regex("""(?<!\S)#([A-Za-z0-9_]{1,32})""")
    private val PRIORITY_REGEX = Regex("""(?<!\S)!(high|med|medium|low|1|2|3)\b""", RegexOption.IGNORE_CASE)
    private val REC_EVERY_DAY_REGEX = Regex("""\b(every\s+day|daily|har\s+roz|roz)\b""", RegexOption.IGNORE_CASE)
    private val REC_WEEKDAYS_REGEX = Regex("""\b(every\s+weekday|weekdays)\b""", RegexOption.IGNORE_CASE)
    private val REC_EVERY_N_REGEX = Regex("""\bevery\s+(\d{1,2})\s+(days?|weeks?|months?|years?)\b""", RegexOption.IGNORE_CASE)
    private val REC_EVERY_WEEKDAY_REGEX = Regex("""\b(?:every|har)\s+([a-zA-Z]+)\b""", RegexOption.IGNORE_CASE)
    private val REC_SIMPLE_REGEX = Regex("""\b(weekly|monthly|yearly|annually)\b""", RegexOption.IGNORE_CASE)

    private val REL_IN_TIME_REGEX = Regex("""\bin\s+(\d{1,3})\s*(hours?|hrs?|hr|minutes?|mins?|min|days?|weeks?)\b""", RegexOption.IGNORE_CASE)
    private val HINGLISH_BAJE_REGEX = Regex(
        """\b(?:(subah|dopahar|shaam|sham|raat)\s+)?(?:(saade|sade|paune|sava|sawa)\s+)?(\d{1,2})(?::(\d{2}))?\s*baje\b""",
        RegexOption.IGNORE_CASE
    )
    private val TIME_12H_REGEX = Regex("""\b(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b""", RegexOption.IGNORE_CASE)
    private val TIME_24H_REGEX = Regex("""\b(?:at\s+)?([01]?\d|2[0-3]):([0-5]\d)\b""", RegexOption.IGNORE_CASE)
    private val TIME_AT_HOUR_REGEX = Regex("""\bat\s+(\d{1,2})\b""", RegexOption.IGNORE_CASE)
    private val TIME_WORD_REGEX = Regex("""\b(morning|afternoon|evening|night|tonight|subah|dopahar|shaam|sham|raat)\b""", RegexOption.IGNORE_CASE)

    private val DATE_PHRASE_REGEX = Regex(
        """\b(day\s+after\s+tomorrow|agle\s+hafte|next\s+week|today|tomorrow|aaj|kal|parso)\b""",
        RegexOption.IGNORE_CASE
    )
    private val DATE_NEXT_WEEKDAY_REGEX = Regex("""\bnext\s+([a-zA-Z]+)\b""", RegexOption.IGNORE_CASE)
    private val DATE_DAY_MONTH_REGEX = Regex(
        """\b(?:on\s+)?(\d{1,2})(?:st|nd|rd|th)?\s+(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sep(?:t|tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\b""",
        RegexOption.IGNORE_CASE
    )
    private val DATE_MONTH_DAY_REGEX = Regex(
        """\b(?:on\s+)?(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sep(?:t|tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\s+(\d{1,2})(?:st|nd|rd|th)?\b""",
        RegexOption.IGNORE_CASE
    )
    private val DATE_ON_ORDINAL_REGEX = Regex("""\b(?:on\s+(\d{1,2})(?:st|nd|rd|th)?|(\d{1,2})(?:st|nd|rd|th))\b""", RegexOption.IGNORE_CASE)
    private val SINGLE_WEEKDAY_REGEX = Regex("""\b([a-zA-Z]+)\b""")

    fun parse(
        input: String,
        now: LocalDateTime = LocalDateTime.now(),
        timeDefaults: NlpTimeDefaults = NlpTimeDefaults(),
        ignoredTokenIds: Set<String> = emptySet()
    ): NlpParseResult {
        if (input.isBlank()) {
            return NlpParseResult(rawText = input, cleanTitle = "", tokens = emptyList())
        }

        val today = now.toLocalDate()
        val foundTokens = mutableListOf<NlpToken>()
        val occupied = mutableListOf<IntRange>()

        fun isFree(range: IntRange): Boolean = occupied.none { it.first <= range.last && range.first <= it.last }
        fun occupy(token: NlpToken) {
            if (token.id in ignoredTokenIds) return
            occupied.add(token.startIndex until token.endIndex)
            foundTokens.add(token)
        }

        var parsedPriority: Int? = null
        var parsedTag: String? = null
        var parsedRecurrence: NlpRecurrenceSpec? = null
        var parsedDate: LocalDate? = null
        var parsedTime: LocalTime? = null
        var dateExplicit = false

        // 1. Tag (#college)
        TAG_REGEX.find(input)?.let { m ->
            val range = m.range
            if (isFree(range)) {
                val tag = m.groupValues[1]
                val tok = NlpToken("tag:${m.range.first}", NlpTokenType.TAG, range.first, range.last + 1, m.value, "#$tag")
                if (tok.id !in ignoredTokenIds) {
                    parsedTag = tag
                    occupy(tok)
                }
            }
        }

        // 2. Priority (!high / !1)
        PRIORITY_REGEX.find(input)?.let { m ->
            val range = m.range
            if (isFree(range)) {
                val p = when (m.groupValues[1].lowercase()) {
                    "high", "1" -> 3
                    "med", "medium", "2" -> 2
                    else -> 1
                }
                val label = when (p) {
                    3 -> "High priority"
                    2 -> "Medium priority"
                    else -> "Low priority"
                }
                val tok = NlpToken("pri:${range.first}", NlpTokenType.PRIORITY, range.first, range.last + 1, m.value, label)
                if (tok.id !in ignoredTokenIds) {
                    parsedPriority = p
                    occupy(tok)
                }
            }
        }

        // 3. Recurrence
        run {
            REC_EVERY_DAY_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val tok = NlpToken("rec:${m.range.first}", NlpTokenType.RECURRENCE, m.range.first, m.range.last + 1, m.value, "Daily")
                    if (tok.id !in ignoredTokenIds) {
                        parsedRecurrence = NlpRecurrenceSpec(NlpRecurrenceKind.DAILY)
                        occupy(tok)
                        return@run
                    }
                }
            }
            REC_WEEKDAYS_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val tok = NlpToken("rec:${m.range.first}", NlpTokenType.RECURRENCE, m.range.first, m.range.last + 1, m.value, "Weekdays")
                    if (tok.id !in ignoredTokenIds) {
                        parsedRecurrence = NlpRecurrenceSpec(
                            NlpRecurrenceKind.WEEKDAYS,
                            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
                        )
                        occupy(tok)
                        return@run
                    }
                }
            }
            REC_EVERY_N_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val interval = m.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val unit = m.groupValues[2].lowercase()
                    val kind = when {
                        unit.startsWith("day") -> NlpRecurrenceKind.DAILY
                        unit.startsWith("week") -> NlpRecurrenceKind.WEEKLY
                        unit.startsWith("month") -> NlpRecurrenceKind.MONTHLY
                        else -> NlpRecurrenceKind.YEARLY
                    }
                    val unitLabel = when (kind) {
                        NlpRecurrenceKind.DAILY -> if (interval == 1) "day" else "days"
                        NlpRecurrenceKind.WEEKLY -> if (interval == 1) "week" else "weeks"
                        NlpRecurrenceKind.MONTHLY -> if (interval == 1) "month" else "months"
                        else -> if (interval == 1) "year" else "years"
                    }
                    val tok = NlpToken("rec:${m.range.first}", NlpTokenType.RECURRENCE, m.range.first, m.range.last + 1, m.value, "Every $interval $unitLabel")
                    if (tok.id !in ignoredTokenIds) {
                        parsedRecurrence = NlpRecurrenceSpec(kind, interval = interval)
                        occupy(tok)
                        return@run
                    }
                }
            }
            REC_EVERY_WEEKDAY_REGEX.findAll(input).forEach { m ->
                val day = DAY_MAP[m.groupValues[1].lowercase()]
                if (day != null && isFree(m.range)) {
                    val tok = NlpToken("rec:${m.range.first}", NlpTokenType.RECURRENCE, m.range.first, m.range.last + 1, m.value, "Every ${shortDay(day)}")
                    if (tok.id !in ignoredTokenIds) {
                        parsedRecurrence = NlpRecurrenceSpec(NlpRecurrenceKind.WEEKLY, daysOfWeek = setOf(day))
                        occupy(tok)
                        return@run
                    }
                }
            }
            REC_SIMPLE_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val kind = when (m.groupValues[1].lowercase()) {
                        "weekly" -> NlpRecurrenceKind.WEEKLY
                        "monthly" -> NlpRecurrenceKind.MONTHLY
                        else -> NlpRecurrenceKind.YEARLY
                    }
                    val label = kind.name.lowercase().replaceFirstChar { it.uppercase() }
                    val tok = NlpToken("rec:${m.range.first}", NlpTokenType.RECURRENCE, m.range.first, m.range.last + 1, m.value, label)
                    if (tok.id !in ignoredTokenIds) {
                        parsedRecurrence = NlpRecurrenceSpec(kind)
                        occupy(tok)
                    }
                }
            }
        }

        // 4. Relative "in X hours / minutes / days / weeks"
        REL_IN_TIME_REGEX.find(input)?.let { m ->
            if (isFree(m.range)) {
                val amount = m.groupValues[1].toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                val unit = m.groupValues[2].lowercase()
                when {
                    unit.startsWith("h") -> {
                        val target = now.plusHours(amount)
                        val tok = NlpToken("rel:${m.range.first}", NlpTokenType.TIME, m.range.first, m.range.last + 1, m.value, formatTime(target.toLocalTime()))
                        if (tok.id !in ignoredTokenIds) {
                            parsedDate = target.toLocalDate()
                            parsedTime = target.toLocalTime().withSecond(0).withNano(0)
                            dateExplicit = true
                            occupy(tok)
                        }
                    }
                    unit.startsWith("min") -> {
                        val target = now.plusMinutes(amount)
                        val tok = NlpToken("rel:${m.range.first}", NlpTokenType.TIME, m.range.first, m.range.last + 1, m.value, formatTime(target.toLocalTime()))
                        if (tok.id !in ignoredTokenIds) {
                            parsedDate = target.toLocalDate()
                            parsedTime = target.toLocalTime().withSecond(0).withNano(0)
                            dateExplicit = true
                            occupy(tok)
                        }
                    }
                    unit.startsWith("d") -> {
                        val target = today.plusDays(amount)
                        val tok = NlpToken("rel:${m.range.first}", NlpTokenType.DATE, m.range.first, m.range.last + 1, m.value, formatDate(target, today))
                        if (tok.id !in ignoredTokenIds) {
                            parsedDate = target
                            dateExplicit = true
                            occupy(tok)
                        }
                    }
                    unit.startsWith("w") -> {
                        val target = today.plusWeeks(amount)
                        val tok = NlpToken("rel:${m.range.first}", NlpTokenType.DATE, m.range.first, m.range.last + 1, m.value, formatDate(target, today))
                        if (tok.id !in ignoredTokenIds) {
                            parsedDate = target
                            dateExplicit = true
                            occupy(tok)
                        }
                    }
                }
            }
        }

        // 5. Explicit Dates
        if (parsedDate == null) {
            DATE_PHRASE_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val phrase = m.groupValues[1].lowercase().replace(Regex("""\s+"""), " ")
                    val d = when (phrase) {
                        "today", "aaj" -> today
                        "tomorrow", "kal" -> today.plusDays(1)
                        "day after tomorrow", "parso" -> today.plusDays(2)
                        "next week", "agle hafte" -> today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                        else -> today
                    }
                    val tok = NlpToken("date:${m.range.first}", NlpTokenType.DATE, m.range.first, m.range.last + 1, m.value, formatDate(d, today))
                    if (tok.id !in ignoredTokenIds) {
                        parsedDate = d
                        dateExplicit = true
                        occupy(tok)
                    }
                }
            }
        }
        if (parsedDate == null) {
            DATE_NEXT_WEEKDAY_REGEX.findAll(input).forEach { m ->
                if (parsedDate == null && isFree(m.range)) {
                    val day = DAY_MAP[m.groupValues[1].lowercase()]
                    if (day != null) {
                        val d = today.with(TemporalAdjusters.next(day))
                        val tok = NlpToken("date:${m.range.first}", NlpTokenType.DATE, m.range.first, m.range.last + 1, m.value, formatDate(d, today))
                        if (tok.id !in ignoredTokenIds) {
                            parsedDate = d
                            dateExplicit = true
                            occupy(tok)
                        }
                    }
                }
            }
        }
        if (parsedDate == null) {
            DATE_DAY_MONTH_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val dayNum = m.groupValues[1].toIntOrNull()
                    val month = MONTH_MAP[m.groupValues[2].lowercase()]
                    val d = resolveDayMonth(dayNum, month, today)
                    if (d != null) {
                        val tok = NlpToken("date:${m.range.first}", NlpTokenType.DATE, m.range.first, m.range.last + 1, m.value, formatDate(d, today))
                        if (tok.id !in ignoredTokenIds) {
                            parsedDate = d
                            dateExplicit = true
                            occupy(tok)
                        }
                    }
                }
            }
        }
        if (parsedDate == null) {
            DATE_MONTH_DAY_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val month = MONTH_MAP[m.groupValues[1].lowercase()]
                    val dayNum = m.groupValues[2].toIntOrNull()
                    val d = resolveDayMonth(dayNum, month, today)
                    if (d != null) {
                        val tok = NlpToken("date:${m.range.first}", NlpTokenType.DATE, m.range.first, m.range.last + 1, m.value, formatDate(d, today))
                        if (tok.id !in ignoredTokenIds) {
                            parsedDate = d
                            dateExplicit = true
                            occupy(tok)
                        }
                    }
                }
            }
        }
        if (parsedDate == null) {
            DATE_ON_ORDINAL_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val dayNum = (m.groupValues[1].ifBlank { m.groupValues[2] }).toIntOrNull()
                    val d = resolveDayOfMonth(dayNum, today)
                    if (d != null) {
                        val tok = NlpToken("date:${m.range.first}", NlpTokenType.DATE, m.range.first, m.range.last + 1, m.value, formatDate(d, today))
                        if (tok.id !in ignoredTokenIds) {
                            parsedDate = d
                            dateExplicit = true
                            occupy(tok)
                        }
                    }
                }
            }
        }
        if (parsedDate == null) {
            SINGLE_WEEKDAY_REGEX.findAll(input).forEach { m ->
                if (parsedDate == null && isFree(m.range)) {
                    val day = DAY_MAP[m.groupValues[1].lowercase()]
                    if (day != null) {
                        val d = today.with(TemporalAdjusters.nextOrSame(day))
                        val tok = NlpToken("date:${m.range.first}", NlpTokenType.DATE, m.range.first, m.range.last + 1, m.value, formatDate(d, today))
                        if (tok.id !in ignoredTokenIds) {
                            parsedDate = d
                            dateExplicit = true
                            occupy(tok)
                        }
                    }
                }
            }
        }

        // 6. Explicit Times (Hinglish baje -> 12h -> 24h -> at N -> time-of-day words)
        if (parsedTime == null) {
            HINGLISH_BAJE_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val period = m.groupValues[1].lowercase()
                    val modifier = m.groupValues[2].lowercase()
                    var hour = m.groupValues[3].toIntOrNull() ?: -1
                    var minute = m.groupValues[4].toIntOrNull() ?: 0
                    if (hour in 1..23) {
                        when (modifier) {
                            "saade", "sade" -> minute = 30
                            "paune" -> {
                                hour = if (hour == 1) 12 else hour - 1
                                minute = 45
                            }
                            "sava", "sawa" -> minute = 15
                        }
                        if (hour in 1..11) {
                            hour = when (period) {
                                "dopahar" -> if (hour < 12 && hour < 6) hour + 12 else hour
                                "shaam", "sham", "raat" -> hour + 12
                                "subah" -> hour
                                else -> {
                                    if (hour in 1..6) {
                                        hour + 12
                                    } else {
                                        val am = LocalTime.of(hour, minute)
                                        val pm = LocalTime.of(hour + 12, minute)
                                        if (!dateExplicit && am <= now.toLocalTime() && pm > now.toLocalTime()) hour + 12 else hour
                                    }
                                }
                            }
                        } else if (hour == 12 && period == "raat") {
                            hour = 0
                        }
                        if (hour in 0..23 && minute in 0..59) {
                            val t = LocalTime.of(hour, minute)
                            val tok = NlpToken("time:${m.range.first}", NlpTokenType.TIME, m.range.first, m.range.last + 1, m.value, formatTime(t))
                            if (tok.id !in ignoredTokenIds) {
                                parsedTime = t
                                occupy(tok)
                            }
                        }
                    }
                }
            }
        }
        if (parsedTime == null) {
            TIME_12H_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val rawH = m.groupValues[1].toIntOrNull() ?: -1
                    val min = m.groupValues[2].toIntOrNull() ?: 0
                    val amPm = m.groupValues[3].lowercase()
                    if (rawH in 1..12 && min in 0..59) {
                        val h24 = when {
                            amPm == "am" && rawH == 12 -> 0
                            amPm == "pm" && rawH < 12 -> rawH + 12
                            else -> rawH
                        }
                        val t = LocalTime.of(h24, min)
                        val tok = NlpToken("time:${m.range.first}", NlpTokenType.TIME, m.range.first, m.range.last + 1, m.value, formatTime(t))
                        if (tok.id !in ignoredTokenIds) {
                            parsedTime = t
                            occupy(tok)
                        }
                    }
                }
            }
        }
        if (parsedTime == null) {
            TIME_24H_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val h = m.groupValues[1].toIntOrNull() ?: -1
                    val min = m.groupValues[2].toIntOrNull() ?: -1
                    if (h in 0..23 && min in 0..59) {
                        val t = LocalTime.of(h, min)
                        val tok = NlpToken("time:${m.range.first}", NlpTokenType.TIME, m.range.first, m.range.last + 1, m.value, formatTime(t))
                        if (tok.id !in ignoredTokenIds) {
                            parsedTime = t
                            occupy(tok)
                        }
                    }
                }
            }
        }
        if (parsedTime == null) {
            TIME_AT_HOUR_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val h = m.groupValues[1].toIntOrNull() ?: -1
                    if (h in 0..23) {
                        val h24 = if (h in 1..11) {
                            val am = LocalTime.of(h, 0)
                            val pm = LocalTime.of(h + 12, 0)
                            if (!dateExplicit && am <= now.toLocalTime() && pm > now.toLocalTime()) h + 12 else h
                        } else h
                        val t = LocalTime.of(h24, 0)
                        val tok = NlpToken("time:${m.range.first}", NlpTokenType.TIME, m.range.first, m.range.last + 1, m.value, formatTime(t))
                        if (tok.id !in ignoredTokenIds) {
                            parsedTime = t
                            occupy(tok)
                        }
                    }
                }
            }
        }
        if (parsedTime == null) {
            TIME_WORD_REGEX.find(input)?.let { m ->
                if (isFree(m.range)) {
                    val w = m.groupValues[1].lowercase()
                    val hour = when (w) {
                        "morning", "subah" -> timeDefaults.morningHour
                        "afternoon", "dopahar" -> timeDefaults.afternoonHour
                        "evening", "shaam", "sham" -> timeDefaults.eveningHour
                        else -> timeDefaults.nightHour
                    }.coerceIn(0, 23)
                    val t = LocalTime.of(hour, 0)
                    val tok = NlpToken("time:${m.range.first}", NlpTokenType.TIME, m.range.first, m.range.last + 1, m.value, formatTime(t))
                    if (tok.id !in ignoredTokenIds) {
                        parsedTime = t
                        occupy(tok)
                    }
                }
            }
        }

        // Ambiguity rule: if time has already passed today and no explicit date was specified, roll to tomorrow
        if (parsedTime != null && !dateExplicit && parsedDate == null) {
            parsedDate = if (parsedTime!! <= now.toLocalTime()) today.plusDays(1) else today
        }

        val sortedTokens = foundTokens.sortedBy { it.startIndex }
        val cleanTitle = stripTokens(input, sortedTokens)

        return NlpParseResult(
            rawText = input,
            cleanTitle = cleanTitle,
            tokens = sortedTokens,
            dueDate = parsedDate,
            dueTime = parsedTime,
            priority = parsedPriority,
            tag = parsedTag,
            recurrence = parsedRecurrence
        )
    }

    private fun stripTokens(input: String, tokens: List<NlpToken>): String {
        if (tokens.isEmpty()) return input.trim().replace(Regex("""\s{2,}"""), " ")
        val sb = StringBuilder()
        var cursor = 0
        for (tok in tokens) {
            if (tok.startIndex > cursor) {
                sb.append(input.substring(cursor, tok.startIndex))
            }
            cursor = tok.endIndex.coerceAtLeast(cursor)
        }
        if (cursor < input.length) {
            sb.append(input.substring(cursor))
        }
        return sb.toString().replace(Regex("""\s{2,}"""), " ").trim()
    }

    private fun resolveDayMonth(dayNum: Int?, month: Month?, today: LocalDate): LocalDate? {
        if (dayNum == null || month == null || dayNum !in 1..31) return null
        var year = today.year
        val ym = YearMonth.of(year, month)
        if (dayNum > ym.lengthOfMonth()) {
            // Try next leap year if Feb 29
            if (month == Month.FEBRUARY && dayNum == 29) {
                while (!YearMonth.of(year, Month.FEBRUARY).isLeapYear || LocalDate.of(year, 2, 29).isBefore(today)) {
                    year++
                }
                return LocalDate.of(year, 2, 29)
            }
            return null
        }
        var candidate = LocalDate.of(year, month, dayNum)
        if (candidate.isBefore(today)) {
            year++
            if (month == Month.FEBRUARY && dayNum == 29 && !YearMonth.of(year, Month.FEBRUARY).isLeapYear) {
                while (!YearMonth.of(year, Month.FEBRUARY).isLeapYear) year++
            }
            candidate = LocalDate.of(year, month, dayNum)
        }
        return candidate
    }

    private fun resolveDayOfMonth(dayNum: Int?, today: LocalDate): LocalDate? {
        if (dayNum == null || dayNum !in 1..31) return null
        var ym = YearMonth.from(today)
        if (dayNum <= ym.lengthOfMonth()) {
            val candidate = today.withDayOfMonth(dayNum)
            if (!candidate.isBefore(today)) return candidate
        }
        ym = ym.plusMonths(1)
        while (dayNum > ym.lengthOfMonth()) {
            ym = ym.plusMonths(1)
        }
        return ym.atDay(dayNum)
    }

    private fun shortDay(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Mon"
        DayOfWeek.TUESDAY -> "Tue"
        DayOfWeek.WEDNESDAY -> "Wed"
        DayOfWeek.THURSDAY -> "Thu"
        DayOfWeek.FRIDAY -> "Fri"
        DayOfWeek.SATURDAY -> "Sat"
        DayOfWeek.SUNDAY -> "Sun"
    }

    private fun formatDate(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> "${date.dayOfMonth} ${date.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }}"
    }

    private fun formatTime(time: LocalTime): String {
        val h = time.hour
        val m = time.minute
        val amPm = if (h < 12) "AM" else "PM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return if (m == 0) "$h12 $amPm" else "$h12:${m.toString().padStart(2, '0')} $amPm"
    }
}

