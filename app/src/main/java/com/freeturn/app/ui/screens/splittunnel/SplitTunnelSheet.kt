@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.freeturn.app.ui.screens.splittunnel

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.freeturn.app.R
import com.freeturn.app.data.AppChoice
import com.freeturn.app.data.config.ClientConfig
import com.freeturn.app.data.config.SplitTunnelMode
import com.freeturn.app.data.config.splitTunnelSelection
import com.freeturn.app.data.installedInternetApps
import com.freeturn.app.ui.components.EmptyState
import com.freeturn.app.ui.components.InlineNoticeCard
import com.freeturn.app.ui.components.SwitchThumbIcon
import com.freeturn.app.ui.theme.Spacing
import com.freeturn.app.ui.util.HapticUtil

@Composable
fun SplitTunnelModal(
    mode: String,
    apps: String,
    locked: Boolean,
    onModeChange: (String) -> Unit,
    onAppsChange: (String) -> Unit,
    onDismiss: () -> Unit,
    domainFilterEnabled: Boolean = false,
    bypassZones: String = ClientConfig.DEFAULT_BYPASS_ZONES,
    bypassDomains: String = "",
    onDomainFilterEnabledChange: ((Boolean) -> Unit)? = null,
    onBypassZonesChange: ((String) -> Unit)? = null,
    onBypassDomainsChange: ((String) -> Unit)? = null,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    shared: Boolean = false,
    sharedUsage: Pair<Int, Int> = 0 to 0,
    onSharedChange: ((Boolean) -> Unit)? = null
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = containerColor,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        SplitTunnelSheetContent(
            mode = mode,
            apps = apps,
            locked = locked,
            onModeChange = onModeChange,
            onAppsChange = onAppsChange,
            domainFilterEnabled = domainFilterEnabled,
            bypassZones = bypassZones,
            bypassDomains = bypassDomains,
            onDomainFilterEnabledChange = onDomainFilterEnabledChange,
            onBypassZonesChange = onBypassZonesChange,
            onBypassDomainsChange = onBypassDomainsChange,
            shared = shared,
            sharedUsage = sharedUsage,
            onSharedChange = onSharedChange
        )
    }
}

@Composable
fun SplitTunnelSheetContent(
    mode: String,
    apps: String,
    locked: Boolean,
    onModeChange: (String) -> Unit,
    onAppsChange: (String) -> Unit,
    domainFilterEnabled: Boolean = false,
    bypassZones: String = ClientConfig.DEFAULT_BYPASS_ZONES,
    bypassDomains: String = "",
    onDomainFilterEnabledChange: ((Boolean) -> Unit)? = null,
    onBypassZonesChange: ((String) -> Unit)? = null,
    onBypassDomainsChange: ((String) -> Unit)? = null,
    shared: Boolean = false,
    sharedUsage: Pair<Int, Int> = 0 to 0,
    onSharedChange: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val splitOn = mode != SplitTunnelMode.ALL
    val controlsEnabled = splitOn && !locked
    // Последний выбранный "рабочий" режим, чтобы свитч вкл возвращал его, а не дефолт.
    var lastEnabledMode by remember(shared) {
        mutableStateOf(if (mode != SplitTunnelMode.ALL) mode else SplitTunnelMode.EXCLUDE)
    }
    val modeChoice = if (splitOn) mode else lastEnabledMode
    var query by remember { mutableStateOf("") }
    // Пустой exclude-список показывает рос-сервисы отмеченными (тот же дефолт, что и в WG).
    val selected = remember(apps, modeChoice) { splitTunnelSelection(modeChoice, apps) }
    val installed by produceState<List<AppChoice>?>(initialValue = null, splitOn) {
        value = if (splitOn) context.installedInternetApps() else null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = Spacing.sm, bottom = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        // Заголовок
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.split_tunnel_title),
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Switch(
                checked = splitOn,
                enabled = !locked,
                thumbContent = { SwitchThumbIcon(splitOn) },
                onCheckedChange = { on ->
                    HapticUtil.perform(context, HapticUtil.Pattern.SELECTION)
                    lastEnabledMode = modeChoice
                    onModeChange(if (on) modeChoice else SplitTunnelMode.ALL)
                }
            )
        }

        if (onSharedChange != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.split_tunnel_shared),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (shared) {
                            stringResource(
                                R.string.split_tunnel_shared_users,
                                sharedUsage.first,
                                sharedUsage.second
                            )
                        } else {
                            stringResource(R.string.split_tunnel_shared_desc)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = shared,
                    enabled = !locked,
                    thumbContent = { SwitchThumbIcon(shared) },
                    onCheckedChange = { on ->
                        HapticUtil.perform(context, HapticUtil.Pattern.SELECTION)
                        onSharedChange(on)
                    }
                )
            }
        }

        if (locked) {
            InlineNoticeCard(
                message = stringResource(R.string.split_tunnel_locked),
                modifier = Modifier.padding(horizontal = HorizontalPadding)
            )
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HorizontalPadding)
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = {
                    HapticUtil.perform(context, HapticUtil.Pattern.SELECTION)
                    selectedTab = 0
                },
                text = { Text(stringResource(R.string.split_tunnel_tab_apps)) },
                icon = { Icon(painterResource(R.drawable.apps_24px), null) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = {
                    HapticUtil.perform(context, HapticUtil.Pattern.SELECTION)
                    selectedTab = 1
                },
                text = { Text(stringResource(R.string.split_tunnel_tab_domains)) },
                icon = { Icon(painterResource(R.drawable.public_24px), null) }
            )
        }

        if (selectedTab == 0) {
            // Вкладка: Приложения
            if (splitOn && modeChoice == SplitTunnelMode.INCLUDE && selected.isEmpty()) {
                InlineNoticeCard(
                    message = stringResource(R.string.split_tunnel_include_empty),
                    modifier = Modifier.padding(horizontal = HorizontalPadding)
                )
            }

            ModeDropdown(
                mode = modeChoice,
                enabled = controlsEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HorizontalPadding),
                onSelect = { value ->
                    lastEnabledMode = value
                    onModeChange(value)
                }
            )

            val searchContainer = MaterialTheme.colorScheme.surfaceContainerHighest
            TextField(
                value = query,
                onValueChange = { query = it },
                enabled = controlsEnabled,
                singleLine = true,
                shape = SearchBarDefaults.inputFieldShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = searchContainer,
                    unfocusedContainerColor = searchContainer,
                    disabledContainerColor = searchContainer,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HorizontalPadding),
                placeholder = { Text(stringResource(R.string.split_tunnel_search)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.search_24px), null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(shapes = IconButtonDefaults.shapes(), onClick = { query = "" }) {
                            Icon(
                                painterResource(R.drawable.close_24px),
                                contentDescription = stringResource(R.string.clear)
                            )
                        }
                    }
                }
            )

            if (splitOn) {
                AppList(
                    modifier = Modifier
                        .height(ListHeight)
                        .fillMaxWidth(),
                    installed = installed,
                    selected = selected,
                    query = query,
                    enabled = controlsEnabled,
                    onToggle = { pkg ->
                        HapticUtil.perform(context, HapticUtil.Pattern.SELECTION)
                        val next = if (pkg in selected) selected - pkg else selected + pkg
                        onAppsChange(next.sorted().joinToString("\n"))
                    }
                )
            } else {
                EmptyState(
                    iconRes = R.drawable.apps_24px,
                    desc = stringResource(R.string.split_tunnel_off_hint),
                    modifier = Modifier
                        .height(ListHeight)
                        .fillMaxWidth()
                )
            }
        } else {
            // Вкладка: Доменные зоны
            DomainZonesTabContent(
                domainFilterEnabled = domainFilterEnabled,
                bypassZones = bypassZones,
                bypassDomains = bypassDomains,
                locked = locked,
                onDomainFilterEnabledChange = onDomainFilterEnabledChange,
                onBypassZonesChange = onBypassZonesChange,
                onBypassDomainsChange = onBypassDomainsChange
            )
        }
    }
}

