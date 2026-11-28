package isetb.tp4.f1companion

import android.content.Context
import android.content.SharedPreferences
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.SoundPool
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.sqrt

class GMeterActivity : AppCompatActivity(), SensorEventListener {

    private enum class State { IDLE, CALIBRATION, SESSION }

    companion object {
        const val PREFS_NAME = "GMeterPrefs"
        const val KEY_BEST_G = "best_g"
        const val ALPHA = 0.8f
        const val GRAVITY = 9.81f
        const val CALIBRATION_NS = 2_000_000_000L
    }

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private lateinit var prefs: SharedPreferences
    private lateinit var soundPool: SoundPool
    private var beepId = 0

    private lateinit var tvStatus: TextView
    private lateinit var tvSessionG: TextView
    private lateinit var tvRecordG: TextView
    private lateinit var btnCalibrate: Button
    private lateinit var btnStartStop: Button

    private var state = State.IDLE
    private var record = 0f
    private var sessionPeak = 0f

    private var sumX = 0f
    private var sumY = 0f
    private var sumZ = 0f
    private var count = 0
    private var startTimestamp = 0L

    private var refX = 0f
    private var refY = 0f
    private var refZ = 0f
    private var ux = 0f
    private var uy = 0f
    private var uz = 0f

    private var fx = 0f
    private var fy = 0f
    private var fz = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gmeter)

        tvStatus = findViewById(R.id.tvGStatus)
        tvSessionG = findViewById(R.id.tvSessionG)
        tvRecordG = findViewById(R.id.tvRecordG)
        btnCalibrate = findViewById(R.id.btnCalibrate)
        btnStartStop = findViewById(R.id.btnStartStop)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer == null) {
            tvStatus.text = "No accelerometer on this device"
            btnCalibrate.isEnabled = false
        }

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        record = prefs.getFloat(KEY_BEST_G, 0f)
        tvRecordG.text = format(record)

        soundPool = SoundPool.Builder().setMaxStreams(1).build()
        beepId = soundPool.load(this, R.raw.record_beep, 1)

        btnCalibrate.setOnClickListener { startCalibration() }
        btnStartStop.setOnClickListener {
            if (state == State.SESSION) stopSession() else startSession()
        }
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
        val wasSession = state == State.SESSION
        if (wasSession) stopSession()
        state = State.IDLE
        btnStartStop.isEnabled = false
        if (!wasSession) tvStatus.text = "Not calibrated"
    }

    override fun onDestroy() {
        super.onDestroy()
        soundPool.release()
    }

    private fun format(g: Float): String = "%.2f g".format(g)

    private fun startCalibration() {
        if (state != State.IDLE) return
        sumX = 0f
        sumY = 0f
        sumZ = 0f
        count = 0
        startTimestamp = 0L
        btnStartStop.isEnabled = false
        tvStatus.text = "Calibrating... keep the phone still"
        state = State.CALIBRATION
    }

    private fun finishCalibration() {
        refX = sumX / count
        refY = sumY / count
        refZ = sumZ / count
        val norm = sqrt(refX * refX + refY * refY + refZ * refZ)
        ux = refX / norm
        uy = refY / norm
        uz = refZ / norm
        state = State.IDLE
        btnStartStop.isEnabled = true
        tvStatus.text = "Calibrated, ready"
    }

    private fun startSession() {
        fx = 0f
        fy = 0f
        fz = 0f
        sessionPeak = 0f
        tvSessionG.text = format(0f)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        btnStartStop.text = "Stop"
        btnCalibrate.isEnabled = false
        tvStatus.text = "Recording..."
        state = State.SESSION
    }

    private fun stopSession() {
        state = State.IDLE
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        btnStartStop.text = "Start"
        btnCalibrate.isEnabled = true
        tvSessionG.text = format(sessionPeak)
        if (sessionPeak > record) {
            record = sessionPeak
            prefs.edit().apply {
                putFloat(KEY_BEST_G, record)
                apply()
            }
            tvRecordG.text = format(record)
            soundPool.play(beepId, 1f, 1f, 1, 0, 1f)
            tvStatus.text = "New record!"
        } else {
            tvStatus.text = "Session finished"
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (state == State.IDLE) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        if (state == State.CALIBRATION) {
            handleCalibration(x, y, z, event.timestamp)
        } else {
            handleSession(x, y, z)
        }
    }

    private fun handleCalibration(x: Float, y: Float, z: Float, timestamp: Long) {
        if (count == 0) startTimestamp = timestamp
        sumX += x
        sumY += y
        sumZ += z
        count++
        if (timestamp - startTimestamp >= CALIBRATION_NS) finishCalibration()
    }

    private fun handleSession(x: Float, y: Float, z: Float) {
        val ax = x - refX
        val ay = y - refY
        val az = z - refZ
        val dot = ax * ux + ay * uy + az * uz
        val dx = ax - dot * ux
        val dy = ay - dot * uy
        val dz = az - dot * uz
        fx = ALPHA * fx + (1 - ALPHA) * dx
        fy = ALPHA * fy + (1 - ALPHA) * dy
        fz = ALPHA * fz + (1 - ALPHA) * dz
        val g = sqrt(fx * fx + fy * fy + fz * fz) / GRAVITY
        if (g > sessionPeak) sessionPeak = g
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}