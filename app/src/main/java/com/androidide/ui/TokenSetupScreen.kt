package com.androidide.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.androidide.data.TokenStore
import kotlinx.coroutines.launch

private const val TOKEN_URL =
    "https://github.com/settings/tokens/new?scopes=repo,workflow,delete_repo&description=androidIDE"

@Composable
fun TokenSetupScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var token by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text("Token GitHub Classic", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))

            Text("Cara mengambil token:", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Step("1", "Buka github.com → Settings → Developer settings")
            Step("2", "Personal access tokens → Tokens (classic) → Generate new token (classic)")
            Step("3", "Centang scope di bawah ini, lalu Generate token")
            Step("4", "Salin token (ghp_…) dan tempel di sini")

            Spacer(Modifier.height(16.dp))
            Text("Scope yang harus dicentang:", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            ScopeRow("repo", "WAJIB", "Akses penuh repo: buat repo, push kode, baca isi repo, picu build & baca log Actions")
            ScopeRow("workflow", "WAJIB", "Membuat dan mengubah file .github/workflows — tanpa ini push ditolak GitHub")
            ScopeRow("delete_repo", "WAJIB", "Menghapus repo dari dalam aplikasi")
            ScopeRow("read:org", "OPSIONAL", "Hanya jika kamu bekerja dengan repo organisasi")

            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TOKEN_URL)))
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Buka halaman buat token di GitHub")
            }

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text("Tempel token di sini (ghp_…)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            status?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        status = "Memeriksa token…"
                        try {
                            val check = com.androidide.data.ProjectRepository(token.trim()).verifyToken()
                            val missing = listOf("repo", "workflow", "delete_repo")
                                .filter { !check.scopes.contains(it) }
                            if (missing.isNotEmpty()) {
                                status = "Token valid (${check.login}) tapi scope kurang: " +
                                    missing.joinToString(", ")
                            } else {
                                TokenStore.save(context, token.trim())
                                status = "Token valid — ${check.login} (scope: " +
                                    check.scopes.joinToString(", ") + ")"
                                onDone()
                            }
                        } catch (e: Exception) {
                            status = "Token tidak valid: ${e.message}"
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = token.isNotBlank() && !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Simpan & Masuk ke HOME")
            }
        }
    }
}

@Composable
private fun Step(number: String, text: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text("$number.  ", style = MaterialTheme.typography.bodyLarge)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ScopeRow(name: String, badge: String, description: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row {
                Text("✓ $name ", style = MaterialTheme.typography.titleSmall)
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (badge == "WAJIB") MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.secondary
                )
            }
            Text(description, style = MaterialTheme.typography.bodySmall)
        }
    }
}
