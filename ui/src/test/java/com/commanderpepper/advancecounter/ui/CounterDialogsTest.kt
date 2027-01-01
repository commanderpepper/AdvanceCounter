package com.commanderpepper.advancecounter.ui

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.commanderpepper.advancecounter.model.ui.AddCounterState
import com.commanderpepper.advancecounter.model.ui.editcounter.EditCounterState
import com.commanderpepper.advancecounter.model.ui.editcounter.ExistingCounterState
import com.commanderpepper.advancecounter.ui.addcounterdialog.AddCounterDialog
import com.commanderpepper.advancecounter.ui.editcounterdialog.EditCounterDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowToast

private const val TOO_BIG = "99999999999999999999"

/** What the Add and Edit dialogs do with the numbers typed into them when the user confirms. */
@RunWith(AndroidJUnit4::class)
class CounterDialogsTest {
    @get:Rule
    val compose = createComposeRule()

    private var added: AddCounterState? = null
    private var edited: EditCounterState? = null

    // Without scrolling, text for a field that's off screen goes into the one typed in before it
    private fun type(field: String, text: String) {
        compose.onNode(hasText(field) and hasSetTextAction()).performScrollTo().performTextReplacement(text)
    }

    private fun confirmAdd(value: String, step: String = "1", threshold: String = "3") {
        compose.setContent { AddCounterDialog(onDismissRequest = {}, onConfirmClick = { added = it }) }
        type("Name", "Rounds")
        type("Starting Value", value)
        type("Step", step)
        type("Threshold", threshold)
        compose.onNodeWithText("Yeah, thanks").performClick()
        compose.waitForIdle()
    }

    private fun confirmEdit(value: String = "7", step: String = "1", threshold: String = "3") {
        val existing = ExistingCounterState(
            counterId = 1, counterName = "Rounds", counterStep = "1", counterValue = "7", counterThreshold = "3"
        )
        compose.setContent { EditCounterDialog(existingCounterState = existing, onDismissRequest = {}, onConfirmClick = { edited = it }) }
        type("Value", value)
        type("Step", step)
        type("Threshold", threshold)
        compose.onNodeWithText("Save Changes").performClick()
        compose.waitForIdle()
    }

    private fun assertAdded(value: Long) =
        assertEquals(AddCounterState(name = "Rounds", value = value, step = 1, threshold = 3, relationship = 1), added)

    private fun assertRejected(message: String) {
        assertEquals(listOf(null, null), listOf(added, edited))
        assertEquals(message, ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun addWithANumber() {
        confirmAdd(value = "-5")
        assertAdded(-5)
    }

    @Test
    fun addWithABlankValueStartsAtZeroAsThePlaceholderSays() {
        confirmAdd(value = "")
        assertAdded(0)
    }

    @Test
    fun addRejectsAValueTooBigForALong() {
        confirmAdd(value = TOO_BIG)
        assertRejected("Value must be a number")
    }

    @Test
    fun addRejectsTwoMinusSigns() {
        confirmAdd(value = "--5")
        assertRejected("Value must be a number")
    }

    @Test
    fun addRejectsAStepTooBigForALong() {
        confirmAdd(value = "0", step = TOO_BIG)
        assertRejected("Step cannot be less than zero")
    }

    @Test
    fun addRejectsAThresholdTooBigForALong() {
        confirmAdd(value = "0", threshold = TOO_BIG)
        assertRejected("Threshold cannot be less than zero")
    }

    @Test
    fun addRejectsAZeroStep() {
        confirmAdd(value = "0", step = "0")
        assertRejected("Step cannot be less than zero")
    }

    @Test
    fun addRejectsABlankThreshold() {
        confirmAdd(value = "0", threshold = "")
        assertRejected("Threshold cannot be less than zero")
    }

    @Test
    fun editWithNumbers() {
        confirmEdit(value = "-9", step = "2", threshold = "4")
        assertEquals(EditCounterState(counterId = 1, counterName = "Rounds", counterStep = 2, counterValue = -9, counterThreshold = 4), edited)
    }

    @Test
    fun editRejectsABlankValue() {
        confirmEdit(value = "")
        assertRejected("Value must be a number")
    }

    @Test
    fun editRejectsAValueTooBigForALong() {
        confirmEdit(value = TOO_BIG)
        assertRejected("Value must be a number")
    }

    @Test
    fun editRejectsTwoMinusSigns() {
        confirmEdit(value = "--5")
        assertRejected("Value must be a number")
    }

    @Test
    fun editRejectsAStepTooBigForALong() {
        confirmEdit(step = TOO_BIG)
        assertRejected("Step cannot be less than zero")
    }

    @Test
    fun editRejectsAThresholdTooBigForALong() {
        confirmEdit(threshold = TOO_BIG)
        assertRejected("Threshold cannot be less than zero")
    }
}
