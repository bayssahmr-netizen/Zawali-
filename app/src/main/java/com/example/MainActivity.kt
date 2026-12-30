package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.InquiryType
import com.example.data.ZawaliRepository
import com.example.ui.components.ExternalActions
import com.example.ui.components.ZawaliTopHeader
import com.example.ui.screens.AboutAndContactScreen
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.CarDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SellCarScreen
import com.example.ui.screens.ShowroomScreen
import com.example.ui.theme.ZawaliAutoTheme
import com.example.ui.viewmodel.ShowroomViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_SHOWROOM = "showroom"
const val ROUTE_SELL_CAR = "sell_car"
const val ROUTE_ABOUT_CONTACT = "about_contact"
const val ROUTE_CAR_DETAIL = "car_detail/{carId}?inquire={inquire}"
const val ROUTE_ADMIN = "admin_portal"

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val MAIN_TABS = listOf(
    NavTabItem(ROUTE_HOME, "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavTabItem(ROUTE_SHOWROOM, "السيارات", Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar, "nav_showroom"),
    NavTabItem(ROUTE_SELL_CAR, "بع سيارتك", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "nav_sell"),
    NavTabItem(ROUTE_ABOUT_CONTACT, "تواصل معنا", Icons.Filled.Info, Icons.Outlined.Info, "nav_contact")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZawaliAutoTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ZawaliAutoApp()
                }
            }
        }
    }
}

@Composable
fun ZawaliAutoApp() {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val repository = remember(context.applicationContext) {
        ZawaliRepository(
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        )
    }

    val showroomViewModel: ShowroomViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                ShowroomViewModel(ZawaliRepository(FirebaseFirestore.getInstance(dbId)))
            }
        }
    )

    val carsState by showroomViewModel.publishedCarsState.collectAsStateWithLifecycle()
    val filteredCars by showroomViewModel.filteredCars.collectAsStateWithLifecycle()
    val filterDraft by showroomViewModel.filterState.collectAsStateWithLifecycle()
    val appliedFilter by showroomViewModel.appliedFilter.collectAsStateWithLifecycle()
    val sortOption by showroomViewModel.sortOption.collectAsStateWithLifecycle()
    val settings by showroomViewModel.storeSettings.collectAsStateWithLifecycle()
    val isSubmitting by showroomViewModel.isSubmitting.collectAsStateWithLifecycle()
    val feedbackMessage by showroomViewModel.feedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            showroomViewModel.clearFeedback()
        }
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isMainTabRoute = currentRoute in MAIN_TABS.map { it.route }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (isMainTabRoute) {
                    ZawaliTopHeader(
                        settings = settings,
                        onWhatsAppClick = {
                            ExternalActions.openWhatsApp(
                                context = context,
                                rawNumber = settings.whatsappNumber.ifBlank { settings.phoneNumber },
                                message = "السلام عليكم فريق ZAWALI AUTO، أود الاستفسار عن السيارات المتوفرة.",
                                onUnavailable = showMessage
                            )
                        },
                        onAdminClick = { navController.navigate(ROUTE_ADMIN) },
                        modifier = Modifier.statusBarsPadding()
                    )
                }
            },
            bottomBar = {
                if (isMainTabRoute && !useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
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
                if (isMainTabRoute && useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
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

                Column(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                carsState = carsState,
                                filteredCars = filteredCars,
                                filterDraft = filterDraft,
                                appliedFilter = appliedFilter,
                                settings = settings,
                                onUpdateFilter = showroomViewModel::updateFilterDraft,
                                onApplySearch = showroomViewModel::applySearchFilters,
                                onResetFilters = showroomViewModel::resetFilters,
                                onExploreCarsClick = { navigateToTab(ROUTE_SHOWROOM) },
                                onSellCarClick = { navigateToTab(ROUTE_SELL_CAR) },
                                onCarClick = { car -> navController.navigate("car_detail/${car.id}?inquire=false") },
                                onInquireClick = { car -> navController.navigate("car_detail/${car.id}?inquire=true") }
                            )
                        }

                        composable(ROUTE_SHOWROOM) {
                            ShowroomScreen(
                                carsState = carsState,
                                filteredCars = filteredCars,
                                filterDraft = filterDraft,
                                appliedFilter = appliedFilter,
                                sortOption = sortOption,
                                onUpdateFilter = showroomViewModel::updateFilterDraft,
                                onStatusFilterChange = showroomViewModel::setQuickStatusFilter,
                                onApplySearch = showroomViewModel::applySearchFilters,
                                onResetFilters = showroomViewModel::resetFilters,
                                onSortChange = showroomViewModel::updateSortOption,
                                onSellCarClick = { navigateToTab(ROUTE_SELL_CAR) },
                                onCarClick = { car -> navController.navigate("car_detail/${car.id}?inquire=false") },
                                onInquireClick = { car -> navController.navigate("car_detail/${car.id}?inquire=true") }
                            )
                        }

                        composable(ROUTE_SELL_CAR) {
                            SellCarScreen(
                                isSubmitting = isSubmitting,
                                onSubmitSellRequest = { phone, brand, model, year, price, km, fuel, trans, cond, desc, photos, terms, onDone ->
                                    showroomViewModel.submitSellRequest(
                                        ownerPhone = phone,
                                        brand = brand,
                                        model = model,
                                        year = year,
                                        askingPriceDzd = price,
                                        mileageKm = km,
                                        fuelType = fuel,
                                        transmission = trans,
                                        condition = cond,
                                        description = desc,
                                        photos = photos,
                                        acceptedTerms = terms,
                                        onSuccess = onDone
                                    )
                                },
                                onBrowseCarsClick = { navigateToTab(ROUTE_SHOWROOM) }
                            )
                        }

                        composable(ROUTE_ABOUT_CONTACT) {
                            AboutAndContactScreen(
                                settings = settings,
                                isSubmitting = isSubmitting,
                                onShowMessage = showMessage,
                                onOpenAdmin = { navController.navigate(ROUTE_ADMIN) },
                                onSubmitContactInquiry = { name, phone, msg, onDone ->
                                    showroomViewModel.submitInquiry(
                                        customerName = name,
                                        customerPhone = phone,
                                        inquiryType = InquiryType.GENERAL,
                                        message = msg,
                                        onSuccess = onDone
                                    )
                                }
                            )
                        }

                        composable(
                            route = ROUTE_CAR_DETAIL,
                            arguments = listOf(
                                navArgument("carId") { type = NavType.StringType },
                                navArgument("inquire") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                }
                            )
                        ) { entry ->
                            val carId = entry.arguments?.getString("carId").orEmpty()
                            val openInquire = entry.arguments?.getBoolean("inquire") ?: false
                            val car = showroomViewModel.getCarById(carId)
                            CarDetailScreen(
                                car = car,
                                settings = settings,
                                isSubmitting = isSubmitting,
                                openViewingInitially = openInquire,
                                onBack = { navController.popBackStack() },
                                onShowMessage = showMessage,
                                onSubmitViewingRequest = { name, phone, prefDate, msg, onDone ->
                                    showroomViewModel.submitInquiry(
                                        customerName = name,
                                        customerPhone = phone,
                                        inquiryType = InquiryType.VIEWING,
                                        message = msg,
                                        carId = car?.id,
                                        carTitle = car?.let { "${it.fullTitle} (${it.year})" },
                                        preferredDate = prefDate,
                                        onSuccess = onDone
                                    )
                                }
                            )
                        }

                        composable(ROUTE_ADMIN) {
                            AdminPortalScreen(
                                repository = repository,
                                onBackToStore = { navController.popBackStack() },
                                onShowMessage = showMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
