package gr.morningreader.work

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** Οι ώρες ανανέωσης, σε ώρα Ελλάδας (σωστές και στην αλλαγή θερινής/χειμερινής). */
object Schedule {
    val zone: ZoneId = ZoneId.of("Europe/Athens")
    val slots: List<LocalTime> = listOf(LocalTime.of(6, 0), LocalTime.of(8, 0), LocalTime.of(12, 0))

    fun next(now: Instant): Instant = around(now).first { it > now }

    fun previous(now: Instant): Instant = around(now).last { it <= now }

    /** Έχει περάσει προγραμματισμένη ώρα χωρίς επιτυχημένη ανανέωση; */
    fun isStale(lastSuccess: Instant?, now: Instant): Boolean =
        lastSuccess == null || lastSuccess < previous(now)

    private fun around(now: Instant): List<Instant> {
        val today = now.atZone(zone).toLocalDate()
        return (-1L..1L).flatMap { d -> slots.map { today.plusDays(d).atTime(it).atZone(zone).toInstant() } }
    }
}
