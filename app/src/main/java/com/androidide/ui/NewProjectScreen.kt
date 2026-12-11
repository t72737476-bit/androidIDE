package com.androidide.ui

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.androidide.data.Language
import com.androidide.data.ProjectMeta
import com.androidide.data.ProjectRepository
import com.androidide.data.ProjectsStore
import com.androidide.data.Template
import java.util.UUID

private val SDK_OPTIONS = (28..35).toList()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewProjectScreen(
    onCreated: (ProjectMeta) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var template by remember { mutableStateOf(Template.EMPTY) }
    var name by remember { mutableStateOf("") }
    var pkg by remember { mutableStateOf("") }
    var pkgEdited by remember { mutableStateOf(false) }
    var minSdk by remember { mutableStateOf(28) }
    var language by remember { mutableStateOf(Language.KOTLIN) }
    var sdkMenu by remember { mutableStateOf(false) }
    var langMenu by remember { mutableStateOf(false) }

    val nameError = name.isNotBlank() && !Regex("^[A-Za-z][A-Za-z0-9 _-]*$").matches(name)
    val pkgError = pkg.isNotBlank() && !Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$").matches(pkg)
    val valid = name.isNotBlank() && !nameError && pkg.isNotBlank() && !pkgError

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column {
            TopAppBar(title = { Text("Proyek Baru") })
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text("1. Pilih template", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Template.entries.forEach { t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = template == t,
                            onClick = {
                                template = t
                                if (t.requiresKotlin) language = Language.KOTLIN
                            }
                        )
                        Column {
                            Text(t.label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                t.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("2. Isi detail", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (!pkgEdited) {
                            pkg = it.trim().lowercase()
                                .replace(Regex("[^a-z0-9]+"), "")
                                .let { n -> if (n.isEmpty()) "" else "com.example.$n" }
                        }
                    },
                    label = { Text("Nama aplikasi") },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text("Hanya huruf, angka, spasi, tanda - dan _") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = pkg,
                    onValueChange = {
                        pkg = it
                        pkgEdited = true
                    },
                    label = { Text("Package (contoh: com.contoh.aplikasi)") },
                    isError = pkgError,
                    supportingText = if (pkgError) {
                        { Text("Minimal 2 bagian, huruf kecil: com.contoh.aplikasi") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))

                ExposedDropdownMenuBox(
                    expanded = sdkMenu,
                    onExpandedChange = { sdkMenu = it }
                ) {
                    OutlinedTextField(
                        value = "minSdk $minSdk",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("SDK minimum (28–35)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = sdkMenu,
                        onDismissRequest = { sdkMenu = false }
                    ) {
                        SDK_OPTIONS.forEach { sdk ->
                            DropdownMenuItem(
                                text = { Text("SDK $sdk") },
                                onClick = {
                                    minSdk = sdk
                                    sdkMenu = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                if (template.isWeb) {
                    Text(
                        "Bahasa: HTML + CSS + JS (template web)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = langMenu,
                        onExpandedChange = { langMenu = it }
                    ) {
                        OutlinedTextField(
                            value = language.label + if (template.requiresKotlin) " (wajib untuk Compose)" else "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Bahasa") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = langMenu,
                            onDismissRequest = { langMenu = false }
                        ) {
                            Language.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang.label) },
                                    onClick = {
                                        if (!template.requiresKotlin) language = lang
                                        langMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onCancel) { Text("Batal") }
                    Button(
                        onClick = {
                            val meta = ProjectMeta(
                                id = UUID.randomUUID().toString(),
                                name = name.trim(),
                                packageName = pkg.trim(),
                                template = template.id,
                                language = if (template.isWeb) "web" else language.id,
                                minSdk = minSdk
                            )
                            ProjectRepository.materialize(context, meta)
                            ProjectsStore.upsert(context, meta)
                            onCreated(meta)
                        },
                        enabled = valid
                    ) {
                        Text("Buat & Masuk Editor")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Setelah masuk editor, struktur hello world otomatis dibuat dan dipush ke repo GitHub sesuai nama aplikasi dan package.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
