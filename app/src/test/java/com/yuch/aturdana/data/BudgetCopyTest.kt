package com.yuch.aturdana.data

import com.yuch.aturdana.data.pref.BudgetModel
import org.junit.Assert.*
import org.junit.Test

class BudgetCopyTest {
    private fun budget(category: String, amount: String, month: String = "12", year: String = "2026", user: String = "owner") =
        BudgetModel(category_id = category, amount = amount, month = month, year = year, user_id = user)

    @Test fun januaryCopiesDecemberOfPreviousYear() {
        val target = BudgetPeriod(1, 2027)
        assertEquals(BudgetPeriod(12, 2026), target.previous())
        val drafts = BudgetCopy.candidates(listOf(budget("Makan", "500000"), budget("Transport", "200000", year = "2025")), "owner", target)
        assertEquals(listOf(BudgetCopyDraft("Makan", 500000.0)), drafts)
    }

    @Test fun skipsExistingCategoriesOtherUsersInvalidAmountsAndLegacyDuplicates() {
        val budgets = listOf(budget("Makan", "500000"), budget("Makan", "600000"), budget("Kos", "1000000"),
            budget("Kos", "1200000", month = "01", year = "2027"), budget("Lain", "0"),
            budget("Invalid", "NaN"), budget("", "1000"), budget("Private", "200000", user = "other"))
        assertEquals(listOf(BudgetCopyDraft("Makan", 500000.0)), BudgetCopy.candidates(budgets, "owner", BudgetPeriod(1, 2027)))
    }

    @Test fun savesEditedAmountsToNewPeriodWithStableDistinctIds() {
        val target = BudgetPeriod(1, 2027)
        val drafts = listOf(BudgetCopyDraft("Makan", 750000.0), BudgetCopyDraft("Internet / Langganan", 300000.0))
        val updates = BudgetCopy.updates(drafts, "owner", target)
        assertEquals(2, updates.size)
        val makan = updates.values.filterIsInstance<Map<*, *>>().first { it["category_id"] == "Makan" }
        assertEquals("750000.0", makan["amount"])
        assertEquals("1", makan["month"])
        assertEquals("2027", makan["year"])
        assertEquals("owner", makan["user_id"])
        assertEquals(updates.keys, BudgetCopy.updates(drafts, "owner", target).keys)
        assertNotEquals(updates.keys, BudgetCopy.updates(drafts, "owner", BudgetPeriod(2, 2027)).keys)
        assertNotEquals(updates.keys, BudgetCopy.updates(drafts, "other", target).keys)
        assertTrue(updates.keys.all { it.matches(Regex("budgets/copy_[a-f0-9]{64}")) })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroBudgetBeforeWriting() {
        BudgetCopy.updates(listOf(BudgetCopyDraft("Makan", 0.0)), "owner", BudgetPeriod(1, 2027))
    }
}
