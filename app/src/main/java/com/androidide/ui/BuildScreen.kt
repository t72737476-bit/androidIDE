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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.androidide.data.Artifact
import com.androidide.data.BuildType
import com.androidide.data.Prefs
import com.androidide.data.ProjectMeta
import com.androidide.data.ProjectRepository
import com.androidide.data.ProjectsStore
import com.androidide.data.RunState
import com.androidide.data.TokenStore
import com.androidide.util.Downloads
import com.androidide.util.NotificationUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildScreen(
    project: ProjectMeta,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var meta by remember { mutableStateOf(ProjectsStore.load(context).firstOrNull { it.id == project.id } ?: project) }
    var runState by remember { mutableStateOf(Prefs.runState(context, meta.id)) }
    var jobSummary by remember { mutableStateOf<List<String>>(emptyList()) }
    var logText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var pollTick by remember { mutableStateOf(0) }
    var artifacts by remember { mutableStateOf<List<Artifact>>(emptyList()) }
    var downloading by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(meta.id, pollTick) {
        if (meta.repoFullName.isBlank()) return@LaunchedEffect
        val token = TokenStore.get(context) ?: return@LaunchedEffect
        val repo = ProjectRepository(token)
        while (isActive) {
            try {
                val run = repo.latestRun(meta)
                if (run != null) {
                    val previous = Prefs.runState(context, meta.id)
                    val changed = run.id != previous.runId || run.status != previous.status
                    if (changed) {
                        val next = RunState(
                            runId = run.id,
                            status = run.status,
                            conclusion = run.conclusion,
                            notified = false
                        )
                        runState = next
                        Prefs.setRunState(context, meta.id, next)
                        if (!previous.notified || previous.runId != run.id) {
                            ProjectRepository.notifyBuildStatus(context, meta, run.status, run.conclusion)
                        }
                    }
                    if (run.status != "completed") {
                        val jobs = repo.jobs(meta, run.id)
                        jobSummary = jobs.map { job ->
                            "${job.name}: ${job.status}" +
                                (job.conclusion?.let { " ($it)" } ?: "")
                        }
                    } else {
                        val jobs = repo.jobs(meta, run.id)
                        jobSummary = jobs.map { job ->
                            "${job.name}: ${job.conclusion ?: job.status}"
                        }
                        if (run.conclusion == "success") {
                            artifacts = repo.artifacts(meta, run.id)
                        }
                        if (logText.isBlank()) {
                            logText = fetchLogs(repo, meta, jobs)
                        }
                    }
                }
            } catch (e: Exception) {
                jobSummary = listOf("Gagal memuat status: ${e.message}")
            }
            delay(5000)
        }
    }

    fun trigger(type: BuildType) {
        val token = TokenStore.get(context)
        if (token == null) {
            scope.launch { snackbar.showSnackbar("Atur token GitHub dulu di Beranda") }
            return
        }
        scope.launch {
            busy = true
            try {
                val repo = ProjectRepository(token)
                var target = meta
                if (!target.pushed) {
                    val dir = ProjectsStore.projectDir(context, target)
                    target = repo.pushProject(target, dir) { }
                    ProjectsStore.upsert(context, target)
                    meta = target
                }
                repo.triggerBuild(target, type)
                Prefs.setRunState(context, target.id, RunState())
                runState = RunState()
                logText = ""
                artifacts = emptyList()
                jobSummary = listOf("Build ${type.label} dipicu — menunggu runner…")
                snackbar.showSnackbar("Build ${type.label} dipicu di GitHub")
                pollTick++
            } catch (e: Exception) {
                snackbar.showSnackbar("Gagal: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Build: ${meta.name}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text("Pilih jenis build", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            BuildType.entries.forEach { type ->
                OutlinedButton(
                    onClick = { trigger(type) },
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text(type.label)
                }
            }

            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Repo: ${meta.repoFullName.ifBlank { "belum dipush" }}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Run: ${runState.status.ifBlank { "belum ada" }}" +
                            (runState.conclusion?.let { " — $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall
                    )
                    jobSummary.forEach {
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val token = TokenStore.get(context) ?: return@Button
                        scope.launch {
                            busy = true
                            try {
                                val repo = ProjectRepository(token)
                                val run = repo.latestRun(meta)
                                if (run == null) {
                                    snackbar.showSnackbar("Belum ada run")
                                } else {
                                    val jobs = repo.jobs(meta, run.id)
                                    logText = fetchLogs(repo, meta, jobs)
                                    if (run.conclusion == "success") {
                                        artifacts = repo.artifacts(meta, run.id)
                                    }
                                }
                            } catch (e: Exception) {
                                snackbar.showSnackbar("Gagal memuat log: ${e.message}")
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy && meta.repoFullName.isNotBlank()
                ) {
                    Text("Muat log")
                }
                OutlinedButton(
                    onClick = {
                        scope.launch { snackbar.showSnackbar(logText.takeLast(200)) }
                    },
                    enabled = logText.isNotBlank()
                ) {
                    Text("Log terakhir")
                }
            }

            if (artifacts.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Build berhasil — unduh hasil dari artifact GitHub (bukan install):",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(4.dp))
                artifacts.forEach { artifact ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artifact.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${artifact.size_in_bytes / 1024} KB • artifact GitHub Actions",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val token = TokenStore.get(context) ?: return@OutlinedButton
                                    scope.launch {
                                        downloading = artifact.name
                                        try {
                                            val repo = ProjectRepository(token)
                                            val body = repo.downloadArtifact(meta, artifact.id)
                                            val where = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                body.byteStream().use { stream ->
                                                    Downloads.save(context, artifact.name + ".zip", stream)
                                                }
                                            }
                                            NotificationUtil.notifyBuild(
                                                context, meta.id,
                                                "Artifact terunduh",
                                                "${artifact.name}.zip tersimpan di $where"
                                            )
                                            snackbar.showSnackbar("Tersimpan: $where")
                                        } catch (e: Exception) {
                                            snackbar.showSnackbar("Unduhan gagal: ${e.message}")
                                        } finally {
                                            downloading = null
                                        }
                                    }
                                },
                                enabled = downloading == null
                            ) {
                                Text(
                                    if (downloading == artifact.name) "Mengunduh…"
                                    else "Unduh"
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Log build (nyata dari GitHub Actions)", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surface
            ) {
                if (logText.isBlank()) {
                    Text(
                        "Belum ada log. Pilih jenis build, lalu log akan diambil langsung dari GitHub.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.padding(12.dp)) {
                        val lines = logText.lines()
                        items(lines.size) { i ->
                            Text(
                                lines[i],
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun fetchLogs(
    repo: ProjectRepository,
    meta: com.androidide.data.ProjectMeta,
    jobs: List<com.androidide.data.Job>
): String = withContext(Dispatchers.IO) {
    val builder = StringBuilder()
    jobs.forEach { job ->
        builder.appendLine("=== ${job.name} [${job.conclusion ?: job.status}] ===")
        try {
            val log = repo.jobLog(meta, job.id)
            val lines = log.lines()
            if (lines.size > 400) {
                builder.appendLine("… (${lines.size - 400} baris awal dipangkas)")
                builder.append(lines.takeLast(400).joinToString("\n"))
            } else {
                builder.append(log)
            }
            builder.appendLine()
        } catch (e: Exception) {
            builder.appendLine("(log belum tersedia: ${e.message})")
        }
    }
    builder.toString()
}
