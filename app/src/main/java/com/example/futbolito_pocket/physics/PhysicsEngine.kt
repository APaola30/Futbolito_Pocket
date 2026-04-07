package com.example.futbolito_pocket.physics

import androidx.compose.ui.geometry.Rect
import com.example.futbolito_pocket.game.FieldLayout
import kotlin.math.abs
import kotlin.math.sqrt

object PhysicsEngine {

    private const val FRICTION = 0.985f
    private const val SENSOR_SCALE = 0.35f
    private const val RESTITUTION = 0.62f   // rebote
    private const val MAX_SPEED = 28f

    fun update(
        ball: Ball,
        ax: Float,
        ay: Float,
        layout: FieldLayout,
        obstacles: List<Rect>
    ): Ball {
        // Aplicar acelerómetro
        var vx = ball.vx + ax * SENSOR_SCALE
        var vy = ball.vy + ay * SENSOR_SCALE

        // Fricción
        vx *= FRICTION
        vy *= FRICTION

        // Limitar velocidad máxima
        val speed = sqrt(vx * vx + vy * vy)
        if (speed > MAX_SPEED) {
            vx = vx / speed * MAX_SPEED
            vy = vy / speed * MAX_SPEED
        }

        // Nueva posición
        var nx = ball.x + vx
        var ny = ball.y + vy

        val r = ball.radius
        val w = layout.width
        val h = layout.height
        val wall = layout.wallThickness

        // --- Colisión con paredes laterales ---
        if (nx - r < wall) {
            nx = wall + r
            vx = abs(vx) * RESTITUTION
        } else if (nx + r > w - wall) {
            nx = w - wall - r
            vx = -abs(vx) * RESTITUTION
        }

        // --- Colisión con paredes superior/inferior (fuera de portería) ---
        val goalL = layout.goalTopRect.left
        val goalR = layout.goalTopRect.right
        val goalDepth = layout.goalDepth

        // Pared superior
        if (ny - r < goalDepth) {
            // ¿Está en la portería superior?
            if (nx in goalL..goalR) {
                // Dejar pasar → se detecta gol en pantalla
                if (ny - r < 0f) {
                    ny = r
                    vy = abs(vy) * RESTITUTION
                }
            } else {
                ny = goalDepth + r
                vy = abs(vy) * RESTITUTION
            }
        }

        // Pared inferior
        val goalBottomTop = h - goalDepth
        if (ny + r > goalBottomTop) {
            if (nx in goalL..goalR) {
                if (ny + r > h) {
                    ny = h - r
                    vy = -abs(vy) * RESTITUTION
                }
            } else {
                ny = goalBottomTop - r
                vy = -abs(vy) * RESTITUTION
            }
        }

        // --- Colisión con obstáculos (barras) ---
        for (obs in obstacles) {
            val nearX = nx.coerceIn(obs.left, obs.right)
            val nearY = ny.coerceIn(obs.top, obs.bottom)
            val dx = nx - nearX
            val dy = ny - nearY
            val dist = sqrt(dx * dx + dy * dy)

            if (dist < r && dist > 0.001f) {
                val nx2 = dx / dist
                val ny2 = dy / dist
                // Empujar fuera
                val overlap = r - dist
                nx += nx2 * overlap
                ny += ny2 * overlap
                // Reflejar velocidad
                val dot = vx * nx2 + vy * ny2
                vx -= 2 * dot * nx2 * RESTITUTION
                vy -= 2 * dot * ny2 * RESTITUTION
            }
        }

        return Ball(x = nx, y = ny, vx = vx, vy = vy, radius = r)
    }
}