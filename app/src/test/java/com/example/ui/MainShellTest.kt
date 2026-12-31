package com.example.ui

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.core.AppModule
import com.example.ui.theme.XsoftCmmsTheme
import com.example.util.ConnectivityMonitor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.android.gms.tasks.Task
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class MainShellTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        val mockDb = mockk<FirebaseFirestore>(relaxed = true)
        val mockAuth = mockk<FirebaseAuth>(relaxed = true)
        val usersCol = mockk<CollectionReference>(relaxed = true)
        val userDoc = mockk<DocumentReference>(relaxed = true)
        val subCol = mockk<CollectionReference>(relaxed = true)
        val query = mockk<Query>(relaxed = true)
        val emptySnap = mockk<QuerySnapshot>(relaxed = true)
        val reg = mockk<ListenerRegistration>(relaxed = true)
        val monitor = mockk<ConnectivityMonitor>(relaxed = true)

        every { emptySnap.isEmpty } returns true
        every { emptySnap.toObjects(any<Class<Any>>(), any()) } returns emptyList()
        every { mockAuth.currentUser } returns null
        every { mockDb.collection("users") } returns usersCol
        every { usersCol.document(any()) } returns userDoc
        every { userDoc.collection(any()) } returns subCol
        every { subCol.limit(1) } returns query
        every { query.get() } returns mockk<Task<QuerySnapshot>>(relaxed = true)
        every { subCol.addSnapshotListener(any<MetadataChanges>(), any<EventListener<QuerySnapshot>>()) } answers {
            secondArg<EventListener<QuerySnapshot>>().onEvent(emptySnap, null)
            reg
        }
        every { monitor.isCurrentlyOnline() } returns true
        every { monitor.observeOnlineStatus() } returns MutableStateFlow(true)

        mockkStatic(FirebaseFirestore::class)
        mockkStatic("com.google.firebase.auth.AuthKt")
        mockkObject(AppModule)
        every { FirebaseFirestore.getInstance(any<String>()) } returns mockDb
        every { Firebase.auth } returns mockAuth
        every { AppModule.provideConnectivityMonitor(any()) } returns monitor
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun mainShell_switchesTabsAndTogglesLanguage() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            XsoftCmmsTheme {
                MainShell(
                    currentUserId = "uid_shell_1",
                    userEmail = "tech@xsoft.vn",
                    userDisplayName = "Kỹ sư A",
                    initialDeepLink = Uri.parse("xsoft://app/workorders"),
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithTag("header_sync_status_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_dashboard").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("nav_tab_operations").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("nav_tab_equipment").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("nav_tab_reports").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("header_language_toggle").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("nav_tab_maintenance").assertIsDisplayed()
    }
}
