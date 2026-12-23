package com.yuch.aturdana.features

import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.yuch.aturdana.R
import com.yuch.aturdana.view.AddReminderActivity
import com.yuch.aturdana.view.CariTransaksiActivity
import com.yuch.aturdana.view.CopyBudgetActivity
import com.yuch.aturdana.view.MoneyEditText
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FinanceFeaturesTest {
    @Test fun recurringIncomeDraftSurvivesRecreationWithoutRecordingTransaction() {
        ActivityScenario.launch(AddReminderActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<EditText>(R.id.et_reminder_description).setText("Gaji bulanan")
                activity.findViewById<MoneyEditText>(R.id.et_reminder_amount).setMoneyValue(5000000.0)
                activity.findViewById<MaterialAutoCompleteTextView>(R.id.reminder_type).setText("Pendapatan", false)
                activity.findViewById<MaterialAutoCompleteTextView>(R.id.reminder_category).setText("Gaji", false)
                activity.findViewById<MaterialAutoCompleteTextView>(R.id.reminder_repeat).setText("Bulanan", false)
                activity.findViewById<TextView>(R.id.reminder_due_date).text = "31/01/2027"
            }
            scenario.recreate()
            scenario.onActivity { activity ->
                assertEquals("Gaji bulanan", activity.findViewById<EditText>(R.id.et_reminder_description).text.toString())
                assertEquals(5000000.0, activity.findViewById<MoneyEditText>(R.id.et_reminder_amount).getCleanDoubleValue().toDouble(), 0.0)
                assertEquals("Pendapatan", activity.findViewById<EditText>(R.id.reminder_type).text.toString())
                assertEquals("Gaji", activity.findViewById<EditText>(R.id.reminder_category).text.toString())
                assertEquals("Bulanan", activity.findViewById<EditText>(R.id.reminder_repeat).text.toString())
                assertEquals("31/01/2027", activity.findViewById<TextView>(R.id.reminder_due_date).text.toString())
            }
        }
    }

    @Test fun advancedFiltersRejectReversedAmountRangeAndCanBeReset() {
        ActivityScenario.launch(CariTransaksiActivity::class.java).use {
            onView(withId(R.id.search_notes)).perform(replaceText("internet"), closeSoftKeyboard())
            onView(withId(R.id.button_advanced_filter)).perform(click())
            onView(withId(R.id.filter_minimum)).perform(scrollTo(), replaceText("50000"), closeSoftKeyboard())
            onView(withId(R.id.filter_maximum)).perform(scrollTo(), replaceText("10000"), closeSoftKeyboard())
            onView(withText("Terapkan")).perform(click())
            onView(withId(R.id.filter_maximum)).check(matches(hasErrorText("Maksimum harus lebih besar atau sama dengan minimum")))
            onView(withText("Reset")).perform(click())
            onView(withId(R.id.filter_minimum)).check(matches(withText("")))
            onView(withId(R.id.filter_maximum)).check(matches(withText("")))
            onView(withText("Terapkan")).perform(click())
            onView(withId(R.id.tvFilterAll)).perform(click())
            onView(withId(R.id.search_notes)).check(matches(withText("")))
            onView(withId(R.id.tvDate)).check(matches(withText("Semua tanggal")))
        }
    }

    @Test fun budgetCopyRetainsDestinationWhenRecreated() {
        ActivityScenario.launch(CopyBudgetActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<Spinner>(R.id.target_month).setSelection(0)
                activity.findViewById<EditText>(R.id.target_year).setText("2027")
            }
            scenario.recreate()
            scenario.onActivity { activity ->
                assertEquals(0, activity.findViewById<Spinner>(R.id.target_month).selectedItemPosition)
                assertEquals("2027", activity.findViewById<EditText>(R.id.target_year).text.toString())
                assertFalse(activity.findViewById<android.widget.Button>(R.id.button_save).isEnabled)
            }
        }
    }
}
