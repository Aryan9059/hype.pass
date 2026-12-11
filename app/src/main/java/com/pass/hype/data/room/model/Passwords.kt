package com.pass.hype.data.room.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Passwords")
data class Passwords(
    @PrimaryKey(autoGenerate = true)
    val passwordId: Int = 0,
    val appName: String,
    val appIcon: String,
    var email: String,
    var password: String,
    val editTime: String,
    val edited: Boolean,
    var notes: String,
    /** When it was moved to Trash; null while it's in use. */
    val deletedAt: Long? = null
)

private const val APP_LINK_PREFIX = "pkg:"

/** The installed app this password was saved for, or null for websites and other entries. */
val Passwords.linkedPackage: String?
    get() = if (appIcon.startsWith(APP_LINK_PREFIX)) appIcon.removePrefix(APP_LINK_PREFIX) else null

/** The value to store in [Passwords.appIcon] to link an entry to an installed app. */
fun appLink(packageName: String): String = APP_LINK_PREFIX + packageName
