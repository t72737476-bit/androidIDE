package com.androidide.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.androidide.util.NotificationUtil

private fun batteryExempt(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

@Composable
fun PermissionsScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    var notifGranted by remember { mutableStateOf(NotificationUtil.canNotify(context)) }
    var storageGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= 33) true else granted(context, Manifest.permission.READ_EXTERNAL_STORAGE)
        )
    }
    var batteryIgnored by remember { mutableStateOf(batteryExempt(context)) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { notifGranted = NotificationUtil.canNotify(context) }

    val storageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { storageGranted = it || Build.VERSION.SDK_INT >= 33 }

    val batteryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { batteryIgnored = batteryExempt(context) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Izin Akses", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))

            PermissionRow(
                title = "Notifikasi",
                description = "Push notifikasi log build: berjalan / error / berhasil, dan notifikasi lain.",
                granted = notifGranted,
                required = true
            ) {
                if (Build.VERSION.SDK_INT >= 33) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    notifGranted = NotificationUtil.canNotify(context)
                }
            }
            Spacer(Modifier.height(12.dp))

            PermissionRow(
                title = "Penyimpanan",
                description = "Import file dan pilih folder sebagai repo. Di Android 13+ memakai pemilih file sistem (tanpa izin tambahan).",
                granted = storageGranted,
                required = false
            ) {
                if (Build.VERSION.SDK_INT < 33) {
                    storageLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
            }
            Spacer(Modifier.height(12.dp))

            PermissionRow(
                title = "Latar Belakang",
                description = "Agar progres build tidak berhenti saat aplikasi di latar belakang (pengecualian optimasi baterai).",
                granted = batteryIgnored,
                required = false
            ) {
                val intent = Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + context.packageName)
                )
                batteryLauncher.launch(intent)
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onDone,
                enabled = notifGranted,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Selesai — Masuk ke androidIDE")
            }
        }
    }
}

private fun granted(context: Context, permission: String): Boolean =
    context.checkSelfPermission(permission) == android.content.pm.PackageManager.PERMISSION_GRANTED

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    required: Boolean,
    onRequest: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.padding(4.dp))
                Text(
                    if (required) "(wajib)" else "(disarankan)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(description, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onRequest, enabled = !granted) {
                Text(if (granted) "Diberikan" else "Izinkan")
            }
        }
    }
}
