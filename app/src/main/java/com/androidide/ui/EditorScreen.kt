package com.androidide.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.androidide.data.ProjectMeta
import com.androidide.data.ProjectRepository
import com.androidide.data.ProjectsStore
import com.androidide.data.TokenStore
import io.github.rosemoe.sora.widget.CodeEditor
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    project: ProjectMeta,
    onBuild: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var current by remember { mutableStateOf(project) }
    val dir = remember { ProjectsStore.projectDir(context, project) }
    var repoPaths by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedPath by remember { mutableStateOf<String?>(null) }
    var text by remember { mutableStateOf("") }
    var pushing by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }

    fun localFile(path: String): File = File(dir, path)

    fun displayName(path: String): String = path.substringAfterLast('/')

    fun open(path: String) {
        selectedPath = path
        scope.launch {
            val local = localFile(path)
            text = if (local.exists()) {
                local.readText()
            } else {
                val token = TokenStore.get(context)
                try {
                    ProjectRepository(token ?: return@launch).fetchFileContent(current, path)
                } catch (e: Exception) {
                    snackbar.showSnackbar("Gagal memuat $path: ${e.message}")
                    ""
                }
            }
        }
    }

    fun allPaths(): List<String> {
        val local = ProjectRepository.listProjectFiles(dir)
            .map { it.relativeTo(dir).invariantSeparatorsPath }
        return (repoPaths + local).distinct().sorted()
    }

    // Strategi: saat masuk editor, struktur hello world sudah dibuat;
    // jika belum dipush, otomatis push ke repo GitHub.
    LaunchedEffect(current.id) {
        if (!current.pushed && current.repoFullName.isBlank()) {
            val token = TokenStore.get(context)
            if (token == null) {
                snackbar.showSnackbar("Atur token GitHub dulu (langkah 3)")
            } else {
                pushing = true
                try {
                    val repo = ProjectRepository(token)
                    snackbar.showSnackbar("Membuat repo & push struktur proyek…")
                    val updated = repo.pushProject(current, dir) { }
                    current = updated
                    ProjectsStore.upsert(context, updated)
                    snackbar.showSnackbar("Proyek dipush ke ${updated.repoFullName}")
                    refreshTick++
                } catch (e: Exception) {
                    snackbar.showSnackbar("Push gagal: ${e.message}")
                } finally {
                    pushing = false
                }
            }
        }
        if (selectedPath == null) {
            selectedPath = allPaths().firstOrNull { it.endsWith("MainActivity.kt") }
                ?: allPaths().firstOrNull { it.endsWith("MainActivity.java") }
                ?: allPaths().firstOrNull()
            selectedPath?.let { open(it) }
        }
    }

    // Riwayat proyek: seluruh isi repo diambil dari GitHub.
    LaunchedEffect(current.repoFullName, refreshTick) {
        val token = TokenStore.get(context) ?: return@LaunchedEffect
        if (!current.pushed) return@LaunchedEffect
        try {
            repoPaths = ProjectRepository(token).repoTree(current)
        } catch (e: Exception) {
            snackbar.showSnackbar("Gagal memuat isi repo: ${e.message}")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(current.name + if (pushing) " (mengunggah…)" else "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        selectedPath?.let { localFile(it).writeText(text) }
                        scope.launch { snackbar.showSnackbar("Disimpan: ${displayName(selectedPath ?: "")}") }
                    }) {
                        Icon(Icons.Default.Done, contentDescription = "Simpan")
                    }
                    IconButton(onClick = {
                        val token = TokenStore.get(context)
                        val path = selectedPath
                        if (token == null || !current.pushed || path == null) {
                            scope.launch { snackbar.showSnackbar("Butuh token & proyek yang sudah dipush") }
                            return@IconButton
                        }
                        localFile(path).writeText(text)
                        scope.launch {
                            try {
                                ProjectRepository(token).pushFile(current, path, text)
                                snackbar.showSnackbar("Terpush: $path")
                                refreshTick++
                            } catch (e: Exception) {
                                snackbar.showSnackbar("Push gagal: ${e.message}")
                            }
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Push file")
                    }
                    IconButton(onClick = { refreshTick++ }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Muat ulang isi repo")
                    }
                    IconButton(onClick = onBuild) {
                        Icon(Icons.Default.Build, contentDescription = "Build")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            LazyRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                items(allPaths(), key = { it }) { path ->
                    FilterChip(
                        selected = selectedPath == path,
                        onClick = { open(path) },
                        label = { Text(displayName(path)) },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    buildString {
                        append(if (current.pushed) "Repo: ${current.repoFullName}" else "Menyiapkan push ke GitHub…")
                        if (repoPaths.isNotEmpty()) append("  •  ${repoPaths.size} file dari GitHub")
                        selectedPath?.let { append("  •  $it") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(8.dp)
                )
            }
            AndroidView(
                factory = { ctx ->
                    CodeEditor(ctx).apply {
                        setText(text)
                        setEditorLanguage(null)
                    }
                },
                update = { editor ->
                    val currentText = editor.text.toString()
                    if (currentText != text) {
                        editor.setText(text)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
