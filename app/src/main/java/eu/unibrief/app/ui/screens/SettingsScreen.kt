package eu.unibrief.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.unibrief.app.R
import eu.unibrief.app.data.preferences.AppLanguage
import eu.unibrief.app.data.preferences.AppPreferences
import eu.unibrief.app.ui.components.AppLogo
import eu.unibrief.app.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val language by viewModel.language.collectAsStateWithLifecycle(initialValue = AppLanguage.Local)
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle(initialValue = false)
    val backgroundRefreshEnabled by viewModel.backgroundRefreshEnabled.collectAsStateWithLifecycle(initialValue = true)
    val readerFontSize by viewModel.readerFontSize.collectAsStateWithLifecycle(
        initialValue = AppPreferences.DEFAULT_READER_FONT_SIZE
    )
    val followedFeeds by viewModel.followedFeeds.collectAsStateWithLifecycle()
    val preferEnglish = language == AppLanguage.English

    val exportSuccessMessage = stringResource(R.string.export_success)
    val importSuccessMessage = stringResource(R.string.import_success)
    val importFailedMessage = stringResource(R.string.import_failed)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = viewModel.buildExportJson()
                        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                            ?: error("no output stream")
                    }.isSuccess
                }
                Toast.makeText(
                    context,
                    if (ok) exportSuccessMessage else importFailedMessage,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val exportOpmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/xml")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = viewModel.buildOpml()
                        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                            ?: error("no output stream")
                    }.isSuccess
                }
                Toast.makeText(
                    context,
                    if (ok) exportSuccessMessage else importFailedMessage,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val success = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = context.contentResolver.openInputStream(uri)
                            ?.bufferedReader()?.readText() ?: error("no input stream")
                        viewModel.importJson(text)
                    }.getOrDefault(false)
                }
                Toast.makeText(
                    context,
                    if (success) importSuccessMessage else importFailedMessage,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.settings_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AppLogo(size = 72.dp)
                }
            }

            item {
                SettingsSectionTitle(stringResource(R.string.background_refresh_title))
                SettingsSwitchRow(
                    title = stringResource(R.string.background_refresh_title),
                    summary = stringResource(R.string.background_refresh_summary),
                    checked = backgroundRefreshEnabled,
                    onCheckedChange = { viewModel.setBackgroundRefreshEnabled(it) }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.notifications_title),
                    summary = stringResource(R.string.notifications_summary),
                    checked = notificationsEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setNotificationsEnabled(enabled)
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp)) }

            item {
                SettingsSectionTitle(stringResource(R.string.language_title))
                Text(
                    text = stringResource(R.string.language_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LanguageOption(
                    label = stringResource(R.string.language_local),
                    selected = language == AppLanguage.Local,
                    onClick = { viewModel.setLanguage(AppLanguage.Local) }
                )
                LanguageOption(
                    label = stringResource(R.string.language_english),
                    selected = language == AppLanguage.English,
                    onClick = { viewModel.setLanguage(AppLanguage.English) }
                )
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp)) }

            item {
                SettingsSectionTitle(stringResource(R.string.reader_font_size))
                Text(
                    text = stringResource(R.string.reader_font_size_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$readerFontSize%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = readerFontSize.toFloat(),
                    onValueChange = { viewModel.setReaderFontSize(it.toInt()) },
                    valueRange = AppPreferences.MIN_READER_FONT_SIZE.toFloat()..AppPreferences.MAX_READER_FONT_SIZE.toFloat(),
                    steps = ((AppPreferences.MAX_READER_FONT_SIZE - AppPreferences.MIN_READER_FONT_SIZE) /
                            AppPreferences.READER_FONT_STEP) - 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp)) }

            item {
                SettingsSectionTitle(stringResource(R.string.export_import_title))
                Text(
                    text = stringResource(R.string.export_import_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { exportJsonLauncher.launch("unibrief-export.json") },
                        modifier = Modifier.weight(1f)
                    ) { Text(text = stringResource(R.string.export_json)) }
                    OutlinedButton(
                        onClick = { exportOpmlLauncher.launch("unibrief-feeds.opml") },
                        modifier = Modifier.weight(1f)
                    ) { Text(text = stringResource(R.string.export_opml)) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(text = stringResource(R.string.import_json)) }
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp)) }

            item { SettingsSectionTitle(stringResource(R.string.followed_feeds)) }

            if (followedFeeds.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.no_followed_feeds_settings),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(followedFeeds, key = { it.rssUrl }) { feed ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = feed.displayName(preferEnglish),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2
                            )
                            feed.secondaryName(preferEnglish)?.let { secondary ->
                                Text(
                                    text = secondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = feed.universityName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(onClick = { viewModel.unfollowFeed(feed.rssUrl) }) {
                            Text(text = stringResource(R.string.unfollow))
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LanguageOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
