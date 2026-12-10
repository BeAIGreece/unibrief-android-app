package eu.unibrief.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookmarkEntity::class,
        FollowedFeedEntity::class,
        CachedArticleEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun followedFeedDao(): FollowedFeedDao
    abstract fun cachedArticleDao(): CachedArticleDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * v1 (bookmarks only) -> v2 (followed feeds + cached articles).
         * Existing bookmarks are preserved; the new tables start empty.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `followed_feeds` (" +
                        "`rssUrl` TEXT NOT NULL, " +
                        "`universityName` TEXT NOT NULL, " +
                        "`departmentName` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`nameEn` TEXT, " +
                        "`type` TEXT NOT NULL, " +
                        "`followedAt` INTEGER NOT NULL, " +
                        "`lastFetchedAt` INTEGER NOT NULL, " +
                        "`lastFetchError` TEXT, " +
                        "PRIMARY KEY(`rssUrl`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `cached_articles` (" +
                        "`link` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`pubDate` INTEGER NOT NULL, " +
                        "`formattedDate` TEXT NOT NULL, " +
                        "`imageUrl` TEXT, " +
                        "`feedTitle` TEXT, " +
                        "`rssUrl` TEXT NOT NULL, " +
                        "`universityName` TEXT, " +
                        "`departmentName` TEXT, " +
                        "`departmentNameEn` TEXT, " +
                        "`isRead` INTEGER NOT NULL, " +
                        "`firstSeenAt` INTEGER NOT NULL, " +
                        "`lastSeenAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`link`))"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "unibrief_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
