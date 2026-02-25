package me.thanish.prayers.widget.clock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath

/**
 * Utility for generating Material You-style polygon shapes using androidx.graphics.shapes.
 */
object ShapeGenerator {

    /**
     * Generates a 12-sided "Cookie" shape (scalloped circle) as a Bitmap.
     * Useful for RemoteViews.
     */
    fun generateCookieBitmap(width: Int, height: Int, color: Int): Bitmap {
        val radius = minOf(width, height) / 2f
        val centerX = width / 2f
        val centerY = height / 2f

        // 12-sided star with slight indentation makes a scalloped "cookie"
        val polygon = createStar(
            numVerticesPerRadius = 12,
            innerRadius = radius * 0.9f,
            radius = radius,
            centerX = centerX,
            centerY = centerY,
            rounding = CornerRounding(
                radius = radius * 0.2f,
                smoothing = 0.6f
            ),
            innerRounding = CornerRounding(
                radius = radius * 0.2f,
                smoothing = 0.6f
            )
        )

        return drawToBitmap(polygon, width, height, color)
    }

    /**
     * Generates a Hexagon shape as a Bitmap.
     * Useful for RemoteViews.
     */
    fun generateHexagonBitmap(width: Int, height: Int, color: Int): Bitmap {
        val radius = minOf(width, height) / 2f
        val centerX = width / 2f
        val centerY = height / 2f

        val polygon = RoundedPolygon(
            numVertices = 6,
            radius = radius,
            centerX = centerX,
            centerY = centerY,
            rounding = CornerRounding(
                radius = radius * 0.3f,
                smoothing = 0.6f
            )
        )

        // Rotate 30 degrees for flat top/bottom
        return drawToBitmap(polygon, width, height, color, rotationDegrees = 30f)
    }

    fun createStar(
        numVerticesPerRadius: Int,
        innerRadius: Float,
        radius: Float,
        centerX: Float,
        centerY: Float,
        rounding: CornerRounding,
        innerRounding: CornerRounding
    ): RoundedPolygon {
        val numVertices = numVerticesPerRadius * 2
        val vertices = FloatArray(numVertices * 2)
        var angle = -Math.PI.toFloat() / 2f
        val angleStep = (Math.PI.toFloat() * 2f) / numVertices

        for (i in 0 until numVertices) {
            val r = if (i % 2 == 0) radius else innerRadius
            vertices[i * 2] = centerX + r * kotlin.math.cos(angle)
            vertices[i * 2 + 1] = centerY + r * kotlin.math.sin(angle)
            angle += angleStep
        }

        val roundings = List(numVertices) { i ->
            if (i % 2 == 0) rounding else innerRounding
        }

        return RoundedPolygon(
            vertices = vertices,
            perVertexRounding = roundings,
            centerX = centerX,
            centerY = centerY
        )
    }

    private fun drawToBitmap(
        polygon: RoundedPolygon,
        width: Int,
        height: Int,
        color: Int,
        rotationDegrees: Float = 0f
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (rotationDegrees != 0f) {
            canvas.save()
            canvas.rotate(rotationDegrees, width / 2f, height / 2f)
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.style = Paint.Style.FILL
        }

        val path = polygon.toPath()
        canvas.drawPath(path, paint)

        if (rotationDegrees != 0f) {
            canvas.restore()
        }

        return bitmap
    }
}

/**
 * Returns a 12-sided "Cookie" shape implementation for Compose.
 */
fun materialCookieShape(): Shape = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val radius = minOf(size.width, size.height) / 2f
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val polygon = ShapeGenerator.createStar(
            numVerticesPerRadius = 12,
            innerRadius = radius * 0.9f,
            radius = radius,
            centerX = centerX,
            centerY = centerY,
            rounding = CornerRounding(radius = radius * 0.2f, smoothing = 0.6f),
            innerRounding = CornerRounding(radius = radius * 0.2f, smoothing = 0.6f)
        )
        return Outline.Generic(polygon.toPath().asComposePath())
    }
}

/**
 * Returns a Hexagon shape implementation for Compose.
 */
fun materialHexagonShape(): Shape = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val radius = minOf(size.width, size.height) / 2f
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val polygon = RoundedPolygon(
            numVertices = 6,
            radius = radius,
            centerX = centerX,
            centerY = centerY,
            rounding = CornerRounding(radius = radius * 0.3f, smoothing = 0.6f)
        )

        val path = polygon.toPath()
        val matrix = Matrix()
        matrix.postRotate(30f, centerX, centerY)
        path.transform(matrix)

        return Outline.Generic(path.asComposePath())
    }
}
