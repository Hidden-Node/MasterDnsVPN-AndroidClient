package com.masterdns.vpn.ui.profiles

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.gson.Gson
import com.masterdns.vpn.ParsedProfileToml
import com.masterdns.vpn.ProfileTomlImporter
import com.masterdns.vpn.R
import com.masterdns.vpn.data.local.ProfileEntity
import com.masterdns.vpn.data.local.SubscriptionEntity
import com.masterdns.vpn.ui.components.mdv.cards.MdvCardHigh
import com.masterdns.vpn.ui.components.mdv.cards.MdvCardLow
import com.masterdns.vpn.ui.components.mdv.controls.MdvBackTopAppBar
import com.masterdns.vpn.ui.components.mdv.controls.MdvFilterChip
import com.masterdns.vpn.ui.components.mdv.controls.MdvPrimaryActionButton
import com.masterdns.vpn.ui.scanner.ScannerActivity
import com.masterdns.vpn.ui.theme.ConnectedGreen
import com.masterdns.vpn.ui.theme.MdvColor
import com.masterdns.vpn.ui.theme.MdvRadius
import com.masterdns.vpn.ui.theme.MdvSpace
import com.masterdns.vpn.util.ProfileUrlCodec
import com.masterdns.vpn.util.QrCodeUtil
import com.masterdns.vpn.util.ResolverAnalyzer
import com.masterdns.vpn.util.ResolverImportResult
import com.masterdns.vpn.util.ResolverImportStats
import com.masterdns.vpn.util.parseDomainsJson
import com.masterdns.vpn.util.readDisplayName
import com.masterdns.vpn.util.readTextFromUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ParsedProfileTomlSaver: Saver<ParsedProfileToml?, String> = Saver(
    save = { draft -> if (draft == null) "" else gson.toJson(draft) },
    restore = { raw ->
        if (raw.isBlank()) null
        else runCatching { gson.fromJson(raw, ParsedProfileToml::class.java) }.getOrNull()
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    viewModel: ProfilesViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onOpenSettings: (Long) -> Unit
) {
    val profiles by viewModel.profiles.collectAsState()
    val subscriptions by viewModel.subscriptions.collectAsState()
    val isRefreshingSubscriptions by viewModel.isRefreshingSubscriptions.collectAsState()
    var showAddSubscriptionDialog by rememberSaveable { mutableStateOf(false) }
    var addSubscriptionSession by rememberSaveable { mutableIntStateOf(0) }
    var addSubscriptionError by rememberSaveable { mutableStateOf<String?>(null) }
    var prefilledSubscriptionUrl by rememberSaveable { mutableStateOf("") }
    var showManageSubscriptionsDialog by rememberSaveable { mutableStateOf(false) }
    var selectedSubscriptionId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(subscriptions) {
        if (selectedSubscriptionId != null && subscriptions.none { it.id == selectedSubscriptionId }) {
            selectedSubscriptionId = null
        }
    }

    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingProfile: ProfileEntity? = editingId?.let { id -> profiles.find { it.id == id } }
    var importedDraft by rememberSaveable(stateSaver = ParsedProfileTomlSaver) {
        mutableStateOf<ParsedProfileToml?>(null)
    }
    var importedDraftVersion by rememberSaveable { mutableIntStateOf(0) }
    var importedResolvers by remember { mutableStateOf<ResolverImportResult?>(null) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var sharingProfile by remember { mutableStateOf<ProfileEntity?>(null) }
    var showAddMenu by rememberSaveable { mutableStateOf(false) }
    var showImportProfilesDialog by rememberSaveable { mutableStateOf(false) }
    var initialImportText by rememberSaveable { mutableStateOf("") }
    var importDialogSession by rememberSaveable { mutableIntStateOf(0) }
    var editorFeedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var editorFeedbackIsError by rememberSaveable { mutableStateOf(false) }
    var editorFeedbackVersion by rememberSaveable { mutableIntStateOf(0) }
    var manageSubsFeedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var manageSubsFeedbackIsError by rememberSaveable { mutableStateOf(false) }
    var manageSubsSession by rememberSaveable { mutableIntStateOf(0) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(viewModel) {
        viewModel.refreshEvents.collect { event ->
            val err = event.error
            val isError = err != null
            val msg = if (err != null) {
                err.ifBlank { context.getString(R.string.profiles_subscription_fetch_failed) }
            } else {
                context.getString(R.string.profiles_subscription_refreshed_msg, event.count ?: 0)
            }
            if (showManageSubscriptionsDialog && manageSubsSession == event.session) {
                manageSubsFeedbackMessage = msg
                manageSubsFeedbackIsError = isError
            } else {
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        }
    }
    val qrScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.profiles_qr_scan_cancelled)) }
            return@rememberLauncherForActivityResult
        }
        val decodedText = result.data?.getStringExtra(ScannerActivity.EXTRA_SCAN_RESULT)?.trim().orEmpty()
        if (decodedText.isBlank()) {
            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.profiles_qr_scan_no_code)) }
            return@rememberLauncherForActivityResult
        }
        val subUrl = ProfileUrlCodec.findSubscriptionUrl(decodedText)
        if (subUrl != null) {
            prefilledSubscriptionUrl = subUrl
            addSubscriptionError = null
            addSubscriptionSession++
            showAddSubscriptionDialog = true
            return@rememberLauncherForActivityResult
        }
        val drafts = runCatching { ProfileUrlCodec.decodeMultiple(decodedText) }.getOrNull()
        if (drafts.isNullOrEmpty()) {
            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.profiles_invalid_link_msg)) }
            return@rememberLauncherForActivityResult
        }
        viewModel.addProfiles(drafts.map { it.toProfileEntity() })
        scope.launch {
            val msg = if (drafts.size == 1) {
                context.getString(R.string.profiles_link_imported_named_msg, drafts.first().name)
            } else {
                context.getString(R.string.profiles_imported_count_msg, drafts.size)
            }
            snackbarHostState.showSnackbar(msg)
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = context.readTextFromUri(uri)
        val draft = ProfileTomlImporter.parseProfile(
            fileName = context.readDisplayName(uri) ?: context.getString(R.string.profiles_imported_profile_default),
            tomlContent = text
        )
        if (draft == null) {
            val msg = context.getString(R.string.profiles_invalid_toml_msg)
            if (showEditor) {
                editorFeedbackMessage = msg
                editorFeedbackIsError = true
                editorFeedbackVersion++
            } else {
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
            return@rememberLauncherForActivityResult
        }
        importedDraft = draft
        importedDraftVersion++
        editingId = null
        showEditor = true
        editorFeedbackMessage = context.getString(R.string.profiles_toml_imported_msg)
        editorFeedbackIsError = false
        editorFeedbackVersion++
    }
    val importResolversLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val fileName = context.readDisplayName(uri) ?: "client_resolvers.txt"
            val text = withContext(Dispatchers.IO) { context.readTextFromUri(uri) }
            val result = withContext(Dispatchers.Default) {
                ResolverAnalyzer.analyzeAndNormalize(text, fileName)
            }
            if (result == null || result.normalizedText.isBlank()) {
                val msg = context.getString(R.string.profiles_resolvers_empty_msg)
                if (showEditor) {
                    editorFeedbackMessage = msg
                    editorFeedbackIsError = true
                    editorFeedbackVersion++
                } else {
                    snackbarHostState.showSnackbar(msg)
                }
                return@launch
            }
            importedResolvers = result
            showEditor = true
            val statsDetails = context.getString(
                if (result.stats.truncated) R.string.resolvers_import_stats_capped
                else R.string.resolvers_import_stats,
                result.stats.uniqueResolvers,
                result.stats.duplicateResolvers,
                result.stats.invalidLines
            )
            editorFeedbackMessage = context.getString(R.string.profiles_resolvers_imported_stats_msg, statsDetails)
            editorFeedbackIsError = false
            editorFeedbackVersion++
        }
    }

    Scaffold(
        containerColor = MdvColor.Background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            MdvBackTopAppBar(
                title = stringResource(R.string.title_profiles),
                onBack = onBack,
                actions = {
                    if (subscriptions.isNotEmpty()) {
                        IconButton(onClick = {
                            manageSubsFeedbackMessage = null
                            manageSubsFeedbackIsError = false
                            manageSubsSession++
                            showManageSubscriptionsDialog = true
                        }) {
                            Icon(Icons.Filled.FolderSpecial, contentDescription = stringResource(R.string.profiles_subscriptions_manage))
                        }
                        IconButton(
                            onClick = {
                                viewModel.refreshAllSubscriptions { count, errors ->
                                    scope.launch {
                                        if (errors.isEmpty()) {
                                            snackbarHostState.showSnackbar(context.getString(R.string.profiles_subscription_refreshed_msg, count))
                                        } else {
                                            snackbarHostState.showSnackbar(errors.first())
                                        }
                                    }
                                }
                            },
                            enabled = !isRefreshingSubscriptions
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = stringResource(R.string.profiles_subscriptions_sync_all))
                        }
                    }
                    Box {
                        IconButton(onClick = { showAddMenu = true }) {
                            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.profiles_add))
                        }
                        DropdownMenu(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.profiles_add_subscription)) },
                                leadingIcon = { Icon(Icons.Filled.CloudDownload, contentDescription = null) },
                                onClick = {
                                    showAddMenu = false
                                    addSubscriptionError = null
                                    addSubscriptionSession++
                                    showAddSubscriptionDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.profiles_add_clipboard)) },
                                leadingIcon = { Icon(Icons.Filled.ContentPaste, contentDescription = null) },
                                onClick = {
                                    showAddMenu = false
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                                    initialImportText = clip
                                    importDialogSession++
                                    showImportProfilesDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.profiles_add_qr)) },
                                leadingIcon = { Icon(Icons.Filled.QrCodeScanner, contentDescription = null) },
                                onClick = {
                                    showAddMenu = false
                                    qrScanLauncher.launch(Intent(context, ScannerActivity::class.java))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.profiles_add_toml)) },
                                leadingIcon = { Icon(Icons.Filled.UploadFile, contentDescription = null) },
                                onClick = {
                                    showAddMenu = false
                                    importLauncher.launch(
                                        arrayOf(
                                            "application/toml",
                                            "text/x-toml",
                                            "text/plain",
                                            "application/octet-stream",
                                            "*/*"
                                        )
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.profiles_add_manual)) },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = {
                                    showAddMenu = false
                                    editingId = null
                                    importedDraft = null
                                    importedResolvers = null
                                    editorFeedbackMessage = null
                                    editorFeedbackIsError = false
                                    showEditor = true
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (showImportProfilesDialog) {
            key(importDialogSession) {
                ImportProfilesDialog(
                    initialText = initialImportText,
                    onDismiss = {
                        showImportProfilesDialog = false
                        initialImportText = ""
                    },
                    onImport = { entities ->
                        viewModel.addProfiles(entities)
                        showImportProfilesDialog = false
                        initialImportText = ""
                        scope.launch {
                            val msg = if (entities.size == 1) {
                                context.getString(R.string.profiles_link_imported_named_msg, entities.first().name)
                            } else {
                                context.getString(R.string.profiles_imported_count_msg, entities.size)
                            }
                            snackbarHostState.showSnackbar(msg)
                        }
                    },
                    onSwitchToSubscription = { url ->
                        showImportProfilesDialog = false
                        initialImportText = ""
                        prefilledSubscriptionUrl = url
                        addSubscriptionError = null
                        addSubscriptionSession++
                        showAddSubscriptionDialog = true
                    }
                )
            }
        }

        if (showEditor) {
            ProfileEditorDialog(
                profile = editingProfile,
                importedDraft = importedDraft,
                importedDraftVersion = importedDraftVersion,
                importedResolvers = importedResolvers,
                saveEnabled = editingId == null || editingProfile != null,
                feedbackMessage = editorFeedbackMessage,
                feedbackIsError = editorFeedbackIsError,
                feedbackVersion = editorFeedbackVersion,
                onClearFeedback = {
                    editorFeedbackMessage = null
                    editorFeedbackIsError = false
                },
                onImportToml = {
                    importLauncher.launch(
                        arrayOf(
                            "application/toml",
                            "text/x-toml",
                            "text/plain",
                            "application/octet-stream",
                            "*/*"
                        )
                    )
                },
                onImportResolvers = {
                    importResolversLauncher.launch(
                        arrayOf(
                            "text/plain",
                            "application/octet-stream",
                            "*/*"
                        )
                    )
                },
                onSave = { profile ->
                    if (editingProfile != null) {
                        viewModel.updateProfile(profile)
                    } else {
                        viewModel.addProfile(profile)
                    }
                    showEditor = false
                    editingId = null
                    importedDraft = null
                    importedResolvers = null
                    editorFeedbackMessage = null
                    editorFeedbackIsError = false
                },
                onDismiss = {
                    showEditor = false
                    editingId = null
                    importedDraft = null
                    importedResolvers = null
                    editorFeedbackMessage = null
                    editorFeedbackIsError = false
                }
            )
        }

        val displayedProfiles = remember(profiles, selectedSubscriptionId) {
            if (selectedSubscriptionId == null) profiles
            else profiles.filter { it.subscriptionId == selectedSubscriptionId }
        }

        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (subscriptions.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = MdvSpace.S4, vertical = MdvSpace.S2),
                    horizontalArrangement = Arrangement.spacedBy(MdvSpace.S2)
                ) {
                    item {
                        MdvFilterChip(
                            selected = selectedSubscriptionId == null,
                            label = stringResource(R.string.profiles_subscription_filter_all),
                            onClick = { selectedSubscriptionId = null }
                        )
                    }
                    items(subscriptions, key = { it.id }) { sub ->
                        MdvFilterChip(
                            selected = selectedSubscriptionId == sub.id,
                            label = stringResource(R.string.profiles_subscription_chip_label, sub.name, sub.profileCount),
                            onClick = { selectedSubscriptionId = if (selectedSubscriptionId == sub.id) null else sub.id }
                        )
                    }
                }
            }

            if (displayedProfiles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MdvColor.OnSurfaceVariant.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            if (selectedSubscriptionId != null) stringResource(R.string.profiles_subscription_empty_title)
                            else stringResource(R.string.profiles_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MdvColor.OnSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (selectedSubscriptionId == null) {
                            FilledTonalButton(onClick = {
                                editingId = null
                                importedDraft = null
                                importedResolvers = null
                                editorFeedbackMessage = null
                                editorFeedbackIsError = false
                                showEditor = true
                            }) {
                                Text(stringResource(R.string.profiles_create))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .selectableGroup(),
                    contentPadding = PaddingValues(MdvSpace.S4),
                    verticalArrangement = Arrangement.spacedBy(MdvSpace.S2)
                ) {
                    items(displayedProfiles, key = { it.id }, contentType = { "profile_card" }) { profile ->
                        ProfileCard(
                            profile = profile,
                            onSelect = { viewModel.selectProfile(profile.id) },
                            onSettings = { onOpenSettings(profile.id) },
                            onEdit = {
                                editingId = profile.id
                                editorFeedbackMessage = null
                                editorFeedbackIsError = false
                                showEditor = true
                            },
                            onDelete = { pendingDeleteId = profile.id },
                            onShare = { sharingProfile = profile }
                        )
                    }
                }
            }
        }
    }

    if (showAddSubscriptionDialog) {
        key(addSubscriptionSession) {
            AddSubscriptionDialog(
                initialUrl = prefilledSubscriptionUrl,
                onDismiss = {
                    showAddSubscriptionDialog = false
                    addSubscriptionError = null
                    prefilledSubscriptionUrl = ""
                },
                onAdd = { name, url ->
                    addSubscriptionError = null
                    viewModel.addSubscription(
                        name = name,
                        url = url,
                        onSuccess = { count ->
                            showAddSubscriptionDialog = false
                            addSubscriptionError = null
                            prefilledSubscriptionUrl = ""
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.profiles_subscription_imported_msg, count)
                                )
                            }
                        },
                        onError = { err ->
                            addSubscriptionError = err.ifBlank { context.getString(R.string.profiles_subscription_fetch_failed) }
                        }
                    )
                },
                isLoading = isRefreshingSubscriptions,
                externalError = addSubscriptionError
            )
        }
    }

    if (showManageSubscriptionsDialog) {
        ManageSubscriptionsDialog(
            subscriptions = subscriptions,
            onDismiss = {
                showManageSubscriptionsDialog = false
                manageSubsSession++
                manageSubsFeedbackMessage = null
                manageSubsFeedbackIsError = false
            },
            onRefresh = { subId ->
                manageSubsFeedbackMessage = null
                manageSubsFeedbackIsError = false
                viewModel.refreshSubscription(subId, manageSubsSession)
            },
            onDelete = { subId ->
                viewModel.deleteSubscription(subId)
            },
            isRefreshing = isRefreshingSubscriptions,
            feedbackMessage = manageSubsFeedbackMessage,
            feedbackIsError = manageSubsFeedbackIsError
        )
    }

    sharingProfile?.let { profile ->
        ShareProfileDialog(
            profile = profile,
            onDismiss = { sharingProfile = null }
        )
    }

    pendingDeleteId?.let { id -> profiles.find { it.id == id } }?.let { profile ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(stringResource(R.string.profiles_delete_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.profiles_delete_confirm_message,
                        profile.name.ifBlank { stringResource(R.string.profiles_dialog_new_title) }
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteProfile(profile)
                        pendingDeleteId = null
                    }
                ) {
                    Text(stringResource(R.string.profiles_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
fun ProfileCard(
    profile: ProfileEntity,
    onSelect: () -> Unit,
    onSettings: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit = {}
) {
    Card(
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                selected = profile.isSelected
                role = Role.RadioButton
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (profile.isSelected)
                MdvColor.PrimaryContainer.copy(alpha = 0.16f)
            else
                MdvColor.SurfaceHigh
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Selected indicator
            if (profile.isSelected) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = ConnectedGreen,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                val domainsList = remember(profile.domains) { parseDomainsJson(profile.domains) }
                Text(
                    text = domainsList.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MdvColor.OnSurfaceVariant
                )
            }

            IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.a11y_profile_share, profile.name), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.a11y_profile_edit, profile.name), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onSettings, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.a11y_profile_settings, profile.name), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.a11y_profile_delete, profile.name), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileEditorDialog(
    profile: ProfileEntity?,
    importedDraft: ParsedProfileToml?,
    importedDraftVersion: Int,
    importedResolvers: ResolverImportResult?,
    // False while an existing profile (editingId != null) is still loading
    // after process death: saving then would route to addProfile and duplicate
    // the row (editingProfile null + id-0 entity). Re-enabled on load.
    saveEnabled: Boolean,
    feedbackMessage: String? = null,
    feedbackIsError: Boolean = false,
    feedbackVersion: Int = 0,
    onClearFeedback: () -> Unit = {},
    onImportToml: () -> Unit,
    onImportResolvers: () -> Unit,
    onSave: (ProfileEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(profile?.name.orEmpty()) }
    val domainList = rememberSaveable(saver = Saver<SnapshotStateList<String>, ArrayList<String>>(save = { ArrayList(it) }, restore = { it.toMutableStateList() })) {
        androidx.compose.runtime.mutableStateListOf<String>().apply {
            val domainsJson = profile?.domains
            if (!domainsJson.isNullOrBlank()) {
                val parsed = parseDomainsJson(domainsJson)
                addAll(parsed)
            }
        }
    }
    var newDomainInput by rememberSaveable { mutableStateOf("") }
    var isDomainInputFocused by remember { mutableStateOf(false) }
    var encryptionKey by rememberSaveable { mutableStateOf(profile?.encryptionKey.orEmpty()) }
    var resolvers by rememberSaveable { mutableStateOf(profile?.resolvers.orEmpty()) }
    var liveStats by remember { mutableStateOf<ResolverImportStats?>(null) }
    var validationMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showKey by rememberSaveable { mutableStateOf(false) }
    var showResolversEditor by rememberSaveable { mutableStateOf(false) }
    var lastAppliedDraftVersion by rememberSaveable { mutableIntStateOf(0) }
    var lastSeenFeedbackVersion by rememberSaveable { mutableIntStateOf(feedbackVersion) }
    val largeResolversText = resolvers.length > 6000
    val nameRequiredMsg = stringResource(R.string.profiles_name_required_msg)
    val domainRequiredMsg = stringResource(R.string.profiles_domain_required_msg)
    val keyRequiredMsg = stringResource(R.string.profiles_encryption_key_required_msg)
    val resolverRequiredMsg = stringResource(R.string.profiles_resolvers_required_msg)

    // Which profile id the dialog fields were last (re)loaded from. Without
    // this, LaunchedEffect(profile?.id) below runs on every fresh composition
    // (rotation included) and re-copies stored values over restored typing.
    var lastLoadedId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(profile?.id) {
        if (profile != null && lastLoadedId != profile.id) {
            lastLoadedId = profile.id
            name = profile.name
            domainList.clear()
            val parsed = parseDomainsJson(profile.domains)
            domainList.addAll(parsed)
            encryptionKey = profile.encryptionKey
            resolvers = profile.resolvers
            validationMessage = null
            showResolversEditor = false
        }
    }

    LaunchedEffect(resolvers) {
        if (resolvers.isBlank() || largeResolversText) {
            liveStats = null
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(300)
        val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            ResolverAnalyzer.analyzeAndNormalize(resolvers, "manual_input")
        }
        liveStats = result?.stats
    }

    LaunchedEffect(importedDraft, importedDraftVersion, importedResolvers) {
        val importedProfile = importedDraft?.profile
        if (importedProfile != null && importedDraftVersion != lastAppliedDraftVersion) {
            lastAppliedDraftVersion = importedDraftVersion
            if (name.isBlank()) {
                // Keep user-entered profile name if they typed it before import.
                name = importedProfile.name
            }
            domainList.clear()
            domainList.addAll(importedDraft.domainList)
            encryptionKey = importedProfile.encryptionKey
            if (resolvers.isBlank() && importedProfile.resolvers.isNotBlank()) {
                resolvers = importedProfile.resolvers
            }
            validationMessage = null
        }
        if (importedResolvers != null) {
            resolvers = importedResolvers.normalizedText
            validationMessage = null
        }
    }

    LaunchedEffect(feedbackVersion) {
        if (feedbackVersion != lastSeenFeedbackVersion) {
            lastSeenFeedbackVersion = feedbackVersion
            validationMessage = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (profile != null) {
                    stringResource(R.string.profiles_dialog_edit_title)
                } else {
                    stringResource(R.string.profiles_dialog_new_title)
                }
            )
        },
        text = {
            val activeBanner: Pair<String, Boolean>? =
                validationMessage?.let { it to true }
                    ?: feedbackMessage?.let { it to feedbackIsError }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(MdvSpace.S2)
            ) {
                activeBanner?.let { (message, isError) ->
                    DialogFeedbackBanner(
                        message = message,
                        isError = isError
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            validationMessage = null
                            onClearFeedback()
                        },
                        label = { Text(stringResource(R.string.profiles_name)) },
                        isError = validationMessage == nameRequiredMsg,
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (profile == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onImportToml,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 4.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        stringResource(R.string.action_import_toml),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onImportResolvers,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 4.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Filled.Description, contentDescription = null)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        stringResource(R.string.profiles_import_resolvers_short),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                        val extraCount = importedDraft?.importedExtraSettingsCount ?: 0
                        if (extraCount > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(MdvRadius.Md))
                                    .background(MdvColor.LogInfoContainer)
                                    .padding(horizontal = MdvSpace.S3, vertical = MdvSpace.S2),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MdvSpace.S2)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MdvColor.LogInfo,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.profiles_toml_extra_settings_loaded, extraCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MdvColor.OnSurface
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (domainList.isNotEmpty()) {
                            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                            androidx.compose.foundation.layout.FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                domainList.forEach { domain ->
                                    InputChip(
                                        selected = false,
                                        onClick = { },
                                        label = { Text(domain) },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    domainList.remove(domain)
                                                    validationMessage = null
                                                    onClearFeedback()
                                                },
                                                modifier = Modifier.size(16.dp)
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_remove))
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newDomainInput,
                                onValueChange = {
                                    newDomainInput = it
                                    validationMessage = null
                                    onClearFeedback()
                                },
                                label = { Text(stringResource(R.string.profiles_domain_hint)) },
                                isError = validationMessage == domainRequiredMsg,
                                placeholder = {
                                    if (isDomainInputFocused) {
                                        Text(stringResource(R.string.profiles_domain_example))
                                    }
                                },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { focusState ->
                                        isDomainInputFocused = focusState.isFocused
                                    },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            FilledIconButton(
                                onClick = {
                                    val d = newDomainInput.trim()
                                    if (d.isNotEmpty() && !domainList.contains(d)) {
                                        domainList.add(d)
                                        newDomainInput = ""
                                        validationMessage = null
                                        onClearFeedback()
                                    }
                                },
                                modifier = Modifier.size(48.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = ConnectedGreen)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.profiles_add_domain), tint = MdvColor.Background)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = encryptionKey,
                        onValueChange = {
                            encryptionKey = it
                            validationMessage = null
                            onClearFeedback()
                        },
                        label = { Text(stringResource(R.string.profiles_encryption_key)) },
                        isError = validationMessage == keyRequiredMsg,
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left),
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showKey) {
                                        stringResource(R.string.profiles_hide_sensitive)
                                    } else {
                                        stringResource(R.string.profiles_show_sensitive)
                                    }
                                )
                            }
                        }
                    )

                    // Import Resolvers button for Edit mode (placed above the resolvers field)
                    if (profile != null) {
                        OutlinedButton(
                            onClick = onImportResolvers,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.profiles_import_resolvers_short))
                        }
                    }

                    if (!showResolversEditor && largeResolversText) {
                        MdvCardHigh(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.profiles_large_resolvers_title, resolvers.lines().size))
                                Text(
                                    stringResource(R.string.profiles_large_resolvers_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MdvColor.OnSurfaceVariant
                                )
                                OutlinedButton(onClick = { showResolversEditor = true }) {
                                    Text(stringResource(R.string.profiles_edit_resolvers))
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = resolvers,
                            onValueChange = {
                                resolvers = it
                                validationMessage = null
                                onClearFeedback()
                            },
                            label = { Text(stringResource(R.string.profiles_resolvers_label)) },
                            isError = validationMessage == resolverRequiredMsg,
                            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left),
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            maxLines = 6,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                        )
                    }
                    liveStats?.let { stats ->
                        ResolverImportStatsCard(stats)
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                enabled = saveEnabled,
                onClick = {
                    val d = newDomainInput.trim()
                    val finalDomainList = if (d.isNotEmpty() && !domainList.contains(d)) {
                        domainList + d
                    } else {
                        domainList.toList()
                    }
                    validationMessage = when {
                        name.isBlank() -> nameRequiredMsg
                        finalDomainList.isEmpty() -> domainRequiredMsg
                        encryptionKey.isBlank() -> keyRequiredMsg
                        resolvers.isBlank() -> resolverRequiredMsg
                        else -> null
                    }
                    if (validationMessage != null) {
                        return@FilledTonalButton
                    }
                    val baseProfile = profile ?: importedDraft?.profile ?: ProfileEntity(name = "", domains = "")
                    val domainJson = gson.toJson(finalDomainList)
                    val updatedProfile = baseProfile.copy(
                        name = name.trim(),
                        domains = domainJson,
                        encryptionKey = encryptionKey.trim(),
                        resolvers = resolvers.trim()
                    )
                    onSave(
                        if (liveStats != null) {
                            ResolverAnalyzer.withImportStats(updatedProfile, liveStats!!)
                        } else {
                            updatedProfile
                        }
                    )
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun QrShareDialog(
    title: String,
    url: String?,
    subtitle: String? = null,
    qrContentDescription: String,
    clipboardLabel: String,
    onShare: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val qrBitmap = remember(url) {
        if (url != null) runCatching { QrCodeUtil.encodeAsBitmap(url, sizePx = 800) }.getOrNull() else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MdvSpace.S3),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (url != null) {
                    if (qrBitmap != null) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(bottom = MdvSpace.S1),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = qrContentDescription,
                                modifier = Modifier
                                    .size(200.dp)
                                    .clip(RoundedCornerShape(MdvRadius.Lg))
                                    .background(MdvColor.QrBackground)
                                    .padding(MdvSpace.S2)
                            )
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = url,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth().height(100.dp),
                            maxLines = 4,
                            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Start)
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.profiles_invalid_link_msg),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (url != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(MdvSpace.S2)) {
                    TextButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText(clipboardLabel, url))
                        Toast.makeText(context, context.getString(R.string.profiles_share_copied), Toast.LENGTH_SHORT).show()
                    }) {
                        Text(stringResource(R.string.btn_copy))
                    }
                    if (onShare != null) {
                        Button(onClick = onShare) {
                            Text(stringResource(R.string.profiles_share))
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(if (onShare != null) R.string.action_cancel else R.string.action_close))
            }
        }
    )
}

