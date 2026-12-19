package com.picxy.messenger.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** PICXY corner geometry — one set of radii for the whole suite. */
object PicxyShapes {
    val xs = RoundedCornerShape(8.dp)    // keycaps, tiny chips
    val sm = RoundedCornerShape(12.dp)   // chips, inline controls
    val md = RoundedCornerShape(16.dp)   // cards, rows
    val lg = RoundedCornerShape(20.dp)   // panels, dialogs
    val xl = RoundedCornerShape(26.dp)   // floating bars, sheets
    val pill = RoundedCornerShape(100.dp)
}
