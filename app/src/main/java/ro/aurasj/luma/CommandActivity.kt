package ro.aurasj.luma

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

/** Keep the app in the foreground until the short BLE burst has finished. */
class CommandActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return finish()
        val command = when (intent.action) {
            "ro.aurasj.luma.ON" -> Command.ON
            "ro.aurasj.luma.OFF" -> Command.OFF
            else -> return finish()
        }
        Controller.get(this).send(command) { error ->
            if (error != null) {
                Toast.makeText(applicationContext, "Luma · $error", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }
}
