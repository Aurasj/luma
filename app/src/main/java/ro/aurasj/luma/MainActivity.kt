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
import kotlin.math.roundToInt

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
    var sheet by remember { mutableStateOf<Sheet?>(null) }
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
            Column {
                SettingsRow("Lumină", "Intensitate și nuanță", R.drawable.bulb) { sheet = Sheet.LIGHT }
                HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = Color.White.copy(alpha = .08f))
                SettingsRow("Asociere", state.profile.title, R.drawable.link) { sheet = Sheet.PAIR }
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
    sheet?.let { active ->
        ControlsSheet(active, controller, state) { sheet = null }
    }
}

private enum class Sheet { LIGHT, PAIR }

@Composable
private fun SettingsRow(title: String, detail: String, icon: Int, onClick: () -> Unit) {
    Surface(onClick = onClick, color = panel, contentColor = Color.White) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(icon), null, Modifier.size(23.dp), tint = amber)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Text(detail, color = secondaryText, fontSize = 13.sp)
            }
            Icon(painterResource(R.drawable.next), null, Modifier.size(18.dp), tint = secondaryText)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ControlsSheet(sheet: Sheet, controller: Controller, state: LampState, close: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = close, containerColor = panel, contentColor = Color.White,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 22.dp, end = 22.dp, bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (sheet == Sheet.LIGHT) "Lumină" else "Asociere",
                    Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = close) { Text("Gata") }
            }
            Spacer(Modifier.height(10.dp))
            if (sheet == Sheet.LIGHT) LightSettings(controller, state)
            else PairSettings(controller, state)
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
            else if (state.message.isNotEmpty()) Text(state.message,
                Modifier.padding(top = 12.dp), color = amber, fontSize = 14.sp)
        }
    }
}

private enum class Scene(val title: String, val light: Light) {
    DAY("Zi", Light(100, 30)),
    EVENING("Seară", Light(45, 80)),
    NIGHT("Noapte", Light(8, 100))
}

@Composable
private fun LightSettings(controller: Controller, state: LampState) {
    val enabled = state.ready && !state.busy
    val light = state.light
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Scene.entries.forEach { scene ->
            FilledTonalButton(
                onClick = { controller.adjust(scene.light.brightness, scene.light.warmth) },
                enabled = enabled, modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = night, contentColor = amber)
            ) { Text(scene.title) }
        }
    }
    LightSlider("Luminozitate", light.brightness, 1, enabled, { "$it%" }) {
        controller.adjust(brightness = it)
    }
    LightSlider("Nuanța luminii", light.warmth, 0, enabled, {
        when (it) {
            in 0..34 -> "Rece"
            in 35..65 -> "Neutră"
            else -> "Caldă"
        }
    }) { controller.adjust(warmth = it) }
    Box(Modifier.fillMaxWidth().height(4.dp).background(
        Brush.horizontalGradient(listOf(Color(0xFFABD6FF), Color.White, amber)), CircleShape))
    Text("Reglajele se trimit când ridici degetul. Dacă ultima comandă nu a fost ON, Luma trimite întâi ON.",
        Modifier.padding(top = 18.dp), fontSize = 13.sp, lineHeight = 19.sp, color = secondaryText)
}

@Composable
private fun LightSlider(
    title: String, value: Int, minimum: Int, enabled: Boolean,
    format: (Int) -> String, commit: (Int) -> Unit
) {
    var draft by remember(enabled, value) { mutableFloatStateOf(value.toFloat()) }
    Row(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Text(title, Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Text(format(draft.roundToInt()), color = amber)
    }
    Slider(value = draft, onValueChange = { draft = it }, enabled = enabled,
        valueRange = minimum.toFloat()..100f,
        onValueChangeFinished = { commit(draft.roundToInt()) })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PairSettings(controller: Controller, state: LampState) {
    val active = state.profile
    var preview by remember(active) { mutableStateOf(active) }
    var expanded by remember { mutableStateOf(false) }
    Text("Aplicația producătorului", color = secondaryText, fontSize = 14.sp)
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(preview.family.title, Modifier.weight(1f))
            Text("Schimbă")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Family.entries.forEach { family ->
                DropdownMenuItem(text = { Text(family.title) }, onClick = {
                    preview = if (family == active.family) active
                        else Profile.entries.first { it.family == family }
                    expanded = false
                })
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Profile.entries.filter { it.family == preview.family }.forEach { profile ->
            FilterChip(selected = preview == profile, onClick = { preview = profile },
                enabled = !state.busy, label = { Text(profile.label) })
        }
    }
    Text(preview.family.hint, Modifier.padding(vertical = 10.dp), color = secondaryText,
        fontSize = 14.sp, lineHeight = 20.sp)
    if (preview != active) {
        Button(onClick = { controller.select(preview) }, enabled = !state.busy,
            modifier = Modifier.fillMaxWidth()) { Text("Folosește ${preview.label}") }
    } else {
        Text("Ține telefonul lângă lampă. Oprește alimentarea de la întrerupător 5 secunde. Repornește și apasă imediat „Asociază”.",
            Modifier.padding(bottom = 14.dp), fontSize = 15.sp, lineHeight = 22.sp)
        Button(onClick = { controller.send(Command.PAIR) }, enabled = state.ready && !state.busy,
            modifier = Modifier.fillMaxWidth()) { Text("Asociază") }
    }
}
