package com.yuch.aturdana.data

import com.yuch.aturdana.data.pref.ReminderModel
import org.junit.Assert.*
import org.junit.Test

class RecurringScheduleTest {
    @Test fun weeklyScheduleCrossesYearBoundary() {
        assertEquals("06/01/2027", RecurringSchedule.nextDate("30/12/2026", "weekly", 30))
    }

    @Test fun monthlyScheduleClampsWithoutLosingOriginalDay() {
        val february = RecurringSchedule.nextDate("31/01/2027", "monthly", 31)!!
        assertEquals("28/02/2027", february)
        assertEquals("31/03/2027", RecurringSchedule.nextDate(february, "monthly", 31))
        assertEquals("29/02/2028", RecurringSchedule.nextDate("31/01/2028", "monthly", 31))
        assertEquals("30/04/2027", RecurringSchedule.nextDate("31/03/2027", "monthly", 31))
    }

    @Test fun oneOffAndMalformedDatesDoNotGenerateNextOccurrence() {
        assertNull(RecurringSchedule.nextDate("14/11/2026", "none", 14))
        assertNull(RecurringSchedule.nextDate("31/02/2026", "monthly", 31))
    }

    @Test fun incomeConfirmationRecordsOneOccurrenceAndAdvancesScheduleTogether() {
        val reminder = ReminderModel(reminderAmount = "5000000", reminderDate = "31/01/2027",
            reminderDesc = "Gaji", type = "Pendapatan", category_id = "Gaji", repeat = "monthly", anchorDay = 31)
        val updates = RecurringSchedule.confirmationUpdates("salary", "owner", reminder, "09:00")
        val key = "transaction/${RecurringSchedule.occurrenceId("salary", "31/01/2027")}"
        val transaction = updates[key] as Map<*, *>
        assertEquals("Pendapatan", transaction["type"])
        assertEquals("Gaji", transaction["category_id"])
        assertEquals("owner", transaction["user_id"])
        assertEquals("31/01/2027", transaction["date"])
        assertEquals("28/02/2027", updates["reminders/salary/reminderDate"])
        assertEquals(31, updates["reminders/salary/anchorDay"])
        assertEquals("pending", updates["reminders/salary/status"])
        assertEquals(updates.keys, RecurringSchedule.confirmationUpdates("salary", "owner", reminder, "09:01").keys)
    }

    @Test fun legacyReminderDefaultsToOneOffExpense() {
        val reminder = ReminderModel(reminderAmount = "50000", reminderDate = "14/11/2026", reminderDesc = "Internet")
        val updates = RecurringSchedule.confirmationUpdates("old", "owner", reminder, "10:00")
        assertEquals("selesai", updates["reminders/old/status"])
        assertFalse(updates.containsKey("reminders/old/reminderDate"))
        val transaction = updates.values.filterIsInstance<Map<*, *>>().single()
        assertEquals("Pengeluaran", transaction["type"])
        assertEquals("Tagihan", transaction["category_id"])
    }

    @Test fun onlyPendingDueDatesTriggerReminders() {
        val reminder = ReminderModel(reminderDate = "31/12/2026")
        assertTrue(RecurringSchedule.isDue(reminder, "01/01/2027"))
        assertTrue(RecurringSchedule.isDue(reminder, "31/12/2026"))
        assertFalse(RecurringSchedule.isDue(reminder, "30/12/2026"))
        assertFalse(RecurringSchedule.isDue(reminder.copy(status = "selesai"), "01/01/2027"))
        assertFalse(RecurringSchedule.isDue(reminder.copy(reminderDate = "invalid"), "01/01/2027"))
    }
}
