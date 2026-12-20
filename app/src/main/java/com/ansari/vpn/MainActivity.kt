package com.ansari.vpn

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.StringReader

class MainActivity : ComponentActivity() {
    private var backend: GoBackend? = null
    private val tunnel = object : Tunnel {
        override fun getName(): String = "AnsariVPN"
        override fun onStateChange(newState: Tunnel.State) = Unit
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var profileText by remember { mutableStateOf("") }
                var profileName by remember { mutableStateOf("No profile selected") }
                var status by remember { mutableStateOf("Not connected") }
                var busy by remember { mutableStateOf(false) }
                var demoMode by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()

                fun connectNow() {
                    if (profileText.isBlank()) {
                        status = "Import a WireGuard .conf file first"
                        return
                    }
                    busy = true
                    status = "Connecting..."
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                val parsed = Config.parse(BufferedReader(StringReader(profileText)))
                                val wireGuard = backend ?: GoBackend(applicationContext).also { backend = it }
                                wireGuard.setState(tunnel, Tunnel.State.UP, parsed)
                            }
                            status = "Connected"
                        } catch (e: Exception) {
                            status = "Connection failed: ${e.message ?: "check profile and server"}"
                        } finally {
                            busy = false
                        }
                    }
                }

                val vpnPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) connectNow()
                    else status = "VPN permission was not granted"
                }

                val profilePicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        try {
                            val text = contentResolver.openInputStream(uri)?.use { input ->
                                BufferedReader(InputStreamReader(input)).readText()
                            } ?: error("Unable to read selected file")
                            // Use Google Public DNS inside the VPN interface.
                            val normalizedProfile = withGoogleDns(text)
                            Config.parse(BufferedReader(StringReader(normalizedProfile)))
                            profileText = normalizedProfile
                            profileName = uri.lastPathSegment?.substringAfterLast('/') ?: "WireGuard profile"
                            status = "Profile imported. Google DNS configured."
                        } catch (e: Exception) {
                            profileText = ""
                            profileName = "No profile selected"
                            status = "Invalid profile: ${e.message ?: "check the .conf file"}"
                        }
                    }
                }

                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("ANSARI VPN", style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(8.dp))
                        Text("WireGuard private connection")
                        Spacer(Modifier.height(28.dp))
                        Text("Connection status: $status")
                        if (demoMode) {
                            Spacer(Modifier.height(8.dp))
                            Text("DEMO MODE — no VPN tunnel is active; internet traffic is not protected.")
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Profile: $profileName")
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { profilePicker.launch(arrayOf("text/plain", "application/octet-stream")) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy
                        ) {
                            Text("Import WireGuard Profile")
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("DNS: Google Public DNS (dns.google)")
                        Text("Resolver: 8.8.8.8 and 8.8.4.4")
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                try {
                                    startActivity(Intent("android.settings.PRIVATE_DNS_SETTINGS"))
                                } catch (e: Exception) {
                                    status = "Open Android Settings and search for Private DNS"
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy
                        ) {
                            Text("Open Android Private DNS Settings")
                        }
                        Text("Set Private DNS provider hostname to: dns.google")
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = {
                                val permissionIntent: Intent? = VpnService.prepare(this@MainActivity)
                                if (permissionIntent != null) vpnPermissionLauncher.launch(permissionIntent)
                                else connectNow()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = profileText.isNotBlank() && !busy && status != "Connected" && !demoMode
                        ) {
                            Text(if (busy) "Please wait..." else "Connect")
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                busy = true
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.IO) {
                                            backend?.setState(tunnel, Tunnel.State.DOWN, null)
                                        }
                                        status = "Not connected"
                                    } catch (e: Exception) {
                                        status = "Disconnect failed: ${e.message ?: "unknown error"}"
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy
                        ) {
                            Text("Disconnect")
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                demoMode = !demoMode
                                status = if (demoMode) "Demo mode active — no VPN connection" else "Not connected"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy
                        ) {
                            Text(if (demoMode) "Exit Demo Mode" else "Enable Demo Mode")
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("Demo mode is only a UI test. It does not create a tunnel, change your IP, or protect internet traffic.")
                        Spacer(Modifier.height(8.dp))
                        Text("A real connection requires a valid WireGuard profile and a reachable VPN server.")
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // The tunnel is intentionally not stopped here; Android manages the VPN service lifecycle.
    }
}

private fun withGoogleDns(profile: String): String {
    val lines = profile.lines().toMutableList()
    val interfaceStart = lines.indexOfFirst { it.trim().equals("[Interface]", ignoreCase = true) }
    require(interfaceStart >= 0) { "WireGuard profile is missing [Interface]" }

    val interfaceEnd = (interfaceStart + 1 until lines.size).firstOrNull { index ->
        val line = lines[index].trim()
        line.startsWith("[") && line.endsWith("]")
    } ?: lines.size

    val dnsPattern = Regex("^\\s*DNS\\s*=", RegexOption.IGNORE_CASE)
    val dnsIndex = (interfaceStart + 1 until interfaceEnd).firstOrNull { index ->
        dnsPattern.containsMatchIn(lines[index])
    }

    if (dnsIndex != null) {
        lines[dnsIndex] = "DNS = 8.8.8.8, 8.8.4.4"
    } else {
        lines.add(interfaceEnd, "DNS = 8.8.8.8, 8.8.4.4")
    }
    return lines.joinToString("\n")
}