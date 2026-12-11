package com.androidide.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.androidide.data.ProjectMeta
import com.androidide.data.ProjectsStore
import com.androidide.data.TokenStore
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNewProject: () -> Unit,
    onOpenProject: (ProjectMeta) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var projects by remember { mutableStateOf(ProjectsStore.load(context)) }
    var showTokenDialog by remember { mutableStateOf(false) }
    var tokenStatus by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<ProjectMeta?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("androidIDE") },
                actions = {
                    IconButton(onClick = { showTokenDialog = true }) {
                        Icon(Icons.Default.Lock, contentDescription = "Token GitHub")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewProject) {
                Icon(Icons.Default.Add, contentDescription = "Proyek Baru")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            Text(
                "Riwayat Proyek",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            tokenStatus?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            if (projects.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Belum ada proyek", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tekan tombol + untuk membuat proyek baru.\nStruktur proyek otomatis dibuat dan dipush ke repo GitHub-mu.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(projects, key = { it.id }) { project ->
                        ProjectRow(
                            project = project,
                            onClick = { onOpenProject(project) },
                            onDelete = { deleteTarget = project }
                        )
                    }
                }
            }
        }
    }

    if (showTokenDialog) {
        TokenDialog(
            initial = TokenStore.get(context) ?: "",
            onDismiss = { showTokenDialog = false },
            onSave = { token ->
                showTokenDialog = false
                scope.launch {
                    tokenStatus = "Memeriksa token…"
                    try {
                        val check = withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.androidide.data.ProjectRepository(token).verifyToken()
                        }
                        TokenStore.save(context, token)
                        tokenStatus = "Token valid — ${check.login} (scope: ${check.scopes.joinToString(", ")})"
                    } catch (e: Exception) {
                        tokenStatus = "Token tidak valid: ${e.message}"
                    }
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus repo?") },
            text = {
                Text(
                    "Repo GitHub \"${target.repoFullName}\" akan dihapus permanen. " +
                        "Butuh scope delete_repo. Riwayat proyek lokal tetap ada."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    scope.launch {
                        val token = TokenStore.get(context)
                        if (token == null || !target.pushed) {
                            tokenStatus = "Tidak ada repo GitHub untuk dihapus"
                            return@launch
                        }
                        try {
                            withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.androidide.data.ProjectRepository(token).deleteRepo(target)
                            }
                            ProjectsStore.upsert(
                                context,
                                target.copy(repoFullName = "", pushed = false)
                            )
                            projects = ProjectsStore.load(context)
                            tokenStatus = "Repo ${target.name} dihapus dari GitHub"
                        } catch (e: Exception) {
                            tokenStatus = "Gagal hapus repo: ${e.message}"
                        }
                    }
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectRow(
    project: ProjectMeta,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(project.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${project.templateEnum.label} • ${project.packageName} • minSdk ${project.minSdk}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    if (project.pushed) "Repo: ${project.repoFullName}" else "Belum dipush ke GitHub",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (project.pushed) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.error
                )
            }
            if (project.pushed) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Hapus repo",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun TokenDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Token GitHub") },
        text = {
            Column {
                Text(
                    "Personal Access Token (Classic). Scope wajib: repo, workflow, delete_repo.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("ghp_…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(value.trim()) }, enabled = value.isNotBlank()) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
