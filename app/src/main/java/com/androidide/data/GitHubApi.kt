package com.androidide.data

import kotlinx.serialization.Serializable
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url
import java.net.URLEncoder

@Serializable
data class GitHubUser(
    val login: String
)

@Serializable
data class CreateRepoRequest(
    val name: String,
    val description: String,
    val private: Boolean = false,
    val auto_init: Boolean = false
)

@Serializable
data class RepoOwner(
    val login: String
)

@Serializable
data class Repo(
    val full_name: String,
    val default_branch: String? = null,
    val owner: RepoOwner? = null
)

@Serializable
data class PutFileRequest(
    val message: String,
    val content: String,
    val branch: String? = null,
    val sha: String? = null
)

@Serializable
data class FileSha(
    val sha: String,
    val path: String
)

@Serializable
data class PutFileResponse(
    val content: FileSha? = null
)

@Serializable
data class FileResponse(
    val sha: String,
    val path: String,
    val content: String? = null,
    val encoding: String? = null
)

@Serializable
data class WorkflowRun(
    val id: Long,
    val name: String? = null,
    val status: String,
    val conclusion: String? = null,
    val head_branch: String? = null,
    val html_url: String? = null,
    val created_at: String? = null
)

@Serializable
data class RunsResponse(
    val workflow_runs: List<WorkflowRun> = emptyList(),
    val total_count: Int = 0
)

@Serializable
data class JobStep(
    val name: String,
    val status: String,
    val conclusion: String? = null
)

@Serializable
data class Job(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String? = null,
    val steps: List<JobStep> = emptyList()
)

@Serializable
data class JobsResponse(
    val jobs: List<Job> = emptyList(),
    val total_count: Int = 0
)

@Serializable
data class TreeItem(
    val path: String,
    val type: String,
    val sha: String,
    val size: Long = 0
)

@Serializable
data class TreeResponse(
    val tree: List<TreeItem> = emptyList(),
    val truncated: Boolean = false
)

@Serializable
data class Artifact(
    val id: Long,
    val name: String,
    val size_in_bytes: Long = 0,
    val expired: Boolean = false
)

@Serializable
data class ArtifactsResponse(
    val artifacts: List<Artifact> = emptyList(),
    val total_count: Int = 0
)

@Serializable
data class DispatchRequest(
    val ref: String,
    val inputs: Map<String, String> = emptyMap()
)

interface GitHubService {

    @GET("user")
    suspend fun user(): retrofit2.Response<GitHubUser>

    @POST("user/repos")
    suspend fun createRepo(@Body body: CreateRepoRequest): Repo

    @DELETE("repos/{owner}/{repo}")
    suspend fun deleteRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): retrofit2.Response<Unit>

    @GET("repos/{owner}/{repo}/git/trees/{branch}")
    suspend fun tree(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch") branch: String,
        @Query("recursive") recursive: String = "1"
    ): TreeResponse

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun putFile(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body body: PutFileRequest
    ): PutFileResponse

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getFile(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Query("ref") ref: String
    ): FileResponse

    @POST("repos/{owner}/{repo}/actions/workflows/{workflow}/dispatches")
    suspend fun dispatch(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("workflow") workflow: String,
        @Body body: DispatchRequest
    ): retrofit2.Response<Unit>

    @GET("repos/{owner}/{repo}/actions/runs")
    suspend fun runs(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 10
    ): RunsResponse

    @GET("repos/{owner}/{repo}/actions/runs/{runId}/jobs")
    suspend fun jobs(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("runId") runId: Long
    ): JobsResponse

    @GET("repos/{owner}/{repo}/actions/runs/{runId}/artifacts")
    suspend fun artifacts(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("runId") runId: Long
    ): ArtifactsResponse

    @Streaming
    @GET("repos/{owner}/{repo}/actions/artifacts/{artifactId}/zip")
    suspend fun downloadArtifact(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("artifactId") artifactId: Long
    ): ResponseBody

    @Streaming
    @GET
    suspend fun jobLogs(@Url url: String): ResponseBody

    @POST("repos/{owner}/{repo}/actions/runs/{runId}/rerun")
    suspend fun rerun(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("runId") runId: Long
    ): retrofit2.Response<Unit>
}

object GitHub {

    const val BASE_URL = "https://api.github.com/"
    const val LOGS_URL = "https://api.github.com/repos/%s/%s/actions/jobs/%d/logs"

    private val json = kotlinx.serialization.json.Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    fun service(token: String): GitHubService {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .addHeader("User-Agent", "androidIDE-app")
                    .build()
                chain.proceed(request)
            }
            .connectTimeout(java.time.Duration.ofSeconds(30))
            .readTimeout(java.time.Duration.ofSeconds(60))
            .build()
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(GitHubService::class.java)
    }

    fun encodePath(path: String): String =
        URLEncoder.encode(path, "UTF-8").replace("+", "%20")
}

fun jsonRequestBody(raw: String): RequestBody =
    RequestBody.create("application/json".toMediaType(), raw)
