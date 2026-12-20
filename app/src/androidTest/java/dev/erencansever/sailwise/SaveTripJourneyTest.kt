package dev.erencansever.sailwise

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * End to end through the real app: real Activity, navigation, ViewModels and Hilt graph;
 * only the repositories are fakes (see FakeDataModule).
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
class SaveTripJourneyTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() = hiltRule.inject()

    @Test
    fun saveTomorrowsSailing_thenOpenItsBoardingPass_andFindItInMyTrips() {
        // Tomorrow's 07:30 sailing is always in the future, so it can be booked whenever the test runs.
        composeRule.onNodeWithText("Tomorrow").performClick()
        composeRule.waitUntilAtLeastOneExists(hasText("Istanbul → Bursa"))
        composeRule.onAllNodesWithText("Istanbul → Bursa").onFirst().performClick()

        composeRule.onNodeWithText("Add to My trips").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("Eren Cansever")
        composeRule.onNodeWithText("Save trip").performClick()

        composeRule.onNodeWithText("In My trips").assertIsDisplayed()
        composeRule.onNodeWithText("SLW-TEST01").assertIsDisplayed()

        composeRule.onNodeWithText("Boarding pass").performClick()
        composeRule.onNodeWithContentDescription("QR code for booking SLW-TEST01").assertIsDisplayed()
        composeRule.onNodeWithText("Eren Cansever").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Back").performClick() // to details
        composeRule.onNodeWithContentDescription("Back").performClick() // to sailings
        composeRule.onNodeWithText("My trips").performClick()
        composeRule.onNodeWithText("SLW-TEST01").assertIsDisplayed()
    }
}