@Composable
private fun ShareProfileDialog(
    profile: ProfileEntity,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val shareUrl = remember(profile) { runCatching { ProfileUrlCodec.encode(profile) }.getOrNull() }
    QrShareDialog(
        title = stringResource(R.string.profiles_share_dialog_title),
        url = shareUrl,
        subtitle = profile.name,
        qrContentDescription = stringResource(R.string.profiles_share_qr_cd),
        clipboardLabel = profile.name,
        onShare = if (shareUrl != null) {
            {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, profile.name)
                    putExtra(Intent.EXTRA_TEXT, shareUrl)
                }
                context.startActivity(Intent.createChooser(intent, context.getString(R.string.profiles_share)))
            }
        } else null,
        onDismiss = onDismiss
    )
}

@Composable
private fun ImportProfilesDialog(
    initialText: String = "",
    onDismiss: () -> Unit,
    onImport: (List<ProfileEntity>) -> Unit,
    onSwitchToSubscription: (String) -> Unit = {}
) {
    var rawText by rememberSaveable(initialText) { mutableStateOf(initialText) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var detectedSubscriptionUrl by rememberSaveable { mutableStateOf<String?>(null) }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val context = LocalContext.current

    val dialogQrScanner = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val decodedText = result.data?.getStringExtra(ScannerActivity.EXTRA_SCAN_RESULT)?.trim().orEmpty()
        if (decodedText.isBlank()) {
            errorMessage = context.getString(R.string.profiles_qr_scan_no_code)
        } else {
            rawText = if (rawText.isBlank()) decodedText else "$rawText\n$decodedText"
            errorMessage = null
            detectedSubscriptionUrl = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profiles_import_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MdvSpace.S3)
            ) {
                OutlinedTextField(
                    value = rawText,
                    onValueChange = {
                        rawText = it
                        errorMessage = null
                        detectedSubscriptionUrl = null
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.profiles_import_dialog_hint),
                            modifier = Modifier.fillMaxWidth(),
                            style = LocalTextStyle.current.copy(
                                textDirection = TextDirection.ContentOrRtl,
                                textAlign = if (isRtl) TextAlign.Right else TextAlign.Left
                            )
                        )
                    },
                    trailingIcon = {
                        if (rawText.isNotEmpty()) {
                            IconButton(onClick = {
                                rawText = ""
                                errorMessage = null
                                detectedSubscriptionUrl = null
                            }) {
                                Icon(
                                    Icons.Filled.Clear,
                                    contentDescription = stringResource(R.string.profiles_clear_input_cd)
                                )
                            }
                        }
                    },
                    isError = errorMessage != null,
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                    maxLines = 8,
                    textStyle = LocalTextStyle.current.copy(
                        textDirection = TextDirection.Ltr,
                        textAlign = TextAlign.Left
                    )
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (detectedSubscriptionUrl != null) {
                        FilledTonalButton(
                            onClick = { onSwitchToSubscription(detectedSubscriptionUrl!!) },
                            modifier = Modifier.fillMaxWidth().padding(top = MdvSpace.S1)
                        ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(MdvSpace.S2))
                            Text(stringResource(R.string.profiles_import_switch_to_subscription_btn))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MdvSpace.S2)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                            if (clip.isNotBlank()) {
                                rawText = if (rawText.isBlank()) clip else "$rawText\n$clip"
                                errorMessage = null
                                detectedSubscriptionUrl = null
                            } else {
                                errorMessage = context.getString(R.string.profiles_clipboard_empty_msg)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = MdvSpace.S2, vertical = MdvSpace.S1)
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(MdvSpace.S1))
                        Text(
                            stringResource(R.string.profiles_import_dialog_paste),
                            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.ContentOrRtl),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { dialogQrScanner.launch(Intent(context, ScannerActivity::class.java)) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = MdvSpace.S2, vertical = MdvSpace.S1)
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(MdvSpace.S1))
                        Text(
                            stringResource(R.string.profiles_import_dialog_scan_qr),
                            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.ContentOrRtl),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (rawText.isBlank()) {
                        errorMessage = context.getString(R.string.profiles_invalid_link_msg)
                        detectedSubscriptionUrl = null
                        return@Button
                    }
                    val subUrl = ProfileUrlCodec.findSubscriptionUrl(rawText)
                    if (subUrl != null) {
                        errorMessage = context.getString(R.string.profiles_import_is_subscription_error)
                        detectedSubscriptionUrl = subUrl
                        return@Button
                    }
                    val drafts = runCatching { ProfileUrlCodec.decodeMultiple(rawText) }.getOrElse { error ->
                        errorMessage = error.message ?: context.getString(R.string.profiles_invalid_link_msg)
                        detectedSubscriptionUrl = null
                        return@Button
                    }
                    onImport(drafts.map { it.toProfileEntity() })
                }
            ) {
                Text(stringResource(R.string.btn_import))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun AddSubscriptionDialog(
    initialUrl: String = "",
    onDismiss: () -> Unit,
    onAdd: (name: String, url: String) -> Unit,
    isLoading: Boolean,
    externalError: String? = null
) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable(initialUrl) { mutableStateOf(initialUrl) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    val subQrLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanned = result.data?.getStringExtra(ScannerActivity.EXTRA_SCAN_RESULT)?.trim().orEmpty()
            if (scanned.isNotBlank()) {
                val detected = ProfileUrlCodec.findSubscriptionUrl(scanned) ?: scanned
                url = detected
                localError = null
            }
        }
    }

    LaunchedEffect(externalError) {
        localError = externalError
    }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text(stringResource(R.string.profiles_subscription_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MdvSpace.S2)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.profiles_subscription_name_label)) },
                    placeholder = { Text(stringResource(R.string.profiles_subscription_name_hint)) },
                    singleLine = true,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        localError = null
                    },
                    label = { Text(stringResource(R.string.profiles_subscription_url_label)) },
                    placeholder = { Text(stringResource(R.string.profiles_subscription_url_hint)) },
                    trailingIcon = {
                        IconButton(
                            onClick = { subQrLauncher.launch(Intent(context, ScannerActivity::class.java)) },
                            enabled = !isLoading
                        ) {
                            Icon(
                                Icons.Filled.QrCodeScanner,
                                contentDescription = stringResource(R.string.profiles_subscription_scan_qr)
                            )
                        }
                    },
                    singleLine = true,
                    isError = localError != null,
                    enabled = !isLoading,
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    modifier = Modifier.fillMaxWidth()
                )
                if (localError != null) {
                    Text(
                        text = localError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                if (isLoading) {
                    val working = stringResource(R.string.a11y_working)
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = MdvSpace.S2)
                            .semantics {
                                contentDescription = working
                                liveRegion = LiveRegionMode.Polite
                            }
                    )
                }
            }
        },
        confirmButton = {
            val invalidUrlError = stringResource(R.string.profiles_subscription_invalid_url)
            MdvPrimaryActionButton(
                text = stringResource(R.string.btn_import),
                enabled = url.isNotBlank() && !isLoading,
                onClick = {
                    val trimmedUrl = url.trim()
                    if (!trimmedUrl.startsWith("http://", ignoreCase = true) && !trimmedUrl.startsWith("https://", ignoreCase = true)) {
                        localError = invalidUrlError
                    } else {
                        onAdd(name.trim(), trimmedUrl)
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun ManageSubscriptionsDialog(
    subscriptions: List<SubscriptionEntity>,
    onDismiss: () -> Unit,
    onRefresh: (subId: Long) -> Unit,
    onDelete: (subId: Long) -> Unit,
    isRefreshing: Boolean,
    feedbackMessage: String? = null,
    feedbackIsError: Boolean = false
) {
    var pendingDeleteSub by remember { mutableStateOf<SubscriptionEntity?>(null) }
    var sharingSub by remember { mutableStateOf<SubscriptionEntity?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profiles_subscriptions_manage)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MdvSpace.S2)) {
                if (isRefreshing) {
                    val working = stringResource(R.string.a11y_working)
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = working
                                liveRegion = LiveRegionMode.Polite
                            }
                    )
                }
                feedbackMessage?.let { msg ->
                    DialogFeedbackBanner(
                        message = msg,
                        isError = feedbackIsError
                    )
                }
                if (subscriptions.isEmpty()) {
                    Text(stringResource(R.string.profiles_empty_title))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                        verticalArrangement = Arrangement.spacedBy(MdvSpace.S2)
                    ) {
                        items(subscriptions, key = { it.id }) { sub ->
                            MdvCardLow(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(MdvSpace.S3),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .semantics(mergeDescendants = true) {}
                                    ) {
                                        Text(sub.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            sub.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MdvColor.OnSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val dateStr = remember(sub.lastUpdated) {
                                            if (sub.lastUpdated > 0) java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(sub.lastUpdated))
                                            else "-"
                                        }
                                        Text(
                                            stringResource(R.string.profiles_subscription_last_updated, dateStr),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MdvColor.OnSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { sharingSub = sub }, enabled = !isRefreshing) {
                                            Icon(
                                                Icons.Filled.QrCode2,
                                                contentDescription = stringResource(R.string.a11y_subscription_share_qr, sub.name)
                                            )
                                        }
                                        IconButton(onClick = { onRefresh(sub.id) }, enabled = !isRefreshing) {
                                            Icon(
                                                Icons.Filled.Sync,
                                                contentDescription = stringResource(R.string.a11y_subscription_refresh, sub.name)
                                            )
                                        }
                                        IconButton(onClick = { pendingDeleteSub = sub }, enabled = !isRefreshing) {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = stringResource(R.string.a11y_profile_delete, sub.name),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )

    pendingDeleteSub?.let { sub ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSub = null },
            title = { Text(sub.name) },
            text = { Text(stringResource(R.string.profiles_subscription_delete_confirm)) },
            confirmButton = {
                MdvPrimaryActionButton(
                    text = stringResource(R.string.profiles_delete),
                    onClick = {
                        onDelete(sub.id)
                        pendingDeleteSub = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSub = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (sharingSub != null) {
        SubscriptionQrDialog(
            subscription = sharingSub!!,
            onDismiss = { sharingSub = null }
        )
    }
}

@Composable
private fun SubscriptionQrDialog(
    subscription: SubscriptionEntity,
    onDismiss: () -> Unit
) {
    QrShareDialog(
        title = subscription.name,
        url = subscription.url,
        qrContentDescription = stringResource(R.string.profiles_subscription_share_qr),
        clipboardLabel = subscription.name,
        onDismiss = onDismiss
    )
}

@Composable
private fun DialogFeedbackBanner(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isError) MdvColor.ErrorContainer else MdvColor.LogInfoContainer
    val tint = if (isError) MdvColor.Error else MdvColor.LogInfo
    val icon = if (isError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MdvRadius.Md))
            .background(containerColor)
            .padding(horizontal = MdvSpace.S3, vertical = MdvSpace.S2)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MdvSpace.S2)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.labelMedium,
            color = MdvColor.OnSurface
        )
    }
}

@Composable
private fun ResolverImportStatsCard(stats: ResolverImportStats) {
    MdvCardHigh(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                stringResource(R.string.profiles_resolvers_import_preview_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                stringResource(
                    R.string.profiles_resolvers_import_preview_body,
                    stats.uniqueResolvers,
                    stats.duplicateResolvers,
                    stats.invalidLines,
                    stats.cidrRanges
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MdvColor.OnSurfaceVariant
            )
            if (stats.truncated || stats.skippedCidrRanges > 0) {
                Text(
                    stringResource(
                        R.string.profiles_resolvers_import_preview_limits,
                        stats.skippedCidrRanges
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private val gson = Gson()
