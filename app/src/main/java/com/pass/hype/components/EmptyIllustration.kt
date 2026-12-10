package com.pass.hype.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.res.vectorResource
import com.pass.hype.R

/**
 * The empty-state illustration, repainted with the current theme's colours.
 * Each fixed colour in `empty_light.xml` is swapped for a colour-scheme role.
 */
@Composable
fun themedEmptyIllustration(): ImageVector {
    val source = ImageVector.vectorResource(R.drawable.empty_light)
    val colors = MaterialTheme.colorScheme
    val palette = mapOf(
        Color(0xFF0E0A11) to colors.onSurface,                          // line art
        Color(0xFF715390) to colors.primary,                            // main fill
        Color(0xFF8E515C) to colors.tertiary,                           // lamp, hair, dress
        Color(0xFF1B1026) to lerp(colors.primary, Color.Black, 0.7f),   // inside of the box
        Color(0xFFFFF7FF) to colors.onPrimary,                          // details on filled shapes
    )

    return remember(source, palette) { source.recolored(palette) }
}

private fun ImageVector.recolored(palette: Map<Color, Color>): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = defaultWidth,
        defaultHeight = defaultHeight,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight,
    )
    root.forEach { builder.addRecolored(it, palette) }
    return builder.build()
}

private fun ImageVector.Builder.addRecolored(node: VectorNode, palette: Map<Color, Color>) {
    fun Brush?.swap(): Brush? =
        if (this is SolidColor) palette[value]?.let { SolidColor(it) } ?: this else this

    when (node) {
        is VectorPath -> addPath(
            pathData = node.pathData,
            pathFillType = node.pathFillType,
            name = node.name,
            fill = node.fill.swap(),
            fillAlpha = node.fillAlpha,
            stroke = node.stroke.swap(),
            strokeAlpha = node.strokeAlpha,
            strokeLineWidth = node.strokeLineWidth,
            strokeLineCap = node.strokeLineCap,
            strokeLineJoin = node.strokeLineJoin,
            strokeLineMiter = node.strokeLineMiter,
            trimPathStart = node.trimPathStart,
            trimPathEnd = node.trimPathEnd,
            trimPathOffset = node.trimPathOffset,
        )

        is VectorGroup -> {
            addGroup(
                name = node.name,
                rotate = node.rotation,
                pivotX = node.pivotX,
                pivotY = node.pivotY,
                scaleX = node.scaleX,
                scaleY = node.scaleY,
                translationX = node.translationX,
                translationY = node.translationY,
                clipPathData = node.clipPathData,
            )
            node.forEach { addRecolored(it, palette) }
            clearGroup()
        }
    }
}
