package com.example.ipcamapp

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as SystemSettings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * Helyi hálózati engedély (Android 17+, targetSdk 37).
 *
 * Android 17-től a helyi hálózat (kamerák, ONVIF-keresés, port-scan) eléréséhez az
 * `ACCESS_LOCAL_NETWORK` futásidejű engedély kell; nélküle minden kapcsolat időtúllépéssel
 * elszáll, hibaüzenet nélkül. Régebbi Androidon az engedély nem létezik, ott mindig "megadott".
 */
object LocalNetwork {
    const val PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"

    /** Az első API-szint, ahol az engedélyt futásidőben kérni kell (Android 17). */
    private const val FIRST_SDK = 37

    fun isGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < FIRST_SDK ||
            ContextCompat.checkSelfPermission(context, PERMISSION) == PackageManager.PERMISSION_GRANTED
}

/**
 * Egy művelet futtatása csak megadott helyi hálózati engedéllyel: ha kell, előbb elkéri;
 * elutasításkor elmagyarázza, miért kell, és felajánlja a rendszerbeállításokat.
 *
 * Mezőként kell létrehozni (az Activity indulása előtt), mert Activity Result launchert regisztrál.
 */
class LocalNetworkGate(private val activity: AppCompatActivity) {

    /** Az engedélyre váró művelet (elforgatáskor elvész – akkor a felhasználó újra koppint). */
    private var pending: (() -> Unit)? = null

    private val launcher = activity.registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pending
        pending = null
        if (granted) action?.invoke() else showDenied()
    }

    fun run(action: () -> Unit) {
        if (LocalNetwork.isGranted(activity)) {
            action()
        } else {
            pending = action
            launcher.launch(LocalNetwork.PERMISSION)
        }
    }

    private fun showDenied() {
        if (activity.isFinishing || activity.isDestroyed) return
        AlertDialog.Builder(activity)
            .setTitle(R.string.local_network_title)
            .setMessage(R.string.local_network_denied)
            .setPositiveButton(R.string.local_network_open_settings) { _, _ ->
                activity.startActivity(
                    Intent(SystemSettings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(Uri.fromParts("package", activity.packageName, null))
                )
            }
            .setNegativeButton(R.string.cancel, null)
            .show().also { it.tintButtonsAccent(activity.accentColor()) }
    }
}
