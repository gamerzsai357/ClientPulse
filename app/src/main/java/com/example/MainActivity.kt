package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AiOutreachRepository
import com.example.data.CrmRepository
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOut
import com.example.model.AccountType
import com.example.model.Client
import com.example.model.UiState
import com.example.ui.CrmViewModel
import com.example.ui.ResearchViewModel
import com.example.ui.components.AddEditClientSheet
import com.example.ui.components.BusinessProfileSheet
import com.example.ui.components.OutreachDispatchSheet
import com.example.ui.screens.AuthMode
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClientDetailScreen
import com.example.ui.screens.ClientFindProsScreen
import com.example.ui.screens.ClientPortalHomeScreen
import com.example.ui.screens.ClientsScreen
import com.example.ui.screens.EngagementChatScreen
import com.example.ui.screens.FinderScreen
import com.example.ui.screens.PendingSignUpProfile
import com.example.ui.screens.PulseDashboardScreen
import com.example.ui.screens.SequencesScreen
import com.example.ui.theme.ClientPulseTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_PULSE = "pulse"
const val ROUTE_CLIENTS = "clients"
const val ROUTE_FINDER = "finder"
const val ROUTE_SEQUENCES = "sequences"
const val ROUTE_CLIENT_DETAIL = "client_detail/{clientId}"
const val ROUTE_CLIENT_PORTAL = "client_portal"
const val ROUTE_FIND_PROS = "find_pros"
const val ROUTE_ENGAGEMENT_CHAT = "engagement_chat/{engagementId}"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val OwnerTabs = listOf(
    NavTab(ROUTE_PULSE, "Pulse", Icons.Rounded.Bolt, Icons.Outlined.Bolt, "nav_pulse"),
    NavTab(ROUTE_CLIENTS, "Clients", Icons.Rounded.People, Icons.Outlined.People, "nav_clients"),
    NavTab(ROUTE_FINDER, "Research", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_finder"),
    NavTab(ROUTE_SEQUENCES, "Sequences", Icons.Rounded.AutoMode, Icons.Outlined.AutoMode, "nav_sequences")
)

private val ClientTabs = listOf(
    NavTab(ROUTE_CLIENT_PORTAL, "Portal", Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_client_portal"),
    NavTab(ROUTE_FIND_PROS, "Find Pros", Icons.Rounded.Storefront, Icons.Outlined.Storefront, "nav_find_pros"),
    NavTab(ROUTE_FINDER, "Research", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_finder")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            ClientPulseTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val researchViewModel: ResearchViewModel = viewModel()

    var pendingSignUpProfile by remember { mutableStateOf<PendingSignUpProfile?>(null) }
    var showAuthScreen by remember { mutableStateOf(false) }
    var requestedAuthMode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var requestedAuthRole by remember { mutableStateOf(AccountType.OWNER) }
    var authReason by remember { mutableStateOf<String?>(null) }

    // Silent auto sign-in for returning Google users without blocking Guest Research mode
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { showAuthScreen = false },
            onUnauthenticated = {},
            scope = scope
        )
    }

    val user = currentUser
    if (user == null) {
        if (showAuthScreen) {
            BackHandler {
                showAuthScreen = false
                authReason = null
            }
            val serviceDraft by researchViewModel.serviceDraft.collectAsStateWithLifecycle()
            val marketDraft by researchViewModel.marketDraft.collectAsStateWithLifecycle()
            val clientNeedDraft by researchViewModel.clientNeedDraft.collectAsStateWithLifecycle()
            val clientCityDraft by researchViewModel.clientCityDraft.collectAsStateWithLifecycle()

            AuthScreen(
                initialMode = requestedAuthMode,
                initialRole = requestedAuthRole,
                prefillService = if (requestedAuthRole == AccountType.CLIENT) clientNeedDraft else serviceDraft,
                prefillMarket = if (requestedAuthRole == AccountType.CLIENT) clientCityDraft else marketDraft,
                reasonMessage = authReason,
                onBackToResearch = {
                    showAuthScreen = false
                    authReason = null
                },
                onSignUpProfilePrepared = { pending ->
                    pendingSignUpProfile = pending
                },
                onAuthSuccess = {
                    showAuthScreen = false
                    authReason = null
                }
            )
        } else {
            GuestResearchWorkspace(
                researchViewModel = researchViewModel,
                onOpenAuth = { mode, role, reason ->
                    requestedAuthMode = mode
                    requestedAuthRole = role
                    authReason = reason
                    showAuthScreen = true
                }
            )
        }
    } else {
        key(user.uid) {
            ClientPulseWorkspace(
                currentUserId = user.uid,
                researchViewModel = researchViewModel,
                pendingSignUpProfile = pendingSignUpProfile,
                onConsumePendingProfile = { pendingSignUpProfile = null }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuestResearchWorkspace(
    researchViewModel: ResearchViewModel,
    onOpenAuth: (AuthMode, AccountType, String?) -> Unit
) {
    val selectedRole by researchViewModel.selectedRole.collectAsStateWithLifecycle()
    val discoveryState by researchViewModel.discoveryState.collectAsStateWithLifecycle()
    val clientScopeState by researchViewModel.clientScopeState.collectAsStateWithLifecycle()
    val serviceDraft by researchViewModel.serviceDraft.collectAsStateWithLifecycle()
    val marketDraft by researchViewModel.marketDraft.collectAsStateWithLifecycle()
    val clientNeedDraft by researchViewModel.clientNeedDraft.collectAsStateWithLifecycle()
    val clientCityDraft by researchViewModel.clientCityDraft.collectAsStateWithLifecycle()

    val guestTabs = if (selectedRole == AccountType.CLIENT) ClientTabs else OwnerTabs

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = { Text("ClientPulse") },
                    actions = {
                        TextButton(
                            onClick = { onOpenAuth(AuthMode.SIGN_IN, selectedRole, null) },
                            modifier = Modifier.testTag("topbar_sign_in_button")
                        ) {
                            Text("Sign In")
                        }
                        Button(
                            onClick = { onOpenAuth(AuthMode.SIGN_UP, selectedRole, null) },
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("topbar_sign_up_button")
                        ) {
                            Text("Sign Up")
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        guestTabs.forEach { tab ->
                            val isResearch = tab.route == ROUTE_FINDER
                            NavigationBarItem(
                                selected = isResearch,
                                onClick = {
                                    if (!isResearch) {
                                        onOpenAuth(
                                            AuthMode.SIGN_IN,
                                            selectedRole,
                                            "Sign in or create an account to access ${tab.label} and sync your workspace."
                                        )
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (isResearch) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("guest_${tab.testTag}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        guestTabs.forEach { tab ->
                            val isResearch = tab.route == ROUTE_FINDER
                            NavigationRailItem(
                                selected = isResearch,
                                onClick = {
                                    if (!isResearch) {
                                        onOpenAuth(
                                            AuthMode.SIGN_IN,
                                            selectedRole,
                                            "Sign in or create an account to access ${tab.label} and sync your workspace."
                                        )
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (isResearch) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("guest_${tab.testTag}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        FinderScreen(
                            isSignedIn = false,
                            profileState = null,
                            selectedRole = selectedRole,
                            initialService = serviceDraft,
                            initialMarket = marketDraft,
                            initialClientNeed = clientNeedDraft,
                            initialClientCity = clientCityDraft,
                            discoveryState = discoveryState,
                            clientScopeState = clientScopeState,
                            onRoleSelected = { researchViewModel.setResearchRole(it) },
                            onInputsChanged = { service, market ->
                                researchViewModel.updateDraftInputs(service, market)
                            },
                            onClientInputsChanged = { need, city ->
                                researchViewModel.updateClientDraftInputs(need, city)
                            },
                            onDiscover = { service, market, budget ->
                                researchViewModel.generateClientDiscovery(service, market, budget)
                            },
                            onDiscoverClientScope = { need, city, budget ->
                                researchViewModel.generateClientScope(need, city, budget)
                            },
                            onCaptureLead = {},
                            onSaveScriptAsSequence = { _, _ -> },
                            onOpenAuth = onOpenAuth
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientPulseWorkspace(
    currentUserId: String,
    researchViewModel: ResearchViewModel,
    pendingSignUpProfile: PendingSignUpProfile?,
    onConsumePendingProfile: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CrmViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CrmViewModel(
                    crmRepo = CrmRepository(db),
                    aiRepo = AiOutreachRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val clientsState by viewModel.clientsState.collectAsStateWithLifecycle()
    val sequencesState by viewModel.sequencesState.collectAsStateWithLifecycle()
    val activitiesState by viewModel.activitiesState.collectAsStateWithLifecycle()
    val workspacesState by viewModel.workspacesState.collectAsStateWithLifecycle()
    val engagementsState by viewModel.engagementsState.collectAsStateWithLifecycle()

    val selectedResearchRole by researchViewModel.selectedRole.collectAsStateWithLifecycle()
    val discoveryState by researchViewModel.discoveryState.collectAsStateWithLifecycle()
    val clientScopeState by researchViewModel.clientScopeState.collectAsStateWithLifecycle()
    val serviceDraft by researchViewModel.serviceDraft.collectAsStateWithLifecycle()
    val marketDraft by researchViewModel.marketDraft.collectAsStateWithLifecycle()
    val clientNeedDraft by researchViewModel.clientNeedDraft.collectAsStateWithLifecycle()
    val clientCityDraft by researchViewModel.clientCityDraft.collectAsStateWithLifecycle()

    val sequenceAiState by viewModel.sequenceAiState.collectAsStateWithLifecycle()
    val messageAiState by viewModel.messageAiState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(pendingSignUpProfile) {
        val pending = pendingSignUpProfile
        if (pending != null) {
            viewModel.saveBusinessProfile(
                accountType = pending.accountType,
                businessName = pending.businessName,
                serviceOffering = pending.serviceOffering,
                targetAudience = pending.targetAudience,
                defaultSignature = if (pending.businessName.isNotBlank()) "Best,\n${pending.businessName}" else "",
                publishWorkspace = pending.accountType == AccountType.OWNER
            )
            researchViewModel.setResearchRole(pending.accountType)
            onConsumePendingProfile()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    LaunchedEffect(profile?.accountType) {
        profile?.resolvedAccountType()?.let { role ->
            researchViewModel.setResearchRole(role)
        }
    }

    if (profileState is UiState.Loading && pendingSignUpProfile == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val activeRole = profile?.resolvedAccountType()
        ?: pendingSignUpProfile?.accountType
        ?: AccountType.OWNER

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    var showProfileSheet by remember { mutableStateOf(false) }
    var showClientSheet by remember { mutableStateOf(false) }
    var editingClient by remember { mutableStateOf<Client?>(null) }
    var prefillNiche by remember { mutableStateOf("") }
    var outreachClient by remember { mutableStateOf<Client?>(null) }
    var prefilledProjectBrief by remember { mutableStateOf("") }

    val clients = (clientsState as? UiState.Success)?.data.orEmpty()
    val sequences = (sequencesState as? UiState.Success)?.data.orEmpty()
    val activities = (activitiesState as? UiState.Success)?.data.orEmpty()
    val engagements = (engagementsState as? UiState.Success)?.data.orEmpty()

    if (showProfileSheet) {
        BusinessProfileSheet(
            profile = profile,
            fallbackWorkspaceCode = viewModel.defaultWorkspaceCode,
            onDismiss = { showProfileSheet = false },
            onSave = { role, name, service, audience, signature, publishWorkspace ->
                viewModel.saveBusinessProfile(
                    accountType = role,
                    businessName = name,
                    serviceOffering = service,
                    targetAudience = audience,
                    defaultSignature = signature,
                    publishWorkspace = publishWorkspace
                )
            }
        )
    }

    if (showClientSheet) {
        AddEditClientSheet(
            existingClient = editingClient,
            initialNiche = prefillNiche,
            sequences = sequences,
            onDismiss = {
                showClientSheet = false
                editingClient = null
                prefillNiche = ""
            },
            onSave = { name, company, email, phone, niche, stage, value, notes, seq ->
                viewModel.saveClient(
                    existingClient = editingClient,
                    name = name,
                    company = company,
                    email = email,
                    phone = phone,
                    niche = niche,
                    stage = stage,
                    dealValue = value,
                    notes = notes,
                    selectedSequence = seq
                )
            }
        )
    }

    outreachClient?.let { targetClient ->
        val assignedSequence = sequences.firstOrNull { it.id == targetClient.sequenceId }
        OutreachDispatchSheet(
            client = targetClient,
            sequence = assignedSequence,
            profile = profile,
            aiState = messageAiState,
            onPolishWithAi = { goal, channel ->
                viewModel.generatePersonalizedMessage(targetClient, profile, goal, channel)
            },
            onResetAiState = { viewModel.resetAiMessageState() },
            onDispatchCompleted = { channelType, summary ->
                viewModel.dispatchOutreachStep(
                    client = targetClient,
                    sequence = assignedSequence,
                    channelUsed = channelType,
                    summary = summary
                )
            },
            onDismiss = {
                viewModel.resetAiMessageState()
                outreachClient = null
            }
        )
    }

    key(activeRole) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val tabs = if (activeRole == AccountType.CLIENT) ClientTabs else OwnerTabs
        val rootRoute = if (activeRole == AccountType.CLIENT) ROUTE_CLIENT_PORTAL else ROUTE_PULSE
        val currentRoute = navBackStackEntry?.destination?.route ?: rootRoute
        val isTopLevelRoute = tabs.any { it.route == currentRoute }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButton = {
                    if (activeRole == AccountType.OWNER && (currentRoute == ROUTE_PULSE || currentRoute == ROUTE_CLIENTS)) {
                        FloatingActionButton(
                            onClick = {
                                editingClient = null
                                prefillNiche = ""
                                showClientSheet = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_client_fab")
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = "Add new client")
                        }
                    }
                },
                bottomBar = {
                    if (!useRail && isTopLevelRoute) {
                        NavigationBar {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(rootRoute) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && isTopLevelRoute) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(rootRoute) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = rootRoute,
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxSize()
                        ) {
                            composable(ROUTE_PULSE) {
                                PulseDashboardScreen(
                                    profileState = profileState,
                                    fallbackWorkspaceCode = viewModel.defaultWorkspaceCode,
                                    clientsState = clientsState,
                                    engagementsState = engagementsState,
                                    sequencesState = sequencesState,
                                    activitiesState = activitiesState,
                                    onEditProfile = { showProfileSheet = true },
                                    onOpenFinder = {
                                        navController.navigate(ROUTE_FINDER) {
                                            popUpTo(rootRoute) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onAddClient = {
                                        editingClient = null
                                        prefillNiche = ""
                                        showClientSheet = true
                                    },
                                    onOpenClient = { clientId ->
                                        navController.navigate("client_detail/$clientId")
                                    },
                                    onOpenEngagement = { engagementId ->
                                        navController.navigate("engagement_chat/$engagementId")
                                    },
                                    onLaunchOutreach = { client -> outreachClient = client },
                                    onSignOut = {
                                        signOut(credentialManager, scope)
                                    }
                                )
                            }
                            composable(ROUTE_CLIENTS) {
                                ClientsScreen(
                                    clientsState = clientsState,
                                    onOpenClient = { clientId ->
                                        navController.navigate("client_detail/$clientId")
                                    },
                                    onLaunchOutreach = { client -> outreachClient = client }
                                )
                            }
                            composable(ROUTE_CLIENT_PORTAL) {
                                ClientPortalHomeScreen(
                                    profile = profile,
                                    engagementsState = engagementsState,
                                    onEditProfile = { showProfileSheet = true },
                                    onOpenFindPros = {
                                        navController.navigate(ROUTE_FIND_PROS) {
                                            popUpTo(rootRoute) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenResearch = {
                                        researchViewModel.setResearchRole(AccountType.CLIENT)
                                        navController.navigate(ROUTE_FINDER) {
                                            popUpTo(rootRoute) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenEngagement = { engagementId ->
                                        navController.navigate("engagement_chat/$engagementId")
                                    },
                                    onSignOut = {
                                        signOut(credentialManager, scope)
                                    }
                                )
                            }
                            composable(ROUTE_FIND_PROS) {
                                ClientFindProsScreen(
                                    profile = profile,
                                    workspacesState = workspacesState,
                                    prefilledBrief = prefilledProjectBrief,
                                    onConnectByCode = { code, clientName, company, title, value, notes ->
                                        viewModel.connectByWorkspaceCodeAndCreateEngagement(
                                            workspaceCode = code,
                                            clientName = clientName,
                                            clientCompany = company,
                                            projectTitle = title,
                                            dealValue = value,
                                            notes = notes,
                                            onCreated = { newId ->
                                                prefilledProjectBrief = ""
                                                navController.navigate("engagement_chat/$newId")
                                            }
                                        )
                                    },
                                    onCreateEngagement = { workspace, clientName, company, title, value, notes ->
                                        viewModel.createEngagement(
                                            workspace = workspace,
                                            clientName = clientName,
                                            clientCompany = company,
                                            projectTitle = title,
                                            dealValue = value,
                                            notes = notes,
                                            onCreated = { newId ->
                                                prefilledProjectBrief = ""
                                                navController.navigate("engagement_chat/$newId")
                                            }
                                        )
                                    }
                                )
                            }
                            composable(ROUTE_FINDER) {
                                FinderScreen(
                                    isSignedIn = true,
                                    profileState = profileState,
                                    selectedRole = selectedResearchRole,
                                    initialService = serviceDraft,
                                    initialMarket = marketDraft,
                                    initialClientNeed = clientNeedDraft,
                                    initialClientCity = clientCityDraft,
                                    discoveryState = discoveryState,
                                    clientScopeState = clientScopeState,
                                    onRoleSelected = { researchViewModel.setResearchRole(it) },
                                    onInputsChanged = { service, market ->
                                        researchViewModel.updateDraftInputs(service, market)
                                    },
                                    onClientInputsChanged = { need, city ->
                                        researchViewModel.updateClientDraftInputs(need, city)
                                    },
                                    onDiscover = { service, market, budget ->
                                        researchViewModel.generateClientDiscovery(service, market, budget)
                                    },
                                    onDiscoverClientScope = { need, city, budget ->
                                        researchViewModel.generateClientScope(need, city, budget)
                                    },
                                    onCaptureLead = { niche ->
                                        editingClient = null
                                        prefillNiche = niche
                                        showClientSheet = true
                                    },
                                    onSaveScriptAsSequence = { script, targetNiche ->
                                        viewModel.saveScriptAsSequence(script, targetNiche)
                                    },
                                    onStartProjectWithBrief = { brief ->
                                        prefilledProjectBrief = brief
                                        if (activeRole == AccountType.CLIENT) {
                                            navController.navigate(ROUTE_FIND_PROS) {
                                                popUpTo(rootRoute) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        } else {
                                            showProfileSheet = true
                                        }
                                    }
                                )
                            }
                            composable(ROUTE_SEQUENCES) {
                                SequencesScreen(
                                    profileState = profileState,
                                    sequencesState = sequencesState,
                                    clientsState = clientsState,
                                    sequenceAiState = sequenceAiState,
                                    onGenerateAiSequence = { service, niche, channel, steps ->
                                        viewModel.generateAiSequence(service, niche, channel, steps)
                                    },
                                    onResetAiSequence = { viewModel.resetAiSequenceState() },
                                    onCreateSequence = { title, channel, niche, steps ->
                                        viewModel.createSequence(title, channel, niche, steps)
                                    },
                                    onToggleActive = { seq -> viewModel.toggleSequenceActive(seq) },
                                    onDeleteSequence = { seqId -> viewModel.deleteSequence(seqId) }
                                )
                            }
                            composable(
                                route = ROUTE_CLIENT_DETAIL,
                                arguments = listOf(navArgument("clientId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val clientId = backStackEntry.arguments?.getString("clientId").orEmpty()
                                val client = clients.firstOrNull { it.id == clientId }
                                ClientDetailScreen(
                                    client = client,
                                    sequences = sequences,
                                    activities = activities,
                                    onBack = { navController.popBackStack() },
                                    onEditClient = { target ->
                                        editingClient = target
                                        prefillNiche = ""
                                        showClientSheet = true
                                    },
                                    onDeleteClient = { target ->
                                        viewModel.deleteClient(target.id) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onStageChange = { target, stage ->
                                        viewModel.updateClientStage(target, stage)
                                    },
                                    onEnrollSequence = { target, seq ->
                                        viewModel.enrollClientInSequence(target, seq)
                                    },
                                    onLaunchOutreach = { target -> outreachClient = target },
                                    onLogActivity = { target, type, summary ->
                                        viewModel.logActivity(target, type, summary)
                                    }
                                )
                            }
                            composable(
                                route = ROUTE_ENGAGEMENT_CHAT,
                                arguments = listOf(navArgument("engagementId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val engagementId = backStackEntry.arguments?.getString("engagementId").orEmpty()
                                val engagement = engagements.firstOrNull { it.id == engagementId }
                                val messagesFlow = remember(engagementId) {
                                    viewModel.observeMessagesFor(engagementId)
                                }
                                val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
                                EngagementChatScreen(
                                    engagement = engagement,
                                    currentUserId = currentUserId,
                                    activeRole = activeRole,
                                    messagesState = messagesState,
                                    onBack = { navController.popBackStack() },
                                    onOwnerUpdateTerms = { stage, dealValue, title, notes ->
                                        if (engagement != null) {
                                            viewModel.updateEngagementByOwner(engagement, stage, dealValue, title, notes)
                                        }
                                    },
                                    onClientAcceptProposal = {
                                        if (engagement != null) {
                                            viewModel.acceptProposalByClient(engagement)
                                        }
                                    },
                                    onClientUpdateBrief = { title, notes ->
                                        if (engagement != null) {
                                            viewModel.updateEngagementBriefByClient(engagement, title, notes)
                                        }
                                    },
                                    onSendMessage = { senderRole, body ->
                                        if (engagement != null) {
                                            val senderName = profile?.businessName?.takeIf { it.isNotBlank() }
                                                ?: if (senderRole == AccountType.OWNER) engagement.ownerBusinessName else engagement.clientName
                                            viewModel.sendEngagementMessage(
                                                engagement = engagement,
                                                senderName = senderName,
                                                senderRole = senderRole,
                                                body = body
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
