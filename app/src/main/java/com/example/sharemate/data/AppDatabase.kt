package com.example.sharemate.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.sharemate.data.dao.ExpenseDao
import com.example.sharemate.data.dao.MemberDao
import com.example.sharemate.data.dao.PaymentTransactionDao
import com.example.sharemate.data.dao.SpaceDao

import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.entity.PaymentTransactionEntity



@Database(
    entities = [
        SpaceEntity::class,
        MemberEntity::class,
        ExpenseEntity::class,
        PaymentTransactionEntity::class  // ONLY this one, remove PaidSettlementEntity
    ],
    version = 5,  // INCREMENT to 5 since we're changing the schema
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun spaceDao(): SpaceDao
    abstract fun memberDao(): MemberDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun paymentTransactionDao(): PaymentTransactionDao  // NEW

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Existing migrations
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Create spaces table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `spaces` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `numberOfPeople` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                """)

                // Create temporary table for members with new schema
                db.execSQL("""
                    CREATE TABLE `members_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `spaceId` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`spaceId`) REFERENCES `spaces`(`id`) ON DELETE CASCADE
                    )
                """)

                // Create default space for existing members
                db.execSQL("""
                    INSERT INTO spaces (name, numberOfPeople, createdAt)
                    VALUES ('Default Space', 0, ${System.currentTimeMillis()})
                """)

                // Copy existing members to new table with default spaceId = 1
                db.execSQL("""
                    INSERT INTO members_new (id, name, spaceId, createdAt)
                    SELECT id, name, 1, createdAt FROM members
                """)

                // Drop old members table
                db.execSQL("DROP TABLE members")

                // Rename new table to members
                db.execSQL("ALTER TABLE members_new RENAME TO members")

                // Create index
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_members_spaceId` ON `members` (`spaceId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add currency columns to spaces table
                db.execSQL("ALTER TABLE spaces ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'INR'")
                db.execSQL("ALTER TABLE spaces ADD COLUMN currencySymbol TEXT NOT NULL DEFAULT '₹'")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Create OLD paid_settlements table (this was your previous implementation)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `paid_settlements` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `spaceId` INTEGER NOT NULL,
                        `fromMemberId` INTEGER NOT NULL,
                        `toMemberId` INTEGER NOT NULL,
                        `amount` REAL NOT NULL,
                        `paidAt` INTEGER NOT NULL
                    )
                """)

                db.execSQL("CREATE INDEX IF NOT EXISTS `index_paid_settlements_spaceId` ON `paid_settlements` (`spaceId`)")
            }
        }

        // NEW MIGRATION: Replace paid_settlements with payment_transactions
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Drop old paid_settlements table
                db.execSQL("DROP TABLE IF EXISTS `paid_settlements`")

                // Create new payment_transactions table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `payment_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `spaceId` INTEGER NOT NULL,
                        `fromMemberId` INTEGER NOT NULL,
                        `toMemberId` INTEGER NOT NULL,
                        `amount` REAL NOT NULL,
                        `note` TEXT NOT NULL,
                        `paidAt` INTEGER NOT NULL,
                        FOREIGN KEY(`spaceId`) REFERENCES `spaces`(`id`) ON DELETE CASCADE,
                        FOREIGN KEY(`fromMemberId`) REFERENCES `members`(`id`) ON DELETE CASCADE,
                        FOREIGN KEY(`toMemberId`) REFERENCES `members`(`id`) ON DELETE CASCADE
                    )
                """)

                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_transactions_spaceId` ON `payment_transactions` (`spaceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_transactions_fromMemberId` ON `payment_transactions` (`fromMemberId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_transactions_toMemberId` ON `payment_transactions` (`toMemberId`)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "expense_tracker_database"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5
                    )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
