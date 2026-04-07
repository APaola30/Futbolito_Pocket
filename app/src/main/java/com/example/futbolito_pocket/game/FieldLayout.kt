package com.example.futbolito_pocket.game

import androidx.compose.ui.geometry.Rect

data class FieldLayout(
    val width: Float,
    val height: Float
) {
    val ballRadius = width * 0.038f
    val wallThickness = width * 0.04f
    val goalWidth = width * 0.30f
    val goalDepth = height * 0.035f

    // Portería superior (arriba)
    val goalTopRect = Rect(
        left = (width - goalWidth) / 2f,
        top = 0f,
        right = (width + goalWidth) / 2f,
        bottom = goalDepth
    )

    // Portería inferior (abajo)
    val goalBottomRect = Rect(
        left = (width - goalWidth) / 2f,
        top = height - goalDepth,
        right = (width + goalWidth) / 2f,
        bottom = height
    )

    // Línea central
    val centerY = height / 2f
    val centerX = width / 2f
    val centerCircleRadius = width * 0.12f

    // Obstáculos (barras del futbolito) — 4 filas de barras
    fun getObstacleRects(): List<Rect> {
        val barHeight = height * 0.018f
        val barWidth = width * 0.10f
        val margin = wallThickness + width * 0.02f
        val usableWidth = width - margin * 2
        val obstacles = mutableListOf<Rect>()

        // Posiciones Y de las 4 filas de barras
        val rowYs = listOf(
            height * 0.18f,
            height * 0.34f,
            height * 0.56f,
            height * 0.72f
        )
        // Número de barras por fila
        val barsPerRow = listOf(3, 4, 4, 3)

        for ((rowIndex, rowY) in rowYs.withIndex()) {
            val count = barsPerRow[rowIndex]
            val spacing = usableWidth / count
            for (i in 0 until count) {
                val cx = margin + spacing * i + spacing / 2f
                obstacles.add(
                    Rect(
                        left = cx - barWidth / 2f,
                        top = rowY - barHeight / 2f,
                        right = cx + barWidth / 2f,
                        bottom = rowY + barHeight / 2f
                    )
                )
            }
        }
        return obstacles
    }

    // Límites de la pelota (sin salir de la cancha, considerando porterías)
    fun clampBall(bx: Float, by: Float): Pair<Float, Float> {
        val r = ballRadius
        val minX = wallThickness + r
        val maxX = width - wallThickness - r
        val minY = goalDepth + r
        val maxY = height - goalDepth - r
        return Pair(bx.coerceIn(minX, maxX), by.coerceIn(minY, maxY))
    }
}