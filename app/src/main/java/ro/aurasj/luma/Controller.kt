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
import android.os.ParcelUuid
import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import kotlin.random.Random

data class LampState(
    val profile: Profile,
    val light: Light,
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
    private fun controllerId(profile: Profile): Int {
        val key = if (profile == Profile.GUANG_V0) "id" else "id_${profile.codec}"
        val legacy = profile.family == Family.GUANG && prefs.contains("counter_${profile.storageKey}")
        val stored = prefs.getInt(key, if (legacy) prefs.getInt("id", 0) else 0)
        if (stored != 0) return stored
        // FanLamp v1 uses bits 8..11 as a group number. Keep group zero.
        val id = if (profile.family.uuidList && profile.codec.endsWith("_v1"))
            Random.nextInt(1, 4096).let { (it and 255) or ((it and 0xf00) shl 4) }
        else Random.nextInt(1, 65536)
        prefs.edit().putInt(key, id).apply()
        return id
    }

    private val handler = Handler(Looper.getMainLooper())
    private val adapter get() = app.getSystemService(BluetoothManager::class.java).adapter
    private fun load(profile: Profile): LampState {
        val key = profile.storageKey
        return LampState(
            profile = profile,
            light = Light(prefs.getInt("brightness_$key", 100), prefs.getInt("warmth_$key", 50)),
            last = prefs.getString("last_$key", null)?.let(Command::valueOf)
        )
    }

    private fun savedProfile(): Profile {
        val codec = prefs.getString("active_codec", null)
        val legacy = prefs.getString("protocol", null)
        return Profile.entries.find { it.codec == codec }
            ?: Profile.entries.find { it.family == Family.GUANG && it.storageKey == legacy }
            ?: Profile.GUANG_V0
    }

    private val current = mutableStateOf(load(savedProfile()))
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

    fun select(profile: Profile) {
        if (current.value.busy || profile == current.value.profile) return
        prefs.edit().putString("active_codec", profile.codec).apply()
        val error = problem()
        publish(load(profile).copy(ready = error == null, message = error.orEmpty()))
    }

    fun toggle() = send(if (current.value.last == Command.ON) Command.OFF else Command.ON)

    fun send(command: Command, onComplete: (String?) -> Unit = {}) {
        transmit(listOf(command), current.value.light, onComplete)
    }

    fun adjust(brightness: Int? = null, warmth: Int? = null) {
        val old = current.value
        val target = Light(brightness ?: old.light.brightness, warmth ?: old.light.warmth)
        val steps = old.profile.adjustments(brightness != null, warmth != null)
        if (steps.isEmpty()) return
        transmit(if (old.last == Command.ON) steps else listOf(Command.ON) + steps, target) {}
    }

    // One sequence at a time, keeping profile, power and slider state consistent
    // even if the screen closes or a later advertisement fails.
    private fun transmit(steps: List<Command>, target: Light, done: (String?) -> Unit) {
        refresh()
        val old = current.value
        if (old.busy) return done("Se transmite deja o comandă.")
        if (!old.ready) return done(old.message)
        val profile = old.profile
        val key = profile.storageKey
        val id = controllerId(profile)
        publish(old.copy(busy = true, message = ""))

        fun runStep(index: Int) {
            val command = steps[index]
            val counter = prefs.getInt("counter_$key", 0)
            advertise(profile, command, id, counter, target) { error ->
                val now = current.value
                Log.i("Luma", "${profile.codec} $command ${error.orEmpty()}")
                if (error != null) {
                    publish(now.copy(busy = false, message = error, ready = problem() == null))
                    done(error)
                    return@advertise
                }
                val last = when (command) {
                    Command.ON, Command.OFF -> command
                    else -> now.last
                }
                val light = when (command) {
                    Command.WARMTH -> now.light.copy(warmth = target.warmth)
                    Command.WHITE -> if (profile.family.uuidList) target else now.light.copy(brightness = target.brightness)
                    else -> now.light
                }
                prefs.edit().putString("last_$key", last?.name)
                    .putInt("brightness_$key", light.brightness)
                    .putInt("warmth_$key", light.warmth).apply()
                val more = index < steps.lastIndex
                val message = if (command == Command.PAIR) "Asociere transmisă. Verifică prin OFF și ON." else ""
                publish(now.copy(busy = more, last = last, light = light, message = message))
                if (more) handler.postDelayed({ runStep(index + 1) }, 40L) else done(null)
            }
        }
        runStep(0)
    }

    private fun data(profile: Profile, frame: ByteArray): AdvertiseData {
        fun word(i: Int) = (frame[i].toInt() and 255) or ((frame[i + 1].toInt() and 255) shl 8)
        val builder = AdvertiseData.Builder()
        if (profile.family.uuidList) {
            // AD 0x03 is an ordered list of little-endian 16-bit UUIDs.
            require(frame.size == 26)
            for (i in frame.indices step 2) {
                val value = word(i).toString(16).padStart(8, '0')
                builder.addServiceUuid(ParcelUuid.fromString("$value-0000-1000-8000-00805f9b34fb"))
            }
        } else {
            builder.addManufacturerData(word(0), frame.copyOfRange(2, frame.size))
        }
        return builder.build()
    }

    @SuppressLint("MissingPermission")
    private fun advertise(
        profile: Profile, command: Command, id: Int, counter: Int, target: Light,
        done: (String?) -> Unit
    ) {
        problem()?.let { return done(it) }
        val payload = try {
            data(profile, profile.encode(command, id, counter, target))
        } catch (e: Exception) {
            Log.w("Luma", "Encoding ${profile.codec}", e)
            return done("Comanda nu a putut fi codificată.")
        }
        val settings = AdvertiseSettings.Builder()
            .setConnectable(true)
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setTimeout(1000).build()
        val advertiser = try { adapter?.bluetoothLeAdvertiser } catch (_: SecurityException) { null }
            ?: return done("Emisia BLE nu este disponibilă.")
        prefs.edit().putInt("counter_${profile.storageKey}", profile.nextCounter(counter)).apply()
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
                done(error ?: problem())
            }
        }
        handler.postDelayed(callback.watchdog, 4000)
        try {
            advertiser.startAdvertising(settings, payload, callback)
        } catch (e: RuntimeException) {
            Log.w("Luma", "BLE", e)
            callback.finish("Nu s-a putut porni transmisia BLE.")
        }
    }
}
