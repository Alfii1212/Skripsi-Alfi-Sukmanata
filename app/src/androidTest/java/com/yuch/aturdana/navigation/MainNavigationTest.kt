package com.yuch.aturdana.navigation

import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.yuch.aturdana.R
import com.yuch.aturdana.view.HomeFragment
import com.yuch.aturdana.view.main.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainNavigationTest {
    @Test fun profileShortcutCanReturnToHome() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.btnProfile)).perform(click())
            onView(withId(R.id.homeFragment)).perform(click())
            assertHome(scenario)
        }
    }

    @Test fun switchingTabsRepeatedlyKeepsHomeVisible() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            repeat(5) {
                listOf(R.id.akunFragment, R.id.budgetFragment, R.id.reminderFragment, R.id.homeFragment).forEach { id ->
                    onView(withId(id)).perform(click())
                }
                assertHome(scenario)
            }
        }
    }

    @Test fun rapidTabChangesFinishOnTheSelectedScreen() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val navigation = activity.findViewById<BottomNavigationView>(R.id.bottomNavigation)
                repeat(8) {
                    listOf(R.id.akunFragment, R.id.homeFragment, R.id.budgetFragment, R.id.reminderFragment).forEach {
                        navigation.selectedItemId = it
                    }
                }
                navigation.selectedItemId = R.id.homeFragment
            }
            InstrumentationRegistry.getInstrumentation().uiAutomation.waitForIdle(300, 5000)
            assertHome(scenario)
        }
    }

    @Test fun profileShortcutAndSavedTabsStillReturnHomeAfterRecreation() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.btnProfile)).perform(click())
            onView(withId(R.id.budgetFragment)).perform(click())
            onView(withId(R.id.akunFragment)).perform(click())
            scenario.recreate()
            onView(withId(R.id.homeFragment)).perform(click())
            assertHome(scenario)
        }
    }

    @Test fun systemBackFromAccountReturnsHome() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.btnProfile)).perform(click())
            pressBack()
            assertHome(scenario)
        }
    }

    @Test fun homeDoesNotRestoreLegacyAccountStack() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val host = activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment_activity_main) as NavHostFragment
                // Recreate the profile shortcut's previous navigation history.
                host.navController.navigate(R.id.akunFragment)
            }
            onView(withId(R.id.budgetFragment)).perform(click())
            scenario.recreate()
            onView(withId(R.id.homeFragment)).perform(click())
            assertHome(scenario)
        }
    }

    @Test fun reselectingHomeFromInsightClosesInsight() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.btnAi)).perform(androidx.test.espresso.action.ViewActions.scrollTo(), click())
            onView(withId(R.id.homeFragment)).perform(click())
            assertHome(scenario)
        }
    }

    private fun assertHome(scenario: ActivityScenario<MainActivity>) {
        scenario.onActivity { activity ->
            val host = activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment_activity_main) as NavHostFragment
            assertEquals("Destination must agree with the selected tab", R.id.homeFragment, host.navController.currentDestination?.id)
            assertEquals(R.id.homeFragment, activity.findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId)
            assertTrue("Home must be the visible fragment", host.childFragmentManager.primaryNavigationFragment is HomeFragment)
        }
        onView(withId(R.id.btnProfile)).check(matches(isDisplayed()))
    }
}
