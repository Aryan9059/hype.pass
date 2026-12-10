package com.pass.hype.data.backup

import android.content.ContentUris
import android.content.ContentValues
import android. content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import com.pass.hype.data.room.dao.CardDao
import com. pass.hype. data.room.dao.PasswordDao
import com.pass. hype.data. room.model.Card
import com.pass.hype.data.room. model.CardNetwork
import com.pass.hype.data.room.model. CardSubType
import com. pass.hype. data.room.model.CardType
import com.pass.hype.data.room.model. Passwords
import com. pass.hype. utils.CardUtils
import kotlinx.coroutines. Dispatchers
import kotlinx.coroutines.withContext
import java. io.File
import java.io.FileOutputStream
import java. text.SimpleDateFormat
import java.util. Locale

sealed class BackupResult {
    data class Success(val uri: Uri?, val message: String) : BackupResult()
    data class Error(val message: String) : BackupResult()
}

sealed class RestoreResult {
    data class Success(val passwordCount: Int, val cardCount: Int) : RestoreResult()
    /** The file is encrypted and the PIN given doesn't open it (e.g. made before a PIN change). */
    data object WrongPin : RestoreResult()
    data class Error(val message: String) : RestoreResult()
}

data class BackupOptions(
    val includePasswords: Boolean = true,
    val includeCards: Boolean = true,
    val encrypt: Boolean = true
)

/** A backup found on the device. A count is null when the file doesn't hold that kind, or is old. */
data class BackupFile(
    val uri: Uri,
    val name: String,
    val modifiedAt: Long,
    val sizeBytes: Long,
    val isEncrypted: Boolean,
    val passwordCount: Int?,
    val cardCount: Int?
)

