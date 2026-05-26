package com.mrappmaker.mytv

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.sqrt
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sensor Fusion Processor — inspired by SmartMouse's Processing.java & MovementHandler.java.
 *
 * Combines gyroscope (fast, drifts) with accelerometer (slow, stable) using a
 * complementary filter to produce drift-free relative mouse deltas.
 *
 * Pipeline:
 *   Raw Gyro → Dead-zone filter → Complementary fusion with Accel →
 *   Adaptive sensitivity → Exponential smoothing → HID-range clamped output
 */
@Singleton
class SensorFusionProcessor @Inject constructor(@ApplicationContext context: Context) : SensorEventListener {

    // ── Callback ──────────────────────────────────────────────────────────────
    interface Listener {
        /** Called on each sensor cycle with relative mouse deltas. */
        fun onMouseDelta(dx: Int, dy: Int)
    }

    var listener: Listener? = null

    // ── Sensors ───────────────────────────────────────────────────────────────
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gyroscope: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    // ── Timing ────────────────────────────────────────────────────────────────
    private var lastTimestamp: Long = 0L
    private val NANO_TO_SEC = 1e-9f

    // ── Complementary filter state ────────────────────────────────────────────
    // Orientation estimate (pitch, yaw) in radians
    private var fusedPitch = 0f  // rotation around X-axis (nodding up/down)
    private var fusedYaw = 0f    // rotation around Y-axis (shaking left/right)

    // Previous fused values to compute deltas
    private var prevFusedPitch = 0f
    private var prevFusedYaw = 0f

    // Latest accelerometer readings (gravity reference)
    private var accelX = 0f
    private var accelY = 0f
    private var accelZ = 0f
    private var hasAccelData = false

    /**
     * Complementary filter coefficient.
     * High alpha (0.96-0.98) → trust gyro more (responsive, slight drift).
     * Low alpha → trust accel more (stable, sluggish).
     * 0.96 is a well-tested balance for air-mouse applications.
     */
    private val COMP_FILTER_ALPHA = 0.96f

    // ── Dead-zone ─────────────────────────────────────────────────────────────
    /** Angular velocity below this threshold (rad/s) is considered hand tremor. */
    private val DEAD_ZONE_THRESHOLD = 0.015f

    // ── Adaptive sensitivity ──────────────────────────────────────────────────
    /**
     * Base sensitivity multiplier.
     * Converts radians of angular change → pixels of mouse movement.
     * Tuned for 1920×1080 Fire TV screens.
     */
    private val BASE_SENSITIVITY = 800f

    // Velocity tiers (angular velocity magnitude in rad/s)
    private val PRECISION_THRESHOLD = 0.5f   // below: precision mode (×1.0)
    private val NORMAL_THRESHOLD = 2.0f      // below: normal mode (×2.5)
    // above NORMAL_THRESHOLD: flick mode (×5.0)

    private val PRECISION_MULTIPLIER = 1.0f
    private val NORMAL_MULTIPLIER = 2.5f
    private val FLICK_MULTIPLIER = 5.0f

    // ── Exponential Moving Average (EMA) smoothing ────────────────────────────
    /** Smoothing factor: 0.0=no change, 1.0=no smoothing. 0.4 removes hand tremor. */
    private val SMOOTHING_ALPHA = 0.4f
    private var smoothedDx = 0f
    private var smoothedDy = 0f

    // ── State ─────────────────────────────────────────────────────────────────
    private var isActive = false

    // ── Public API ────────────────────────────────────────────────────────────

    /** Start sensor listening. Call from onResume or when user activates mouse mode. */
    fun start() {
        if (gyroscope == null) return
        isActive = true
        lastTimestamp = 0L
        fusedPitch = 0f
        fusedYaw = 0f
        prevFusedPitch = 0f
        prevFusedYaw = 0f
        smoothedDx = 0f
        smoothedDy = 0f
        hasAccelData = false

        sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_GAME)
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    /** Stop sensor listening. Call from onPause or when user deactivates mouse mode. */
    fun stop() {
        isActive = false
        sensorManager.unregisterListener(this)
    }

    /** @return true if the gyroscope hardware is available. */
    val isGyroscopeAvailable: Boolean get() = gyroscope != null

    // ── SensorEventListener ───────────────────────────────────────────────────

    override fun onSensorChanged(event: SensorEvent?) {
        if (!isActive || event == null) return

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> processAccelerometer(event)
            Sensor.TYPE_GYROSCOPE -> processGyroscope(event)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No action needed
    }

    // ── Processing Pipeline ───────────────────────────────────────────────────

    /**
     * Cache the latest accelerometer readings.
     * The accel provides a gravity reference to correct gyro drift.
     */
    private fun processAccelerometer(event: SensorEvent) {
        accelX = event.values[0]
        accelY = event.values[1]
        accelZ = event.values[2]
        hasAccelData = true
    }

