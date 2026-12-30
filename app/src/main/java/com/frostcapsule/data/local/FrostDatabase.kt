package com.frostcapsule.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.frostcapsule.data.model.AllowedAppEntity
import com.frostcapsule.data.model.DailyAggregateEntity
import com.frostcapsule.data.model.ListeningSessionEntity

@Database(
    entities = [
        ListeningSessionEntity::class,
        DailyAggregateEntity::class,
        AllowedAppEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(FrostConverters::class)
abstract class FrostDatabase : RoomDatabase() {
    abstract fun listeningSessionDao(): ListeningSessionDao
    abstract fun dailyAggregateDao(): DailyAggregateDao
    abstract fun allowedAppDao(): AllowedAppDao

    companion object {
        private const val DB_NAME = "frost_capsule.db"

        /**
         * Reference migration scaffold for future v1 -> v2 schema additions (e.g. cloud sync queue).
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE listening_sessions ADD COLUMN syncRetryCount INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        @Volatile
        private var instance: FrostDatabase? = null

        fun getInstance(context: Context): FrostDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FrostDatabase::class.java,
                    DB_NAME
                ).build().also { instance = it }
            }
    }
}
