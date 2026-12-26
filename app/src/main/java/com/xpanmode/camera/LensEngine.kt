package com.xpanmode.camera

import android.graphics.Rect
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import kotlin.math.max
import kotlin.math.min

data class LensPreset(
    val mm: Int,
    val title: String
)

object LensEngine {

    val presets = listOf(
        LensPreset(15, "15mm"),
        LensPreset(24, "24mm"),
        LensPreset(46, "46mm"),
        LensPreset(72, "72mm"),
        LensPreset(135, "135mm")
    )

    fun selectCamera(
        lenses: List<LensInfo>,
        focalMm: Int
    ): LensInfo? {

        val allRear = lenses.filter {
            it.facing == CameraCharacteristics.LENS_FACING_BACK
        }

        val rear = allRear.filter {
            !it.physical
        }.ifEmpty {
            allRear
        }

        if (rear.isEmpty()) return null

        val ultraWide = rear.minByOrNull {
            it.focalLengths.minOrNull() ?: Float.MAX_VALUE
        }

        val main = rear.maxByOrNull {
            it.focalLengths.maxOrNull() ?: 0f
        }

        return if (focalMm <= 15) ultraWide else main
    }

    fun getCropRegion(
        manager: CameraManager,
        lens: LensInfo,
        focalMm: Int
    ): Rect? {

        return try {
            val characteristics =
                manager.getCameraCharacteristics(lens.logicalId)

            val activeArray =
                characteristics.get(
                    CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE
                ) ?: return null

            val maxZoom =
                characteristics.get(
                    CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM
                ) ?: 1f

            val baseEquivalent = if (focalMm <= 15) {
                13f
            } else {
                26f
            }

            val requestedZoom = if (focalMm <= 15) {
                1f
            } else {
                focalMm / baseEquivalent
            }

            val zoom = requestedZoom.coerceIn(1f, maxZoom)

            val centerX = activeArray.centerX()
            val centerY = activeArray.centerY()

            val halfWidth =
                (activeArray.width() / (2f * zoom)).toInt()

            val halfHeight =
                (activeArray.height() / (2f * zoom)).toInt()

            val left = max(activeArray.left, centerX - halfWidth)
            val top = max(activeArray.top, centerY - halfHeight)
            val right = min(activeArray.right, centerX + halfWidth)
            val bottom = min(activeArray.bottom, centerY + halfHeight)

            Rect(left, top, right, bottom)

        } catch (_: Exception) {
            null
        }
    }
}
