package nz.speedalert

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nz.speedalert.ui.Car
import nz.speedalert.ui.HomeScreen
import nz.speedalert.ui.HomeState
import nz.speedalert.ui.SetupStep
import nz.speedalert.ui.SpeedAlertTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SpeedAlertTheme { App() } }
    }
}

private fun Context.granted(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private fun pairedCars(context: Context): List<Car> {
    if (Build.VERSION.SDK_INT >= 31 && !context.granted(Manifest.permission.BLUETOOTH_CONNECT)) return emptyList()
    val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return emptyList()
    return adapter.bondedDevices.orEmpty().map { Car(it.name ?: it.address, it.address) }.sortedBy { it.name }
}

@Composable
private fun App() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    val data = remember { loadCameraData(context) }
    val drive by DriveService.status.collectAsStateWithLifecycle()
    var settings by remember { mutableStateOf(store.settings) }
    var autoStart by remember { mutableStateOf(store.autoStart) }
    var car by remember { mutableStateOf(store.carName) }
    var checks by remember { mutableIntStateOf(0) } // bumped to re-read permissions
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.close() } }
    LifecycleResumeEffect(Unit) {
        checks++
        onPauseOrDispose { }
    }

    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { checks++ }
    fun openAppSettings() = context.startActivity(
        Intent(ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))

    val steps = remember(checks) {
        buildList {
            val fine = context.granted(Manifest.permission.ACCESS_FINE_LOCATION)
            if (!fine) add(SetupStep("Allow precise location", "Needed to know where you are") {
                ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION))
            })
            if (fine && Build.VERSION.SDK_INT >= 29 &&
                !context.granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            ) add(SetupStep("Location: Allow all the time", "Lets the app start with your screen off") {
                ask.launch(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
            })
            if (Build.VERSION.SDK_INT >= 31 && !context.granted(Manifest.permission.BLUETOOTH_CONNECT))
                add(SetupStep("Allow nearby devices", "Needed to recognise your car") {
                    ask.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
                })
            if (Build.VERSION.SDK_INT >= 33 && !context.granted(Manifest.permission.POST_NOTIFICATIONS))
                add(SetupStep("Allow notifications", "Shows when the app is watching") {
                    ask.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                })
        }
    }

    HomeScreen(
        state = HomeState(
            drive = drive,
            settings = settings,
            autoStart = autoStart,
            car = car,
            cars = remember(checks) { pairedCars(context) },
            steps = steps,
            spotCount = data.cameras.count { it.type == CameraType.SPOT },
            redCount = data.cameras.count { it.type == CameraType.RED_LIGHT },
            zoneCount = data.zones.size,
            updated = data.updated,
        ),
        onSettings = { settings = it; store.settings = it },
        onAutoStart = { autoStart = it; store.autoStart = it },
        onCar = { car = it.name; store.carName = it.name; store.carAddress = it.address },
        onStartStop = {
            if (drive.running) DriveService.stop(context)
            else if (context.granted(Manifest.permission.ACCESS_FINE_LOCATION)) DriveService.start(context)
            else ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION))
        },
        onTestVoice = { speaker.say("Speed camera in 500 metres.") },
        onAppSettings = ::openAppSettings,
    )
}
