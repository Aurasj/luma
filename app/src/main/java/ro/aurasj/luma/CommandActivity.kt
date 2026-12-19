package ro.aurasj.luma

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.widget.Toast

/** Keep the app in the foreground until the short BLE burst has finished. */
class CommandActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return finish()
        val entry = intent.component?.className
        val command = when (entry) {
            "$packageName.LightOn" -> Command.ON
            "$packageName.LightOff" -> Command.OFF
            CommandActivity::class.java.name -> when (intent.action) {
                "$packageName.ON" -> Command.ON
                "$packageName.OFF" -> Command.OFF
                else -> return finish()
            }
            else -> return finish()
        }
        Log.i("Luma", "Launcher $entry -> $command")
        Controller.get(this).send(command) { error ->
            if (error != null) {
                Toast.makeText(applicationContext, "Luma · $error", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }
}
