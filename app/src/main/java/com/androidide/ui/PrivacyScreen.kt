package com.androidide.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PrivacyScreen(onAccepted: () -> Unit) {
    var agreed by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Privasi & Keamanan", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            Text(
                "androidIDE menghormati privasimu:",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(8.dp))
            Bullet("Token GitHub disimpan terenkripsi di perangkat (EncryptedSharedPreferences).")
            Bullet("Token hanya digunakan untuk berkomunikasi dengan api.github.com.")
            Bullet("Kode proyekmu disimpan di penyimpanan internal aplikasi dan repo GitHub milikmu sendiri.")
            Bullet("Tidak ada data yang dikirim ke pihak ketiga selain GitHub.")
            Bullet("Log build diambil langsung (real) dari GitHub Actions.")
            Spacer(Modifier.height(16.dp))
            Text(
                "Jangan pernah membagikan token GitHub-mu kepada siapa pun.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(24.dp))
            androidx.compose.foundation.layout.Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                Text("Saya mengerti dan menyetujui")
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAccepted,
                enabled = agreed,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Lanjut ke Izin Akses")
            }
        }
    }
}

@Composable
private fun Bullet(text: String) {
    androidx.compose.foundation.layout.Row {
        Text("•  ", style = MaterialTheme.typography.bodyLarge)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}
