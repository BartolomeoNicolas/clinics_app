package com.bartolomeo.clinics.app

expect fun platformName(): String

/**
 * Una fecha en ISO ("2026-11-24"), con los dias de diferencia respecto de hoy.
 *
 * <p>La app la necesita para el rango de la disponibilidad: el backend exige
 * "desde" y "hasta", y el primero tiene que ser hoy. La cuenta de dias la hace
 * la plataforma, porque cada una tiene su calendario.
 */
expect fun isoDate(daysFromToday: Int): String
