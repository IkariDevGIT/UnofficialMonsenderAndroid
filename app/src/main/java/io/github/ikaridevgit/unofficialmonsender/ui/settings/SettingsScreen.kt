package io.github.ikaridevgit.unofficialmonsender.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.ikaridevgit.unofficialmonsender.BuildConfig
import io.github.ikaridevgit.unofficialmonsender.R
import io.github.ikaridevgit.unofficialmonsender.data.settings.AppSettings
import androidx.compose.ui.res.pluralStringResource
import io.github.ikaridevgit.unofficialmonsender.ui.components.NavigationRow
import io.github.ikaridevgit.unofficialmonsender.ui.components.SettingsGroup
import io.github.ikaridevgit.unofficialmonsender.ui.components.MonBrandTitle
import io.github.ikaridevgit.unofficialmonsender.ui.components.MonTopBar
import io.github.ikaridevgit.unofficialmonsender.ui.components.SectionHeader

@Composable
private fun foldersSummary(settings: AppSettings): String {
    val parts = listOfNotNull(
        settings.favoriteFolders.size.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.folders_summary_favorites, it, it) },
        settings.siteFolders.size.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.folders_summary_sites, it, it) },
        settings.appFolders.size.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.folders_summary_apps, it, it) },
    )
    return if (parts.isEmpty()) stringResource(R.string.folders_summary_none) else parts.joinToString(" · ")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenApps: () -> Unit,
    onOpenSites: () -> Unit,
    onOpenFolders: () -> Unit,
) {
    val resources = LocalResources.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    val pairing by viewModel.pairing.collectAsStateWithLifecycle()
    val serviceRunning by viewModel.detectionRunning.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showBuildInfo by rememberSaveable { mutableStateOf(false) }
    if (showBuildInfo) BuildInfoDialog(onDismiss = { showBuildInfo = false })
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbar.showSnackbar(resources.getString(it)) }
    }
    LaunchedEffect(settings?.serverUrl, settings?.token) {
        if (settings != null) viewModel.refreshConnection()
    }
    LifecycleResumeEffect(Unit) {
        viewModel.refreshConnection()
        onPauseOrDispose { }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = { MonTopBar(title = { MonBrandTitle() }, scrollBehavior = scrollBehavior) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val current = settings
        if (current == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
        ) {
            item { SectionHeader(stringResource(R.string.section_monloader)) }
            item {
                MonLoaderSection(
                    settings = current,
                    connection = connection,
                    pairing = pairing,
                    onSaveServerUrl = viewModel::saveServerUrl,
                    onRefresh = viewModel::refreshConnection,
                    onPair = viewModel::startPairing,
                    onCancelPairing = viewModel::cancelPairing,
                    onAcknowledgePairing = viewModel::acknowledgePairing,
                    onUnpair = viewModel::unpair,
                )
            }
            item { SectionHeader(stringResource(R.string.section_detection)) }
            item {
                DetectionSection(
                    settings = current,
                    serviceRunning = serviceRunning,
                    onUpdate = viewModel::update,
                    onOpenApps = onOpenApps,
                    onOpenSites = onOpenSites,
                    onMessage = viewModel::message,
                    onSetPause = viewModel::setPause,
                )
            }
            item { SectionHeader(stringResource(R.string.section_sending)) }
            item {
                SettingsGroup {
                    NavigationRow(
                        title = stringResource(R.string.folders_title),
                        subtitle = foldersSummary(current),
                        onClick = onOpenFolders,
                    )
                }
            }
            item { SectionHeader(stringResource(R.string.section_overlay)) }
            item { OverlaySection(current, viewModel::update) }
            item { SectionHeader(stringResource(R.string.section_privacy)) }
            item { PrivacySection(current, viewModel::update) }
            item { SectionHeader(stringResource(R.string.section_about)) }
            item {
                SettingsGroup {
                    NavigationRow(
                        title = stringResource(R.string.build_info),
                        subtitle = stringResource(R.string.build_info_detail, BuildConfig.VERSION_NAME, BuildConfig.GIT_COMMIT),
                        onClick = { showBuildInfo = true },
                    )
                }
            }
            item {
                Text(
                    text = stringResource(R.string.footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                )
            }
        }
    }
}
