package dev.erencansever.sailwise.ui.details

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.erencansever.sailwise.domain.model.Trip
import dev.erencansever.sailwise.ui.sailings.SailingsPreviewData
import dev.erencansever.sailwise.ui.theme.SailwiseTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SailingDetailsContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val delayed = SailingsPreviewData.sailings[1]
    private val cancelled = SailingsPreviewData.sailings[2]
    private val booked = mutableListOf<String>()
    private val opened = mutableListOf<String>()

    @Before
    fun setUp() {
        composeRule.enableAccessibilityChecks()
    }

    private fun show(content: SailingDetailsUiState.Content) = composeRule.setContent {
        SailwiseTheme {
            SailingDetailsContent(
                uiState = content,
                onBack = {},
                onRetry = {},
                onBook = { booked += it },
                onShowBoardingPass = { opened += it },
            )
        }
    }

    @Test
    fun savingATripRequiresAPassengerName() {
        show(SailingDetailsUiState.Content(delayed, canBook = true))

        composeRule.onNodeWithText("Add to My trips").performClick()
        composeRule.onNodeWithText("Save trip").assertIsNotEnabled()

        composeRule.onNode(hasSetTextAction()).performTextInput("Eren Cansever")
        composeRule.onNodeWithText("Save trip").assertIsEnabled().performClick()

        assertEquals(listOf("Eren Cansever"), booked)
    }

    @Test
    fun savedTripShowsItsReferenceAndOpensTheBoardingPass() {
        val trip = Trip(
            bookingReference = "SLW-ABCDEF", passengerName = "Eren", sailingId = delayed.id,
            origin = delayed.route.origin, destination = delayed.route.destination, vesselName = delayed.route.vesselName,
            departure = delayed.scheduledDeparture, duration = delayed.route.duration, bookedAt = Instant.EPOCH,
        )
        show(SailingDetailsUiState.Content(delayed, trip = trip, canBook = false))

        composeRule.onNodeWithText("SLW-ABCDEF").assertIsDisplayed()
        composeRule.onNodeWithText("Add to My trips").assertDoesNotExist()
        composeRule.onNodeWithText("Boarding pass").performClick()

        assertEquals(listOf("SLW-ABCDEF"), opened)
    }

    @Test
    fun cancelledSailingExplainsWhyAndCannotBeSaved() {
        show(SailingDetailsUiState.Content(cancelled, canBook = false))

        composeRule.onNodeWithText("Reason: Technical issue with the vessel").assertIsDisplayed()
        composeRule.onNodeWithText("Add to My trips").assertDoesNotExist()
    }
}
