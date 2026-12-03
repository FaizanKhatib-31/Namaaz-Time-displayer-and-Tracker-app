package com.example.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

data class CompassReading(
    val headingDegrees: Float = 0f,
    val hasSensor: Boolean = true,
    val needsCalibration: Boolean = false,
    val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
)

class QiblaSensorController(
    context: Context,
    private val onReadingChanged: (CompassReading) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationVectorSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val gravityValues = FloatArray(3)
    private val geomagneticValues = FloatArray(3)

    private var hasGravity = false
    private var hasGeomagnetic = false
    private var hasInitializedHeading = false
    private var smoothedHeading = 0f
    private var currentAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
    private var declinationDegrees = 0f
    private var isStarted = false

    val hasRequiredSensors: Boolean
        get() = rotationVectorSensor != null || (accelerometerSensor != null && magnetometerSensor != null)

    fun updateCoordinates(latitude: Double, longitude: Double, altitudeMeters: Double = 0.0) {
        val field = GeomagneticField(
            latitude.toFloat(),
            longitude.toFloat(),
            altitudeMeters.toFloat(),
            System.currentTimeMillis()
        )
        declinationDegrees = field.declination
    }

    fun start() {
        if (isStarted) return
        if (!hasRequiredSensors) {
            onReadingChanged(CompassReading(headingDegrees = 0f, hasSensor = false, needsCalibration = false))
            return
        }

        isStarted = true
        if (rotationVectorSensor != null) {
            sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
            // Also observe magnetometer accuracy if available for calibration hints
            magnetometerSensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        } else {
            accelerometerSensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
            magnetometerSensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    fun stop() {
        if (!isStarted) return
        sensorManager.unregisterListener(this)
        isStarted = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                val magneticAzimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                emitAzimuth(magneticAzimuth)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                if (rotationVectorSensor == null) {
                    System.arraycopy(event.values, 0, gravityValues, 0, 3)
                    hasGravity = true
                    computeFallbackOrientation()
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                if (rotationVectorSensor == null) {
                    System.arraycopy(event.values, 0, geomagneticValues, 0, 3)
                    hasGeomagnetic = true
                    computeFallbackOrientation()
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
            currentAccuracy = accuracy
            val needsCal = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
            onReadingChanged(
                CompassReading(
                    headingDegrees = smoothedHeading,
                    hasSensor = true,
                    needsCalibration = needsCal,
                    accuracy = accuracy
                )
            )
        }
    }

    private fun computeFallbackOrientation() {
        if (!hasGravity || !hasGeomagnetic) return
        val success = SensorManager.getRotationMatrix(rotationMatrix, null, gravityValues, geomagneticValues)
        if (success) {
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            val magneticAzimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
            emitAzimuth(magneticAzimuth)
        }
    }

    private fun emitAzimuth(magneticAzimuthDegrees: Float) {
        val trueNorthAzimuth = QiblaCalculator.normalizeAngle(magneticAzimuthDegrees + declinationDegrees)
        smoothedHeading = if (!hasInitializedHeading) {
            hasInitializedHeading = true
            trueNorthAzimuth
        } else {
            QiblaCalculator.smoothAngle(smoothedHeading, trueNorthAzimuth, alpha = 0.18f)
        }

        val needsCal = currentAccuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
            currentAccuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW

        onReadingChanged(
            CompassReading(
                headingDegrees = smoothedHeading,
                hasSensor = true,
                needsCalibration = needsCal,
                accuracy = currentAccuracy
            )
        )
    }
}
