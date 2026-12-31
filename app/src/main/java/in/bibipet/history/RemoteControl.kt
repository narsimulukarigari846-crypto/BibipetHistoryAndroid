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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import `in`.bibipet.history.tvremote.protocol.AndroidTvRemoteV2Client
import `in`.bibipet.history.tvremote.protocol.ConnectionStatus
import `in`.bibipet.history.tvremote.protocol.KeyManagerHelper
import `in`.bibipet.history.tvremote.protocol.RemoteKey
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
                    override fun onDiscoveryStarted(type: String) { onStatus("Wi-Fiలో TV పరికరాలను వెతుకుతోంది…") }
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
                        } catch (_: Exception) { onStatus("పరికర వివరాలు పొందడంలో సమస్య వచ్చింది.") }
                    }
                    override fun onServiceLost(service: NsdServiceInfo) { onStatus("TV నెట్‌వర్క్‌లో మార్పు గుర్తించబడింది. మళ్లీ Scan చేయండి.") }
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
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val discovery = remember(context) { WifiTvDiscovery(context) }
    val devices = remember { mutableStateListOf<DiscoveredTv>() }
    var statusText by remember { mutableStateOf("TV కోసం Wi-Fi Scan ప్రారంభించండి.") }
    var manualIp by remember { mutableStateOf("") }
    var pinCode by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    val client = remember(context, scope) { AndroidTvRemoteV2Client(context.applicationContext, scope) }
    val connection by client.status.collectAsState()
    val connected = connection is ConnectionStatus.Connected
    val needsPairing = connection is ConnectionStatus.NeedsPairing

    DisposableEffect(discovery, client) {
        onDispose { discovery.stop(); client.disconnect() }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onBack) { Text("← Back") }
            Text("BIBIPET Universal Remote", style = MaterialTheme.typography.titleLarge)
        }
        Text("Wi-Fi TV Remote", style = MaterialTheme.typography.titleMedium)
        Text("ఫోన్, TV ఒకే Wi-Fi నెట్‌వర్క్‌లో ఉండాలి. Android TV Remote service v2 సపోర్ట్ ఉన్న TVలకు Pairing పనిచేస్తుంది.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                devices.clear()
                statusText = "Scan ప్రారంభిస్తోంది…"
                discovery.start(
                    onDevice = { device ->
                        if (devices.none { it.name == device.name && it.type == device.type }) devices.add(device)
                    },
                    onStatus = { statusText = it }
                )
            }) { Text("Scan TV") }
            OutlinedButton(onClick = { discovery.stop(); statusText = "Scan ఆపబడింది." }) { Text("Stop") }
        }
        Text(statusText, style = MaterialTheme.typography.bodyMedium)

        OutlinedTextField(
            value = manualIp,
            onValueChange = { manualIp = it.trim() },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("TV IP address") },
            placeholder = { Text("ఉదా: 192.168.1.25") }
        )
        Button(
            enabled = manualIp.isNotBlank() && !checking && !connected,
            onClick = {
                val ip = manualIp.trim()
                checking = true
                statusText = "TV pairing port‌ను తనిఖీ చేస్తోంది…"
                scope.launch {
                    val reachable = withContext(Dispatchers.IO) {
                        try { Socket().use { it.connect(InetSocketAddress(ip, 6467), 2500); true } }
                        catch (_: Exception) { false }
                    }
                    checking = false
                    statusText = if (reachable) "Pairing service కనిపించింది. Connect నొక్కి TV codeతో Pair చేయండి." else "TV pairing port అందుబాటులో లేదు. IP, ఒకే Wi-Fi, TV Remote service తనిఖీ చేయండి."
                }
            }
        ) { Text(if (checking) "Checking…" else "Check TV connection") }

        if (devices.isNotEmpty()) {
            Text("గుర్తించిన పరికరాలు: ${devices.size}", style = MaterialTheme.typography.titleSmall)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f, fill = false)) {
                items(devices, key = { "${it.name}-${it.type}" }) { device ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(device.name, style = MaterialTheme.typography.titleMedium)
                            Text(if (device.type.contains("googlecast")) "Google Cast (discovery only)" else "Android TV Remote v2")
                            Text("Network: ${device.host?.hostAddress ?: "తెలియదు"}:${device.port}")
                            if (device.type.contains("androidtvremote2")) {
                                Button(onClick = {
                                    manualIp = device.host?.hostAddress.orEmpty()
                                    scope.launch { client.connect(manualIp) }
                                }, enabled = !connected) { Text("Connect / Pair this TV") }
                            }
                        }
                    }
                }
            }
        }

        if (manualIp.isNotBlank() && connection !is ConnectionStatus.Connected) {
            OutlinedButton(onClick = { scope.launch { client.connect(manualIp.trim()) } }, enabled = !needsPairing) {
                Text("Connect using TV IP")
            }
        }

        Text(
            when (connection) {
                is ConnectionStatus.Connected -> "కనెక్ట్ అయింది: ${(connection as ConnectionStatus.Connected).deviceName}"
                is ConnectionStatus.Connecting -> (connection as ConnectionStatus.Connecting).message
                is ConnectionStatus.NeedsPairing -> "TV స్క్రీన్‌పై కనిపించే 6 అక్షరాల pairing code నమోదు చేయండి."
                is ConnectionStatus.Error -> (connection as ConnectionStatus.Error).message
                ConnectionStatus.Disconnected -> "ఇంకా TVకి కనెక్ట్ కాలేదు."
            },
            style = MaterialTheme.typography.bodyMedium
        )

        if (needsPairing) {
            OutlinedTextField(
                value = pinCode,
                onValueChange = { pinCode = it.uppercase().filter { c -> c.isDigit() || c in 'A'..'F' }.take(6) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("TV Pairing Code (6 characters)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
            )
            Button(onClick = { scope.launch { client.finishPairing(pinCode) } }, enabled = pinCode.length == 6) {
                Text("Pair TV")
            }
        }

        if (connected) {
            Text("Remote Controls", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RemoteButton("Power", Modifier.weight(1f)) { client.sendKey(RemoteKey.POWER) }
                RemoteButton("Home", Modifier.weight(1f)) { client.sendKey(RemoteKey.HOME) }
                RemoteButton("Back", Modifier.weight(1f)) { client.sendKey(RemoteKey.BACK) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RemoteButton("▲", Modifier.weight(1f)) { client.sendKey(RemoteKey.DPAD_UP) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RemoteButton("◀", Modifier.weight(1f)) { client.sendKey(RemoteKey.DPAD_LEFT) }
                RemoteButton("OK", Modifier.weight(1f)) { client.sendKey(RemoteKey.DPAD_CENTER) }
                RemoteButton("▶", Modifier.weight(1f)) { client.sendKey(RemoteKey.DPAD_RIGHT) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RemoteButton("▼", Modifier.weight(1f)) { client.sendKey(RemoteKey.DPAD_DOWN) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RemoteButton("Vol +", Modifier.weight(1f)) { client.sendKey(RemoteKey.VOLUME_UP) }
                RemoteButton("Mute", Modifier.weight(1f)) { client.sendKey(RemoteKey.VOLUME_MUTE) }
                RemoteButton("Vol −", Modifier.weight(1f)) { client.sendKey(RemoteKey.VOLUME_DOWN) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RemoteButton("Play/Pause", Modifier.weight(1f)) { client.sendKey(RemoteKey.MEDIA_PLAY_PAUSE) }
                RemoteButton("Input", Modifier.weight(1f)) { client.sendKey(RemoteKey.TV_INPUT) }
                RemoteButton("Disconnect", Modifier.weight(1f)) { client.disconnect() }
            }
        }
    }
}

@Composable
private fun RemoteButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier) { Text(label) }
}
