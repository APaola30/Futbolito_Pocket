package com.example.futbolito_pocket.ui.theme



import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.futbolito_pocket.game.FieldLayout
import com.example.futbolito_pocket.physics.Ball
import com.example.futbolito_pocket.physics.PhysicsEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

// Colores del campo
private val FieldGreen = Color(0xFF2D8A4E)
private val FieldGreenDark = Color(0xFF1F6B39)
private val LineColor = Color(0xCCFFFFFF)
private val WallColor = Color(0xFF1A3A2A)
private val GoalColor = Color(0xFFFFD700)
private val BallColor = Color(0xFFF5F5F5)
private val BallShadow = Color(0x66000000)
private val ObstacleColor = Color(0xFFE8E8D0)
private val ScoreBg = Color(0xFF0D2B1A)

@Composable
fun FutbolitoScreen() {
    val context = LocalContext.current
    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }

    // Estado del sensor
    var accelX by remember { mutableFloatStateOf(0f) }
    var accelY by remember { mutableFloatStateOf(0f) }

    // Estado del juego
    var ball by remember { mutableStateOf(Ball(0f, 0f)) }
    var scoreTop by remember { mutableIntStateOf(0) }
    var scoreBottom by remember { mutableIntStateOf(0) }
    var goalFlashTop by remember { mutableStateOf(false) }
    var goalFlashBottom by remember { mutableStateOf(false) }
    var layout by remember { mutableStateOf<FieldLayout?>(null) }
    var obstacles by remember { mutableStateOf<List<Rect>>(emptyList()) }
    var initialized by remember { mutableStateOf(false) }

    // Registrar sensor de gravedad (más suave que acelerómetro crudo)
    DisposableEffect(Unit) {
        val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // X: inclinación izquierda/derecha, Y: inclinación arriba/abajo
                accelX = event.values[0]   // positivo = inclinar izquierda → pelota va izquierda
                accelY = event.values[1]   // positivo = inclinar atrás → pelota va arriba
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    // Loop de física a ~60fps
    LaunchedEffect(layout, initialized) {
        if (layout == null || !initialized) return@LaunchedEffect
        while (isActive) {
            val l = layout ?: break
            val obs = obstacles

            // Detectar gol ANTES de actualizar
            val prevBall = ball
            val newBall = PhysicsEngine.update(prevBall, -accelX, accelY, l, obs)

            // Gol en portería superior (pelota entra por arriba)
            if (newBall.y - newBall.radius < l.goalDepth &&
                newBall.x in l.goalTopRect.left..l.goalTopRect.right &&
                !goalFlashTop
            ) {
                scoreBottom++
                goalFlashBottom = true
                ball = Ball(l.width / 2f, l.height / 2f, 0f, 0f, newBall.radius)
                delay(1200)
                goalFlashBottom = false
            }
            // Gol en portería inferior (pelota entra por abajo)
            else if (newBall.y + newBall.radius > l.height - l.goalDepth &&
                newBall.x in l.goalBottomRect.left..l.goalBottomRect.right &&
                !goalFlashBottom
            ) {
                scoreTop++
                goalFlashTop = true
                ball = Ball(l.width / 2f, l.height / 2f, 0f, 0f, newBall.radius)
                delay(1200)
                goalFlashTop = false
            } else {
                ball = newBall
            }

            delay(16L) // ~60 FPS
        }
    }

    // Flash de gol
    val flashColorTop by animateColorAsState(
        targetValue = if (goalFlashTop) Color(0xFFFFD700) else Color.Transparent,
        animationSpec = tween(300), label = "flashTop"
    )
    val flashColorBottom by animateColorAsState(
        targetValue = if (goalFlashBottom) Color(0xFFFFD700) else Color.Transparent,
        animationSpec = tween(300), label = "flashBottom"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1F12)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Marcador
        ScoreBoard(scoreTop = scoreTop, scoreBottom = scoreBottom)

        // Campo de juego
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {
                val w = size.width
                val h = size.height

                // Inicializar layout
                if (!initialized || layout?.width != w) {
                    val newLayout = FieldLayout(w, h)
                    layout = newLayout
                    obstacles = newLayout.getObstacleRects()
                    if (!initialized) {
                        ball = Ball(w / 2f, h / 2f, 0f, 0f, newLayout.ballRadius)
                        initialized = true
                    }
                }

                val l = layout ?: return@Canvas

                // Fondo del campo con franjas
                drawFieldBackground(w, h)

                // Flash de gol
                if (goalFlashTop) {
                    drawRect(flashColorTop, topLeft = Offset(0f, 0f), size = Size(w, h * 0.15f))
                }
                if (goalFlashBottom) {
                    drawRect(flashColorBottom, topLeft = Offset(0f, h * 0.85f), size = Size(w, h * 0.15f))
                }

                // Porterías
                drawGoal(l.goalTopRect, isTop = true)
                drawGoal(l.goalBottomRect, isTop = false)

                // Líneas del campo
                drawFieldLines(w, h, l)

                // Obstáculos (barras)
                for (obs in obstacles) {
                    drawRoundRect(
                        color = ObstacleColor,
                        topLeft = Offset(obs.left, obs.top),
                        size = Size(obs.width, obs.height),
                        cornerRadius = CornerRadius(obs.height / 2f)
                    )
                    // Brillo en la barra
                    drawRoundRect(
                        color = Color(0x55FFFFFF),
                        topLeft = Offset(obs.left, obs.top),
                        size = Size(obs.width, obs.height * 0.4f),
                        cornerRadius = CornerRadius(obs.height / 2f)
                    )
                }

                // Paredes
                drawWalls(w, h, l)

                // Pelota
                val b = ball
                // Sombra
                drawCircle(BallShadow, radius = b.radius * 0.9f, center = Offset(b.x + 3f, b.y + 4f))
                // Pelota base
                drawCircle(BallColor, radius = b.radius, center = Offset(b.x, b.y))
                // Brillo
                drawCircle(
                    Color(0xCCFFFFFF),
                    radius = b.radius * 0.35f,
                    center = Offset(b.x - b.radius * 0.3f, b.y - b.radius * 0.3f)
                )
                // Detalle de pelota (líneas de fútbol)
                drawBallDetails(b.x, b.y, b.radius)
            }

            // Texto de GOL
            if (goalFlashTop || goalFlashBottom) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⚽ GOL!",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFD700)
                    )
                }
            }
        }

        // Info sensor
        Text(
            text = "Inclina el dispositivo para mover la pelota",
            color = Color(0xFF88BB99),
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

private fun DrawScope.drawFieldBackground(w: Float, h: Float) {
    // Franjas del campo
    val stripeCount = 8
    val stripeH = h / stripeCount
    for (i in 0 until stripeCount) {
        val color = if (i % 2 == 0) FieldGreen else FieldGreenDark
        drawRect(color, topLeft = Offset(0f, i * stripeH), size = Size(w, stripeH))
    }
}

private fun DrawScope.drawGoal(rect: Rect, isTop: Boolean) {
    // Red de portería
    drawRect(
        color = Color(0x44FFD700),
        topLeft = Offset(rect.left, rect.top),
        size = Size(rect.width, rect.height)
    )
    // Borde dorado
    drawRect(
        color = GoalColor,
        topLeft = Offset(rect.left, rect.top),
        size = Size(rect.width, rect.height),
        style = Stroke(width = 4f)
    )
    // Postes
    drawLine(GoalColor, Offset(rect.left, rect.top), Offset(rect.left, rect.bottom), strokeWidth = 5f)
    drawLine(GoalColor, Offset(rect.right, rect.top), Offset(rect.right, rect.bottom), strokeWidth = 5f)
    // Travesaño
    val crossY = if (isTop) rect.bottom else rect.top
    drawLine(GoalColor, Offset(rect.left, crossY), Offset(rect.right, crossY), strokeWidth = 5f)
}

private fun DrawScope.drawFieldLines(w: Float, h: Float, layout: FieldLayout) {
    val stroke = Stroke(width = 2.5f)
    // Línea central
    drawLine(LineColor, Offset(0f, layout.centerY), Offset(w, layout.centerY), strokeWidth = 2.5f)
    // Círculo central
    drawCircle(
        LineColor,
        radius = layout.centerCircleRadius,
        center = Offset(layout.centerX, layout.centerY),
        style = stroke
    )
    drawCircle(LineColor, radius = 5f, center = Offset(layout.centerX, layout.centerY))

    // Áreas
    val areaW = w * 0.5f
    val areaH = h * 0.10f
    val areaL = (w - areaW) / 2f
    // Área superior
    drawRect(LineColor, topLeft = Offset(areaL, layout.goalDepth), size = Size(areaW, areaH), style = stroke)
    // Área inferior
    drawRect(LineColor, topLeft = Offset(areaL, h - layout.goalDepth - areaH), size = Size(areaW, areaH), style = stroke)
}

private fun DrawScope.drawWalls(w: Float, h: Float, layout: FieldLayout) {
    val wall = layout.wallThickness
    // Laterales
    drawRect(WallColor, topLeft = Offset(0f, 0f), size = Size(wall, h))
    drawRect(WallColor, topLeft = Offset(w - wall, 0f), size = Size(wall, h))

    // Bordes de paredes superiores/inferiores (fuera de portería)
    val gL = layout.goalTopRect.left
    val gR = layout.goalTopRect.right
    val gD = layout.goalDepth

    // Superior izquierdo
    drawRect(WallColor, topLeft = Offset(0f, 0f), size = Size(gL, gD))
    // Superior derecho
    drawRect(WallColor, topLeft = Offset(gR, 0f), size = Size(w - gR, gD))
    // Inferior izquierdo
    drawRect(WallColor, topLeft = Offset(0f, h - gD), size = Size(gL, gD))
    // Inferior derecho
    drawRect(WallColor, topLeft = Offset(gR, h - gD), size = Size(w - gR, gD))

    // Líneas decorativas en las paredes
    val lineColor = Color(0xFF2A5040)
    for (y in 0 until (h / 20).toInt()) {
        drawLine(lineColor, Offset(0f, y * 20f), Offset(wall, y * 20f), strokeWidth = 1f)
        drawLine(lineColor, Offset(w - wall, y * 20f), Offset(w, y * 20f), strokeWidth = 1f)
    }
}

private fun DrawScope.drawBallDetails(cx: Float, cy: Float, r: Float) {
    val pentagons = Stroke(width = 1.5f)
    // Línea horizontal
    drawLine(Color(0xAA333333), Offset(cx - r * 0.5f, cy), Offset(cx + r * 0.5f, cy), strokeWidth = 1.5f)
    // Línea vertical
    drawLine(Color(0xAA333333), Offset(cx, cy - r * 0.5f), Offset(cx, cy + r * 0.5f), strokeWidth = 1.5f)
    // Arco izquierdo
    drawArc(
        color = Color(0xAA333333),
        startAngle = 150f, sweepAngle = 60f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.6f, cy - r * 0.6f),
        size = Size(r * 1.2f, r * 1.2f),
        style = pentagons
    )
}

@Composable
private fun ScoreBoard(scoreTop: Int, scoreBottom: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ScoreBg)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScoreBox(label = "🔵 Arriba", score = scoreTop)
        Text(
            text = "⚽ FUTBOLITO",
            color = Color(0xFF88EEB0),
            fontWeight = FontWeight.Black,
            fontSize = 14.sp
        )
        ScoreBox(label = "🔴 Abajo", score = scoreBottom)
    }
}

@Composable
private fun ScoreBox(label: String, score: Int) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(Color(0xFF1A3A25), RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Text(label, color = Color(0xFF88BB99), fontSize = 11.sp)
        Text(
            text = "$score",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Black
        )
    }
}