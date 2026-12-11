package com.androidide.data

import android.util.Base64
import com.androidide.util.NotificationUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class ProjectRepository(private val token: String) {

    private val service = GitHub.service(token)

    suspend fun verifyToken(): TokenCheck = withContext(Dispatchers.IO) {
        val response = service.user()
        if (!response.isSuccessful) {
            throw RuntimeException("HTTP ${response.code()} — token tidak valid")
        }
        val login = response.body()?.login ?: throw RuntimeException("Respons kosong")
        val scopes = response.headers()["X-OAuth-Scopes"]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()
        TokenCheck(login, scopes)
    }

    suspend fun repoTree(meta: ProjectMeta): List<String> = withContext(Dispatchers.IO) {
        val full = meta.repoFullName
        require(full.isNotBlank()) { "Proyek belum dipush ke GitHub" }
        val owner = full.substringBefore('/')
        val name = full.substringAfter('/')
        service.tree(owner, name, "main").tree
            .filter { it.type == "blob" }
            .map { it.path }
    }

    suspend fun fetchFileContent(meta: ProjectMeta, relPath: String): String =
        withContext(Dispatchers.IO) {
            val full = meta.repoFullName
            require(full.isNotBlank()) { "Proyek belum dipush ke GitHub" }
            val owner = full.substringBefore('/')
            val name = full.substringAfter('/')
            val file = service.getFile(owner, name, GitHub.encodePath(relPath), "main")
            val encoded = file.content
                ?: throw RuntimeException("File terlalu besar untuk diunduh via API")
            String(
                Base64.decode(encoded.replace("\n", "").replace("\r", ""), Base64.DEFAULT),
                Charsets.UTF_8
            )
        }

    suspend fun deleteRepo(meta: ProjectMeta) = withContext(Dispatchers.IO) {
        val full = meta.repoFullName
        require(full.isNotBlank()) { "Repo tidak ditemukan" }
        val owner = full.substringBefore('/')
        val name = full.substringAfter('/')
        val response = service.deleteRepo(owner, name)
        if (!response.isSuccessful) {
            throw RuntimeException(
                "Gagal hapus repo: HTTP ${response.code()} " +
                    "(butuh scope delete_repo)"
            )
        }
    }

    suspend fun ensureRepo(meta: ProjectMeta): Repo = withContext(Dispatchers.IO) {
        if (meta.repoFullName.isNotBlank()) {
            val owner = meta.repoFullName.substringBefore('/')
            Repo(full_name = meta.repoFullName, owner = RepoOwner(owner))
        } else {
            service.createRepo(
                CreateRepoRequest(
                    name = meta.name,
                    description = "Proyek ${meta.templateEnum.label} dibuat dengan androidIDE"
                )
            )
        }
    }

    suspend fun pushProject(
        meta: ProjectMeta,
        dir: File,
        onProgress: (String) -> Unit
    ): ProjectMeta = withContext(Dispatchers.IO) {
        val repo = ensureRepo(meta)
        val owner = repo.full_name.substringBefore('/')
        val name = repo.full_name.substringAfter('/')

        val files = collectFiles(dir)
        files.forEach { file ->
            val rel = file.relativeTo(dir).invariantSeparatorsPath
            onProgress("Push: $rel")
            putFile(owner, name, rel, file.readText(), null)
        }
        meta.copy(repoFullName = repo.full_name, pushed = true)
    }

    suspend fun pushFile(meta: ProjectMeta, relPath: String, content: String) =
        withContext(Dispatchers.IO) {
            val full = meta.repoFullName
            require(full.isNotBlank()) { "Proyek belum dipush ke GitHub" }
            val owner = full.substringBefore('/')
            val name = full.substringAfter('/')
            val sha = try {
                service.getFile(owner, name, GitHub.encodePath(relPath), "main").sha
            } catch (e: Exception) {
                null
            }
            putFile(owner, name, relPath, content, sha)
        }

    private suspend fun putFile(owner: String, name: String, relPath: String, content: String, sha: String?) {
        val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val body = PutFileRequest(
            message = "androidIDE: update $relPath",
            content = encoded,
            branch = "main",
            sha = sha
        )
        try {
            service.putFile(owner, name, GitHub.encodePath(relPath), body)
        } catch (e: Exception) {
            if (sha == null) {
                service.putFile(
                    owner, name, GitHub.encodePath(relPath),
                    body.copy(branch = null)
                )
            } else {
                throw e
            }
        }
    }

    suspend fun triggerBuild(meta: ProjectMeta, buildType: BuildType) = withContext(Dispatchers.IO) {
        val full = meta.repoFullName
        require(full.isNotBlank()) { "Proyek belum dipush ke GitHub" }
        val owner = full.substringBefore('/')
        val name = full.substringAfter('/')
        val response = service.dispatch(
            owner, name, meta.workflowFile,
            DispatchRequest(ref = "main", inputs = mapOf("build_type" to buildType.input))
        )
        if (!response.isSuccessful) {
            throw RuntimeException("Gagal memicu build: HTTP ${response.code()}")
        }
    }

    suspend fun latestRun(meta: ProjectMeta): WorkflowRun? = withContext(Dispatchers.IO) {
        val full = meta.repoFullName
        if (full.isBlank()) return@withContext null
        val owner = full.substringBefore('/')
        val name = full.substringAfter('/')
        service.runs(owner, name).workflow_runs.firstOrNull()
    }

    suspend fun jobs(meta: ProjectMeta, runId: Long): List<Job> = withContext(Dispatchers.IO) {
        val full = meta.repoFullName
        val owner = full.substringBefore('/')
        val name = full.substringAfter('/')
        service.jobs(owner, name, runId).jobs
    }

    suspend fun jobLog(meta: ProjectMeta, jobId: Long): String = withContext(Dispatchers.IO) {
        val full = meta.repoFullName
        val owner = full.substringBefore('/')
        val name = full.substringAfter('/')
        val url = String.format(GitHub.LOGS_URL, owner, name, jobId)
        service.jobLogs(url).string()
    }

    suspend fun artifacts(meta: ProjectMeta, runId: Long): List<Artifact> = withContext(Dispatchers.IO) {
        val full = meta.repoFullName
        if (full.isBlank()) return@withContext emptyList()
        val owner = full.substringBefore('/')
        val name = full.substringAfter('/')
        service.artifacts(owner, name, runId).artifacts.filterNot { it.expired }
    }

    suspend fun downloadArtifact(meta: ProjectMeta, artifactId: Long): okhttp3.ResponseBody =
        withContext(Dispatchers.IO) {
            val full = meta.repoFullName
            require(full.isNotBlank()) { "Proyek belum dipush ke GitHub" }
            val owner = full.substringBefore('/')
            val name = full.substringAfter('/')
            service.downloadArtifact(owner, name, artifactId)
        }

    private fun collectFiles(dir: File): List<File> {
        val out = mutableListOf<File>()
        fun walk(f: File) {
            f.listFiles()?.sortedBy { it.path }?.forEach { child ->
                if (child.isDirectory) walk(child) else out.add(child)
            }
        }
        walk(dir)
        return out.filterNot { it.path.contains("/.git/") }
    }

    companion object {
        fun materialize(context: android.content.Context, meta: ProjectMeta): ProjectMeta {
            val dir = ProjectsStore.projectDir(context, meta)
            val files = TemplateGenerator.generate(meta)
            files.forEach { (rel, content) ->
                val f = File(dir, rel)
                f.parentFile?.mkdirs()
                f.writeText(content)
            }
            return meta
        }

        fun listProjectFiles(dir: File): List<File> {
            val out = mutableListOf<File>()
            fun walk(f: File) {
                f.listFiles()?.sortedBy { it.path }?.forEach { child ->
                    if (child.isDirectory) walk(child) else out.add(child)
                }
            }
            walk(dir)
            return out.filterNot { it.path.contains("/.git/") }
        }

        fun notifyBuildStatus(
            context: android.content.Context,
            meta: ProjectMeta,
            status: String,
            conclusion: String?
        ) {
            when {
                status == "completed" && conclusion == "success" ->
                    NotificationUtil.notifyBuild(
                        context, meta.id,
                        "Build berhasil",
                        "${meta.name}: build selesai. APK/AAB siap diunduh dari artifact GitHub."
                    )
                status == "completed" && conclusion != null ->
                    NotificationUtil.notifyBuild(
                        context, meta.id,
                        "Build error",
                        "${meta.name}: build gagal ($conclusion). Cek log di aplikasi."
                    )
                status == "in_progress" || status == "queued" ->
                    NotificationUtil.notifyBuild(
                        context, meta.id,
                        "Build berjalan",
                        "${meta.name}: build sedang berjalan di GitHub Actions."
                    )
            }
        }
    }
}
