package dev.erencansever.sailwise.ui.trips

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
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
class TripsContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<TripsEvent>()
    private val opened = mutableListOf<Trip>()

    private fun trip(reference: String, index: Int) = SailingsPreviewData.sailings[index].let { sailing ->
        Trip(
            bookingReference = reference, passengerName = "Eren", sailingId = sailing.id,
            origin = sailing.route.origin, destination = sailing.route.destination, vesselName = sailing.route.vesselName,
            departure = sailing.scheduledDeparture, duration = sailing.route.duration, bookedAt = Instant.EPOCH,
        )
    }

    private val upcoming = trip("SLW-AAAAAA", 0)
    private val past = trip("SLW-BBBBBB", 1)

    @Before
    fun setUp() {
        composeRule.enableAccessibilityChecks()
    }

    private fun show(state: TripsUiState) = composeRule.setContent {
        SailwiseTheme { TripsContent(state, onEvent = { events += it }, onTripClick = { opened += it }) }
    }

    @Test
    fun emptyStateExplainsHowToSaveATrip() {
        show(TripsUiState(isLoading = false))

        composeRule.onNodeWithText("No trips yet").assertIsDisplayed()
    }

    @Test
    fun tripsAreGroupedAndOpenTheirBoardingPass() {
        show(TripsUiState(isLoading = false, upcoming = listOf(TripItem(upcoming, null)), past = listOf(TripItem(past, null))))

        composeRule.onNodeWithText("Upcoming").assertIsDisplayed()
        composeRule.onNodeWithText("Past").assertIsDisplayed()
        composeRule.onNodeWithText("SLW-AAAAAA").performClick()

        assertEquals(listOf(upcoming), opened)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun screenReaderUsersCanDeleteWithoutSwiping() {
        show(TripsUiState(isLoading = false, upcoming = listOf(TripItem(upcoming, null))))

        val hasDeleteAction = SemanticsMatcher("has a 'Delete trip' action") { node ->
            node.config.getOrElseNullable(SemanticsActions.CustomActions) { null }.orEmpty().any { it.label == "Delete trip" }
        }
        composeRule.onNode(hasDeleteAction).performCustomAccessibilityActionWithLabel("Delete trip")

        assertEquals(listOf(TripsEvent.Delete(upcoming)), events)
    }
}
