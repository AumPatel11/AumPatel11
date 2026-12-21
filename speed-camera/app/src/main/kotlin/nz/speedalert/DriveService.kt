package nz.speedalert

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DriveState(
    val running: Boolean = false,
    val speedKmh: Int = 0,
    val zone: String? = null,
    val lastAlert: String? = null,
)

/** Watches the GPS while driving. Runs in the background with a notification. */
class DriveService : Service() {
    private lateinit var store: Store
    private lateinit var engine: AlertEngine
    private var speaker: Speaker? = null
    private val location by lazy { LocationServices.getFusedLocationProviderClient(this) }

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            for (l in result.locations) {
                if (l.hasAccuracy() && l.accuracy > 50) continue
                val fix = Fix(
                    Point(l.latitude, l.longitude),
                    if (l.hasSpeed()) l.speed.toDouble() else 0.0,
                    if (l.hasBearing()) l.bearing.toDouble() else null,
                    l.elapsedRealtimeNanos / 1_000_000,
                )
                val alerts = engine.update(fix, store.settings)
                alerts.forEach { speaker?.say(it.spoken()) }
                state.value = state.value.copy(
                    speedKmh = (fix.speedMps * 3.6).toInt(),
                    zone = engine.currentZone?.name,
                    lastAlert = alerts.lastOrNull()?.spoken() ?: state.value.lastAlert,
                )
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val allowed = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        try {
            ServiceCompat.startForeground(this, 1, notification(),
                if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0)
        } catch (e: Exception) { // Android refuses when a permission is missing
            stopSelf()
            return START_NOT_STICKY
        }
        if (!allowed) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!state.value.running) {
            store = Store(this)
            val data = loadCameraData(this)
            engine = AlertEngine(data.cameras, data.zones)
            speaker = Speaker(this)
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000)
                .setMinUpdateIntervalMillis(500).build()
            location.requestLocationUpdates(request, callback, Looper.getMainLooper())
            state.value = DriveState(running = true)
        }
        return START_STICKY
    }

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Driving", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1,
            Intent(this, DriveService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_camera)
            .setContentTitle("Watching for cameras")
            .setContentText("Voice warnings are on")
            .setContentIntent(open)
            .addAction(0, "Stop", stop)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        location.removeLocationUpdates(callback)
        speaker?.close()
        state.value = DriveState()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "driving"
        private const val ACTION_STOP = "nz.speedalert.STOP"
        private val state = MutableStateFlow(DriveState())
        val status = state.asStateFlow()

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, DriveService::class.java))
            } catch (e: Exception) { // background starts can be refused
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, DriveService::class.java))
        }
    }
}
