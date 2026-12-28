package com.example.focusdesk.data

import androidx.room.*
import com.example.focusdesk.data.model.TagProfile
import com.example.focusdesk.data.model.FocusSession
import com.example.focusdesk.data.dao.TagProfileDAO
import com.example.focusdesk.data.dao.FocusSessionDAO
import android.content.Context
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase


@Database(entities = [TagProfile::class, FocusSession::class], version = 5, exportSchema = false)
@TypeConverters(Converters::class)
abstract class FocusDeskDatabase : RoomDatabase() {
    abstract fun tagProfileDao(): TagProfileDAO
    abstract fun focusSessionDao(): FocusSessionDAO

    companion object {
        @Volatile
        private var INSTANCE: FocusDeskDatabase? = null


        private val MIGRATION_2_3 = object: Migration(2, 3){
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE focus_sessions ADD COLUMN cycleNumber INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_focus_sessions_tagUid ON focus_sessions(tagUid)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_focus_sessions_startTimeMillis ON focus_sessions(startTimeMillis)")
            }
        }

        private val MIGRATION_3_4 = object: Migration(3, 4){
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tag_profiles ADD COLUMN vibrationMode TEXT NOT NULL DEFAULT 'ALWAYS'")
                db.execSQL("ALTER TABLE tag_profiles ADD COLUMN vibrationPattern TEXT NOT NULL DEFAULT 'STANDARD'")
                db.execSQL("ALTER TABLE tag_profiles ADD COLUMN breakWarningSeconds INTEGER NOT NULL DEFAULT 10")
                db.execSQL("ALTER TABLE tag_profiles ADD COLUMN enableNotifications INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE tag_profiles ADD COLUMN overtimePenaltyEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_4_5 = object: Migration(4, 5){
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tag_profiles ADD COLUMN iconKey TEXT NOT NULL DEFAULT 'biurko'")
                db.execSQL("ALTER TABLE tag_profiles ADD COLUMN accentColorHex TEXT NOT NULL DEFAULT '#38BDF8'")
            }
        }

        fun getDatabase(context: Context): FocusDeskDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FocusDeskDatabase::class.java,
                    "focus_desk_database"
                )
                    .fallbackToDestructiveMigration(false)
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                INSTANCE = instance
                return instance
            }
        }
    }
}