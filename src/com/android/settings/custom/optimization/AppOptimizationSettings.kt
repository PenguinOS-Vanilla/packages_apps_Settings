/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom.optimization

import android.content.Context
import android.os.Bundle
import android.os.IOptimizationEngine
import android.os.ServiceManager
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.android.settings.R
import com.android.settingslib.spa.framework.theme.SettingsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Compiles the apps in use ahead of time, through the system's optimization service. */
class AppOptimizationSettings : Fragment() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requireActivity().title = getString(R.string.app_optimization_title)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { SettingsTheme { AppOptimizationContent(requireContext()) } }
        }
}

private const val TAG = "AppOptimization"
private const val FILTER_SPEED_PROFILE = "speed-profile"
private const val FILTER_SPEED = "speed"
private const val ACTIVE_POLL_MS = 700L
private const val IDLE_POLL_MS = 3000L

private data class AppRow(
    val pkg: String,
    val title: String,
    val system: Boolean,
    val foregroundMs: Long,
    val currentFilter: String,
    val currentStatus: String,
    val status: String,
    val detail: String,
)

private data class EngineState(
    val status: String = "idle",
    val detail: String = "",
    val done: Int = 0,
    val selected: Int = 0,
    val loaded: Boolean = false,
    val revision: Long = -1,
    val apps: List<AppRow> = emptyList(),
) {
    val active: Boolean
        get() = status == "loading" || status == "running" || status == "cancelling"
}

private fun engine(): IOptimizationEngine? =
    IOptimizationEngine.Stub.asInterface(ServiceManager.getService(Context.OPTIMIZATION_SERVICE))

/** Reads the whole app list only when the service reports a new revision. */
private fun readState(service: IOptimizationEngine, previous: EngineState): EngineState {
    val first = service.getSnapshot(0)
    val revision = first.getLong("revision")
    val base =
        EngineState(
            status = first.getString("status", "idle"),
            detail = first.getString("detail", ""),
            done = first.getInt("done"),
            selected = first.getInt("selected_count"),
            loaded = first.getBoolean("loaded"),
            revision = revision,
            apps = previous.apps,
        )
    if (revision == previous.revision) return base
    val total = first.getInt("total")
    val rows = ArrayList<AppRow>(total)
    var page: Bundle = first
    while (true) {
        @Suppress("DEPRECATION")
        val bundles = page.getParcelableArrayList<Bundle>("rows") ?: break
        bundles.mapTo(rows) { it.toRow() }
        if (bundles.isEmpty() || rows.size >= total) break
        page = service.getSnapshot(rows.size)
    }
    return base.copy(apps = rows)
}

private fun Bundle.toRow() =
    AppRow(
        pkg = getString("package", ""),
        title = getString("title", getString("package", "")),
        system = getBoolean("system"),
        foregroundMs = getLong("foreground_ms"),
        currentFilter = getString("current_filter", ""),
        currentStatus = getString("current_status", ""),
        status = getString("status", "ready"),
        detail = getString("detail", ""),
    )

