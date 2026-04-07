package com.example.futbolito_pocket.physics

data class Ball(
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float = 18f
)