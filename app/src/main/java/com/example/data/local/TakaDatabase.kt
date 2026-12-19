package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        SessionEntity::class,
        TaskEntity::class,
        TaskSubmissionEntity::class,
        CreditedTaskRewardEntity::class,
        ReferralPayoutEntity::class,
        DailyBonusClaimEntity::class,
        WithdrawalRequestEntity::class,
        TransactionEntity::class,
        AppSettingsEntity::class,
        AdminNotificationEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class TakaDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun sessionDao(): SessionDao
    abstract fun taskDao(): TaskDao
    abstract fun taskSubmissionDao(): TaskSubmissionDao
    abstract fun rewardLedgerDao(): RewardLedgerDao
    abstract fun dailyBonusDao(): DailyBonusDao
    abstract fun withdrawalDao(): WithdrawalDao
    abstract fun transactionDao(): TransactionDao
    abstract fun settingsDao(): SettingsDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: TakaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN email TEXT")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_users_email ON users(email)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN taskUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS admin_notifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        message TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_notifications_isActive ON admin_notifications(isActive)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_admin_notifications_updatedAt ON admin_notifications(updatedAt)")
            }
        }

        fun getInstance(context: Context): TakaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TakaDatabase::class.java,
                    "taka_earnings.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
            }
        }
    }
}
