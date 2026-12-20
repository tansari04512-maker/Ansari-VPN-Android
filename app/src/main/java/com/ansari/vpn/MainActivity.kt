package com.ansari.vpn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var serverConfig by remember { mutableStateOf("") }
                var status by remember { mutableStateOf("Not connected") }
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("ANSARI VPN", style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(8.dp))
                        Text("Private connection client")
                        Spacer(Modifier.height(28.dp))
                        Text("Connection status: $status")
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = serverConfig,
                            onValueChange = { serverConfig = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("VPN server profile") },
                            placeholder = { Text("Add a valid WireGuard profile") },
                            minLines = 4
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("DNS: Google Public DNS (dns.google)")
                        Text("Resolver addresses: 8.8.8.8 and 8.8.4.4")
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = { status = "Setup required: add a supported VPN server profile" },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = serverConfig.isNotBlank()
                        ) {
                            Text("Connect")
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { status = "Not connected" },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Disconnect")
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "A DNS address alone cannot create a VPN tunnel. A reachable VPN server and a compatible tunnel implementation are required."
                        )
                    }
                }
            }
        }
    }
}
