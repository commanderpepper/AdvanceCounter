package com.commanderpepper.advancecounter.ui

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.commanderpepper.advancecounter.ui.deletecounterdialog.DeleteCounterDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
// Measures real text, so the buttons stack as they do on a phone
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DeleteCounterDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private val clicks = mutableListOf<String>()

    private fun show() = compose.setContent {
        DeleteCounterDialog(onConfirmClick = { clicks += "delete" }, onDismissRequest = { clicks += "keep" })
    }

    private fun button(text: String) = compose.onNode(hasText(text) and hasClickAction())

    private fun bounds(text: String): DpRect = button(text).getUnclippedBoundsInRoot()

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun stackedButtons_keepDoNotDeleteOnTop() {
        show()
        val keep = bounds("Do Not Delete")
        val delete = bounds("Delete Counter")
        assertTrue("$keep $delete", keep.bottom <= delete.top)
    }

    @Test
    @Config(qualifiers = "w800dp-h1000dp")
    fun sideBySideButtons_keepDoNotDeleteOnTheLeft() {
        show()
        assertEquals(bounds("Do Not Delete").top, bounds("Delete Counter").top)
        assertTrue(bounds("Do Not Delete").right <= bounds("Delete Counter").left)
    }

    @Test
    fun eachButton_doesWhatItSays() {
        show()
        button("Do Not Delete").performClick()
        button("Delete Counter").performClick()
        assertEquals(listOf("keep", "delete"), clicks)
    }
}
