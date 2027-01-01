package com.commanderpepper.advancecounter.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The check that the Add and Edit dialogs use for a counter's value. */
@RunWith(AndroidJUnit4::class)
class IsNumberTest {

    @Test
    fun acceptsWholeNumbers() {
        listOf("0", "7", "007", "-5", "-0").forEach { assertTrue(it, it.isNumber()) }
    }

    @Test
    fun rejectsAnythingElse() {
        listOf("-", "1.5", "1,5", "+5", "5-", "abc", " 5", " ").forEach { assertFalse("'$it'", it.isNumber()) }
    }

    // A known bug: this crashes the app when the value is left blank
    @Test
    fun blankThrows_currentBehaviour() {
        assertThrows(NoSuchElementException::class.java) { "".isNumber() }
    }

    // Known bugs: the dialogs then call toLong() on these, which crashes the app
    @Test
    fun acceptsTwoMinusSigns_currentBehaviour() {
        assertTrue("--5".isNumber())
        assertThrows(NumberFormatException::class.java) { "--5".toLong() }
    }

    @Test
    fun acceptsANumberTooBigForALong_currentBehaviour() {
        assertTrue("99999999999999999999".isNumber())
        assertFalse("-99999999999999999999".isNumber())
    }
}