    /**
     * Main processing pipeline. Runs on each gyroscope sample (~200 Hz at SENSOR_DELAY_GAME).
     *
     * Steps:
     * 1. Compute dt from timestamps
     * 2. Apply dead-zone to angular velocity
     * 3. Integrate gyro → orientation (gyro-only estimate)
     * 4. Complementary filter: fuse with accel gravity reference
     * 5. Compute delta from previous fused orientation
     * 6. Apply adaptive sensitivity
     * 7. EMA smoothing
     * 8. Clamp to HID range and emit
     */
    private fun processGyroscope(event: SensorEvent) {
        val timestamp = event.timestamp

        if (lastTimestamp == 0L) {
            lastTimestamp = timestamp
            return
        }

        val dt = (timestamp - lastTimestamp) * NANO_TO_SEC
        lastTimestamp = timestamp

        // Sanity-check dt (skip if too large, e.g. after a pause)
        if (dt <= 0f || dt > 0.1f) return

        // ── Step 1: Read raw angular velocities ──
        // values[0] = ωx (pitch rate — nodding)
        // values[1] = ωy (yaw rate — shaking head)
        // values[2] = ωz (roll — tilting head sideways, unused for mouse)
        val omegaX = event.values[0]
        val omegaY = event.values[1]

        // ── Step 2: Dead-zone filter ──
        // Ignore hand micro-tremor below the threshold
        val filteredOmegaX = if (abs(omegaX) > DEAD_ZONE_THRESHOLD) omegaX else 0f
        val filteredOmegaY = if (abs(omegaY) > DEAD_ZONE_THRESHOLD) omegaY else 0f

        // ── Step 3: Gyro integration (trapezoidal would be better, but Euler is fine at 200Hz) ──
        val gyroPitch = fusedPitch + filteredOmegaX * dt
        val gyroYaw = fusedYaw + filteredOmegaY * dt

        // ── Step 4: Complementary filter with accelerometer ──
        if (hasAccelData) {
            // Derive pitch and yaw angles from gravity vector
            val accelMag = sqrt(accelX * accelX + accelY * accelY + accelZ * accelZ)
            if (accelMag > 0.1f) {
                // Accel-derived pitch: angle between gravity and the Z-axis projected onto XZ plane
                val accelPitch = kotlin.math.atan2(accelX, accelZ)
                // Accel-derived yaw: angle from Y component
                val accelYaw = kotlin.math.atan2(accelY, accelZ)

                // Complementary filter: trust gyro for fast changes, accel for drift correction
                fusedPitch = COMP_FILTER_ALPHA * gyroPitch + (1f - COMP_FILTER_ALPHA) * accelPitch
                fusedYaw = COMP_FILTER_ALPHA * gyroYaw + (1f - COMP_FILTER_ALPHA) * accelYaw
            } else {
                // Accel magnitude too low (free-fall?), trust gyro only
                fusedPitch = gyroPitch
                fusedYaw = gyroYaw
            }
        } else {
            // No accel data yet, use gyro only
            fusedPitch = gyroPitch
            fusedYaw = gyroYaw
        }

        // ── Step 5: Compute orientation deltas ──
        val deltaPitch = fusedPitch - prevFusedPitch
        val deltaYaw = fusedYaw - prevFusedYaw
        prevFusedPitch = fusedPitch
        prevFusedYaw = fusedYaw

        // ── Step 6: Adaptive sensitivity ──
        // Map angular deltas to screen-space mouse movement
        // Yaw → horizontal (dx), Pitch → vertical (dy)
        // Negative yaw for natural left/right, negative pitch for natural up/down
        val angularSpeed = sqrt(filteredOmegaX * filteredOmegaX + filteredOmegaY * filteredOmegaY)
        val velocityMultiplier = when {
            angularSpeed < PRECISION_THRESHOLD -> PRECISION_MULTIPLIER
            angularSpeed < NORMAL_THRESHOLD -> NORMAL_MULTIPLIER
            else -> FLICK_MULTIPLIER
        }

        val rawDx = -deltaYaw * BASE_SENSITIVITY * velocityMultiplier
        val rawDy = -deltaPitch * BASE_SENSITIVITY * velocityMultiplier

        // ── Step 7: EMA smoothing ──
        smoothedDx += SMOOTHING_ALPHA * (rawDx - smoothedDx)
        smoothedDy += SMOOTHING_ALPHA * (rawDy - smoothedDy)

        // ── Step 8: Clamp to HID byte range and emit ──
        val dx = smoothedDx.toInt().coerceIn(-127, 127)
        val dy = smoothedDy.toInt().coerceIn(-127, 127)

        if (dx != 0 || dy != 0) {
            listener?.onMouseDelta(dx, dy)
        }
    }
}
