package io.shubham0204.smollmandroid.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.shubham0204.smollmandroid.system.KeepAliveService
import io.shubham0204.smollmandroid.system.ProcessCleaner
import io.shubham0204.smollmandroid.system.RootShell
import io.shubham0204.smollmandroid.system.SelfProtection
import io.shubham0204.smollmandroid.system.TweakSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val CONFIRM_PHRASE = "CLOSE APPS"

@Composable
fun RootTweaksScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var rootAvailable by remember { mutableStateOf<Boolean?>(null) }
    var status by remember { mutableStateOf("") }
    var protectSelf by remember { mutableStateOf(TweakSettings.protectSelf) }
    var keepAlive by remember { mutableStateOf(TweakSettings.keepAlive) }
    var overrideChats by remember { mutableStateOf(TweakSettings.overrideChats) }
    var useGpu by remember { mutableStateOf(TweakSettings.useGpu) }
    var useMmap by remember { mutableStateOf(TweakSettings.useMmap) }
    var useMlock by remember { mutableStateOf(TweakSettings.useMlock) }
    var cpuOnly by remember { mutableStateOf(TweakSettings.cpuOnly) }
    var threads by remember { mutableIntStateOf(TweakSettings.threads) }

    // Force-close flow: 0 = idle, 1..3 = the three confirmation steps.
    var confirmStep by remember { mutableIntStateOf(0) }
    var targets by remember { mutableStateOf<List<String>>(emptyList()) }
    var typed by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        rootAvailable = withContext(Dispatchers.IO) { RootShell.isRootAvailable() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Root & performance", style = MaterialTheme.typography.headlineSmall)
        Text(
            when (rootAvailable) {
                null -> "Checking root..."
                true -> "Root: available"
                false -> "Root: not available. Root switches are disabled."
            }
        )
        if (status.isNotEmpty()) {
            Text(status, style = MaterialTheme.typography.bodySmall)
        }

        Text("Memory", style = MaterialTheme.typography.titleMedium)
        SwitchRow(
            label = "Protect SmolChat from the low memory killer (root). Other apps are unchanged.",
            checked = protectSelf,
            enabled = rootAvailable == true,
        ) { on ->
            scope.launch {
                if (on) {
                    val ok = withContext(Dispatchers.IO) { SelfProtection.apply() }
                    protectSelf = ok
                    status = if (ok) "SmolChat is protected." else "Could not apply protection."
                } else {
                    val ok = withContext(Dispatchers.IO) { SelfProtection.revert() }
                    protectSelf = !ok
                    status = if (ok) "Protection removed." else "Could not remove protection."
                }
                TweakSettings.protectSelf = protectSelf
            }
        }

        SwitchRow(
            label = "Keep-alive service (shows a notification while on)",
            checked = keepAlive,
        ) { on ->
            keepAlive = on
            TweakSettings.keepAlive = on
            val intent = Intent(context, KeepAliveService::class.java)
            if (on) ContextCompat.startForegroundService(context, intent) else context.stopService(intent)
        }

        Button(onClick = {
            context.startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}"),
                )
            )
        }) {
            Text("Make SmolChat unrestricted in battery settings")
        }

        Text("Performance", style = MaterialTheme.typography.titleMedium)
        SwitchRow(
            label = "Apply these performance settings to every chat and the local server. Off = each chat keeps its own settings.",
            checked = overrideChats,
        ) {
            overrideChats = it
            TweakSettings.overrideChats = it
        }
        SwitchRow(
            label = "GPU acceleration (Vulkan). Needs a build with the Vulkan SDK. Falls back to CPU otherwise.",
            checked = useGpu,
        ) {
            useGpu = it
            TweakSettings.useGpu = it
        }
        Text("Inference threads: $threads (applies the next time a model loads)")
        Slider(
            value = threads.toFloat(),
            onValueChange = {
                threads = it.roundToInt()
                TweakSettings.threads = threads
            },
            valueRange = 1f..8f,
            steps = 6,
        )
        SwitchRow("Memory-map the model file (mmap)", useMmap) {
            useMmap = it
            TweakSettings.useMmap = it
        }
        SwitchRow("Lock the model in RAM (mlock). Can fail on low memory.", useMlock) {
            useMlock = it
            TweakSettings.useMlock = it
        }
        SwitchRow("CPU-only inference (ignored when GPU is on)", cpuOnly) {
            cpuOnly = it
            TweakSettings.cpuOnly = it
        }

        Text("Dangerous", style = MaterialTheme.typography.titleMedium)
        Button(onClick = {
            scope.launch {
                targets = withContext(Dispatchers.IO) { ProcessCleaner.thirdPartyTargets(context) }
                if (targets.isEmpty()) {
                    status = "No third-party apps to close."
                } else {
                    typed = ""
                    confirmStep = 1
                }
            }
        }) {
            Text("Force-close third-party apps...")
        }

        Text("Reverting", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = {
            scope.launch {
                withContext(Dispatchers.IO) { SelfProtection.revert() }
                context.stopService(Intent(context, KeepAliveService::class.java))
                TweakSettings.resetAll()
                protectSelf = false
                keepAlive = false
                overrideChats = false
                useGpu = false
                useMmap = true
                useMlock = false
                cpuOnly = true
                threads = 4
                status = "All SmolChat tweaks reverted. Remove the battery exemption in system settings if you set it."
            }
        }) {
            Text("Revert everything")
        }
        OutlinedButton(onClick = {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }) {
            Text("Open battery settings to remove the exemption")
        }
    }

    if (confirmStep == 1) {
        AlertDialog(
            onDismissRequest = { confirmStep = 0 },
            title = { Text("Warning 1 of 3") },
            text = {
                Text(
                    "Force-closing apps can lose unsaved work, interrupt downloads, calls and messages, " +
                        "and leave apps broken until reopened. Android already closes background apps when " +
                        "memory is low, so this rarely helps and is NOT recommended. Do you want to continue?"
                )
            },
            confirmButton = { TextButton(onClick = { confirmStep = 2 }) { Text("I understand, continue") } },
            dismissButton = { TextButton(onClick = { confirmStep = 0 }) { Text("Cancel") } },
        )
    }

    if (confirmStep == 2) {
        AlertDialog(
            onDismissRequest = { confirmStep = 0 },
            title = { Text("Warning 2 of 3") },
            text = { Text("This will force-stop ${targets.size} apps:\n\n" + targets.joinToString("\n")) },
            confirmButton = { TextButton(onClick = { confirmStep = 3 }) { Text("Continue") } },
            dismissButton = { TextButton(onClick = { confirmStep = 0 }) { Text("Cancel") } },
        )
    }

    if (confirmStep == 3) {
        AlertDialog(
            onDismissRequest = { confirmStep = 0 },
            title = { Text("Final confirmation 3 of 3") },
            text = {
                Column {
                    Text("Type $CONFIRM_PHRASE to force-close these apps. This cannot be undone; you will have to reopen them.")
                    OutlinedTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = typed == CONFIRM_PHRASE,
                    onClick = {
                        scope.launch {
                            val n = withContext(Dispatchers.IO) { ProcessCleaner.forceStop(targets) }
                            status = "Force-stopped $n of ${targets.size} apps."
                            confirmStep = 0
                        }
                    },
                ) { Text("Force-close apps") }
            },
            dismissButton = { TextButton(onClick = { confirmStep = 0 }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
