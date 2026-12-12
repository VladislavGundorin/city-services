package ru.course.cityservices.storage

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [RequestEntity::class, NotificationEntity::class],
    version = 2,
    exportSchema = false,
)
@TypeConverters(InstantConverter::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun requestDao(): RequestDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS requests_new (localId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, userId INTEGER NOT NULL, clientId TEXT, serverId INTEGER, serviceId INTEGER NOT NULL, status TEXT NOT NULL, syncState TEXT NOT NULL, comment TEXT NOT NULL, address TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("INSERT INTO requests_new (userId, clientId, serverId, serviceId, status, syncState, comment, address, createdAt) SELECT userId, NULL, CASE WHEN id >= 1000000000000 THEN NULL ELSE id END, serviceId, status, CASE WHEN id >= 1000000000000 THEN 'FAILED' ELSE 'SYNCED' END, comment, address, createdAt FROM requests")
                db.execSQL("DROP TABLE requests")
                db.execSQL("ALTER TABLE requests_new RENAME TO requests")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_requests_userId_clientId ON requests (userId, clientId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_requests_userId_serverId ON requests (userId, serverId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS notifications (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, userId INTEGER NOT NULL, requestLocalId INTEGER NOT NULL, fromStatus TEXT NOT NULL, toStatus TEXT NOT NULL, createdAt INTEGER NOT NULL, isRead INTEGER NOT NULL)")
            }
        }
    }
}
