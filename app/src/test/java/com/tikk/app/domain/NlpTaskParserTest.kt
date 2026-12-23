package com.tikk.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class NlpTaskParserTest {

    // Monday, 21 Dec 2026 at 10:00 AM
    private val baseNow = LocalDateTime.of(2026, 12, 21, 10, 0)

    private fun parse(text: String, now: LocalDateTime = baseNow, defaults: NlpTimeDefaults = NlpTimeDefaults(), ignored: Set<String> = emptySet()): NlpParseResult =
        NlpTaskParser.parse(text, now = now, timeDefaults = defaults, ignoredTokenIds = ignored)

    // ---- Basic & Empty (1-5) ----
    @Test fun test001_emptyInput() { val r = parse(""); assertEquals("", r.cleanTitle); assertTrue(r.tokens.isEmpty()) }
    @Test fun test002_blankInput() { val r = parse("   "); assertEquals("", r.cleanTitle) }
    @Test fun test003_plainTaskNoTokens() { val r = parse("Buy milk and eggs"); assertEquals("Buy milk and eggs", r.cleanTitle); assertNull(r.dueDate) }
    @Test fun test004_unknownWordsPreserved() { val r = parse("Call Dr Sharma tomorrow about reports"); assertEquals("Call Dr Sharma about reports", r.cleanTitle); assertEquals(LocalDate.of(2026, 12, 22), r.dueDate) }
    @Test fun test005_whitespaceNormalized() { val r = parse("Gym   tomorrow   6pm"); assertEquals("Gym", r.cleanTitle) }

    // ---- English Relative Dates (6-20) ----
    @Test fun test006_today() { val r = parse("Standup today"); assertEquals(LocalDate.of(2026, 12, 21), r.dueDate); assertEquals("Standup", r.cleanTitle) }
    @Test fun test007_tonight() { val r = parse("Read tonight"); assertEquals(LocalDate.of(2026, 12, 21), r.dueDate); assertEquals(LocalTime.of(21, 0), r.dueTime) }
    @Test fun test008_tomorrow() { val r = parse("Dentist tomorrow"); assertEquals(LocalDate.of(2026, 12, 22), r.dueDate) }
    @Test fun test009_dayAfterTomorrow() { val r = parse("Submit form day after tomorrow"); assertEquals(LocalDate.of(2026, 12, 23), r.dueDate); assertEquals("Submit form", r.cleanTitle) }
    @Test fun test010_nextWeek() { val r = parse("Plan sprint next week"); assertEquals(LocalDate.of(2026, 12, 28), r.dueDate) }
    @Test fun test011_in2Days() { val r = parse("Follow up in 2 days"); assertEquals(LocalDate.of(2026, 12, 23), r.dueDate) }
    @Test fun test012_in1Day() { val r = parse("Check mail in 1 day"); assertEquals(LocalDate.of(2026, 12, 22), r.dueDate) }
    @Test fun test013_in2Weeks() { val r = parse("Review in 2 weeks"); assertEquals(LocalDate.of(2027, 1, 4), r.dueDate) }
    @Test fun test014_in1Week() { val r = parse("Sync in 1 week"); assertEquals(LocalDate.of(2026, 12, 28), r.dueDate) }
    @Test fun test015_caseInsensitiveToday() { val r = parse("Pay bill TODAY"); assertEquals(LocalDate.of(2026, 12, 21), r.dueDate) }
    @Test fun test016_caseInsensitiveTomorrow() { val r = parse("TOMORROW workout"); assertEquals(LocalDate.of(2026, 12, 22), r.dueDate); assertEquals("workout", r.cleanTitle) }
    @Test fun test017_in3DaysCrossMonth() { val r = parse("Trip in 12 days"); assertEquals(LocalDate.of(2027, 1, 2), r.dueDate) }
    @Test fun test018_in2Hours() { val r = parse("Take meds in 2 hours"); assertEquals(LocalTime.of(12, 0), r.dueTime); assertEquals(LocalDate.of(2026, 12, 21), r.dueDate) }
    @Test fun test019_in30Minutes() { val r = parse("Check oven in 30 mins"); assertEquals(LocalTime.of(10, 30), r.dueTime) }
    @Test fun test020_inHoursCrossMidnight() { val late = LocalDateTime.of(2026, 12, 21, 23, 0); val r = parse("Backup in 2 hours", now = late); assertEquals(LocalDate.of(2026, 12, 22), r.dueDate); assertEquals(LocalTime.of(1, 0), r.dueTime) }

    // ---- English Weekdays (21-38) ----
    @Test fun test021_mon() { assertEquals(LocalDate.of(2026, 12, 21), parse("Meeting mon").dueDate) }
    @Test fun test022_monday() { assertEquals(LocalDate.of(2026, 12, 21), parse("Meeting monday").dueDate) }
    @Test fun test023_tue() { assertEquals(LocalDate.of(2026, 12, 22), parse("Gym tue").dueDate) }
    @Test fun test024_tuesday() { assertEquals(LocalDate.of(2026, 12, 22), parse("Gym tuesday").dueDate) }
    @Test fun test025_wed() { assertEquals(LocalDate.of(2026, 12, 23), parse("Call wed").dueDate) }
    @Test fun test026_wednesday() { assertEquals(LocalDate.of(2026, 12, 23), parse("Call wednesday").dueDate) }
    @Test fun test027_thu() { assertEquals(LocalDate.of(2026, 12, 24), parse("Demo thu").dueDate) }
    @Test fun test028_thursday() { assertEquals(LocalDate.of(2026, 12, 24), parse("Demo thursday").dueDate) }
    @Test fun test029_fri() { assertEquals(LocalDate.of(2026, 12, 25), parse("Party fri").dueDate) }
    @Test fun test030_friday() { assertEquals(LocalDate.of(2026, 12, 25), parse("Party friday").dueDate) }
    @Test fun test031_sat() { assertEquals(LocalDate.of(2026, 12, 26), parse("Hike sat").dueDate) }
    @Test fun test032_saturday() { assertEquals(LocalDate.of(2026, 12, 26), parse("Hike saturday").dueDate) }
    @Test fun test033_sun() { assertEquals(LocalDate.of(2026, 12, 27), parse("Rest sun").dueDate) }
    @Test fun test034_sunday() { assertEquals(LocalDate.of(2026, 12, 27), parse("Rest sunday").dueDate) }
    @Test fun test035_nextFriday() { assertEquals(LocalDate.of(2026, 12, 25), parse("Submit next friday").dueDate) }
    @Test fun test036_nextMondayFromMonday() { assertEquals(LocalDate.of(2026, 12, 28), parse("Review next monday").dueDate) }
    @Test fun test037_nextWed() { assertEquals(LocalDate.of(2026, 12, 23), parse("Sync next wed").dueDate) }
    @Test fun test038_nextSun() { assertEquals(LocalDate.of(2026, 12, 27), parse("Brunch next sun").dueDate) }

    // ---- Calendar Dates & Edge Cases (39-60) ----
    @Test fun test039_on25th() { assertEquals(LocalDate.of(2026, 12, 25), parse("Gift on 25th").dueDate) }
    @Test fun test040_25thWithoutOn() { assertEquals(LocalDate.of(2026, 12, 25), parse("Gift 25th").dueDate) }
    @Test fun test041_on5thRollsToNextMonth() { assertEquals(LocalDate.of(2027, 1, 5), parse("Rent on 5th").dueDate) }
    @Test fun test042_on21stSameDay() { assertEquals(LocalDate.of(2026, 12, 21), parse("Report on 21st").dueDate) }
    @Test fun test043_25Dec() { assertEquals(LocalDate.of(2026, 12, 25), parse("Dinner 25 dec").dueDate) }
    @Test fun test044_25December() { assertEquals(LocalDate.of(2026, 12, 25), parse("Dinner 25 december").dueDate) }
    @Test fun test045_dec25() { assertEquals(LocalDate.of(2026, 12, 25), parse("Dinner dec 25").dueDate) }
    @Test fun test046_jan5RollsTo2027() { assertEquals(LocalDate.of(2027, 1, 5), parse("Taxes 5 jan").dueDate) }
    @Test fun test047_feb14RollsTo2027() { assertEquals(LocalDate.of(2027, 2, 14), parse("Card 14 feb").dueDate) }
    @Test fun test048_mar1RollsTo2027() { assertEquals(LocalDate.of(2027, 3, 1), parse("Trip mar 1").dueDate) }
    @Test fun test049_apr10() { assertEquals(LocalDate.of(2027, 4, 10), parse("Check apr 10").dueDate) }
    @Test fun test050_may20() { assertEquals(LocalDate.of(2027, 5, 20), parse("Event 20 may").dueDate) }
    @Test fun test051_jun15() { assertEquals(LocalDate.of(2027, 6, 15), parse("Exam 15 jun").dueDate) }
    @Test fun test052_jul4() { assertEquals(LocalDate.of(2027, 7, 4), parse("BBQ jul 4").dueDate) }
    @Test fun test053_aug15() { assertEquals(LocalDate.of(2027, 8, 15), parse("Holiday 15 aug").dueDate) }
    @Test fun test054_sep30() { assertEquals(LocalDate.of(2027, 9, 30), parse("Audit 30 sept").dueDate) }
    @Test fun test055_oct31() { assertEquals(LocalDate.of(2027, 10, 31), parse("Costume 31 oct").dueDate) }
    @Test fun test056_nov11() { assertEquals(LocalDate.of(2027, 11, 11), parse("Sale nov 11").dueDate) }
    @Test fun test057_leapYearFeb29() { assertEquals(LocalDate.of(2028, 2, 29), parse("Leap day 29 feb").dueDate) }
    @Test fun test058_31stSkipsShortMonths() { val jan31 = LocalDateTime.of(2026, 2, 2, 10, 0); assertEquals(LocalDate.of(2026, 3, 31), parse("Pay on 31st", now = jan31).dueDate) }
    @Test fun test059_invalidDateIgnored() { assertNull(parse("Test 32 jan").dueDate) }
    @Test fun test060_dec31YearEnd() { val r = parse("New year eve 31 dec"); assertEquals(LocalDate.of(2026, 12, 31), r.dueDate) }

    // ---- English Times & Ambiguity Rules (61-88) ----
    @Test fun test061_6pm() { assertEquals(LocalTime.of(18, 0), parse("Gym 6pm").dueTime) }
    @Test fun test062_6_30pm() { assertEquals(LocalTime.of(18, 30), parse("Gym 6:30pm").dueTime) }
    @Test fun test063_6_30_space_pm() { assertEquals(LocalTime.of(18, 30), parse("Gym 6:30 pm").dueTime) }
    @Test fun test064_12amIsMidnight() { assertEquals(LocalTime.of(0, 0), parse("Reset 12am").dueTime) }
    @Test fun test065_12pmIsNoon() { assertEquals(LocalTime.of(12, 0), parse("Lunch 12pm").dueTime) }
    @Test fun test066_at6() { assertEquals(LocalTime.of(18, 0), parse("Call at 6").dueTime) }
    @Test fun test067_at11AmUpcoming() { assertEquals(LocalTime.of(11, 0), parse("Call at 11").dueTime) }
    @Test fun test068_24h_18_30() { assertEquals(LocalTime.of(18, 30), parse("Train 18:30").dueTime) }
    @Test fun test069_24h_00_05() { assertEquals(LocalTime.of(0, 5), parse("Check 00:05").dueTime) }
    @Test fun test070_24h_23_59() { assertEquals(LocalTime.of(23, 59), parse("Deadline 23:59").dueTime) }
    @Test fun test071_passedTimeRollsToTomorrow() { val r = parse("Coffee 8am"); assertEquals(LocalDate.of(2026, 12, 22), r.dueDate); assertEquals(LocalTime.of(8, 0), r.dueTime) }
    @Test fun test072_upcomingTimeStaysToday() { val r = parse("Tea 4pm"); assertEquals(LocalDate.of(2026, 12, 21), r.dueDate); assertEquals(LocalTime.of(16, 0), r.dueTime) }
    @Test fun test073_exactCurrentMinuteRollsToTomorrow() { val r = parse("Standup 10:00"); assertEquals(LocalDate.of(2026, 12, 22), r.dueDate) }
    @Test fun test074_explicitTodayKeepsToday() { val r = parse("Coffee today 8am"); assertEquals(LocalDate.of(2026, 12, 21), r.dueDate) }
    @Test fun test075_morningDefault() { assertEquals(LocalTime.of(9, 0), parse("Run morning").dueTime) }
    @Test fun test076_afternoonDefault() { assertEquals(LocalTime.of(14, 0), parse("Nap afternoon").dueTime) }
    @Test fun test077_eveningDefault() { assertEquals(LocalTime.of(18, 0), parse("Walk evening").dueTime) }
    @Test fun test078_nightDefault() { assertEquals(LocalTime.of(21, 0), parse("Journal night").dueTime) }
    @Test fun test079_customMorningDefault() { val d = NlpTimeDefaults(morningHour = 7); assertEquals(LocalTime.of(7, 0), parse("Run morning", defaults = d).dueTime) }
    @Test fun test080_customAfternoonDefault() { val d = NlpTimeDefaults(afternoonHour = 13); assertEquals(LocalTime.of(13, 0), parse("Nap afternoon", defaults = d).dueTime) }
    @Test fun test081_customEveningDefault() { val d = NlpTimeDefaults(eveningHour = 19); assertEquals(LocalTime.of(19, 0), parse("Walk evening", defaults = d).dueTime) }
    @Test fun test082_customNightDefault() { val d = NlpTimeDefaults(nightHour = 22); assertEquals(LocalTime.of(22, 0), parse("Read night", defaults = d).dueTime) }
    @Test fun test083_at6pm() { assertEquals(LocalTime.of(18, 0), parse("Dinner at 6pm").dueTime) }
    @Test fun test084_at9am() { assertEquals(LocalTime.of(9, 0), parse("Sync at 9am").dueTime) }
    @Test fun test085_09_15() { assertEquals(LocalTime.of(9, 15), parse("Bus 09:15").dueTime) }
    @Test fun test086_midnightBoundary() { val mid = LocalDateTime.of(2026, 12, 21, 0, 0); val r = parse("Water 1am", now = mid); assertEquals(LocalDate.of(2026, 12, 21), r.dueDate) }
    @Test fun test087_23_55Boundary() { val late = LocalDateTime.of(2026, 12, 21, 23, 55); val r = parse("Sleep 11:50pm", now = late); assertEquals(LocalDate.of(2026, 12, 22), r.dueDate) }
    @Test fun test088_in1HrShort() { assertEquals(LocalTime.of(11, 0), parse("Check in 1 hr").dueTime) }

    // ---- Hinglish Dates & Times (89-120) ----
    @Test fun test089_aaj() { assertEquals(LocalDate.of(2026, 12, 21), parse("Dawai aaj").dueDate) }
    @Test fun test090_kal() { assertEquals(LocalDate.of(2026, 12, 22), parse("Office kal").dueDate) }
    @Test fun test091_parso() { assertEquals(LocalDate.of(2026, 12, 23), parse("Travel parso").dueDate) }
    @Test fun test092_agleHafte() { assertEquals(LocalDate.of(2026, 12, 28), parse("Doctor agle hafte").dueDate) }
    @Test fun test093_somvar() { assertEquals(LocalDate.of(2026, 12, 21), parse("Fast somvar").dueDate) }
    @Test fun test094_mangalvar() { assertEquals(LocalDate.of(2026, 12, 22), parse("Temple mangalvar").dueDate) }
    @Test fun test095_budhvar() { assertEquals(LocalDate.of(2026, 12, 23), parse("Study budhvar").dueDate) }
    @Test fun test096_guruvar() { assertEquals(LocalDate.of(2026, 12, 24), parse("Class guruvar").dueDate) }
    @Test fun test097_veervar() { assertEquals(LocalDate.of(2026, 12, 24), parse("Class veervar").dueDate) }
    @Test fun test098_shukravar() { assertEquals(LocalDate.of(2026, 12, 25), parse("Movie shukravar").dueDate) }
    @Test fun test099_shanivar() { assertEquals(LocalDate.of(2026, 12, 26), parse("Clean shanivar").dueDate) }
    @Test fun test100_ravivar() { assertEquals(LocalDate.of(2026, 12, 27), parse("Family ravivar").dueDate) }
    @Test fun test101_subah() { assertEquals(LocalTime.of(9, 0), parse("Yoga subah").dueTime) }
    @Test fun test102_dopahar() { assertEquals(LocalTime.of(14, 0), parse("Lunch dopahar").dueTime) }
    @Test fun test103_shaam() { assertEquals(LocalTime.of(18, 0), parse("Chai shaam").dueTime) }
    @Test fun test104_raat() { assertEquals(LocalTime.of(21, 0), parse("Milk raat").dueTime) }
    @Test fun test105_5Baje() { assertEquals(LocalTime.of(17, 0), parse("Walk 5 baje").dueTime) }
    @Test fun test106_saade6Baje() { assertEquals(LocalTime.of(18, 30), parse("Gym saade 6 baje").dueTime) }
    @Test fun test107_sade7Baje() { assertEquals(LocalTime.of(19, 30), parse("Dinner sade 7 baje").dueTime) }
    @Test fun test108_paune7Baje() { assertEquals(LocalTime.of(18, 45), parse("Call paune 7 baje").dueTime) }
    @Test fun test109_sava8Baje() { assertEquals(LocalTime.of(20, 15), parse("Study sava 8 baje").dueTime) }
    @Test fun test110_subah7Baje() { assertEquals(LocalTime.of(7, 0), parse("Run subah 7 baje").dueTime) }
    @Test fun test111_shaam6Baje() { assertEquals(LocalTime.of(18, 0), parse("Park shaam 6 baje").dueTime) }
    @Test fun test112_raat9Baje() { assertEquals(LocalTime.of(21, 0), parse("Read raat 9 baje").dueTime) }
    @Test fun test113_dopahar2Baje() { assertEquals(LocalTime.of(14, 0), parse("Call dopahar 2 baje").dueTime) }
    @Test fun test114_kalSubah8Baje() { val r = parse("Flight kal subah 8 baje"); assertEquals(LocalDate.of(2026, 12, 22), r.dueDate); assertEquals(LocalTime.of(8, 0), r.dueTime); assertEquals("Flight", r.cleanTitle) }
    @Test fun test115_aajShaam() { val r = parse("Groceries aaj shaam"); assertEquals(LocalDate.of(2026, 12, 21), r.dueDate); assertEquals(LocalTime.of(18, 0), r.dueTime) }
    @Test fun test116_parsoSaade5Baje() { val r = parse("Meet parso saade 5 baje"); assertEquals(LocalDate.of(2026, 12, 23), r.dueDate); assertEquals(LocalTime.of(17, 30), r.dueTime) }
    @Test fun test117_somwarSpelling() { assertEquals(LocalDate.of(2026, 12, 21), parse("Work somwar").dueDate) }
    @Test fun test118_shaniwarSpelling() { assertEquals(LocalDate.of(2026, 12, 26), parse("Rest shaniwar").dueDate) }
    @Test fun test119_raviwarSpelling() { assertEquals(LocalDate.of(2026, 12, 27), parse("Cricket raviwar").dueDate) }
    @Test fun test120_raat12Baje() { assertEquals(LocalTime.of(0, 0), parse("Wish raat 12 baje").dueTime) }

    // ---- Recurrence (121-136) ----
    @Test fun test121_everyDay() { assertEquals(NlpRecurrenceKind.DAILY, parse("Meditate every day").recurrence?.kind) }
    @Test fun test122_daily() { assertEquals(NlpRecurrenceKind.DAILY, parse("Water plants daily").recurrence?.kind) }
    @Test fun test123_harRoz() { assertEquals(NlpRecurrenceKind.DAILY, parse("Walk har roz").recurrence?.kind) }
    @Test fun test124_roz() { assertEquals(NlpRecurrenceKind.DAILY, parse("Journal roz").recurrence?.kind) }
    @Test fun test125_everyWeekday() { assertEquals(NlpRecurrenceKind.WEEKDAYS, parse("Standup every weekday").recurrence?.kind) }
    @Test fun test126_weekdays() { assertEquals(5, parse("Standup weekdays").recurrence?.daysOfWeek?.size) }
    @Test fun test127_everyMonday() { val r = parse("Trash every monday").recurrence; assertEquals(NlpRecurrenceKind.WEEKLY, r?.kind); assertTrue(DayOfWeek.MONDAY in (r?.daysOfWeek ?: emptySet())) }
    @Test fun test128_harSomvar() { val r = parse("Fast har somvar").recurrence; assertEquals(NlpRecurrenceKind.WEEKLY, r?.kind); assertTrue(DayOfWeek.MONDAY in (r?.daysOfWeek ?: emptySet())) }
    @Test fun test129_harRavivar() { val r = parse("Call mom har ravivar").recurrence; assertTrue(DayOfWeek.SUNDAY in (r?.daysOfWeek ?: emptySet())) }
    @Test fun test130_every2Weeks() { val r = parse("Haircut every 2 weeks").recurrence; assertEquals(NlpRecurrenceKind.WEEKLY, r?.kind); assertEquals(2, r?.interval) }
    @Test fun test131_every3Days() { val r = parse("Water every 3 days").recurrence; assertEquals(NlpRecurrenceKind.DAILY, r?.kind); assertEquals(3, r?.interval) }
    @Test fun test132_monthly() { assertEquals(NlpRecurrenceKind.MONTHLY, parse("Pay rent monthly").recurrence?.kind) }
    @Test fun test133_weekly() { assertEquals(NlpRecurrenceKind.WEEKLY, parse("Sync weekly").recurrence?.kind) }
    @Test fun test134_yearly() { assertEquals(NlpRecurrenceKind.YEARLY, parse("Renewal yearly").recurrence?.kind) }
    @Test fun test135_every2Months() { val r = parse("Filter every 2 months").recurrence; assertEquals(NlpRecurrenceKind.MONTHLY, r?.kind); assertEquals(2, r?.interval) }
    @Test fun test136_harShukravar() { val r = parse("Clean har shukravar").recurrence; assertTrue(DayOfWeek.FRIDAY in (r?.daysOfWeek ?: emptySet())) }

    // ---- Priority, Tags, Combined & Chip Removal (137-155) ----
    @Test fun test137_priorityHigh() { assertEquals(3, parse("Fix bug !high").priority) }
    @Test fun test138_priority1() { assertEquals(3, parse("Fix bug !1").priority) }
    @Test fun test139_priorityMed() { assertEquals(2, parse("Review PR !med").priority) }
    @Test fun test140_priorityMedium() { assertEquals(2, parse("Review PR !medium").priority) }
    @Test fun test141_priority2() { assertEquals(2, parse("Review PR !2").priority) }
    @Test fun test142_priorityLow() { assertEquals(1, parse("Clean desk !low").priority) }
    @Test fun test143_priority3() { assertEquals(1, parse("Clean desk !3").priority) }
    @Test fun test144_tagCollege() { assertEquals("college", parse("Submit assignment #college").tag) }
    @Test fun test145_tagUnderscore() { assertEquals("side_project", parse("Deploy #side_project").tag) }
    @Test fun test146_combinedAll() {
        val r = parse("Assignment tomorrow 6pm !high #college")
        assertEquals("Assignment", r.cleanTitle)
        assertEquals(LocalDate.of(2026, 12, 22), r.dueDate)
        assertEquals(LocalTime.of(18, 0), r.dueTime)
        assertEquals(3, r.priority)
        assertEquals("college", r.tag)
        assertEquals(4, r.tokens.size)
    }
    @Test fun test147_combinedHinglishAll() {
        val r = parse("Gym kal shaam 6 baje har roz #health !1")
        assertEquals("Gym", r.cleanTitle)
        assertEquals(LocalDate.of(2026, 12, 22), r.dueDate)
        assertEquals(LocalTime.of(18, 0), r.dueTime)
        assertEquals(NlpRecurrenceKind.DAILY, r.recurrence?.kind)
        assertEquals("health", r.tag)
        assertEquals(3, r.priority)
    }
    @Test fun test148_removeTokenKeepsWord() {
        val first = parse("Meet tomorrow 6pm")
        val dateToken = first.tokens.first { it.type == NlpTokenType.DATE }
        val second = parse("Meet tomorrow 6pm", ignored = setOf(dateToken.id))
        assertEquals("Meet tomorrow", second.cleanTitle)
        assertEquals(LocalTime.of(18, 0), second.dueTime)
    }
    @Test fun test149_nonTagHashIgnoredInsideWord() { assertNull(parse("C# study").tag) }
    @Test fun test150_nonPriorityBangIgnoredInsideWord() { assertNull(parse("Yahoo! mail").priority) }
    @Test fun test151_tokenDisplayLabelsPresent() {
        val r = parse("Run tomorrow 6pm #fit !high")
        assertTrue(r.tokens.all { it.displayLabel.isNotBlank() })
    }
    @Test fun test152_dstSpringForwardDateParse() {
        val dstNow = LocalDateTime.of(2026, 3, 7, 10, 0)
        val r = parse("Alarm tomorrow 7am", now = dstNow)
        assertEquals(LocalDate.of(2026, 3, 8), r.dueDate)
        assertEquals(LocalTime.of(7, 0), r.dueTime)
    }
    @Test fun test153_leapYear2028Exact() {
        val feb28 = LocalDateTime.of(2028, 2, 28, 10, 0)
        val r = parse("Check tomorrow", now = feb28)
        assertEquals(LocalDate.of(2028, 2, 29), r.dueDate)
    }
    @Test fun test154_nonLeapYearFeb28ToMar1() {
        val feb28 = LocalDateTime.of(2026, 2, 28, 10, 0)
        val r = parse("Check tomorrow", now = feb28)
        assertEquals(LocalDate.of(2026, 3, 1), r.dueDate)
    }
    @Test fun test155_yearRolloverDec31ToJan1() {
        val dec31 = LocalDateTime.of(2026, 12, 31, 22, 0)
        val r = parse("Gym tomorrow 8am", now = dec31)
        assertEquals(LocalDate.of(2027, 1, 1), r.dueDate)
        assertEquals(LocalTime.of(8, 0), r.dueTime)
    }
}

