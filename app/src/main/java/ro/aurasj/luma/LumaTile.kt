package ro.aurasj.luma

import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.compose.runtime.mutableStateOf

class LumaTile : TileService() {
    companion object {
        private val presence = mutableStateOf<Boolean?>(null)

        fun isAdded(context: Context): Boolean = presence.value
            ?: context.getSharedPreferences("quick_settings", Context.MODE_PRIVATE)
                .getBoolean("added", false)

        fun setAdded(context: Context, added: Boolean) {
            if (presence.value == added) return
            presence.value = added
            context.getSharedPreferences("quick_settings", Context.MODE_PRIVATE)
                .edit().putBoolean("added", added).apply()
        }
    }

    private val controller by lazy { Controller.get(applicationContext) }
    private val listener: (LampState) -> Unit = { render(it) }

    override fun onTileAdded() {
        super.onTileAdded()
        setAdded(this, true)
    }

    override fun onTileRemoved() {
        setAdded(this, false)
        super.onTileRemoved()
    }

    override fun onStartListening() {
        super.onStartListening()
        // Existing tiles don't receive another onTileAdded after an app update.
        setAdded(this, true)
        controller.refresh()
        controller.tileListener = listener
        render(controller.state.value)
    }

    override fun onStopListening() {
        if (controller.tileListener === listener) controller.tileListener = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        controller.toggle()
        render(controller.state.value)
    }

    private fun render(lamp: LampState) {
        qsTile?.apply {
            state = if (lamp.ready && lamp.last == Command.ON) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            subtitle = lamp.last?.name
            contentDescription = lamp.last?.let { "Luma, ${it.name}" } ?: "Luma"
            updateTile()
        }
    }
}
