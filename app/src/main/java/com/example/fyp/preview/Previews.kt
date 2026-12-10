package com.example.fyp.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.rememberNavController
import com.example.fyp.app.LocalNav
import com.example.fyp.app.LocalSample
import com.example.fyp.app.LocalSettings
import com.example.fyp.app.SampleData
import com.example.fyp.app.Settings
import com.example.fyp.data.YearMonth
import com.example.fyp.feature.auth.ForgotScreen
import com.example.fyp.feature.auth.LoginScreen
import com.example.fyp.feature.auth.NoConnection
import com.example.fyp.feature.auth.RoleScreen
import com.example.fyp.feature.auth.SignUpScreen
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
import com.example.fyp.ui.components.BrandMark
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunlitTheme
import com.example.fyp.ui.theme.TextScale

/*
 * Every screen of the app with made-up data (app/SampleData.kt), for Android Studio's
 * Compose preview: open this file and pick "Split" or "Design" at the top right.
 * Nothing here talks to Firebase. Long screens show their top part; use
 * "Start Interactive Mode" on a preview to scroll it.
 */

/** Phone-sized preview frame, grouped by role in the preview pane. */
@Preview(widthDp = 393, heightDp = 852, showBackground = true, backgroundColor = 0xFFF7F5F0)
annotation class PhonePreview

@Composable
private fun Sample(owner: Boolean = false, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val data = remember(owner) { SampleData(asOwner = owner) }
    SunlitTheme(textScale = TextScale.Large) {
        CompositionLocalProvider(
            LocalNav provides rememberNavController(),
            LocalSettings provides Settings.get(context),
            LocalSample provides data,
        ) { content() }
    }
}

private val month = YearMonth.now().key

// ================================================================== Đăng nhập (chung)

@PhonePreview @Composable private fun A00_Splash() = Sample {
    Box(Modifier.fillMaxSize().background(SunColors.bgCanvas), contentAlignment = Alignment.Center) { BrandMark(large = true) }
}
@PhonePreview @Composable private fun A01_Welcome() = Sample { WelcomeScreen() }
@PhonePreview @Composable private fun A02_Login() = Sample { LoginScreen() }
@PhonePreview @Composable private fun A03_SignUp() = Sample { SignUpScreen() }
@PhonePreview @Composable private fun A04_Forgot() = Sample { ForgotScreen() }
@PhonePreview @Composable private fun A05_Role() = Sample { RoleScreen() }
@PhonePreview @Composable private fun A06_NoConnection() = Sample { NoConnection(onRetry = {}, onCached = {}) }

// ================================================================== Người thuê

@PhonePreview @Composable private fun T06_Join() = Sample { JoinScreen() }
@PhonePreview @Composable private fun T07_Waiting() = Sample { WaitingScreen() }
@PhonePreview @Composable private fun T09_Home() = Sample { TenantMain(startTab = 0) }
@PhonePreview @Composable private fun T10_Meters() = Sample { MetersScreen() }
@PhonePreview @Composable private fun T11_Bills() = Sample { TenantMain(startTab = 1) }
@PhonePreview @Composable private fun T12_Bill() = Sample { TenantBillScreen(SampleData.OPEN_BILL) }
@PhonePreview @Composable private fun T13_PaidReported() = Sample { PaidReportedScreen(SampleData.OPEN_BILL) }
@PhonePreview @Composable private fun T14_ResidenceForm() = Sample { ResidenceFormScreen() }
@PhonePreview @Composable private fun T15_ReportIssue() = Sample { ReportIssueScreen() }
@PhonePreview @Composable private fun T16_Issues() = Sample { TenantIssuesScreen() }
@PhonePreview @Composable private fun T17_Chat() = Sample { ChatScreen(SampleData.ROOM) }
@PhonePreview @Composable private fun T19_Notifications() = Sample { TenantNotificationsScreen() }
@PhonePreview @Composable private fun T20_Profile() = Sample { TenantMain(startTab = 2) }
@PhonePreview @Composable private fun T21_Account() = Sample { AccountScreen() }
@PhonePreview @Composable private fun T27_TextSize() = Sample { TextSizeScreen() }

// ================================================================== Chủ trọ

@PhonePreview @Composable private fun O06_Rooms() = Sample(owner = true) { OwnerMain(startTab = 0) }
@PhonePreview @Composable private fun O07_RoomDetail() = Sample(owner = true) { RoomDetailScreen(SampleData.ROOM) }
@PhonePreview @Composable private fun O08_AddRoom() = Sample(owner = true) { AddRoomScreen() }
@PhonePreview @Composable private fun O09_RoomCreated() = Sample(owner = true) { RoomCreatedScreen("r202") }
@PhonePreview @Composable private fun O11_Billing() = Sample(owner = true) { OwnerMain(startTab = 1) }
@PhonePreview @Composable private fun O12_Requests() = Sample(owner = true) { RequestsScreen() }
@PhonePreview @Composable private fun O13_Meter() = Sample(owner = true) { MeterScreen("r102") }
@PhonePreview @Composable private fun O14_PickRoom() = Sample(owner = true) { PickRoomScreen(month) }
@PhonePreview @Composable private fun O14_CreateBill() = Sample(owner = true) { CreateBillScreen("r101", month) }
@PhonePreview @Composable private fun O15_ConfirmPayment() = Sample(owner = true) { ConfirmPaymentScreen(SampleData.REPORTED_BILL) }
@PhonePreview @Composable private fun O16_Issues() = Sample(owner = true) { IssuesScreen() }
@PhonePreview @Composable private fun O17_IssueDetail() = Sample(owner = true) { IssueDetailScreen("i1") }
@PhonePreview @Composable private fun O18_Forms() = Sample(owner = true) { FormsScreen() }
@PhonePreview @Composable private fun O18_FormDetail() = Sample(owner = true) { FormDetailScreen("t1") }
@PhonePreview @Composable private fun O19_Chats() = Sample(owner = true) { OwnerMain(startTab = 2) }
@PhonePreview @Composable private fun O20_Chat() = Sample(owner = true) { ChatScreen(SampleData.ROOM) }
@PhonePreview @Composable private fun O21_Profile() = Sample(owner = true) { OwnerMain(startTab = 3) }
@PhonePreview @Composable private fun O22_Notifications() = Sample(owner = true) { OwnerNotificationsScreen() }
@PhonePreview @Composable private fun O25_Announce() = Sample(owner = true) { AnnounceScreen() }
@PhonePreview @Composable private fun O26_Remind() = Sample(owner = true) { RemindScreen(YearMonth.now().prev().key) }
@PhonePreview @Composable private fun O27_MeterWalk() = Sample(owner = true) { MeterWalkScreen() }
@PhonePreview @Composable private fun O28_Revenue() = Sample(owner = true) { RevenueScreen() }
@PhonePreview @Composable private fun O29_RoomBills() = Sample(owner = true) { RoomBillsScreen(SampleData.ROOM) }
@PhonePreview @Composable private fun O30_EditBill() = Sample(owner = true) { EditBillScreen(SampleData.OPEN_BILL) }
@PhonePreview @Composable private fun O_Prices() = Sample(owner = true) { PricesScreen() }
