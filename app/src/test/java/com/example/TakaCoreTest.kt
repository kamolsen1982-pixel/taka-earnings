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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    private lateinit var repo: TakaRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TakaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TakaRepository(db, SessionStore(context))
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

        // 5. Register referred user with u1's code
        val u2Res = repo.registerUser("Friend Two", "01922222222", "pass123", "pass123", u1.referralCode)
        assertTrue(u2Res is RepoResult.Success)
        val u2 = (u2Res as RepoResult.Success).data

        // 6. Create task worth ৳70, submit proof, approve -> credits ৳70 to u2 AND ৳5 commission to u1 ONCE
        assertTrue(repo.saveTask(admin.id, null, "Big Task", "Test desc", "Do step", "Daily", "70", "Proof", true) is RepoResult.Success)
        val task = repo.activeTasksFlow.first().first()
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
    }
}
