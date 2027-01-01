package com.commanderpepper.advancecounter.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The checks that the Add and Edit dialogs use for a counter's value, step and threshold. */
class IsNumberTest {

    @Test
    fun acceptsWholeNumbers() {
        listOf("0", "7", "007", "-5", "-0", Long.MAX_VALUE.toString(), Long.MIN_VALUE.toString())
            .forEach { assertTrue(it, it.isNumber()) }
    }

    @Test
    fun rejectsAnythingElse() {
        listOf("", " ", " 5", "-", "--5", "-+5", "+5", "5-", "1.5", "1,5", "abc")
            .forEach { assertFalse("'$it'", it.isNumber()) }
    }

    @Test
    fun rejectsNumbersThatDoNotFitInALong() {
        listOf("9223372036854775808", "-9223372036854775809", "99999999999999999999")
            .forEach { assertFalse(it, it.isNumber()) }
    }

    @Test
    fun positiveNumbersStartAtOne() {
        listOf("1", "007", Long.MAX_VALUE.toString()).forEach { assertTrue(it, it.isPositiveNumber()) }
        listOf("", " ", "0", "-0", "-5", "+5", "1.5", "99999999999999999999").forEach { assertFalse("'$it'", it.isPositiveNumber()) }
    }
}
