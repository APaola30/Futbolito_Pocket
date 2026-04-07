package com.example.futbolito_pocket.game

data class GameState(
    val scoreTop: Int = 0,
    val scoreBottom: Int = 0,
    val ballX: Float = 0f,
    val ballY: Float = 0f,
    val ballVx: Float = 0f,
    val ballVy: Float = 0f,
    val fieldWidth: Float = 0f,
    val fieldHeight: Float = 0f,
    val goalFlashTop: Boolean = false,
    val goalFlashBottom: Boolean = false
)