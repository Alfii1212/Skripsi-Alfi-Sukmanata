package com.yuch.aturdana.guide

import org.junit.Assert.*
import org.junit.Test

class PracticeSessionTest {
    @Test fun incorrectTransactionKeepsExerciseOpenAndDoesNotRecordAnything() {
        val session = PracticeSession(PracticeLesson.RECORD)
        session.input = PracticeInput(amount = 0.0, type = "Pengeluaran", category = "Makan", note = "Makan siang")
        assertEquals(PracticeProblem.AMOUNT, session.act())
        assertEquals(PracticeStage.START, session.stage)
        assertTrue(session.recordedTransactions.isEmpty())
        session.input = session.input.copy(amount = 25000.0, type = "Pendapatan")
        assertEquals(PracticeProblem.TYPE, session.act())
        session.input = session.input.copy(type = "Pengeluaran")
        assertNull(session.act())
        assertEquals(25000.0, session.recordedTransactions.single().amountAsDouble, 0.0)
        session.act()
        assertEquals(1, session.recordedTransactions.size)
    }

    @Test fun editPreservesExistingTransactionIdentityAndCount() {
        val session = PracticeSession(PracticeLesson.EDIT)
        val original = session.recordedTransactions.single()
        session.input = session.input.copy(amount = 25000.0)
        assertNull(session.act())
        val edited = session.recordedTransactions.single()
        assertEquals(original.transactionId, edited.transactionId)
        assertEquals(original.source, edited.source)
        assertEquals(25000.0, edited.amountAsDouble, 0.0)
        assertEquals("20000", PracticeSession.originalTransaction.amount)
    }

    @Test fun scannedReceiptCannotBeRecordedBeforeReview() {
        val session = PracticeSession(PracticeLesson.SCAN)
        session.act()
        assertEquals(PracticeStage.REVIEW, session.stage)
        assertEquals(32000.0, session.input.amount!!, 0.0)
        assertFalse(session.input.reviewed)
        assertTrue(session.recordedTransactions.isEmpty())
        assertEquals(PracticeProblem.REVIEW, session.act())
        session.input = session.input.copy(reviewed = true)
        assertNull(session.act())
        assertEquals("scan", session.recordedTransactions.single().source)
        assertTrue(session.recordedTransactions.single().description!!.contains("es teh"))
    }

    @Test fun filtersActuallyChangeResultsAndRequireCombinedCriteria() {
        val session = PracticeSession(PracticeLesson.FILTER)
        assertEquals(3, session.filteredTransactions.size)
        session.input = PracticeInput(query = "internet", category = "Internet", source = "manual", minimum = 300000.0, maximum = 400000.0)
        assertEquals(PracticeProblem.SOURCE, session.act())
        assertTrue(session.filteredTransactions.isEmpty())
        session.input = session.input.copy(source = "scan")
        assertNull(session.act())
        assertEquals("internet-scan", session.filteredTransactions.single().transactionId)
        assertEquals(350000.0, session.filteredTransactions.sumOf { it.amountAsDouble }, 0.0)
        assertEquals(3, PracticeSession.searchTransactions.size)
    }

    @Test fun copyingBudgetsRequiresEditingAndKeepsSourceUnchanged() {
        val session = PracticeSession(PracticeLesson.BUDGET)
        assertTrue(session.copiedBudgets.isEmpty())
        session.act()
        assertEquals(500000.0, session.input.amount!!, 0.0)
        assertEquals(PracticeProblem.AMOUNT, session.act())
        session.input = session.input.copy(amount = 600000.0)
        assertNull(session.act())
        val budgets = session.copiedBudgets.values.map { it as Map<*, *> }
        assertEquals(2, budgets.size)
        assertTrue(budgets.all { it["month"] == "12" && it["year"] == "2026" })
        assertEquals("600000.0", budgets.first { it["category_id"] == "Makan" }["amount"])
        assertEquals("500000", PracticeSession.sourceBudgets.first().amount)
        assertTrue(PracticeSession.sourceBudgets.all { it.month == "11" })
    }

    @Test fun savingRecurringScheduleRequiresExplicitConfirmationToRecord() {
        val session = PracticeSession(PracticeLesson.RECURRING)
        assertFalse(session.confirmReminder())
        session.input = PracticeInput(amount = 275000.0, type = "Pengeluaran", category = "Internet", note = "Internet rumah", repeat = "monthly")
        assertNull(session.act())
        assertEquals(PracticeStage.SCHEDULED, session.stage)
        assertTrue(session.recordedTransactions.isEmpty())
        assertNull(session.nextReminderDate)
        assertEquals(PracticeProblem.CONFIRM, session.act())
        assertTrue(session.recordedTransactions.isEmpty())
        assertTrue(session.confirmReminder())
        assertEquals(1, session.recordedTransactions.size)
        assertEquals("14/12/2026", session.nextReminderDate)
        assertFalse(session.confirmReminder())
        assertEquals(1, session.recordedTransactions.size)
    }

    @Test fun replayStartsAnIndependentExercise() {
        val first = PracticeSession(PracticeLesson.EDIT)
        first.input = first.input.copy(amount = 25000.0)
        first.act()
        val replay = PracticeSession(PracticeLesson.EDIT)
        assertEquals(20000.0, replay.input.amount!!, 0.0)
        assertEquals(PracticeStage.START, replay.stage)
        assertEquals(PracticeStage.COMPLETE, first.stage)
    }
}
