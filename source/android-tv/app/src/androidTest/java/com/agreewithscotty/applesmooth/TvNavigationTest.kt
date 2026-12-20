package com.agreewithscotty.applesmooth

import android.content.Intent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.agreewithscotty.applesmooth.data.SessionStore
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TvNavigationTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun resetSession() {
        SessionStore(context).signOut()
    }

    @Test
    fun unsignedLaunchShowsSignIn() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithTag("screen-signin").assertIsDisplayed()
        }
    }

    @Test
    fun seededSessionOpensHomeAndSurvivesRelaunch() {
        SessionStore.seedForTests(context)
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithTag("screen-home").assertIsDisplayed()
            compose.onNodeWithTag("screen-signin").assertDoesNotExist()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNodeWithTag("screen-home").assertIsDisplayed()
            compose.onNodeWithTag("screen-signin").assertDoesNotExist()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun dpadNavigatesEveryBoard() {
        SessionStore.seedForTests(context)
        ActivityScenario.launch<MainActivity>(
            Intent(context, MainActivity::class.java),
        ).use {
            waitFor("screen-home")
            val boards = listOf(
                "nav-shows" to "screen-shows",
                "nav-movies" to "screen-movies",
                "nav-collections" to "screen-collections",
                "nav-sports" to "screen-sports",
                "nav-upnext" to "screen-upnext",
                "nav-progress" to "screen-progress",
                "nav-search" to "screen-search",
                "nav-settings" to "screen-settings",
                "nav-home" to "screen-home",
            )
            boards.forEach { (nav, screen) ->
                compose.onNodeWithTag(nav).performSemanticsAction(SemanticsActions.RequestFocus)
                compose.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
                waitFor(screen)
                compose.onNodeWithTag(screen).assertIsDisplayed()
            }
            compose.onNodeWithTag("nav-search").performSemanticsAction(SemanticsActions.RequestFocus)
            compose.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
            waitFor("screen-search")
            compose.onNodeWithTag("search-severance").performSemanticsAction(SemanticsActions.RequestFocus)
            compose.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
            compose.onNodeWithTag("screen-search").assertIsDisplayed()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    private fun waitFor(tag: String) {
        compose.waitUntil(30_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
