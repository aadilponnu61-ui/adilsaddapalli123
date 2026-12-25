package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiCompanionEngine
import com.example.data.AvatarGenerationEngine
import com.example.data.CompanionProfile
import com.example.data.LocalEternalStore
import com.example.data.RenderQuality
import com.example.data.UiState
import com.example.data.VoiceCloningProvider
import com.example.data.configureAppCheck
import com.example.ui.components.CosmicBackdrop
import com.example.ui.screens.CompanionScreen
import com.example.ui.screens.CreateAvatarScreen
import com.example.ui.screens.DigitalTwinScreen
import com.example.ui.screens.FamilyRoomScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryStudioScreen
import com.example.ui.screens.MyDigitalHumansScreen
import com.example.ui.screens.PersonalityDnaScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceDnaScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EternalAiTheme
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite
import com.example.viewmodel.EternalDestination
import com.example.viewmodel.EternalViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            EternalAiTheme {
                EternalRootApp()
            }
        }
    }
}

@Composable
private fun EternalRootApp() {
    AuthenticatedEternalApp(
        currentUserId = LocalEternalStore.DEFAULT_LOCAL_USER_ID,
        email = "Direct Access • On-Device Vault",
        initialDisplayName = "Explorer"
    )
}

private data class NavTabItem(
    val destination: EternalDestination,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val primaryBottomTabs = listOf(
    NavTabItem(EternalDestination.HOME, Icons.Filled.Home, Icons.Outlined.Home),
    NavTabItem(EternalDestination.HUMANS, Icons.Filled.People, Icons.Outlined.PeopleOutline),
    NavTabItem(EternalDestination.CREATE_AVATAR, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    NavTabItem(EternalDestination.VOICE_STUDIO, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
    NavTabItem(EternalDestination.COMPANION, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
)

private val allStudioTabs = listOf(
    NavTabItem(EternalDestination.HOME, Icons.Filled.Home, Icons.Outlined.Home),
    NavTabItem(EternalDestination.HUMANS, Icons.Filled.People, Icons.Outlined.PeopleOutline),
    NavTabItem(EternalDestination.CREATE_AVATAR, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    NavTabItem(EternalDestination.VOICE_STUDIO, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
    NavTabItem(EternalDestination.COMPANION, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavTabItem(EternalDestination.MEMORIES, Icons.Filled.Memory, Icons.Outlined.Memory),
    NavTabItem(EternalDestination.DNA, Icons.Filled.Fingerprint, Icons.Outlined.Fingerprint),
    NavTabItem(EternalDestination.ROOMS, Icons.Filled.Groups, Icons.Outlined.Groups),
    NavTabItem(EternalDestination.TWIN, Icons.Filled.VerifiedUser, Icons.Outlined.VerifiedUser),
    NavTabItem(EternalDestination.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedEternalApp(
    currentUserId: String,
    email: String?,
    initialDisplayName: String
) {
    val context = LocalContext.current

    val viewModel: EternalViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                EternalViewModel(
                    repository = LocalEternalStore(app),
                    aiEngine = AiCompanionEngine(),
                    avatarEngine = AvatarGenerationEngine(),
                    voiceProvider = VoiceCloningProvider(),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val destination by viewModel.selectedDestination.collectAsStateWithLifecycle()
    val selectedCompanionId by viewModel.selectedCompanionId.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val avatarGenState by viewModel.avatarGenState.collectAsStateWithLifecycle()
    val voiceActionState by viewModel.voiceActionState.collectAsStateWithLifecycle()
    val familyReplyState by viewModel.familyReplyState.collectAsStateWithLifecycle()
    val memoryRecallEnabled by viewModel.memoryRecallEnabled.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val lastSpokenText by viewModel.lastSpokenText.collectAsStateWithLifecycle()
    val customSpeechAudio by viewModel.customSpeechAudio.collectAsStateWithLifecycle()

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val companionsState by viewModel.companionsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val roomsState by viewModel.familyRoomsState.collectAsStateWithLifecycle()
    val voiceModelsState by viewModel.voiceModelsState.collectAsStateWithLifecycle()
    val consentRecordsState by viewModel.consentRecordsState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val memories = (memoriesState as? UiState.Success)?.data.orEmpty()
    val companions = (companionsState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val rooms = (roomsState as? UiState.Success)?.data.orEmpty()
    val voiceModels = (voiceModelsState as? UiState.Success)?.data.orEmpty()
    val consentRecords = (consentRecordsState as? UiState.Success)?.data.orEmpty()

    var editingCompanion by remember { mutableStateOf<CompanionProfile?>(null) }
    var showStudioSheet by remember { mutableStateOf(false) }

    val activeCompanion = companions.firstOrNull { it.id == selectedCompanionId } ?: companions.firstOrNull()
    val reducedMotion = profile?.reducedMotion ?: false
    val renderQuality = RenderQuality.fromRaw(profile?.renderQuality ?: RenderQuality.CINEMATIC.name)
    val voiceOutputEnabled = profile?.voiceOutputEnabled ?: true

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    if (destination != EternalDestination.HOME) {
        BackHandler {
            editingCompanion = null
            viewModel.navigateTo(EternalDestination.HOME)
        }
    }

    val resetToHome = {
        editingCompanion = null
        viewModel.navigateTo(EternalDestination.HOME)
    }

    CosmicBackdrop(
        reducedMotion = reducedMotion,
        renderQuality = renderQuality
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = ObsidianGlass.copy(alpha = 0.85f),
                        contentColor = StarlightWhite,
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        allStudioTabs.forEach { tab ->
                            val selected = destination == tab.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab.destination == EternalDestination.CREATE_AVATAR) editingCompanion = null
                                    viewModel.navigateTo(tab.destination)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.destination.label
                                    )
                                },
                                label = { Text(tab.destination.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    unselectedIconColor = SilverMist,
                                    unselectedTextColor = SilverMist,
                                    indicatorColor = ElectricCyan.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    if (companionsState is UiState.Loading && companions.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ElectricCyan)
                        }
                    } else {
                        Crossfade(
                            targetState = destination,
                            label = "eternal_screen",
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                                .align(Alignment.TopCenter)
                        ) { dest ->
                            when (dest) {
                                EternalDestination.HOME -> HomeScreen(
                                    displayName = profile?.displayName ?: initialDisplayName,
                                    activeCompanion = activeCompanion,
                                    memories = memories,
                                    companions = companions,
                                    rooms = rooms,
                                    voiceModelsCount = voiceModels.size,
                                    reducedMotion = reducedMotion,
                                    onNavigate = { target ->
                                        if (target == EternalDestination.CREATE_AVATAR) editingCompanion = null
                                        viewModel.navigateTo(target)
                                    },
                                    onOpenMenu = { showStudioSheet = true }
                                )

                                EternalDestination.HUMANS -> MyDigitalHumansScreen(
                                    companions = companions,
                                    reducedMotion = reducedMotion,
                                    onCreateNew = {
                                        editingCompanion = null
                                        viewModel.resetAvatarGenState()
                                        viewModel.navigateTo(EternalDestination.CREATE_AVATAR)
                                    },
                                    onTalk = { comp ->
                                        viewModel.selectCompanion(comp.id)
                                        viewModel.navigateTo(EternalDestination.COMPANION)
                                    },
                                    onEdit = { comp ->
                                        editingCompanion = comp
                                        viewModel.resetAvatarGenState()
                                        viewModel.navigateTo(EternalDestination.CREATE_AVATAR)
                                    },
                                    onRevokeToggle = { comp ->
                                        viewModel.revokeConsent(comp.id, !comp.revoked)
                                    },
                                    onDelete = { comp ->
                                        viewModel.deleteCompanion(comp)
                                    },
                                    onOpenVoiceStudio = { viewModel.navigateTo(EternalDestination.VOICE_STUDIO) }
                                )

                                EternalDestination.CREATE_AVATAR -> CreateAvatarScreen(
                                    editingCompanion = editingCompanion,
                                    voiceModels = voiceModels,
                                    avatarGenState = avatarGenState,
                                    reducedMotion = reducedMotion,
                                    onValidatePhoto = viewModel::loadAndValidatePhoto,
                                    onSaveExactUploadedPhoto = viewModel::saveExactUploadedAvatar,
                                    onAnalyzePhoto = viewModel::analyzeReferencePhoto,
                                    onGenerateAvatar = viewModel::generateCustomAvatar,
                                    onResetGenState = viewModel::resetAvatarGenState,
                                    onSaveDigitalHuman = { editingId, name, relation, gender, kind, style, bio, lighting, bg, front, side, status, notes, photoCount, videoRef, mediaUri, voiceId, voiceName, consent, statement, voicePerm, avatarPerm ->
                                        viewModel.saveCustomDigitalHuman(
                                            editingId = editingId,
                                            name = name,
                                            relationLabel = relation,
                                            genderPresentation = gender,
                                            kind = kind,
                                            speakingStyle = style,
                                            bioNote = bio,
                                            lightingPreset = lighting,
                                            backgroundPreset = bg,
                                            generatedAvatarPath = front,
                                            sideAvatarPath = side,
                                            generationStatus = status,
                                            generationNotes = notes,
                                            referencePhotoCount = photoCount,
                                            referenceVideoSelected = videoRef,
                                            sampleMediaUri = mediaUri,
                                            linkedVoiceId = voiceId,
                                            linkedVoiceName = voiceName,
                                            consentVerified = consent,
                                            consentStatement = statement,
                                            voicePermission = voicePerm,
                                            avatarPermission = avatarPerm,
                                            onSaved = {
                                                editingCompanion = null
                                                viewModel.navigateTo(EternalDestination.HUMANS)
                                            }
                                        )
                                    }
                                )

                                EternalDestination.VOICE_STUDIO -> VoiceDnaScreen(
                                    isProviderConfigured = viewModel.isCustomVoiceProviderConfigured,
                                    companions = companions,
                                    voiceModels = voiceModels,
                                    voiceActionState = voiceActionState,
                                    onImportAudio = viewModel::importAudioSample,
                                    onInspectRecordedFile = { viewModel.inspectRecordedAudioFile(it) },
                                    onAnalyzeVoiceDna = viewModel::analyzeVoiceDna,
                                    onCreateOrSaveVoice = viewModel::createOrSaveVoiceModel,
                                    onSynthesizePreview = viewModel::synthesizeCustomVoicePreview,
                                    onLinkVoiceToCompanion = viewModel::linkVoiceToCompanion,
                                    onRevokeVoice = viewModel::revokeVoiceConsent,
                                    onDeleteVoice = viewModel::deleteVoiceModel
                                )

                                EternalDestination.COMPANION -> CompanionScreen(
                                    companions = companions,
                                    selectedCompanion = activeCompanion,
                                    memories = memories,
                                    messages = messages,
                                    voiceModels = voiceModels,
                                    aiState = aiState,
                                    memoryRecallEnabled = memoryRecallEnabled,
                                    voiceOutputEnabled = voiceOutputEnabled,
                                    reducedMotion = reducedMotion,
                                    lastSpokenText = lastSpokenText,
                                    customSpeechAudio = customSpeechAudio,
                                    isCustomVoiceProviderConfigured = viewModel.isCustomVoiceProviderConfigured,
                                    onSelectCompanion = { viewModel.selectCompanion(it) },
                                    onToggleMemoryRecall = { viewModel.toggleMemoryRecall(it) },
                                    onToggleVoiceOutput = {
                                        viewModel.updatePreferences(voiceOutputEnabled = it)
                                    },
                                    onSendMessage = { prompt ->
                                        if (activeCompanion != null) {
                                            viewModel.sendMessageToCompanion(
                                                context = context,
                                                prompt = prompt,
                                                companion = activeCompanion,
                                                allMemories = memories,
                                                history = messages,
                                                voiceModels = voiceModels,
                                                speakReply = voiceOutputEnabled
                                            )
                                        }
                                    },
                                    onClearConversation = { viewModel.clearConversation(it) },
                                    onConsumedSpokenText = { viewModel.consumeSpokenText() },
                                    onConsumedCustomSpeech = { viewModel.consumeCustomSpeechAudio() }
                                )

                                EternalDestination.MEMORIES -> MemoryStudioScreen(
                                    memories = memories,
                                    onAddMemory = viewModel::addMemory,
                                    onToggleApproval = viewModel::toggleMemoryApproval,
                                    onDeleteMemory = viewModel::deleteMemory
                                )

                                EternalDestination.DNA -> PersonalityDnaScreen(
                                    companions = companions,
                                    selectedCompanion = activeCompanion,
                                    reducedMotion = reducedMotion,
                                    onSelectCompanion = viewModel::selectCompanion,
                                    onSaveDna = viewModel::updateCompanionDna
                                )

                                EternalDestination.ROOMS -> FamilyRoomScreen(
                                    rooms = rooms,
                                    companions = companions,
                                    memories = memories,
                                    familyReplyState = familyReplyState,
                                    reducedMotion = reducedMotion,
                                    onAskRoundTable = { room, speaker, prompt ->
                                        viewModel.askFamilyRoomCompanion(
                                            room = room,
                                            activeSpeaker = speaker,
                                            allCompanions = companions,
                                            allMemories = memories,
                                            prompt = prompt
                                        )
                                    },
                                    onSaveRoom = viewModel::saveFamilyRoom,
                                    onDeleteRoom = viewModel::deleteFamilyRoom
                                )

                                EternalDestination.TWIN -> DigitalTwinScreen(
                                    companions = companions,
                                    onCreateTwin = viewModel::saveDigitalTwin,
                                    onRevokeConsent = viewModel::revokeConsent,
                                    onDeleteCompanion = viewModel::deleteCompanionById
                                )

                                EternalDestination.SETTINGS -> SettingsScreen(
                                    email = email,
                                    profile = profile,
                                    memoriesCount = memories.size,
                                    companionsCount = companions.size,
                                    voiceModelsCount = voiceModels.size,
                                    consentRecords = consentRecords,
                                    isCustomVoiceProviderConfigured = viewModel.isCustomVoiceProviderConfigured,
                                    onUpdatePreferences = viewModel::updatePreferences,
                                    onExportData = viewModel::exportData,
                                    onSignOut = null,
                                    onDeleteAllData = {
                                        viewModel.deleteAllData(onComplete = resetToHome)
                                    }
                                )
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = if (isExpanded) 18.dp else 94.dp, start = 16.dp, end = 16.dp)
                    )

                    if (!isExpanded) {
                        FloatingHologramNavBar(
                            currentDestination = destination,
                            onSelect = { target ->
                                if (target == EternalDestination.CREATE_AVATAR) editingCompanion = null
                                viewModel.navigateTo(target)
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }

    if (showStudioSheet) {
        ModalBottomSheet(
            onDismissRequest = { showStudioSheet = false },
            containerColor = NebulaSurface,
            contentColor = StarlightWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("ETERNAL.AI STUDIOS", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                Spacer(Modifier.height(4.dp))
                allStudioTabs.forEach { tab ->
                    val selected = destination == tab.destination
                    Surface(
                        onClick = {
                            if (tab.destination == EternalDestination.CREATE_AVATAR) editingCompanion = null
                            viewModel.navigateTo(tab.destination)
                            showStudioSheet = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) ElectricCyan.copy(alpha = 0.16f) else ObsidianGlass.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (selected) ElectricCyan.copy(alpha = 0.6f) else GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sheet_nav_${tab.destination.route}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.destination.label,
                                tint = if (selected) ElectricCyan else SilverMist,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = tab.destination.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) ElectricCyan else StarlightWhite
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun FloatingHologramNavBar(
    currentDestination: EternalDestination,
    onSelect: (EternalDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = NebulaSurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.8f)),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            primaryBottomTabs.forEach { tab ->
                val selected = currentDestination == tab.destination
                Surface(
                    onClick = { onSelect(tab.destination) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
                    modifier = Modifier.testTag("nav_${tab.destination.route}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.destination.label,
                            tint = if (selected) ElectricCyan else SilverMist,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = tab.destination.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ElectricCyan else SilverMist,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
