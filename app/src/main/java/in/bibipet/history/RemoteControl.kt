package `in`.bibipet.history

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

private val TV_DISCOVERY_TYPES = listOf("_androidtvremote2._tcp.", "_googlecast._tcp.")

private data class DiscoveredTv(
    val name: String,
    val type: String,
    val host: InetAddress?,
    val port: Int
)

private class WifiTvDiscovery(context: Context) {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val wifi = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private var multicastLock: WifiManager.MulticastLock? = null
    private val listeners = mutableListOf<NsdManager.DiscoveryListener>()
    private val resolved = mutableSetOf<String>()

    fun start(onDevice: (DiscoveredTv) -> Unit, onStatus: (String) -> Unit) {
        stop()
        resolved.clear()
        try {
            multicastLock = wifi.createMulticastLock("bibipet-tv-discovery").apply {
                setReferenceCounted(false)
                acquire()
            }
            TV_DISCOVERY_TYPES.forEach { serviceType ->
                val listener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(type: String) {
                        onStatus("Wi-Fiలో TV పరికరాలను వెతుకుతోంది…")
                    }
                    override fun onServiceFound(service: NsdServiceInfo) {
                        val identity = "${service.serviceName}|${service.serviceType}"
                        if (!resolved.add(identity)) return
                        try {
                            @Suppress("DEPRECATION")
                            manager.resolveService(service, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                                    onStatus("కొన్ని పరికరాల వివరాలు చదవలేకపోయాం. Scan కొనసాగుతోంది.")
                                }
                                override fun onServiceResolved(info: NsdServiceInfo) {
                                    onDevice(DiscoveredTv(info.serviceName, info.serviceType, info.host, info.port))
                                }
                            })
                        } catch (_: Exception) {
                            onStatus("పరికర వివరాలు పొందడంలో సమస్య వచ్చింది.")
                        }
                    }
                    override fun onServiceLost(service: NsdServiceInfo) {
                        onStatus("TV నెట్‌వర్క్‌లో మార్పు గుర్తించబడింది. మళ్లీ Scan చేయండి.")
                    }
                    override fun onDiscoveryStopped(type: String) = Unit
                    override fun onStartDiscoveryFailed(type: String, errorCode: Int) {
                        onStatus("Wi-Fi Scan ప్రారంభం కాలేదు (error $errorCode).")
                        try { manager.stopServiceDiscovery(this) } catch (_: Exception) { }
                    }
                    override fun onStopDiscoveryFailed(type: String, errorCode: Int) = Unit
                }
                listeners.add(listener)
                manager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
            }
        } catch (_: Exception) {
            onStatus("Wi-Fi Discovery ప్రారంభం కాలేదు. Wi-Fi ఆన్ చేసి మళ్లీ ప్రయత్నించండి.")
            stop()
        }
    }

    fun stop() {
        listeners.toList().forEach { listener ->
            try { manager.stopServiceDiscovery(listener) } catch (_: Exception) { }
        }
        listeners.clear()
        try { multicastLock?.let { if (it.isHeld) it.release() } } catch (_: Exception) { }
        multicastLock = null
    }
}

@Composable
internal fun RemoteControlScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val discovery = remember(context) { WifiTvDiscovery(context) }
    val devices = remember { mutableStateListOf<DiscoveredTv>() }
    val status = remember { mutableStateOf("TV కోసం Wi-Fi Scan ప్రారంభించండి.") }
    val manualIp = remember { mutableStateOf("") }
    val checking = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    DisposableEffect(discovery) {
        onDispose { discovery.stop() }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onBack) { Text("← Back") }
            Text("BIBIPET Universal Remote", style = MaterialTheme.typography.titleLarge)
        }
        Text("Wi-Fi TV Discovery", style = MaterialTheme.typography.titleMedium)
        Text("ఫోన్, TV ఒకే Wi-Fi నెట్‌వర్క్‌లో ఉండాలి. TVలో Android TV Remote service సపోర్ట్ అవసరం.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                devices.clear()
                status.value = "Scan ప్రారంభిస్తోంది…"
                discovery.start(
                    onDevice = { device ->
                        if (devices.none { it.name == device.name && it.type == device.type }) devices.add(device)
                    },
                    onStatus = { status.value = it }
                )
            }) { Text("Scan TV") }
            OutlinedButton(onClick = {
                discovery.stop()
                status.value = "Scan ఆపబడింది."
            }) { Text("Stop") }
        }
        Text(status.value, style = MaterialTheme.typography.bodyMedium)

        Text("Manual TV IP fallback", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = manualIp.value,
            onValueChange = { manualIp.value = it.trim() },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("TV IP address") },
            placeholder = { Text("ఉదా: 192.168.1.25") }
        )
        Button(
            enabled = manualIp.value.isNotBlank() && !checking.value,
            onClick = {
                val ip = manualIp.value.trim()
                checking.value = true
                status.value = "TV Remote pairing port‌ను తనిఖీ చేస్తోంది…"
                scope.launch {
                    val reachable = withContext(Dispatchers.IO) {
                        try {
                            Socket().use { socket ->
                                socket.connect(InetSocketAddress(ip, 6467), 2500)
                                true
                            }
                        } catch (_: Exception) {
                            false
                        }
                    }
                    checking.value = false
                    status.value = if (reachable) {
                        "Port 6467 అందుబాటులో ఉంది. ఇది network pre-check మాత్రమే; Pairing ఇంకా చేయలేదు."
                    } else {
                        "TV Remote pairing port 6467కి కనెక్ట్ కాలేదు. IP, ఒకే Wi-Fi, TV Remote service తనిఖీ చేయండి."
                    }
                }
            }
        ) { Text(if (checking.value) "Checking…" else "Check TV connection") }

        Text(
            "గమనిక: ఈ పరీక్ష TVని Pair చేయదు. Pairing తర్వాతే Remote commands పంపగలం.",
            style = MaterialTheme.typography.bodySmall
        )

        if (devices.isEmpty()) {
            Text("ఇంకా TV పరికరాలు కనిపించలేదు. Routerలో guest isolation ఆఫ్ ఉందో, TVలో Android TV Remote service ఆన్ ఉందో చూడండి.")
        } else {
            Text("గుర్తించిన పరికరాలు: ${devices.size}", style = MaterialTheme.typography.titleSmall)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(devices, key = { "${it.name}-${it.type}" }) { device ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(device.name, style = MaterialTheme.typography.titleMedium)
                            Text(if (device.type.contains("googlecast")) "Google Cast" else "Android TV Remote service")
                            Text("Network: ${device.host?.hostAddress ?: "తెలియదు"}:${device.port}")
                            OutlinedButton(onClick = { manualIp.value = device.host?.hostAddress.orEmpty() }) {
                                Text("Use this TV IP")
                            }
                        }
                    }
                }
            }
        }
    }
}
