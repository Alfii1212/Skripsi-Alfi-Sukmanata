package com.yuch.aturdana.navigation

import android.Manifest
import android.graphics.Rect
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.descendants
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.yuch.aturdana.R
import com.yuch.aturdana.ui.AppMotion
import com.yuch.aturdana.view.main.MainActivity
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class NavigationMotionTest {
    @Test fun interruptedIndicatorContinuesFromItsCurrentPosition() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            settle()
            val interrupted = CountDownLatch(1)
            val failure = AtomicReference<Throwable?>()
            scenario.onActivity { activity ->
                assumeTrue(AppMotion.enabled(activity))
                val navigation = activity.findViewById<BottomNavigationView>(R.id.bottomNavigation)
                val focus = activity.findViewById<View>(R.id.navigation_focus)
                val start = focus.translationX
                val deadline = SystemClock.uptimeMillis() + 3000
                navigation.selectedItemId = R.id.akunFragment
                focus.postOnAnimation(object : Runnable {
                    override fun run() {
                        try {
                            if (focus.translationX > start + 1f) {
                                val current = focus.translationX
                                navigation.selectedItemId = R.id.budgetFragment
                                assertEquals("Retargeting must not reset the indicator position", current, focus.translationX, 0.5f)
                                interrupted.countDown()
                            } else {
                                check(SystemClock.uptimeMillis() < deadline) { "Indicator never started moving" }
                                focus.postOnAnimation(this)
                            }
                        } catch (error: Throwable) {
                            failure.set(error)
                            interrupted.countDown()
                        }
                    }
                })
            }
            assertTrue("Animation did not respond", interrupted.await(5, TimeUnit.SECONDS))
            failure.get()?.let { throw it }
            settle()
            assertAligned(scenario, R.id.budgetFragment)
            capture("navigation-focus-budget.png")
            scenario.onActivity { it.delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO }
            settle()
            assertAligned(scenario, R.id.budgetFragment)
            capture("navigation-focus-light.png")
            scenario.onActivity { it.delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_YES }
            settle()
            assertAligned(scenario, R.id.budgetFragment)
            capture("navigation-focus-dark.png")
            scenario.recreate()
            settle()
            assertAligned(scenario, R.id.budgetFragment)
            scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.homeFragment }
            settle()
            assertAligned(scenario, R.id.homeFragment)
            capture("navigation-focus-home.png")
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 29)
    fun disabledMotionKeepsFocusAlignedAfterResume() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val resolver = instrumentation.targetContext.contentResolver
        val scale = Settings.Global.getString(resolver, Settings.Global.ANIMATOR_DURATION_SCALE)
        instrumentation.uiAutomation.adoptShellPermissionIdentity(Manifest.permission.WRITE_SECURE_SETTINGS)
        try {
            assertTrue(Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f))
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                settle()
                scenario.onActivity { activity ->
                    assertFalse(AppMotion.enabled(activity))
                    activity.findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.akunFragment
                }
                settle()
                assertAligned(scenario, R.id.akunFragment)
                scenario.moveToState(Lifecycle.State.CREATED)
                scenario.moveToState(Lifecycle.State.RESUMED)
                settle()
                assertAligned(scenario, R.id.akunFragment)
                scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.homeFragment }
                settle()
                assertAligned(scenario, R.id.homeFragment)
            }
        } finally {
            Settings.Global.putString(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
            instrumentation.uiAutomation.dropShellPermissionIdentity()
        }
    }

    private fun settle() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        instrumentation.uiAutomation.waitForIdle(300, 5000)
    }

    private fun assertAligned(scenario: ActivityScenario<MainActivity>, destination: Int) {
        scenario.onActivity { activity ->
            val navigation = activity.findViewById<BottomNavigationView>(R.id.bottomNavigation)
            val focus = activity.findViewById<View>(R.id.navigation_focus)
            val focusBounds = Rect()
            val iconBounds = Rect()
            val labelBounds = Rect()
            val item = navigation.findViewById<ViewGroup>(destination)
            val icon = item.descendants.filterIsInstance<ImageView>().first { it.drawable != null }
            val label = item.descendants.filterIsInstance<TextView>().first { it.visibility == View.VISIBLE }
            assertEquals(destination, navigation.selectedItemId)
            assertTrue(focus.getGlobalVisibleRect(focusBounds))
            assertTrue(icon.getGlobalVisibleRect(iconBounds))
            assertTrue(label.getGlobalVisibleRect(labelBounds))
            assertEquals(iconBounds.exactCenterX(), focusBounds.exactCenterX(), 2f)
            assertEquals(iconBounds.exactCenterY(), focusBounds.exactCenterY(), 2f)
            assertTrue("Focus must leave room for the label", focusBounds.bottom < labelBounds.top)
        }
    }

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        File(instrumentation.targetContext.cacheDir, name).outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }
}
