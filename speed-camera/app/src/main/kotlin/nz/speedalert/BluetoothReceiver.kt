package nz.speedalert

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.IntentCompat

/** Starts and stops with the chosen car's Bluetooth. */
class BluetoothReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val store = Store(context)
        val device = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        if (!store.autoStart || device == null || device.address != store.carAddress) return
        when (intent.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> DriveService.start(context)
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> DriveService.stop(context)
        }
    }
}
