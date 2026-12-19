package ro.aurasj.luma

import android.Manifest.permission.BLUETOOTH_ADVERTISE
import android.Manifest.permission.BLUETOOTH_CONNECT
import android.app.StatusBarManager
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val amber = Color(0xFFFFCE86)
private val secondaryText = Color(0xFFB8BBC5)
private val panel = Color(0xFF1D2028)
private val night = Color(0xFF101218)
private val permissions = arrayOf(BLUETOOTH_ADVERTISE, BLUETOOTH_CONNECT)

class MainActivity : ComponentActivity() {
    private val controller by lazy { Controller.get(applicationContext) }
    private var granted by mutableStateOf(false)
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = updateBluetooth()
    }

    private fun updateBluetooth() {
        granted = permissions.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
        controller.refresh()
    }

    override fun onResume() {
        super.onResume()
        registerReceiver(receiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
        updateBluetooth()
    }

    override fun onPause() {
        unregisterReceiver(receiver)
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val request = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) {
                updateBluetooth()
                if (!granted) {
                    Toast.makeText(this, "În Setări → Aplicații → Luma, permite accesul la dispozitivele din apropiere.", Toast.LENGTH_LONG).show()
                }
            }
            MaterialTheme(darkColorScheme(primary = amber, surface = panel, background = night)) {
                Surface(color = night, contentColor = Color.White) {
                    LampScreen(controller, granted, LumaTile.isAdded(this), {
                        if (!granted) request.launch(permissions)
                        else startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    }, ::addTile)
                }
            }
        }
    }

    private fun addTile() {
        if (Build.VERSION.SDK_INT < 33) return
        getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(this, LumaTile::class.java), "Luma",
            AndroidIcon.createWithResource(this, R.drawable.bulb), mainExecutor
        ) { result ->
            if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
            ) {
                LumaTile.setAdded(this, true)
            }
            val message = when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Luma a fost adăugată."
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Luma este deja în Setări rapide."
                else -> "Poți adăuga Luma manual din Setări rapide → Editare."
            }
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
private fun LampScreen(
    controller: Controller,
    granted: Boolean,
    tileAdded: Boolean,
    bluetooth: () -> Unit,
    addTile: () -> Unit
) {
    val state by controller.state
    val enabled = state.ready && !state.busy
    val on = state.last == Command.ON
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Luma", Modifier.weight(1f), fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
            if (state.ready) {
                Icon(painterResource(R.drawable.bluetooth), "Bluetooth activ",
                    Modifier.size(22.dp), tint = Color(0xFF94E3C1))
            } else {
                TextButton(onClick = bluetooth) {
                    Text(if (granted) "Setări Bluetooth" else "Permite Bluetooth")
                }
            }
        }
        Box(
            Modifier.size(262.dp).background(Brush.radialGradient(listOf(
                amber.copy(alpha = if (on) .42f else .10f), Color.Transparent
            ))), contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(214.dp).border(1.dp, amber.copy(alpha = .24f), CircleShape))
            Button(
                onClick = { controller.toggle() }, enabled = enabled,
                modifier = Modifier.size(190.dp), shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (on) amber else panel, contentColor = if (on) night else amber
                )
            ) {
                if (state.busy) CircularProgressIndicator(color = if (on) night else amber)
                else Icon(painterResource(R.drawable.power), if (on) "Stinge" else "Aprinde", Modifier.size(76.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (command in listOf(Command.ON, Command.OFF)) {
                FilledTonalButton(
                    onClick = { controller.send(command) }, enabled = enabled,
                    modifier = Modifier.weight(1f).height(52.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = panel, contentColor = amber)
                ) {
                    Text(command.name, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }
        }
        if (state.message.isNotEmpty()) {
            Text(state.message, Modifier.padding(top = 12.dp), color = amber,
                fontSize = 14.sp, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(24.dp))
        Surface(shape = RoundedCornerShape(24.dp), color = panel) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Asociere", Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    Text("Zhijia v0", fontSize = 14.sp, color = amber)
                }
                Text("Oprește lampa de la întrerupător timp de 5 secunde. Repornește-o și apasă imediat „Asociază”.",
                    Modifier.padding(top = 8.dp), fontSize = 14.sp, lineHeight = 20.sp, color = secondaryText)
                OutlinedButton(onClick = { controller.send(Command.PAIR) }, enabled = enabled,
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
                    Text("Asociază")
                }
            }
        }
        if (!tileAdded) {
            Spacer(Modifier.height(10.dp))
            if (Build.VERSION.SDK_INT >= 33) {
                TextButton(onClick = addTile) {
                    Icon(painterResource(R.drawable.plus), null)
                    Text("Adaugă Luma în Setări rapide")
                }
            } else {
                Text("Adaugă Luma din Setări rapide → Editare", color = secondaryText)
            }
        }
    }
}
