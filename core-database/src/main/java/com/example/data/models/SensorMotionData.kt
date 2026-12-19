package com.example.data.models

data class SensorMotionData(
    val pitch: Float = 0f,
    val roll: Float = 0f,
    val yaw: Float = 0f,
    val tiltMagnitude: Float = 0f,
    val activeMotionMode: String = "Stabilized Center",
    val isStabilized: Boolean = true
)
