package com.tikk.app.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/**
 * Single source of truth for the current local date ("today").
 * Always initialized synchronously from [clock] in the user's current time zone — never a placeholder.
 */
class TodayProvider(
    private val clockProvider: () -> Clock = { Clock.systemDefaultZone() },
    private val zoneProvider: () -> ZoneId = { ZoneId.systemDefault() }
) {
    private val _today = MutableStateFlow(computeNow())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    private val _lastTrigger = MutableStateFlow("init")
    val lastTrigger: StateFlow<String> = _lastTrigger.asStateFlow()

    private fun computeNow(): LocalDate {
        val zonedClock = clockProvider().withZone(zoneProvider())
        return LocalDate.now(zonedClock)
    }

    fun current(): LocalDate = _today.value

    fun refresh(reason: String = "manual"): LocalDate {
        val now = computeNow()
        _lastTrigger.value = reason
        if (_today.value != now) {
            _today.value = now
        }
        return now
    }
}

