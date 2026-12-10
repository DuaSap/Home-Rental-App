package com.example.fyp.app

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.fyp.data.AuthRepo
import com.example.fyp.data.UserProfile
import com.example.fyp.data.UserRepo
import com.example.fyp.data.currentUid
import com.example.fyp.feature.auth.ForgotScreen
import com.example.fyp.feature.auth.LoginScreen
import com.example.fyp.feature.auth.RoleScreen
import com.example.fyp.feature.auth.SignUpScreen
import com.example.fyp.feature.auth.SplashScreen
import com.example.fyp.feature.auth.WelcomeScreen
import com.example.fyp.feature.common.AccountScreen
import com.example.fyp.feature.common.ChatScreen
import com.example.fyp.feature.common.TextSizeScreen
import com.example.fyp.feature.owner.AddRoomScreen
import com.example.fyp.feature.owner.AnnounceScreen
import com.example.fyp.feature.owner.ConfirmPaymentScreen
import com.example.fyp.feature.owner.CreateBillScreen
import com.example.fyp.feature.owner.EditBillScreen
import com.example.fyp.feature.owner.FormDetailScreen
import com.example.fyp.feature.owner.FormsScreen
import com.example.fyp.feature.owner.IssueDetailScreen
import com.example.fyp.feature.owner.IssuesScreen
import com.example.fyp.feature.owner.MeterScreen
import com.example.fyp.feature.owner.MeterWalkScreen
import com.example.fyp.feature.owner.OwnerMain
import com.example.fyp.feature.owner.OwnerNotificationsScreen
import com.example.fyp.feature.owner.PickRoomScreen
import com.example.fyp.feature.owner.PricesScreen
import com.example.fyp.feature.owner.RemindScreen
import com.example.fyp.feature.owner.RequestsScreen
import com.example.fyp.feature.owner.RevenueScreen
import com.example.fyp.feature.owner.RoomBillsScreen
import com.example.fyp.feature.owner.RoomCreatedScreen
import com.example.fyp.feature.owner.RoomDetailScreen
import com.example.fyp.feature.tenant.JoinScreen
import com.example.fyp.feature.tenant.MetersScreen
import com.example.fyp.feature.tenant.PaidReportedScreen
import com.example.fyp.feature.tenant.ReportIssueScreen
import com.example.fyp.feature.tenant.ResidenceFormScreen
import com.example.fyp.feature.tenant.TenantBillScreen
import com.example.fyp.feature.tenant.TenantIssuesScreen
import com.example.fyp.feature.tenant.TenantMain
import com.example.fyp.feature.tenant.TenantNotificationsScreen
import com.example.fyp.feature.tenant.WaitingScreen
import com.example.fyp.ui.components.OfflineStrip
import com.example.fyp.ui.theme.SunColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

val LocalNav = staticCompositionLocalOf<NavHostController> { error("No nav") }
val LocalSettings = staticCompositionLocalOf<Settings> { error("No settings") }
val LocalOnline = staticCompositionLocalOf { true }

/** True in Compose previews and in the debug sample launch: no Firebase, data from [LocalSample]. */
@Composable
fun isSampleMode() = LocalSample.current != null || androidx.compose.ui.platform.LocalInspectionMode.current

/** Collects a Flow created once per [key]. In sample mode the flow is never created: [initial] stays. */
@Composable
fun <T> rememberFlow(key: Any?, initial: T, factory: () -> Flow<T>): State<T> =
    if (isSampleMode()) remember(key) { androidx.compose.runtime.mutableStateOf(initial) }
    else remember(key) { factory() }.collectAsState(initial)

/** Value from the sample data when there is one (previews), else null. */
@Composable
fun <T> sample(pick: SampleData.() -> T?): T? = LocalSample.current?.pick()

/** Live profile of the signed-in user (null while loading or signed out). */
@Composable
fun rememberMe(): State<UserProfile?> {
    LocalSample.current?.let { s -> return remember(s) { androidx.compose.runtime.mutableStateOf(s.me) } }
    val uid = currentUid
    return rememberFlow(uid, null) { if (uid == null) flowOf(null) else UserRepo.observe(uid) }
}

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val FORGOT = "forgot"
    const val ROLE = "role"

    const val T_JOIN = "t/join"
    const val T_WAITING = "t/waiting"
    const val T_MAIN = "t/main"
    const val T_METERS = "t/meters"
    fun tBill(id: String) = "t/bill/$id"
    fun tPaid(id: String) = "t/paid/$id"
    const val T_FORM = "t/form"
    const val T_REPORT = "t/report"
    const val T_ISSUES = "t/issues"
    const val T_NOTIFY = "t/notify"

    const val O_MAIN = "o/main"
    const val O_ADD_ROOM = "o/addroom"
    fun oRoomCreated(id: String) = "o/roomcreated/$id"
    fun oRoom(id: String) = "o/room/$id"
    const val O_REQUESTS = "o/requests"
    fun oMeter(roomId: String) = "o/meter?room=$roomId"
    const val O_METER_WALK = "o/meterwalk"
    fun oPickRoom(month: String) = "o/pickroom/$month"
    fun oCreateBill(roomId: String, month: String) = "o/createbill/$roomId/$month"
    fun oConfirm(billId: String) = "o/confirm/$billId"
    fun oRoomBills(roomId: String) = "o/roombills/$roomId"
    fun oRoomHistory(roomId: String) = "o/roomhistory/$roomId"
    fun oEditBill(billId: String) = "o/editbill/$billId"
    const val O_REVENUE = "o/revenue"
    const val O_NOTIFY = "o/notify"
    const val O_ISSUES = "o/issues"
    fun oIssue(id: String) = "o/issue/$id"
    const val O_FORMS = "o/forms"
    fun oForm(id: String) = "o/form/$id"
    const val O_ANNOUNCE = "o/announce"
    fun oRemind(month: String) = "o/remind/$month"
    const val O_PRICES = "o/prices"

    fun chat(roomId: String) = "chat/$roomId"
    const val ACCOUNT = "account"
    const val TEXT_SIZE = "textsize"
}

