package dev.erencansever.sailwise.ui.sailings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.erencansever.sailwise.domain.model.Sailing
import dev.erencansever.sailwise.domain.result.DataError
import dev.erencansever.sailwise.ui.theme.SailwiseTheme
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The stateless screen is driven with hand-made states; user actions must come out as events. */
@RunWith(AndroidJUnit4::class)
class SailingsContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 20)
    private val events = mutableListOf<SailingsEvent>()
    private val clicked = mutableListOf<Sailing>()

    @Before
    fun setUp() {
        // Every interaction also runs Android's Accessibility Test Framework checks (touch targets, contrast, labels).
        composeRule.enableAccessibilityChecks()
    }

    private fun show(
        list: SailingsListState,
        query: String = "",
        hideCancelled: Boolean = false,
        offlineDataFrom: Instant? = null,
    ) = composeRule.setContent {
        // A controlled text field shows whatever the state says, so the test applies QueryChanged
        // like the ViewModel would; with a frozen state the field would reset and report "" again.
        var state by remember {
            mutableStateOf(
                SailingsUiState(
                    today = today,
                    dates = (0L until 7L).map(today::plusDays),
                    selectedDate = today,
                    query = query,
                    hideCancelled = hideCancelled,
                    list = list,
                    isRefreshing = false,
                    transientError = null,
                    offlineDataFrom = offlineDataFrom,
                ),
            )
        }
        SailwiseTheme {
            SailingsContent(
                uiState = state,
                onEvent = { event ->
                    events += event
                    if (event is SailingsEvent.QueryChanged) state = state.copy(query = event.query)
                },
                onSailingClick = { clicked += it },
            )
        }
    }

    private val sailings = SailingsPreviewData.sailings

    /** Scrolls the sailings list to the item showing [text]: on small screens not every card fits. */
    private fun scrollListTo(text: String) =
        composeRule.onNodeWithTag(SailingsTestTags.LIST).performScrollToNode(hasText(text))

    @Test
    fun showsEachSailingWithItsStatus() {
        show(SailingsListState.Content(sailings))

        composeRule.onNodeWithText("3 sailings").assertIsDisplayed()
        listOf("On time", "+40 min", "Cancelled").forEach { status ->
            scrollListTo(status)
            composeRule.onNodeWithText(status).assertIsDisplayed()
        }
    }

    @Test
    fun tappingACardOpensThatSailing() {
        show(SailingsListState.Content(sailings))

        scrollListTo("Copenhagen → Oslo")
        composeRule.onNodeWithText("Copenhagen → Oslo").performClick()

        assertEquals(listOf(sailings[1]), clicked)
    }

    @Test
    fun typingAndDateChipsAreReportedAsEvents() {
        show(SailingsListState.Content(sailings))

        composeRule.onNode(hasSetTextAction()).performTextInput("oslo")
        composeRule.onNodeWithText("Tomorrow").performClick()

        assertEquals(
            listOf(SailingsEvent.QueryChanged("oslo"), SailingsEvent.DateSelected(today.plusDays(1))),
            events,
        )
    }

    @Test
    fun errorStateExplainsTheProblemAndRetries() {
        show(SailingsListState.Error(DataError.Network))

        composeRule.onNodeWithText("Check your internet connection and try again.").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()

        assertEquals(listOf(SailingsEvent.Retry), events)
    }

    @Test
    fun noMatchesSuggestsShowingCancelledOnlyWhenTheyAreHidden() {
        show(SailingsListState.NoMatches, query = "kiel", hideCancelled = true)

        composeRule.onNodeWithText("Try a different search, or show cancelled sailings.").assertIsDisplayed()
    }

    @Test
    fun offlineBannerIsShownForCachedData() {
        show(SailingsListState.Content(sailings), offlineDataFrom = Instant.parse("2026-12-20T07:00:00Z"))

        composeRule.onNodeWithText("Offline · showing data from", substring = true).assertIsDisplayed()
    }
}
