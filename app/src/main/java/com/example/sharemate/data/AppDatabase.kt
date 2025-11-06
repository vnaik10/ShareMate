package com.example.sharemate.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.sharemate.data.dao.ExpenseDao
import com.example.sharemate.data.dao.MemberDao
import com.example.sharemate.data.dao.SpaceDao

import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceEntity


@Database(
    entities = [SpaceEntity::class, MemberEntity::class, ExpenseEntity::class],
    version = 3,  // ✅ INCREMENT to 3
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun spaceDao(): SpaceDao
    abstract fun memberDao(): MemberDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // ✅ MIGRATION 1 to 2 (existing)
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

        // ✅ MIGRATION 2 to 3 (NEW - Add currency fields)
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add currency columns to spaces table
                db.execSQL(
                    "ALTER TABLE spaces ADD COLUMN currencyCode TEXT NOT NULL DEFAULT 'INR'"
                )
                db.execSQL(
                    "ALTER TABLE spaces ADD COLUMN currencySymbol TEXT NOT NULL DEFAULT '₹'"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "expense_tracker_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
