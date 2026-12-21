package nz.speedalert.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nz.speedalert.DriveState
import nz.speedalert.Settings

data class Car(val name: String, val address: String)

data class SetupStep(val title: String, val why: String, val action: () -> Unit)

data class HomeState(
    val drive: DriveState,
    val settings: Settings,
    val autoStart: Boolean,
    val car: String?,
    val cars: List<Car>,
    val steps: List<SetupStep>,
    val spotCount: Int,
    val redCount: Int,
    val zoneCount: Int,
    val updated: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeState,
    onSettings: (Settings) -> Unit,
    onAutoStart: (Boolean) -> Unit,
    onCar: (Car) -> Unit,
    onStartStop: () -> Unit,
    onTestVoice: () -> Unit,
    onAppSettings: () -> Unit,
) {
    var choosingCar by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().background(Night).verticalScroll(rememberScrollState())
            .safeDrawingPadding().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Speed Alert", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Dial(state.drive, onStartStop)

        AnimatedVisibility(state.steps.isNotEmpty()) {
            Panel {
                Text("Finish setting up", fontWeight = FontWeight.SemiBold, color = Amber)
                state.steps.forEach { step ->
                    Line(step.title, step.why) { FilledTonalButton(step.action) { Text("Allow") } }
                }
                TextButton(onAppSettings) { Text("Button not working? Open app settings") }
            }
        }

        val s = state.settings
        Heading("Warn me about")
        CameraSwitch("Speed cameras", "${state.spotCount} fixed cameras", Mint, s.spot) {
            onSettings(s.copy(spot = it))
        }
        CameraSwitch("Average speed zones", "${state.zoneCount} zones, start and end", Sky, s.average) {
            onSettings(s.copy(average = it))
        }
        CameraSwitch("Red light cameras", "${state.redCount} cameras", Coral, s.redLight) {
            onSettings(s.copy(redLight = it))
        }

        Heading("Your car")
        Panel {
            Line(state.car ?: "Choose your car", "Bluetooth device", Modifier.clickable { choosingCar = true }) {
                TextButton({ choosingCar = true }) { Text(if (state.car == null) "Choose" else "Change") }
            }
            Line("Start automatically", "When your car connects") { Switch(state.autoStart, onAutoStart) }
        }

        OutlinedButton(onTestVoice, Modifier.fillMaxWidth().height(52.dp)) { Text("Test voice in car") }
        Text(
            "Camera data: NZ Transport Agency Waka Kotahi, ${state.updated}. " +
                "Mobile cameras are not included. Always follow the signed speed limit.",
            color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }

    if (choosingCar) ModalBottomSheet({ choosingCar = false }) {
        Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
            Text("Paired devices", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (state.cars.isEmpty()) {
                Text("Nothing found. Allow nearby devices, turn Bluetooth on and pair your car first.",
                    color = Muted, modifier = Modifier.padding(vertical = 16.dp))
            }
            state.cars.forEach { car ->
                Text(car.name, fontSize = 17.sp, modifier = Modifier.fillMaxWidth()
                    .clickable { onCar(car); choosingCar = false }.padding(vertical = 16.dp))
            }
        }
    }
}

@Composable
private fun Dial(drive: DriveState, onStartStop: () -> Unit) {
    val color by animateColorAsState(
        when {
            !drive.running -> Muted
            drive.zone != null -> Sky
            else -> Mint
        }, tween(600), label = "color",
    )
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2200, easing = LinearOutSlowInEasing)), label = "ring",
    )
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2
                if (drive.running) drawCircle(color.copy(alpha = (1 - pulse) * 0.35f), radius * (0.72f + 0.28f * pulse))
                drawCircle(Card, radius * 0.72f)
                drawCircle(color, radius * 0.72f, style = Stroke(6.dp.toPx()))
            }
            Box(
                Modifier.size(172.dp).clip(CircleShape).clickable(onClick = onStartStop),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (drive.running) {
                        Text("${drive.speedKmh}", fontSize = 64.sp, fontWeight = FontWeight.Bold)
                        Text("km/h · tap to stop", color = Muted, fontSize = 13.sp)
                    } else {
                        Text("START", fontSize = 36.sp, fontWeight = FontWeight.Bold)
                        Text("tap to watch", color = Muted, fontSize = 13.sp)
                    }
                }
            }
        }
        Text(
            when {
                !drive.running -> "Not watching"
                drive.zone != null -> "In average speed zone: ${drive.zone}"
                else -> "Watching for cameras"
            },
            color = color, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        drive.lastAlert?.let {
            Text(it, color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Heading(text: String) =
    Text(text, color = Muted, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Card)
            .animateContentSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun Line(title: String, subtitle: String, modifier: Modifier = Modifier, end: @Composable () -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        end()
    }
}

@Composable
private fun CameraSwitch(title: String, subtitle: String, accent: Color, on: Boolean, onChange: (Boolean) -> Unit) {
    val tint by animateColorAsState(if (on) accent else Muted, label = "tint")
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(tint))
            Spacer(Modifier.width(14.dp))
            Line(title, subtitle) {
                Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = Night))
            }
        }
    }
}