class BackupRepository(
    private val passwordDao: PasswordDao,
    private val cardDao: CardDao,
    private val context: Context
) {
    private val json = Json {
        prettyPrint = true
        explicitNulls = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    companion object {
        private const val TAG = "BackupRepository"
        private const val CURRENT_BACKUP_VERSION = 2
        private const val FOLDER = "hype.pass"
        private const val FILE_PREFIX = "hypepass_backup_"
        private const val FILE_EXTENSION = ".hpb"
    }

    suspend fun passwordCount(): Int = withContext(Dispatchers.IO) { passwordDao.getAllPasswordsSync().size }

    suspend fun cardCount(): Int = withContext(Dispatchers.IO) { cardDao.getAllCardsSync().size }

    /** [pin] is only used when [BackupOptions.encrypt] is on. */
    suspend fun createBackup(options: BackupOptions, pin: String): BackupResult = withContext(Dispatchers.IO) {
        try {
            val passwords = if (options.includePasswords) passwordDao.getAllPasswordsSync() else emptyList()
            val cards = if (options.includeCards) cardDao.getAllCardsSync() else emptyList()

            val backupData = BackupData(
                version = CURRENT_BACKUP_VERSION,
                createdAt = System.currentTimeMillis(),
                passwords = passwords.map { it.toBackup() },
                cards = cards.map { it.toBackup() },
                includesPasswords = options.includePasswords,
                includesCards = options.includeCards
            )
            val jsonData = json.encodeToString(BackupData.serializer(), backupData)

            val content = if (options.encrypt) {
                EncryptionManager.encrypt(jsonData, pin)
                    ?: return@withContext BackupResult.Error("Failed to encrypt backup data")
            } else {
                jsonData
            }

            // The counts go in the name, so the list can show them without opening the file.
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis())
            val counts = buildString {
                if (options.includePasswords) append("_p${passwords.size}")
                if (options.includeCards) append("_c${cards.size}")
            }
            val fileName = "$FILE_PREFIX$timestamp$counts$FILE_EXTENSION"

            val uri = saveBackupFile(fileName, content)
                ?: return@withContext BackupResult.Error("Failed to save backup file")

            BackupResult.Success(uri = uri, message = "Backup saved to Documents/$FOLDER")
        } catch (e: Exception) {
            Log.e(TAG, "Backup failed", e)
            BackupResult.Error("Backup failed: ${e.message}")
        }
    }

    suspend fun restoreBackup(
        uri: Uri,
        pin: String,
        replaceExisting: Boolean = false
    ): RestoreResult = withContext(Dispatchers.IO) {
        try {
            val content = readBackupFile(uri)?.trim()
                ?: return@withContext RestoreResult.Error("Failed to read backup file")

            // A plain backup is JSON; an encrypted one is Base64, which never starts with '{'.
            val jsonData = if (content.startsWith("{")) {
                content
            } else {
                EncryptionManager.decrypt(content, pin)
                    ?.takeIf { it.startsWith("{") }
                    ?: return@withContext RestoreResult.WrongPin
            }

            val backup = when (val version = detectBackupVersion(jsonData)) {
                1 -> parseV1Backup(jsonData)
                2 -> parseV2Backup(jsonData)
                else -> return@withContext RestoreResult.Error("Unsupported backup version: $version")
            }

            // Replace only the kinds the backup holds, so a passwords-only file never wipes cards.
            if (replaceExisting) {
                if (backup.includesPasswords) passwordDao.deleteAllPasswords()
                if (backup.includesCards) cardDao.deleteAllCards()
            }

            backup.passwords.forEach { passwordDao.upsertPassword(it) }
            backup.cards.forEach { cardDao.upsertCard(it) }

            RestoreResult.Success(passwordCount = backup.passwords.size, cardCount = backup.cards.size)
        } catch (e: Exception) {
            Log.e(TAG, "Restore failed", e)
            RestoreResult.Error("Restore failed: ${e.message}")
        }
    }

    /**
     * The backups in Documents/hype.pass, newest first. Android only lists the files this install
     * made; others (e.g. after reinstalling) are restored through the file picker.
     */
    suspend fun listBackups(): List<BackupFile> = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) listWithMediaStore() else listFromExternalStorage()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to list backups", e)
            emptyList()
        }
    }

    suspend fun deleteBackup(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            if (uri.scheme == "file") {
                uri.path?.let { File(it).delete() } == true
            } else {
                context.contentResolver.delete(uri, null, null) > 0
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete backup", e)
            false
        }
    }

    private fun listWithMediaStore(): List<BackupFile> {
        val collection = MediaStore.Files.getContentUri("external")
        val columns = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.SIZE
        )
        val found = mutableListOf<BackupFile>()
        context.contentResolver.query(
            collection,
            columns,
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?",
            arrayOf("$FILE_PREFIX%"),
            "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val uri = ContentUris.withAppendedId(collection, cursor.getLong(0))
                val name = cursor.getString(1) ?: continue
                found += backupFile(uri, name, cursor.getLong(2) * 1000, cursor.getLong(3))
            }
        }
        return found
    }

    private fun listFromExternalStorage(): List<BackupFile> =
        legacyFolder().listFiles()
            .orEmpty()
            .filter { it.name.startsWith(FILE_PREFIX) }
            .sortedByDescending { it.lastModified() }
            .map { backupFile(Uri.fromFile(it), it.name, it.lastModified(), it.length()) }

    private fun backupFile(uri: Uri, name: String, modifiedAt: Long, size: Long) = BackupFile(
        uri = uri,
        name = name,
        modifiedAt = modifiedAt,
        sizeBytes = size,
        isEncrypted = isEncrypted(uri),
        passwordCount = Regex("_p(\\d+)").find(name)?.groupValues?.get(1)?.toIntOrNull(),
        cardCount = Regex("_c(\\d+)").find(name)?.groupValues?.get(1)?.toIntOrNull()
    )

    private fun isEncrypted(uri: Uri): Boolean = try {
        context.contentResolver.openInputStream(uri)?.use { it.read() != '{'.code } ?: true
    } catch (e: Exception) {
        true
    }

    private fun detectBackupVersion(jsonData: String): Int {
        return try {
            json.parseToJsonElement(jsonData).jsonObject["version"]?.jsonPrimitive?.int ?: 1
        } catch (e: Exception) {
            Log.e(TAG, "Failed to detect version, assuming v1", e)
            1
        }
    }

    private class ParsedBackup(
        val passwords: List<Passwords>,
        val cards: List<Card>,
        val includesPasswords: Boolean = true,
        val includesCards: Boolean = true
    )

    private fun parseV1Backup(jsonData: String): ParsedBackup {
        val data = json.decodeFromString(BackupDataV1.serializer(), jsonData)
        return ParsedBackup(data.passwords.map { it.toEntity() }, data.cards.map { it.toNewCardEntity() })
    }

    private fun parseV2Backup(jsonData: String): ParsedBackup {
        val data = json.decodeFromString(BackupData.serializer(), jsonData)
        return ParsedBackup(
            data.passwords.map { it.toEntity() },
            data.cards.map { it.toEntity() },
            data.includesPasswords,
            data.includesCards
        )
    }

    private fun saveBackupFile(fileName: String, data: String): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveWithMediaStore(fileName, data)
        } else {
            saveToExternalStorage(fileName, data)
        }
    }

    private fun saveWithMediaStore(fileName: String, data: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Documents/$FOLDER")
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)

        return uri?.also { fileUri ->
            resolver.openOutputStream(fileUri)?.use { stream ->
                stream.write(data.toByteArray(Charsets.UTF_8))
            }
        }
    }

    private fun legacyFolder() = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
        FOLDER
    )

    private fun saveToExternalStorage(fileName: String, data: String): Uri? {
        val directory = legacyFolder()
        if (!directory.exists()) {
            directory.mkdirs()
        }

        val file = File(directory, fileName)
        return try {
            FileOutputStream(file).use { stream ->
                stream.write(data.toByteArray(Charsets.UTF_8))
            }
            Uri.fromFile(file)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save file", e)
            null
        }
    }

    private fun readBackupFile(uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().readText()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read file", e)
            null
        }
    }

    // Password conversion extensions
    private fun Passwords.toBackup() = PasswordBackup(
        appName = appName,
        appIcon = appIcon,
        email = email,
        password = password,
        editTime = editTime,
        edited = edited,
        notes = notes
    )

    private fun PasswordBackup.toEntity() = Passwords(
        appName = appName,
        appIcon = appIcon,
        email = email,
        password = password,
        editTime = editTime,
        edited = edited,
        notes = notes
    )

    // New Card conversion extensions
    private fun Card.toBackup() = CardBackup(
        cardName = cardName,
        cardType = cardType. name,
        cardSubType = cardSubType. name,
        cardNumber = cardNumber,
        cardNumberMasked = cardNumberMasked,
        holderName = holderName,
        expiryDate = expiryDate,
        cvv = cvv,
        issuer = issuer,
        cardNetwork = cardNetwork?. name,
        issuingCountry = issuingCountry,
        dateOfBirth = dateOfBirth,
        gender = gender,
        address = address,
        fatherName = fatherName,
        issueDate = issueDate,
        validFrom = validFrom,
        validUntil = validUntil,
        authorityName = authorityName,
        notes = notes,
        tags = tags,
        category = category,
        isFavorite = isFavorite,
        isPinned = isPinned,
        isLocked = isLocked,
        customFields = customFields,
        baseColor = baseColor,
        frontImageUri = frontImageUri,
        backImageUri = backImageUri,
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastAccessedAt = lastAccessedAt,
        accessCount = accessCount
    )

    private fun CardBackup.toEntity() = Card(
        cardName = cardName,
        cardType = try { CardType.valueOf(cardType) } catch (e: Exception) { CardType. CUSTOM },
        cardSubType = try { CardSubType.valueOf(cardSubType) } catch (e: Exception) { CardSubType.CUSTOM },
        cardNumber = cardNumber,
        cardNumberMasked = cardNumberMasked,
        holderName = holderName,
        expiryDate = expiryDate,
        cvv = cvv,
        issuer = issuer,
        cardNetwork = cardNetwork?.let {
            try { CardNetwork.valueOf(it) } catch (e: Exception) { null }
        },
        issuingCountry = issuingCountry,
        dateOfBirth = dateOfBirth,
        gender = gender,
        address = address,
        fatherName = fatherName,
        issueDate = issueDate,
        validFrom = validFrom,
        validUntil = validUntil,
        authorityName = authorityName,
        notes = notes,
        tags = tags,
        category = category,
        isFavorite = isFavorite,
        isPinned = isPinned,
        isLocked = isLocked,
        customFields = customFields,
        baseColor = baseColor,
        frontImageUri = frontImageUri,
        backImageUri = backImageUri,
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastAccessedAt = lastAccessedAt,
        accessCount = accessCount
    )

    // Legacy card migration - convert old format to new format
    private fun LegacyCardBackup.toNewCardEntity(): Card {
        val detectedNetwork = CardUtils.detectCardNetwork(cardNumber)
        val detectedSubType = when {
            cardNumber.length == 16 && cardNumber.all { it.isDigit() } -> CardSubType.DEBIT_CARD
            else -> CardSubType. CUSTOM
        }

        return Card(
            cardName = cardHolder. take(20).ifBlank { "My Card" },
            cardType = CardType.FINANCIAL,
            cardSubType = detectedSubType,
            cardNumber = cardNumber,
            cardNumberMasked = CardUtils.maskCardNumber(cardNumber),
            holderName = cardHolder,
            expiryDate = expires,
            cvv = cvv,
            issuer = null,
            cardNetwork = detectedNetwork,
            issuingCountry = "India",
            notes = "Migrated from legacy backup",
            baseColor = baseColor,
            createdAt = System. currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
    }
}