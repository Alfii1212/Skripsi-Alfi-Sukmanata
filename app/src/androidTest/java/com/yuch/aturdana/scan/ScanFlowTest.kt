package com.yuch.aturdana.scan

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.widget.CheckBox
import android.widget.EditText
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuch.aturdana.R
import com.yuch.aturdana.view.AddActivity
import com.yuch.aturdana.view.MoneyEditText
import com.yuch.aturdana.view.ScanActivity
import org.hamcrest.Matchers.not
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ScanFlowTest {
    private var scenario: ActivityScenario<AddActivity>? = null

    @Before fun setUp() { Intents.init() }

    @After fun tearDown() {
        scenario?.close()
        Intents.release()
    }

    private fun scanResult(type: String = "receipt", missingDate: Boolean = false): Intent {
        val json = JSONObject().apply {
            put("document_type", type)
            put("document_count", 1)
            put("payment_status", "completed")
            put("currency", "IDR")
            put("amount", "43000")
            put("date", if (missingDate) JSONObject.NULL else "07/11/2026")
            put("time", "13:45")
            put("merchant", "Warung Contoh")
            for (key in listOf("sender", "recipient", "payment_method", "reference")) put(key, JSONObject.NULL)
            put("items", JSONArray(listOf("Nasi ayam x2 = Rp40.000", "Es teh x1 = Rp5.000")))
            put("adjustments", JSONArray(listOf("Diskon Rp2.000")))
            put("warnings", JSONArray())
        }
        return Intent().putExtra(ScanDraft.EXTRA_DRAFT, json.toString())
    }

    private fun openFormWithScan(result: Intent) {
        intending(hasComponent(ScanActivity::class.java.name))
            .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, result))
        scenario = ActivityScenario.launch(AddActivity::class.java)
        onView(withId(R.id.button_scan)).perform(click())
    }

    @Test fun receiptFillsOneEditableTransactionWithItemNotes() {
        openFormWithScan(scanResult())
        onView(withId(R.id.button_pengeluaran)).check(matches(isSelected()))
        onView(withId(R.id.button_pendapatan)).check(matches(not(isSelected())))
        scenario!!.onActivity { activity ->
            assertEquals(43000.0, activity.findViewById<MoneyEditText>(R.id.edittext_jumlah).getCleanDoubleValue().toDouble(), 0.0)
            val notes = activity.findViewById<EditText>(R.id.edittext_catatan)
            assertTrue(notes.text.contains("Nasi ayam x2 = Rp40.000"))
            assertTrue(notes.text.contains("Diskon Rp2.000"))
            assertEquals("07/11/2026", activity.findViewById<EditText>(R.id.datepicker_tanggal).text.toString())
            assertFalse(activity.findViewById<CheckBox>(R.id.scan_review).isChecked)
            notes.append("\nCatatan tambahan")
        }
        scenario!!.recreate()
        scenario!!.onActivity { activity ->
            assertTrue(activity.findViewById<EditText>(R.id.edittext_catatan).text.contains("Catatan tambahan"))
            assertEquals(43000.0, activity.findViewById<MoneyEditText>(R.id.edittext_jumlah).getCleanDoubleValue().toDouble(), 0.0)
            assertEquals(android.view.View.VISIBLE, activity.findViewById<CheckBox>(R.id.scan_review).visibility)
        }
        captureScreen("scan-form.png")
    }

    @Test fun transferLeavesIncomeExpenseChoiceToUser() {
        openFormWithScan(scanResult("bank_transfer"))
        onView(withId(R.id.button_pengeluaran)).check(matches(not(isSelected())))
        onView(withId(R.id.button_pendapatan)).check(matches(not(isSelected())))
        onView(withId(R.id.button_pendapatan)).perform(scrollTo(), click())
        onView(withId(R.id.button_pendapatan)).check(matches(isSelected()))
    }

    @Test fun missingDateStaysEmptyInsteadOfUsingToday() {
        openFormWithScan(scanResult(missingDate = true))
        scenario!!.onActivity { activity ->
            assertEquals("", activity.findViewById<EditText>(R.id.datepicker_tanggal).text.toString())
        }
    }

    @Test fun cancellingScanPreservesManualData() {
        intending(hasComponent(ScanActivity::class.java.name))
            .respondWith(Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null))
        scenario = ActivityScenario.launch(AddActivity::class.java)
        scenario!!.onActivity { activity ->
            activity.findViewById<MoneyEditText>(R.id.edittext_jumlah).setMoneyValue(12000.0)
            activity.findViewById<EditText>(R.id.edittext_catatan).setText("Catatan manual")
        }
        onView(withId(R.id.button_scan)).perform(click())
        onView(withText("Lanjut scan")).perform(click())
        scenario!!.onActivity { activity ->
            assertEquals(12000.0, activity.findViewById<MoneyEditText>(R.id.edittext_jumlah).getCleanDoubleValue().toDouble(), 0.0)
            assertEquals("Catatan manual", activity.findViewById<EditText>(R.id.edittext_catatan).text.toString())
        }
    }

    @Test fun scannerRequiresImageBeforeReading() {
        ActivityScenario.launch(ScanActivity::class.java).use {
            onView(withId(R.id.button_read)).check(matches(not(isEnabled())))
            onView(withId(R.id.button_camera)).check(matches(isEnabled()))
            onView(withId(R.id.button_gallery)).check(matches(isEnabled()))
            captureScreen("scan-picker.png")
        }
    }

    private fun captureScreen(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        File(instrumentation.targetContext.cacheDir, name).outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }
}
