package io.github.leandromeda.nfcpulse.data.pickers

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat

data class InstalledAppItem(
    val label: String,
    val packageName: String
)

data class PairedBluetoothItem(
    val name: String,
    val macAddress: String
)

sealed interface WifiSsidResult {
    data class Found(val ssid: String) : WifiSsidResult
    data object PermissionRequired : WifiSsidResult
    data class Unavailable(val reason: String) : WifiSsidResult
}

object DevicePickersHelper {

    fun loadInstalledLaunchableApps(context: Context): List<InstalledAppItem> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())

        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                InstalledAppItem(label = label, packageName = pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun hasBluetoothConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun loadPairedBluetoothDevices(context: Context): List<PairedBluetoothItem> {
        if (!hasBluetoothConnectPermission(context)) return emptyList()
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return emptyList()
        val adapter = bm.adapter ?: return emptyList()
        return runCatching {
            adapter.bondedDevices.orEmpty()
                .map { dev ->
                    PairedBluetoothItem(
                        name = dev.name?.trim().orEmpty().ifBlank { "Dispositivo Bluetooth" },
                        macAddress = dev.address?.uppercase().orEmpty()
                    )
                }
                .filter { it.macAddress.isNotBlank() }
                .sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun getCurrentWifiSsid(context: Context): WifiSsidResult {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            return WifiSsidResult.PermissionRequired
        }

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        var rawSsid: String? = null

        if (cm != null) {
            val activeNet = cm.activeNetwork
            val caps = activeNet?.let { cm.getNetworkCapabilities(it) }
            if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                return WifiSsidResult.Unavailable("Conecte-se a uma rede Wi-Fi primeiro.")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val wifiInfo = caps.transportInfo as? WifiInfo
                rawSsid = wifiInfo?.ssid
            }
        }

        if (rawSsid.isNullOrBlank() || rawSsid.equals("<unknown ssid>", ignoreCase = true)) {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            rawSsid = runCatching { wm?.connectionInfo?.ssid }.getOrNull()
        }

        val cleaned = cleanWifiSsid(rawSsid)
        return if (cleaned != null) {
            WifiSsidResult.Found(cleaned)
        } else {
            WifiSsidResult.Unavailable("Ative a Localização (GPS) do aparelho para que o Android libere o nome da rede Wi-Fi.")
        }
    }

    fun cleanWifiSsid(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val stripped = raw.trim().removeSurrounding("\"")
        if (stripped.isBlank() || stripped.equals("<unknown ssid>", ignoreCase = true)) return null
        return stripped
    }

    fun readClipboardText(context: Context): String? {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val item = cb.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0) ?: return null
        return item.coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotBlank() }
    }
}
