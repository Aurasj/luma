package ro.aurasj.luma

import android.Manifest.permission.BLUETOOTH_ADVERTISE
import android.Manifest.permission.BLUETOOTH_CONNECT
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import kotlin.random.Random

data class LampState(
    val busy: Boolean = false,
    val last: Command? = null,
    val message: String = "",
    val ready: Boolean = false
)

// Activity and TileService call this on the main thread. A burst belongs to the
// application, so closing either surface doesn't tear down an active advert.
class Controller private constructor(private val app: Context) {
    companion object {
        private var instance: Controller? = null
        fun get(context: Context) = instance ?: Controller(context.applicationContext).also { instance = it }
    }

    private val prefs = app.getSharedPreferences("lamp", Context.MODE_PRIVATE)
    private val id = prefs.getInt("id", 0).takeIf { it != 0 } ?: Random.nextInt(1, 65536).also {
        prefs.edit().putInt("id", it).apply()
    }
    private val handler = Handler(Looper.getMainLooper())
    private val adapter get() = app.getSystemService(BluetoothManager::class.java).adapter
    // Keep the original preference keys so updates retain the existing pairing.
    private val current = mutableStateOf(LampState(
        last = prefs.getString("last_ZHIJIA_V0", null)?.let(Command::valueOf)
    ))
    val state: State<LampState> = current
    var tileListener: ((LampState) -> Unit)? = null

    private fun publish(value: LampState) {
        current.value = value
        tileListener?.invoke(value)
    }

    @SuppressLint("MissingPermission")
    private fun problem(): String? = try {
        val bt = adapter
        when {
            listOf(BLUETOOTH_ADVERTISE, BLUETOOTH_CONNECT).any {
                app.checkSelfPermission(it) != PERMISSION_GRANTED
            } -> "Permite accesul la dispozitivele din apropiere."
            bt == null -> "Bluetooth indisponibil."
            !bt.isEnabled -> "Activează Bluetooth."
            bt.bluetoothLeAdvertiser == null -> "Emisia BLE nu este disponibilă."
            else -> null
        }
    } catch (_: SecurityException) {
        "Verifică permisiunile Bluetooth."
    }

    fun refresh() {
        val error = problem()
        val old = current.value
        if (error != null || !old.ready) {
            publish(old.copy(ready = error == null, message = error ?: ""))
            Log.i("Luma", "BLE advertiser available=${error == null} $error")
        }
    }

    fun toggle() = send(if (current.value.last == Command.ON) Command.OFF else Command.ON)

    @SuppressLint("MissingPermission")
    fun send(command: Command, onComplete: (String?) -> Unit = {}) {
        refresh()
        val old = current.value
        if (old.busy) return onComplete("Se transmite deja o comandă.")
        if (!old.ready) return onComplete(old.message)
        val key = "counter_ZHIJIA_V0"
        val counter = prefs.getInt(key, 0)
        val frame = ZhijiaV0.encode(command, id, counter)
        val company = (frame[0].toInt() and 255) or ((frame[1].toInt() and 255) shl 8)
        val data = AdvertiseData.Builder()
            .addManufacturerData(company, frame.copyOfRange(2, frame.size)).build()
        // Include BLE flags as in the original Zhijia v0 advertisement.
        val settings = AdvertiseSettings.Builder()
            .setConnectable(true)
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setTimeout(1000).build()
        val advertiser = try { adapter?.bluetoothLeAdvertiser } catch (_: SecurityException) { null }
        if (advertiser == null) {
            refresh()
            return onComplete("Emisia BLE nu este disponibilă.")
        }
        prefs.edit().putInt(key, ZhijiaV0.nextCounter(counter)).apply()
        publish(old.copy(busy = true, message = ""))

        val callback = object : AdvertiseCallback() {
            var finished = false
            val watchdog = Runnable { finish("Transmisia BLE a expirat.") }

            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                if (finished) return
                handler.removeCallbacks(watchdog)
                handler.postDelayed({ finish(null) }, if (command == Command.PAIR) 600L else 500L)
            }

            override fun onStartFailure(errorCode: Int) = finish("Eroare BLE ($errorCode).")

            fun finish(error: String?) {
                if (finished) return
                finished = true
                handler.removeCallbacks(watchdog)
                runCatching { advertiser.stopAdvertising(this) }
                val issue = problem()
                val failure = error ?: issue
                val last = if (failure == null && command != Command.PAIR) command else old.last
                if (last != old.last) prefs.edit().putString("last_ZHIJIA_V0", last?.name).apply()
                val message = failure ?: if (command == Command.PAIR)
                    "Asociere transmisă. Verifică prin OFF și ON." else ""
                Log.i("Luma", "Zhijia v0 $command $message")
                publish(old.copy(last = last, message = message, ready = issue == null))
                onComplete(failure)
            }
        }
        handler.postDelayed(callback.watchdog, 4000)
        try {
            advertiser.startAdvertising(settings, data, callback)
        } catch (e: RuntimeException) {
            Log.w("Luma", "BLE", e)
            callback.finish("Nu s-a putut porni transmisia BLE.")
        }
    }
}