@Composable
private fun DomainZonesTabContent(
    domainFilterEnabled: Boolean,
    bypassZones: String,
    bypassDomains: String,
    locked: Boolean,
    onDomainFilterEnabledChange: ((Boolean) -> Unit)?,
    onBypassZonesChange: ((String) -> Unit)?,
    onBypassDomainsChange: ((String) -> Unit)?
) {
    val context = LocalContext.current
    val searchContainer = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(ListHeight),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.domain_filter_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    stringResource(R.string.domain_filter_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = domainFilterEnabled,
                enabled = !locked,
                thumbContent = { SwitchThumbIcon(domainFilterEnabled) },
                onCheckedChange = { on ->
                    HapticUtil.perform(context, HapticUtil.Pattern.SELECTION)
                    onDomainFilterEnabledChange?.invoke(on)
                }
            )
        }

        if (domainFilterEnabled) {
            val presetZones = listOf("ru", "рф", "su", "by")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HorizontalPadding)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.domain_filter_presets),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                presetZones.forEach { zone ->
                    val active = isZoneActive(bypassZones, zone)
                    FilterChip(
                        selected = active,
                        enabled = !locked,
                        onClick = {
                            HapticUtil.perform(context, HapticUtil.Pattern.SELECTION)
                            val updated = toggleZoneInString(bypassZones, zone)
                            onBypassZonesChange?.invoke(updated)
                        },
                        label = { Text(".$zone") }
                    )
                }
            }

            TextField(
                value = bypassZones,
                onValueChange = { onBypassZonesChange?.invoke(it) },
                enabled = !locked,
                label = { Text(stringResource(R.string.domain_filter_zones_label)) },
                placeholder = { Text(stringResource(R.string.domain_filter_zones_hint)) },
                shape = SearchBarDefaults.inputFieldShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = searchContainer,
                    unfocusedContainerColor = searchContainer,
                    disabledContainerColor = searchContainer,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HorizontalPadding)
            )

            TextField(
                value = bypassDomains,
                onValueChange = { onBypassDomainsChange?.invoke(it) },
                enabled = !locked,
                label = { Text(stringResource(R.string.domain_filter_domains_label)) },
                placeholder = { Text(stringResource(R.string.domain_filter_domains_hint)) },
                shape = SearchBarDefaults.inputFieldShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = searchContainer,
                    unfocusedContainerColor = searchContainer,
                    disabledContainerColor = searchContainer,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HorizontalPadding)
            )
        } else {
            EmptyState(
                iconRes = R.drawable.public_24px,
                desc = stringResource(R.string.domain_filter_off_hint),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    }
}

private fun isZoneActive(zones: String, zone: String): Boolean {
    val clean = zone.trim().trimStart('.').lowercase()
    val parts = zones.split(',', ' ', '\n', '\t').map { it.trim().trimStart('.').lowercase() }
    return clean in parts
}

private fun toggleZoneInString(zones: String, zone: String): String {
    val clean = zone.trim().trimStart('.').lowercase()
    val parts = zones.split(',', ' ', '\n', '\t')
        .map { it.trim().trimStart('.').lowercase() }
        .filter { it.isNotEmpty() }
        .toMutableList()
    if (clean in parts) {
        parts.remove(clean)
    } else {
        parts.add(clean)
    }
    return parts.joinToString(", ")
}

private val HorizontalPadding = 16.dp

private val ListHeight = 360.dp
