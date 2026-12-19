package ro.aurasj.luma.voice

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

class LaunchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Never forward caller-supplied data. Each launcher has one fixed command.
        val command = Intent("ro.aurasj.luma.${BuildConfig.COMMAND}")
            .setClassName("ro.aurasj.luma", "ro.aurasj.luma.CommandActivity")
        try {
            startActivity(command)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Instalează sau actualizează Luma.", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Verifică semnătura aplicațiilor Luma.", Toast.LENGTH_SHORT).show()
        } finally {
            finish()
        }
    }
}