@Composable
private fun AppOptimizationContent(context: Context) {
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(EngineState()) }
    var unavailable by remember { mutableStateOf(false) }
    var showSystem by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<AppRow?>(null) }

    fun call(block: (IOptimizationEngine) -> Unit) {
        scope.launch {
            val service = withContext(Dispatchers.IO) { engine() }
            if (service == null) {
                unavailable = true
                return@launch
            }
            try {
                withContext(Dispatchers.IO) { block(service) }
            } catch (e: Exception) {
                Log.w(TAG, "Optimization request failed", e)
                Toast.makeText(context, e.message ?: e.toString(), Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        val service = withContext(Dispatchers.IO) { engine() }
        if (service == null) {
            unavailable = true
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            try {
                if (!service.getSnapshot(0).getBoolean("loaded")) service.refreshApps()
            } catch (e: Exception) {
                Log.w(TAG, "Cannot load apps", e)
            }
        }
        while (true) {
            val previous = state
            val next =
                withContext(Dispatchers.IO) {
                    try {
                        readState(service, previous)
                    } catch (e: Exception) {
                        Log.w(TAG, "Cannot read optimization state", e)
                        null
                    }
                }
            if (next != null) state = next
            delay(if (state.active) ACTIVE_POLL_MS else IDLE_POLL_MS)
        }
    }

    if (unavailable) {
        Text(
            stringResource(R.string.app_optimization_unavailable),
            modifier = Modifier.padding(24.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        return
    }

    val visible = state.apps.filter { showSystem || !it.system }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            StatusCard(
                state = state,
                onOptimize = { call { it.startAdaptive() } },
                onCancel = { call { it.cancel() } },
                onRefresh = { call { it.refreshApps() } },
            )
        }
        item {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .clickable { showSystem = !showSystem }
                        .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.app_optimization_show_system),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                Switch(checked = showSystem, onCheckedChange = { showSystem = it })
            }
        }
        items(visible, key = { it.pkg }) { app ->
            AppItem(app, enabled = !state.active) { picked = app }
        }
    }

    picked?.let { app ->
        FilterDialog(
            app = app,
            onDismiss = { picked = null },
            onPick = { filter ->
                picked = null
                call { it.startPerApp(arrayOf(app.pkg), filter) }
            },
        )
    }
}

@Composable
private fun StatusCard(
    state: EngineState,
    onOptimize: () -> Unit,
    onCancel: () -> Unit,
    onRefresh: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.app_optimization_summary),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (state.detail.isNotEmpty()) {
                Text(state.detail, style = MaterialTheme.typography.bodySmall)
            }
            if (state.status == "running" || state.status == "cancelling") {
                if (state.selected > 0) {
                    LinearProgressIndicator(
                        progress = { state.done.toFloat() / state.selected },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            } else if (state.status == "loading") {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.status == "running") {
                    Button(onClick = onCancel) { Text(stringResource(R.string.app_optimization_stop)) }
                } else {
                    Button(onClick = onOptimize, enabled = !state.active) {
                        Text(stringResource(R.string.app_optimization_run))
                    }
                    OutlinedButton(onClick = onRefresh, enabled = !state.active) {
                        Text(stringResource(R.string.app_optimization_refresh))
                    }
                }
            }
        }
    }
}

@Composable
private fun AppItem(app: AppRow, enabled: Boolean, onClick: () -> Unit) {
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(vertical = 8.dp)
    ) {
        Text(
            app.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            appSummary(app),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun appSummary(app: AppRow): String {
    val code =
        when (app.currentStatus) {
            "not_compiled" -> stringResource(R.string.app_optimization_not_compiled)
            "unavailable" -> stringResource(R.string.app_optimization_state_unknown)
            else -> app.currentFilter
        }
    val minutes = app.foregroundMs / 60_000
    val use =
        if (minutes > 0) stringResource(R.string.app_optimization_minutes_used, minutes)
        else stringResource(R.string.app_optimization_not_used)
    val run =
        when (app.status) {
            "queued" -> stringResource(R.string.app_optimization_queued)
            "running" -> stringResource(R.string.app_optimization_compiling)
            "failed" -> app.detail.ifEmpty { stringResource(R.string.app_optimization_failed) }
            else -> ""
        }
    return listOf(code, use, run).filter { it.isNotEmpty() }.joinToString(" · ")
}

@Composable
private fun FilterDialog(app: AppRow, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var choice by remember { mutableStateOf(FILTER_SPEED_PROFILE) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.title) },
        text = {
            Column {
                FilterOption(
                    selected = choice == FILTER_SPEED_PROFILE,
                    title = stringResource(R.string.app_optimization_filter_profile),
                    summary = stringResource(R.string.app_optimization_filter_profile_summary),
                ) {
                    choice = FILTER_SPEED_PROFILE
                }
                FilterOption(
                    selected = choice == FILTER_SPEED,
                    title = stringResource(R.string.app_optimization_filter_full),
                    summary = stringResource(R.string.app_optimization_filter_full_summary),
                ) {
                    choice = FILTER_SPEED
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(choice) }) {
                Text(stringResource(R.string.app_optimization_compile))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

@Composable
private fun FilterOption(selected: Boolean, title: String, summary: String, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
