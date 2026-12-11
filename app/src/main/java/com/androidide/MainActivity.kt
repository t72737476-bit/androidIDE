package com.androidide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.androidide.data.Prefs
import com.androidide.data.ProjectMeta
import com.androidide.data.TokenStore
import com.androidide.ui.AndroidIDETheme
import com.androidide.ui.BuildScreen
import com.androidide.ui.EditorScreen
import com.androidide.ui.HomeScreen
import com.androidide.ui.NewProjectScreen
import com.androidide.ui.PermissionsScreen
import com.androidide.ui.PrivacyScreen
import com.androidide.ui.TokenSetupScreen
import com.androidide.util.NotificationUtil

sealed interface Screen {
    data object Privacy : Screen
    data object Permissions : Screen
    data object TokenSetup : Screen
    data object Home : Screen
    data object NewProject : Screen
    data class Editor(val project: ProjectMeta) : Screen
    data class Build(val project: ProjectMeta) : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationUtil.createChannels(this)
        setContent {
            AndroidIDETheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    var screen by remember { mutableStateOf<Screen?>(null) }

    LaunchedEffect(Unit) {
        val onboarding = Prefs.onboarding(context)
        screen = when {
            !onboarding.privacyAccepted -> Screen.Privacy
            !onboarding.permissionsDone -> Screen.Permissions
            TokenStore.get(context).isNullOrBlank() -> Screen.TokenSetup
            else -> Screen.Home
        }
    }

    when (val s = screen) {
        null -> {}
        Screen.Privacy -> PrivacyScreen(
            onAccepted = {
                Prefs.setOnboarding(
                    context,
                    Prefs.onboarding(context).copy(privacyAccepted = true)
                )
                screen = Screen.Permissions
            }
        )
        Screen.Permissions -> PermissionsScreen(
            onDone = {
                Prefs.setOnboarding(
                    context,
                    Prefs.onboarding(context).copy(privacyAccepted = true, permissionsDone = true)
                )
                screen = Screen.TokenSetup
            }
        )
        Screen.TokenSetup -> TokenSetupScreen(
            onDone = { screen = Screen.Home }
        )
        Screen.Home -> HomeScreen(
            onNewProject = { screen = Screen.NewProject },
            onOpenProject = { screen = Screen.Editor(it) }
        )
        Screen.NewProject -> NewProjectScreen(
            onCreated = { screen = Screen.Editor(it) },
            onCancel = { screen = Screen.Home }
        )
        is Screen.Editor -> EditorScreen(
            project = s.project,
            onBuild = { screen = Screen.Build(s.project) },
            onBack = { screen = Screen.Home }
        )
        is Screen.Build -> BuildScreen(
            project = s.project,
            onBack = { screen = Screen.Editor(s.project) }
        )
    }
}
