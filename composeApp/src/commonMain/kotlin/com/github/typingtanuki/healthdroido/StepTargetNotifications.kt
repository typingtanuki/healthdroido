package com.github.typingtanuki.healthdroido

import java.time.LocalDate

fun shouldNotifyStepTarget(
    steps: Long?,
    target: Long?,
    today: LocalDate,
    lastNotifiedDate: String?,
): Boolean = steps != null && target != null && target > 0 && steps >= target && lastNotifiedDate != today.toString()
