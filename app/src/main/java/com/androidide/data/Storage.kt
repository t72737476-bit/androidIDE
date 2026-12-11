package com.androidide.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object TokenStore {

    private const val FILE = "secure_prefs"
    private const val KEY = "gh_token"

    private fun prefs(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context,
            FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun save(context: Context, token: String) {
        prefs(context).edit().putString(KEY, token).apply()
    }

    fun get(context: Context): String? {
        return try {
            prefs(context).getString(KEY, null)
        } catch (e: Exception) {
            null
        }
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY).apply()
    }
}

@Serializable
data class Onboarding(
    val privacyAccepted: Boolean = false,
    val permissionsDone: Boolean = false
)

object Prefs {

    private const val FILE = "app_prefs"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val json = Json { ignoreUnknownKeys = true }

    fun onboarding(context: Context): Onboarding {
        val raw = prefs(context).getString("onboarding", null) ?: return Onboarding()
        return try {
            json.decodeFromString<Onboarding>(raw)
        } catch (e: Exception) {
            Onboarding()
        }
    }

    fun setOnboarding(context: Context, value: Onboarding) {
        prefs(context).edit().putString("onboarding", json.encodeToString(value)).apply()
    }

    fun runState(context: Context, projectId: String): RunState {
        val raw = prefs(context).getString("run_$projectId", null) ?: return RunState()
        return try {
            json.decodeFromString<RunState>(raw)
        } catch (e: Exception) {
            RunState()
        }
    }

    fun setRunState(context: Context, projectId: String, state: RunState) {
        prefs(context).edit().putString("run_$projectId", json.encodeToString(state)).apply()
    }
}

object ProjectsStore {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    fun load(context: Context): List<ProjectMeta> {
        val raw = prefs(context).getString("projects", null) ?: return emptyList()
        return try {
            json.decodeFromString<List<ProjectMeta>>(raw)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, projects: List<ProjectMeta>) {
        prefs(context).edit().putString("projects", json.encodeToString(projects)).apply()
    }

    fun upsert(context: Context, project: ProjectMeta) {
        val current = load(context).toMutableList()
        val idx = current.indexOfFirst { it.id == project.id }
        if (idx >= 0) current[idx] = project else current.add(0, project)
        save(context, current)
    }

    fun projectDir(context: Context, project: ProjectMeta): java.io.File =
        java.io.File(context.filesDir, "projects/" + project.id)
}
