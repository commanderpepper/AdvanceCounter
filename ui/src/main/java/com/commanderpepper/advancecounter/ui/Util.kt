package com.commanderpepper.advancecounter.ui

/** Whether toLong() works on this text. A leading plus sign isn't accepted. */
fun String.isNumber(): Boolean = startsWith('+').not() && toLongOrNull() != null

fun String.isPositiveNumber(): Boolean = isNumber() && toLong() > 0
