package com.pass.hype

import android.app.Application
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db. SupportSQLiteDatabase
import com.pass.hype.data.trash.purgeExpiredTrash
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.pass. hype.data. room.database.CardDatabase
import com. pass.hype. data.room.database. PasswordDatabase

/** Adds the Trash column. Without a migration, a version bump would wipe the saved data. */
private fun addDeletedAt(from: Int, table: String) = object : Migration(from, from + 1) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE $table ADD COLUMN deletedAt INTEGER")
    }
}

class HypePass :  Application() {

    companion object {
        lateinit var passwordDatabase: PasswordDatabase
            private set
        lateinit var cardDatabase: CardDatabase
            private set
    }

    override fun onCreate() {
        super.onCreate()

        passwordDatabase = Room.databaseBuilder(
            applicationContext,
            PasswordDatabase::class.java,
            "Passwords"
        )
            .addMigrations(addDeletedAt(4, "Passwords"))
            .fallbackToDestructiveMigration(true)
            .build()

        cardDatabase = Room. databaseBuilder(
            applicationContext,
            CardDatabase::class. java,
            "Cards"
        )
            .addMigrations(addDeletedAt(2, "cards"))
            .fallbackToDestructiveMigration(true)
            .build()

        CoroutineScope(Dispatchers.IO).launch { runCatching { purgeExpiredTrash() } }
    }
}