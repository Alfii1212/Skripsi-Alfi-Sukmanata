package com.yuch.aturdana.guide

import android.content.Context
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.yuch.aturdana.R
import com.yuch.aturdana.view.GuideActivity
import com.yuch.aturdana.view.MoneyEditText
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class GuidePracticeTest {
    private lateinit var scenario: ActivityScenario<GuideActivity>
    private var originalProgress: Set<String> = emptySet()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before fun openGuide() {
        val preferences = context.getSharedPreferences("guide_practice", Context.MODE_PRIVATE)
        originalProgress = preferences.getStringSet("completed", emptySet()).orEmpty().toSet()
        preferences.edit().remove("completed").commit()
        scenario = ActivityScenario.launch(GuideActivity::class.java)
        scenario.onActivity { it.delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO }
        onView(withId(R.id.guide_progress_text)).check(matches(withText("0 dari 6 misi selesai")))
    }

    @After fun closeGuide() {
        scenario.close()
        context.getSharedPreferences("guide_practice", Context.MODE_PRIVATE).edit().putStringSet("completed", originalProgress).commit()
    }

    private fun choose(title: Int) = onView(withText(title)).perform(scrollTo(), click())
    private fun act() = onView(withId(R.id.practice_action)).perform(scrollTo(), click())
    private fun money(id: Int, amount: Double) = scenario.onActivity { it.findViewById<MoneyEditText>(id).setMoneyValue(amount) }
    private fun text(id: Int, value: String) = scenario.onActivity { it.findViewById<EditText>(id).setText(value) }
    private fun select(id: Int, value: String) = scenario.onActivity {
        it.findViewById<MaterialAutoCompleteTextView>(id).setText(value, false)
    }
    private fun completed() {
        onView(withId(R.id.practice_feedback)).check(matches(withText(R.string.guide_success)))
        onView(withId(R.id.btnBack)).check(matches(isDisplayed()))
    }

    @Test fun recordsWithHelpfulFeedbackAndKeepsProgressOnReplay() {
        capture("guide-menu.png")
        choose(R.string.guide_record_title)
        onView(withId(R.id.practice_hint)).check(matches(not(isDisplayed())))
        act()
        onView(withId(R.id.practice_hint)).check(matches(withEffectiveVisibility(Visibility.VISIBLE)))
        onView(withId(R.id.practice_feedback)).check(matches(withText(R.string.guide_error_amount)))
        money(R.id.guide_amount, 25000.0)
        select(R.id.guide_type, "Pengeluaran")
        select(R.id.guide_category, "Makan")
        text(R.id.guide_note, "Makan siang")
        act()
        completed()
        onView(withId(R.id.practice_context)).check(matches(withText(containsString("975.000"))))
        capture("guide-record-result.png")
        act()
        scenario.onActivity { assertEquals("", it.findViewById<MoneyEditText>(R.id.guide_amount).text.toString()) }
        onView(withId(R.id.btnBack)).perform(click())
        onView(withId(R.id.guide_progress_text)).check(matches(withText("1 dari 6 misi selesai")))
        scenario.recreate()
        onView(withId(R.id.guide_progress_text)).check(matches(withText("1 dari 6 misi selesai")))
        scenario.onActivity { it.delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_YES }
        onView(withId(R.id.guide_progress_text)).check(matches(withText("1 dari 6 misi selesai")))
        capture("guide-menu-dark.png")
    }

    @Test fun editingRetainsDraftAcrossRecreation() {
        choose(R.string.guide_edit_title)
        money(R.id.guide_amount, 25000.0)
        scenario.recreate()
        scenario.onActivity { assertEquals(25000.0, it.findViewById<MoneyEditText>(R.id.guide_amount).getCleanDoubleValue().toDouble(), 0.0) }
        act()
        completed()
        onView(withId(R.id.practice_context)).check(matches(withText(containsString("Tetap 1 transaksi dengan ID yang sama"))))
    }

    @Test fun scanRequiresReviewAndRestoresCheckboxState() {
        choose(R.string.guide_scan_title)
        capture("guide-scan-example.png")
        act()
        act()
        onView(withId(R.id.practice_feedback)).check(matches(withText(R.string.guide_error_review)))
        onView(withId(R.id.guide_review)).perform(scrollTo(), click())
        scenario.recreate()
        onView(withId(R.id.guide_review)).check(matches(isChecked()))
        act()
        completed()
        onView(withId(R.id.practice_context)).check(matches(withText(containsString("32.000"))))
    }

    @Test fun searchShowsActualCombinedFilterResults() {
        choose(R.string.guide_filter_title)
        text(R.id.guide_query, "internet")
        select(R.id.guide_category, "Internet")
        select(R.id.guide_source, "Scan")
        money(R.id.guide_minimum, 300000.0)
        money(R.id.guide_maximum, 400000.0)
        act()
        completed()
        onView(withId(R.id.practice_context)).check(matches(withText(containsString("1 transaksi"))))
        onView(withId(R.id.practice_context)).check(matches(withText(containsString("Internet kantor"))))
    }

    @Test fun copiedBudgetCanBeEditedWithoutChangingSource() {
        choose(R.string.guide_budget_title)
        act()
        scenario.onActivity {
            assertEquals(500000.0, it.findViewById<MoneyEditText>(R.id.guide_amount).getCleanDoubleValue().toDouble(), 0.0)
            assertEquals(200000.0, it.findViewById<MoneyEditText>(R.id.guide_transport).getCleanDoubleValue().toDouble(), 0.0)
        }
        money(R.id.guide_amount, 600000.0)
        scenario.recreate()
        act()
        completed()
        onView(withId(R.id.practice_context)).check(matches(withText(containsString("Anggaran November tetap Rp500.000"))))
    }

    @Test fun reminderCancellationDoesNotRecordOrCompleteMission() {
        choose(R.string.guide_recurring_title)
        money(R.id.guide_amount, 275000.0)
        select(R.id.guide_type, "Pengeluaran")
        select(R.id.guide_category, "Internet")
        text(R.id.guide_note, "Internet rumah")
        select(R.id.guide_repeat, "Bulanan")
        act()
        onView(withId(R.id.practice_context)).check(matches(withText(containsString("Jumlah transaksi: 0"))))
        act()
        onView(withText(R.string.guide_cancel)).perform(click())
        scenario.recreate()
        onView(withId(R.id.practice_context)).check(matches(withText(containsString("Jumlah transaksi: 0"))))
        capture("guide-reminder-confirmation.png")
        act()
        onView(withText(R.string.guide_confirm_positive)).perform(click())
        completed()
        onView(withId(R.id.practice_context)).check(matches(withText(containsString("14/12/2026"))))
    }

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        instrumentation.uiAutomation.waitForIdle(300, 5000)
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        File(context.cacheDir, name).outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }
}