/** Replaces the whole back stack with [route] (after login, logout, role change). */
fun NavHostController.resetTo(route: String) {
    navigate(route) { popUpTo(0) { inclusive = true }; launchSingleTop = true }
}

fun NavHostController.signOut() {
    AuthRepo.signOut()
    resetTo(Routes.WELCOME)
}

@Composable
fun SunlitApp(settings: Settings, sampleData: SampleData? = null, startRoute: String = Routes.SPLASH) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val online by remember { context.networkStatus() }.collectAsState(true)

    CompositionLocalProvider(
        LocalNav provides nav, LocalSettings provides settings, LocalOnline provides online, LocalSample provides sampleData,
    ) {
        Column(Modifier.fillMaxSize().background(SunColors.bgCanvas)) {
            OfflineStrip(!online)
            // When the offline strip is showing it already covers the status bar.
            Box(Modifier.weight(1f).then(if (!online) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier)) {
                NavHost(
                    navController = nav,
                    startDestination = startRoute,
                    enterTransition = { slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(260)) },
                    exitTransition = { fadeOut(tween(180)) },
                    popEnterTransition = { fadeIn(tween(220)) },
                    popExitTransition = { slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(220)) },
                ) {
                    composable(Routes.SPLASH) { SplashScreen() }
                    composable(Routes.WELCOME) { WelcomeScreen() }
                    composable(Routes.LOGIN) { LoginScreen() }
                    composable(Routes.SIGNUP) { SignUpScreen() }
                    composable(Routes.FORGOT) { ForgotScreen() }
                    composable(Routes.ROLE) { RoleScreen() }

                    composable(Routes.T_JOIN) { JoinScreen() }
                    composable(Routes.T_WAITING) { WaitingScreen() }
                    composable(Routes.T_MAIN) { TenantMain() }
                    composable(Routes.T_METERS) { MetersScreen() }
                    composable("t/bill/{id}") { TenantBillScreen(it.arg("id")) }
                    composable("t/paid/{id}") { PaidReportedScreen(it.arg("id")) }
                    composable(Routes.T_FORM) { ResidenceFormScreen() }
                    composable(Routes.T_REPORT) { ReportIssueScreen() }
                    composable(Routes.T_ISSUES) { TenantIssuesScreen() }
                    composable(Routes.T_NOTIFY) { TenantNotificationsScreen() }

                    composable(Routes.O_MAIN) { OwnerMain() }
                    composable(Routes.O_ADD_ROOM) { AddRoomScreen() }
                    composable("o/roomcreated/{id}") { RoomCreatedScreen(it.arg("id")) }
                    composable("o/room/{id}") { RoomDetailScreen(it.arg("id")) }
                    composable(Routes.O_REQUESTS) { RequestsScreen() }
                    composable(
                        "o/meter?room={room}",
                        arguments = listOf(navArgument("room") { type = NavType.StringType; defaultValue = "" })
                    ) { MeterScreen(it.arg("room")) }
                    composable(Routes.O_METER_WALK) { MeterWalkScreen() }
                    composable("o/pickroom/{month}") { PickRoomScreen(it.arg("month")) }
                    composable("o/createbill/{room}/{month}") { CreateBillScreen(it.arg("room"), it.arg("month")) }
                    composable("o/confirm/{id}") { ConfirmPaymentScreen(it.arg("id")) }
                    composable("o/roombills/{id}") { RoomBillsScreen(it.arg("id")) }
                    composable("o/roomhistory/{id}") { com.example.fyp.feature.owner.TenantHistoryScreen(it.arg("id")) }
                    composable("o/editbill/{id}") { EditBillScreen(it.arg("id")) }
                    composable(Routes.O_REVENUE) { RevenueScreen() }
                    composable(Routes.O_NOTIFY) { OwnerNotificationsScreen() }
                    composable(Routes.O_ISSUES) { IssuesScreen() }
                    composable("o/issue/{id}") { IssueDetailScreen(it.arg("id")) }
                    composable(Routes.O_FORMS) { FormsScreen() }
                    composable("o/form/{id}") { FormDetailScreen(it.arg("id")) }
                    composable(Routes.O_ANNOUNCE) { AnnounceScreen() }
                    composable("o/remind/{month}") { RemindScreen(it.arg("month")) }
                    composable(Routes.O_PRICES) { PricesScreen() }

                    composable("chat/{room}") { ChatScreen(it.arg("room")) }
                    composable(Routes.ACCOUNT) { AccountScreen() }
                    composable(Routes.TEXT_SIZE) { TextSizeScreen() }
                }
            }
        }
    }
}

private fun androidx.navigation.NavBackStackEntry.arg(name: String): String = arguments?.getString(name).orEmpty()
