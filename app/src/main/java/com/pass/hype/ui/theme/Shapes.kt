package com.pass.hype.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Where a row sits in a group of connected rows. */
enum class GroupPosition { Single, First, Middle, Last }

private val Outer = 20.dp
private val Inner = 4.dp

/** Connected-group shape: big outer corners, small inner ones (rows are 2dp apart). */
fun GroupPosition.shape(): Shape = when (this) {
    GroupPosition.Single -> RoundedCornerShape(Outer)
    GroupPosition.First -> RoundedCornerShape(Outer, Outer, Inner, Inner)
    GroupPosition.Middle -> RoundedCornerShape(Inner)
    GroupPosition.Last -> RoundedCornerShape(Inner, Inner, Outer, Outer)
}

/** Position of item [index] in a group of [count]. */
fun groupPosition(index: Int, count: Int): GroupPosition = when {
    count == 1 -> GroupPosition.Single
    index == 0 -> GroupPosition.First
    index == count - 1 -> GroupPosition.Last
    else -> GroupPosition.Middle
}
