package com.commanderpepper.advancecounter.ui.generic

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable

/**
 * The areas that content below the top app bar has to stay clear of.
 * The keyboard isn't included, because it's only used in dialogs, which move out of its way themselves.
 */
val contentInsets: WindowInsets
    @Composable
    get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)
