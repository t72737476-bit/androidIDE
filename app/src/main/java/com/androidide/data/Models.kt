package com.androidide.data

import kotlinx.serialization.Serializable

enum class Template(val id: String, val label: String, val description: String) {
    EMPTY("empty", "Empty Activity", "Activity dasar dengan layout XML (hello world)"),
    COMPOSE("compose", "Compose", "Jetpack Compose tanpa XML (wajib Kotlin)"),
    LIBRARY("library", "Library", "Android Library (menghasilkan AAR)"),
    WEB("web", "Web", "HTML + CSS + JS untuk console build");

    val isWeb: Boolean get() = this == WEB
    val requiresKotlin: Boolean get() = this == COMPOSE
}

enum class Language(val id: String, val label: String) {
    KOTLIN("kotlin", "Kotlin"),
    JAVA("java", "Java");
}

enum class BuildType(val label: String, val input: String) {
    DEBUG("Build Debug", "debug"),
    RELEASE("Build Release", "release"),
    RELEASE_AND_DEBUG("Build Release + Debug (2 APK)", "both"),
    AAB("Build AAB", "aab"),
    CONSOLE("Run Console (Web, dll.)", "console");
}

@Serializable
data class ProjectMeta(
    val id: String,
    val name: String,
    val packageName: String,
    val template: String,
    val language: String,
    val minSdk: Int,
    val repoFullName: String = "",
    val pushed: Boolean = false
) {
    val templateEnum: Template
        get() = Template.entries.first { it.id == template }
    val languageEnum: Language?
        get() = Language.entries.firstOrNull { it.id == language }
    val workflowFile: String get() = "androidide.yml"
}

@Serializable
data class RunState(
    val runId: Long = 0,
    val status: String = "",
    val conclusion: String? = null,
    val notified: Boolean = false
)

data class TokenCheck(
    val login: String,
    val scopes: List<String>
) {
    fun hasAll(vararg required: String): Boolean =
        required.all { scopes.contains(it) }
}
