package com.bartolomeo.clinics.app

import java.time.LocalDate

actual fun platformName(): String = "Android"

actual fun isoDate(daysFromToday: Int): String =
    LocalDate.now().plusDays(daysFromToday.toLong()).toString()
