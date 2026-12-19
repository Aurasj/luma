package ro.aurasj.luma

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class LumaTile : TileService() {
    private val controller by lazy { Controller.get(applicationContext) }
    private val listener: (LampState) -> Unit = { render(it) }

    override fun onStartListening() {
        super.onStartListening()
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
            subtitle = when {
                !lamp.ready -> "Verifică Bluetooth în Luma"
                lamp.busy -> "Se transmite…"
                lamp.failed -> lamp.message
                lamp.last == null -> "Trimite ON"
                else -> "Ultima comandă · ${lamp.last.name}"
            }
            contentDescription = "Luma, $subtitle"
            updateTile()
        }
    }
}
