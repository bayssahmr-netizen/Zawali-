package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutAdmin
import com.example.data.Car
import com.example.data.CarStatus
import com.example.data.ImportSource
import com.example.data.ImportedCarDraft
import com.example.data.SellRequest
import com.example.data.UiState
import com.example.data.ZawaliRepository
import com.example.ui.viewmodel.AdminViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalScreen(
    repository: ZawaliRepository,
    onBackToStore: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var isCheckingAdmin by remember(currentUser?.uid) { mutableStateOf(currentUser != null) }
    var isAuthorizedAdmin by remember(currentUser?.uid) { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    LaunchedEffect(currentUser?.uid, currentUser?.email, currentUser?.isEmailVerified) {
        val user = currentUser
        if (user == null) {
            isAuthorizedAdmin = false
            isCheckingAdmin = false
        } else {
            isCheckingAdmin = true
            isAuthorizedAdmin = repository.verifyAdminAccess(user)
            isCheckingAdmin = false
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("لوحة تحكم الإدارة", style = MaterialTheme.typography.titleLarge)
                    val email = currentUser?.email
                    if (isAuthorizedAdmin && !email.isNullOrBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBackToStore,
                    modifier = Modifier.testTag("admin_back_to_store_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "العودة للمتجر")
                }
            },
            actions = {
                if (currentUser != null) {
                    IconButton(
                        onClick = {
                            signOutAdmin(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = {
                                    onShowMessage("تم تسجيل الخروج من لوحة الإدارة")
                                }
                            )
                        },
                        modifier = Modifier.testTag("admin_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "تسجيل الخروج")
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        val user = currentUser
        when {
            user == null -> {
                AdminGoogleLoginGate(
                    credentialManager = credentialManager,
                    onShowMessage = onShowMessage
                )
            }

            isCheckingAdmin -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text("جاري التحقق من صلاحيات الإدارة...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            !isAuthorizedAdmin -> {
                AdminAccessDeniedCard(
                    email = user.email.orEmpty(),
                    onSignOut = {
                        signOutAdmin(credentialManager, scope)
                    },
                    onBackToStore = onBackToStore
                )
            }

            else -> {
                key(user.uid) {
                    val adminViewModel: AdminViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val dbId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                AdminViewModel(ZawaliRepository(db), user.uid)
                            }
                        }
                    )
                    AuthenticatedAdminDashboard(
                        adminViewModel = adminViewModel,
                        onShowMessage = onShowMessage
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminGoogleLoginGate(
    credentialManager: CredentialManager,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "بوابة محمية",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "بوابة إدارة ZAWALI AUTO",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "هذه اللوحة محمية ومخصصة لصاحب المتجر فقط. يرجى تسجيل الدخول بحساب Google المصرح له لإدارة السيارات، استيراد إعلانات Facebook، ومراجعة طلبات الزبائن.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (authError != null) {
                    Text(
                        text = authError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = {
                        isLoading = true
                        authError = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onShowMessage("تم تسجيل الدخول بنجاح")
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                authError = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_google_signin_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("تسجيل الدخول بحساب Google للإدارة", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAccessDeniedCard(
    email: String,
    onSignOut: () -> Unit,
    onBackToStore: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = "دخول غير مصرح",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "هذا الحساب غير مصرح له بالدخول للإدارة",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "الحساب المسجل ($email) لا يمتلك صلاحيات إدارة متجر ZAWALI AUTO. يمكنك تسجيل الخروج والدخول بحساب الإدارة الرسمي.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onSignOut,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("تبديل الحساب")
                    }
                    OutlinedButton(
                        onClick = onBackToStore,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("العودة للمتجر")
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAdminDashboard(
    adminViewModel: AdminViewModel,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val stats by adminViewModel.stats.collectAsStateWithLifecycle()
    val carsState by adminViewModel.allCarsState.collectAsStateWithLifecycle()
    val requestsState by adminViewModel.sellRequestsState.collectAsStateWithLifecycle()
    val inquiriesState by adminViewModel.inquiriesState.collectAsStateWithLifecycle()
    val settings by adminViewModel.storeSettings.collectAsStateWithLifecycle()
    val isBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by adminViewModel.feedbackMessage.collectAsStateWithLifecycle()

    val importDrafts by adminViewModel.importDrafts.collectAsStateWithLifecycle()
    val isImporting by adminViewModel.isImporting.collectAsStateWithLifecycle()
    val importNotice by adminViewModel.importNotice.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            onShowMessage(msg)
            adminViewModel.clearFeedback()
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingCar by remember { mutableStateOf<Car?>(null) }
    var isCreatingCar by remember { mutableStateOf(false) }
    var approvingRequest by remember { mutableStateOf<SellRequest?>(null) }
    var previewingDraft by remember { mutableStateOf<ImportedCarDraft?>(null) }

    val existingCars = (carsState as? UiState.Success)?.data.orEmpty()

    val tabTitles = listOf(
        "الإحصائيات",
        "السيارات (${stats.totalCars})",
        "استيراد Facebook${if (importDrafts.isNotEmpty()) " (${importDrafts.size})" else ""}",
        "طلبات العرض (${stats.pendingReviewCount})",
        "الاستفسارات (${stats.newInquiries})",
        "إعدادات المتجر"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            tabTitles.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("admin_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> AdminOverviewTab(
                stats = stats,
                settings = settings,
                onJumpToTab = { selectedTab = it }
            )

            1 -> AdminCarsTab(
                carsState = carsState,
                onAddCarClick = { isCreatingCar = true },
                onImportFacebookClick = { selectedTab = 2 },
                onEditCarClick = { editingCar = it },
                onConvertDemoToReal = { demoCar ->
                    editingCar = demoCar.copy(
                        demoListing = false,
                        availabilityConfirmed = true,
                        published = true
                    )
                },
                onUpdateStatus = { id, st -> adminViewModel.updateCarStatus(id, st) },
                onConfirmAvailability = { id, confirmed, pub, st ->
                    adminViewModel.confirmCarAvailability(id, confirmed, pub, st)
                },
                onTogglePublished = { id, pub -> adminViewModel.toggleCarPublished(id, pub) },
                onDeleteCar = { id -> adminViewModel.deleteCar(id) },
                onDeleteAllDemoCars = { adminViewModel.deleteAllDemoCars() },
                onRestoreDemoCars = { adminViewModel.restoreDemoCars() },
                onShowMessage = onShowMessage
            )

            2 -> AdminFacebookImportTab(
                existingCars = existingCars,
                drafts = importDrafts,
                isImporting = isImporting,
                isBusy = isBusy,
                importNotice = importNotice,
                settings = settings,
                onDismissNotice = { adminViewModel.clearImportNotice() },
                onImportMetaGraph = { pageId, token -> adminViewModel.importFromMetaGraph(pageId, token) },
                onParseFacebookPost = { text, url, date, photos ->
                    adminViewModel.parseAndStageFacebookPost(text, url, date, photos)
                },
                onImportSpreadsheet = { uri -> adminViewModel.importSpreadsheetUri(context, uri) },
                onAttachPhotosToDraft = { draftId, photos -> adminViewModel.attachPhotosToDraft(draftId, photos) },
                onPreviewAndEditDraft = { draft -> previewingDraft = draft },
                onRemoveDraft = { id -> adminViewModel.removeImportDraft(id) },
                onClearDrafts = { adminViewModel.clearImportDrafts() },
                onSaveAllAsHidden = { adminViewModel.saveAllNonDuplicateDraftsAsHidden() },
                onOpenManualEditor = { isCreatingCar = true },
                onShowMessage = onShowMessage
            )

            3 -> AdminSellRequestsTab(
                requestsState = requestsState,
                onApproveClick = { approvingRequest = it },
                onRejectClick = { req -> adminViewModel.rejectSellRequest(req.id) },
                onDeleteRequest = { id -> adminViewModel.deleteSellRequest(id) },
                onShowMessage = onShowMessage
            )

            4 -> AdminInquiriesTab(
                inquiriesState = inquiriesState,
                onUpdateStatus = { id, st -> adminViewModel.updateInquiryStatus(id, st) },
                onShowMessage = onShowMessage
            )

            5 -> AdminSettingsTab(
                settings = settings,
                isBusy = isBusy,
                onSaveSettings = { adminViewModel.saveStoreSettings(it) }
            )
        }
    }

    if (isCreatingCar) {
        AdminCarEditorDialog(
            title = "إضافة سيارة جديدة",
            submitLabel = "حفظ السيارة",
            initialCar = Car(
                status = CarStatus.AVAILABLE.key,
                published = true,
                availabilityConfirmed = true,
                importSource = ImportSource.MANUAL.key
            ),
            isBusy = isBusy,
            onDismiss = { isCreatingCar = false },
            onSave = { newCar ->
                adminViewModel.saveCar(newCar, isEdit = false) {
                    isCreatingCar = false
                }
            }
        )
    }

    val carForEdit = editingCar
    if (carForEdit != null) {
        AdminCarEditorDialog(
            title = "تعديل بيانات السيارة",
            submitLabel = "حفظ التعديلات",
            initialCar = carForEdit,
            isBusy = isBusy,
            onDismiss = { editingCar = null },
            onSave = { updated ->
                adminViewModel.saveCar(updated, isEdit = true) {
                    editingCar = null
                }
            }
        )
    }

    val draftToPreview = previewingDraft
    if (draftToPreview != null) {
        AdminCarEditorDialog(
            title = "معاينة وتأكيد إعلان Facebook",
            submitLabel = "حفظ الإعلان المستورد",
            initialCar = draftToPreview.toCar(published = false, availabilityConfirmed = false),
            isBusy = isBusy,
            onDismiss = { previewingDraft = null },
            onSave = { finalCar ->
                adminViewModel.saveSingleDraft(
                    draftId = draftToPreview.draftId,
                    editedCar = finalCar
                ) {
                    previewingDraft = null
                }
            }
        )
    }

    val reqToApprove = approvingRequest
    if (reqToApprove != null) {
        AdminCarEditorDialog(
            title = "مراجعة ونشر طلب: ${reqToApprove.fullTitle}",
            submitLabel = "تأكيد القبول والنشر في المتجر",
            initialCar = Car(
                brand = reqToApprove.brand,
                model = reqToApprove.model,
                year = reqToApprove.year,
                priceDzd = reqToApprove.askingPriceDzd,
                mileageKm = reqToApprove.mileageKm,
                fuelType = reqToApprove.fuelType,
                transmission = reqToApprove.transmission,
                condition = reqToApprove.condition,
                status = CarStatus.AVAILABLE.key,
                published = true,
                availabilityConfirmed = true,
                demoListing = false,
                importSource = ImportSource.SELL_REQUEST.key,
                description = reqToApprove.description,
                photos = reqToApprove.photos,
                sourceRequestId = reqToApprove.id
            ),
            isBusy = isBusy,
            onDismiss = { approvingRequest = null },
            onSave = { finalCar ->
                adminViewModel.approveSellRequestAndPublish(
                    requestId = reqToApprove.id,
                    carToPublish = finalCar
                ) {
                    approvingRequest = null
                }
            }
        )
    }
}
