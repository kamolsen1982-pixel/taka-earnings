package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AdminConfig
import com.example.data.local.SessionStore
import com.example.data.local.TakaDatabase
import com.example.data.local.WithdrawalMethod
import com.example.data.repository.RepoResult
import com.example.data.repository.TakaRepository
import com.example.data.security.PasswordHasher
import com.example.util.Formatters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TakaCoreTest {
    private lateinit var db: TakaDatabase
    private lateinit var sessionStore: SessionStore
    private lateinit var repo: TakaRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TakaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sessionStore = SessionStore(context)
        sessionStore.clearPendingReferralCode()
        repo = TakaRepository(db, sessionStore)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun passwordHasher_roundTrip_works() {
        val hash = PasswordHasher.hash("StrongPass123!")
        assertTrue(PasswordHasher.verify("StrongPass123!", hash))
        assertFalse(PasswordHasher.verify("WrongPass123!", hash))
    }

    @Test
    fun taskUrlValidation_preservesQueryParamsAndBlocksUnsafeSchemes() {
        val exactUrl = "https://partner.example.com/offer?ref=TAKA99&sub_id=AbC123&utm_source=app#top"
        assertTrue(Formatters.isSafeWebUrl(exactUrl))
        assertEquals(exactUrl, Formatters.normalizeTaskUrl("  $exactUrl  "))
        assertTrue(Formatters.isSafeWebUrl("http://example.com/path?a=1"))

        assertFalse(Formatters.isSafeWebUrl("javascript:alert(1)"))
        assertFalse(Formatters.isSafeWebUrl("file:///etc/passwd"))
        assertFalse(Formatters.isSafeWebUrl("data:text/html,<script>alert(1)</script>"))
        assertFalse(Formatters.isSafeWebUrl("intent://scan/#Intent;end"))
        assertFalse(Formatters.isSafeWebUrl("not-a-url"))
        assertFalse(Formatters.isSafeWebUrl("https://example.com/has space"))
    }

    @Test
    fun referralDeepLinkParser_supportsAppLinksAndCustomScheme() {
        assertEquals(
            "TAKA7K3P9Q",
            Formatters.extractReferralCodeFromUrl("https://takaearnings.app/ref/taka7k3p9q")
        )
        assertEquals(
            "AB12CD34",
            Formatters.extractReferralCodeFromUrl("https://www.takaearnings.app/referral?code=ab12cd34")
        )
        assertEquals(
            "REF2026X",
            Formatters.extractReferralCodeFromUrl("https://takaearnings.app/referral?ref=ref2026x&src=wa")
        )
        assertEquals(
            "MYCODE88",
            Formatters.extractReferralCodeFromUrl("takaearnings://ref/mycode88")
        )
        assertEquals(
            "OPEN9999",
            Formatters.extractReferralCodeFromUrl("takaearnings://open?code=open9999")
        )
        assertEquals(
            "GHREF777",
            Formatters.extractReferralCodeFromUrl(
                "https://kamolsen1982-pixel.github.io/taka-earnings/referral/?code=ghref777"
            )
        )
        assertEquals(
            "GHPATH88",
            Formatters.extractReferralCodeFromUrl(
                "https://kamolsen1982-pixel.github.io/taka-earnings/ref/ghpath88"
            )
        )
        assertEquals(
            "https://kamolsen1982-pixel.github.io/taka-earnings/referral/?code=TAKA9999",
            Formatters.buildReferralLink("taka9999")
        )
        assertNull(Formatters.extractReferralCodeFromUrl("https://kamolsen1982-pixel.github.io/other-repo/?code=TAKA1234"))
        assertNull(Formatters.extractReferralCodeFromUrl("https://evil.example.com/ref/TAKA1234"))
        assertNull(Formatters.extractReferralCodeFromUrl("https://takaearnings.app/ref/ab"))
        assertNull(Formatters.extractReferralCodeFromUrl("https://takaearnings.app/ref/bad<script>"))
    }

    @Test
    fun fullEarningReferralWithdrawalAndAdminFlow_works() = runTest {
        // 1. Authorized admin claim locks out unauthorized email
        val badAdmin = repo.claimFirstAdmin("Fake", "other@gmail.com", "01700000001", "admin123", "admin123")
        assertTrue(badAdmin is RepoResult.Error)

        val adminRes = repo.claimFirstAdmin(
            "Owner Admin",
            AdminConfig.AUTHORIZED_ADMIN_EMAIL,
            "01700000001",
            "admin123",
            "admin123"
        )
        assertTrue(adminRes is RepoResult.Success)
        val admin = (adminRes as RepoResult.Success).data

        // 2. Second admin claim blocked
        val secondAdmin = repo.claimFirstAdmin(
            "Owner2",
            AdminConfig.AUTHORIZED_ADMIN_EMAIL,
            "01700000002",
            "admin123",
            "admin123"
        )
        assertTrue(secondAdmin is RepoResult.Error)

        // 3. Admin login by Gmail works
        val adminLogin = repo.loginUser(AdminConfig.AUTHORIZED_ADMIN_EMAIL, "admin123", requireAdmin = true)
        assertTrue(adminLogin is RepoResult.Success)

        // 4. Register referrer & prevent duplicate mobile
        val u1Res = repo.registerUser("Referrer One", "01811111111", "pass123", "pass123", "")
        assertTrue(u1Res is RepoResult.Success)
        val u1 = (u1Res as RepoResult.Success).data
        val dupRes = repo.registerUser("Dup User", "01811111111", "pass123", "pass123", "")
        assertTrue(dupRes is RepoResult.Error)

        // 5. Persist pending referral code across logout/restart, then register referred user
        repo.savePendingReferralCode(u1.referralCode)
        repo.logout()
        assertEquals(u1.referralCode, repo.getPendingReferralCode())

        val u2Res = repo.registerUser("Friend Two", "01922222222", "pass123", "pass123", repo.getPendingReferralCode()!!)
        assertTrue(u2Res is RepoResult.Success)
        val u2 = (u2Res as RepoResult.Success).data
        assertEquals(u1.id, u2.referredByUserId)
        assertNull(repo.getPendingReferralCode()) // Cleared after successful registration

        // 6. Task URL validation & exact preservation
        val unsafeTask = repo.saveTask(
            admin.id, null, "Bad URL Task", "Desc text", "Do step", "Daily", "10", "Proof", true, "javascript:alert(1)"
        )
        assertTrue(unsafeTask is RepoResult.Error)

        val exactOfferUrl = "https://offer.example.com/join?ref=SpecialCase99&utm_campaign=taka"
        assertTrue(
            repo.saveTask(
                admin.id, null, "Big Task", "Test desc", "Do step", "Daily", "70", "Proof", true, exactOfferUrl
            ) is RepoResult.Success
        )
        val task = repo.activeTasksFlow.first().first()
        assertEquals(exactOfferUrl, task.taskUrl)

        assertTrue(repo.submitTaskProof(u2.id, task.id, "done-proof-123") is RepoResult.Success)
        val sub = repo.allSubmissionsFlow.first().first()
        assertTrue(repo.reviewSubmission(admin.id, sub.id, true, "OK") is RepoResult.Success)

        val u2After = repo.observeUser(u2.id).first()!!
        val u1After = repo.observeUser(u1.id).first()!!
        assertEquals(7000L, u2After.balancePaisa)
        assertEquals(500L, u1After.balancePaisa)

        // 7. Duplicate daily bonus prevented
        assertTrue(repo.claimDailyBonus(u2.id) is RepoResult.Success)
        assertTrue(repo.claimDailyBonus(u2.id) is RepoResult.Error)

        // 8. Withdrawal below min rejected, valid Nagad withdrawal held & refunded on reject
        assertTrue(repo.requestWithdrawal(u2.id, WithdrawalMethod.NAGAD, "01922222222", "50") is RepoResult.Error)
        val wdRes = repo.requestWithdrawal(u2.id, WithdrawalMethod.NAGAD, "01922222222", "70")
        assertTrue(wdRes is RepoResult.Success)
        assertEquals(200L, repo.observeUser(u2.id).first()!!.balancePaisa) // ৳72 - ৳70 held = ৳2
        val wdId = (wdRes as RepoResult.Success).data
        assertTrue(repo.reviewWithdrawal(admin.id, wdId, false, "Wrong number") is RepoResult.Success)
        assertEquals(7200L, repo.observeUser(u2.id).first()!!.balancePaisa) // Refunded!

        // 9. Admin notification CRUD & authorization checks
        assertTrue(repo.publishNotification(u1.id, "Hack attempt", true) is RepoResult.Error)
        val noticeRes = repo.publishNotification(admin.id, "Welcome to TAKA Earnings!", true)
        assertTrue(noticeRes is RepoResult.Success)
        val noticeId = (noticeRes as RepoResult.Success).data
        assertEquals(1, repo.activeNotificationsFlow.first().size)

        // Edit notification
        assertTrue(repo.updateNotification(admin.id, noticeId, "Bonus event live today!", true) is RepoResult.Success)
        assertEquals("Bonus event live today!", repo.activeNotificationsFlow.first().first().message)

        // Toggle OFF hides from active flow, stays saved in all flow
        assertTrue(repo.toggleNotificationActive(u2.id, noticeId, false) is RepoResult.Error)
        assertTrue(repo.toggleNotificationActive(admin.id, noticeId, false) is RepoResult.Success)
        assertTrue(repo.activeNotificationsFlow.first().isEmpty())
        assertEquals(1, repo.allNotificationsFlow.first().size)

        // Delete notification
        assertTrue(repo.deleteNotification(u1.id, noticeId) is RepoResult.Error)
        assertTrue(repo.deleteNotification(admin.id, noticeId) is RepoResult.Success)
        assertTrue(repo.allNotificationsFlow.first().isEmpty())
    }
}
