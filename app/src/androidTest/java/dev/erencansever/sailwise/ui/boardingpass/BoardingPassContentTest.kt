package dev.erencansever.sailwise.ui.boardingpass

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.erencansever.sailwise.domain.model.Trip
import dev.erencansever.sailwise.ui.sailings.SailingsPreviewData
import dev.erencansever.sailwise.ui.theme.SailwiseTheme
import java.time.Instant
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BoardingPassContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        composeRule.enableAccessibilityChecks()
    }

    @Test
    fun showsPassengerReferenceAndALabelledQrCode() {
        val sailing = SailingsPreviewData.sailings[0]
        val trip = Trip(
            bookingReference = "SLW-7K3Q9P", passengerName = "Çağrı Şengül", sailingId = sailing.id,
            origin = sailing.route.origin, destination = sailing.route.destination, vesselName = sailing.route.vesselName,
            departure = sailing.scheduledDeparture, duration = sailing.route.duration, bookedAt = Instant.EPOCH,
        )
        composeRule.setContent { SailwiseTheme { BoardingPassContent(BoardingPassUiState.Content(trip), onBack = {}) } }

        composeRule.onNodeWithText("Çağrı Şengül").assertIsDisplayed()
        composeRule.onNodeWithText("SLW-7K3Q9P").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("QR code for booking SLW-7K3Q9P").assertIsDisplayed()
    }

    @Test
    fun deletedTripShowsNotFound() {
        composeRule.setContent { SailwiseTheme { BoardingPassContent(BoardingPassUiState.NotFound, onBack = {}) } }

        composeRule.onNodeWithText("Boarding pass not found").assertIsDisplayed()
    }
}
