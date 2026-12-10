package com.pass.hype.autofill

import android.app.assist.AssistStructure
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.edit
import com.pass.hype.autofill.builder.InlineSuggestionFactory
import com.pass.hype.autofill.builder.ResponseBuilder
import com.pass.hype.autofill.model.ParsedStructure
import com.pass.hype.autofill.parser.StructureParser
import com.pass.hype.autofill.repository.AutofillRepository
import com.pass.hype.components.InstalledApps
import com.pass.hype.data.room.model.Passwords
import com.pass.hype.data.room.model.appLink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.O)
class HypeAutofillService : AutofillService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: AutofillRepository
    private lateinit var responseBuilder: ResponseBuilder
    private lateinit var prefs: SharedPreferences

    override fun onCreate() {
        super.onCreate()
        repository = AutofillRepository(applicationContext)
        responseBuilder = ResponseBuilder(applicationContext)
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {
        val structure = request.fillContexts.lastOrNull()?.structure
        if (structure == null) {
            callback.onSuccess(null)
            return
        }

        val parsedStructure = StructureParser(structure).parse()
        if (!parsedStructure.hasValidFields || parsedStructure.packageName == packageName) {
            callback.onSuccess(null)
            return
        }

        // Android 11+: the keyboard can show suggestions as chips in its strip.
        val inline = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            request.inlineSuggestionsRequest?.let { InlineSuggestionFactory(applicationContext, it) }
        } else null

        val job = serviceScope.launch {
            try {
                val isAuthenticated = isUserAuthenticated()
                val passwords = if (isAuthenticated) repository.getAllPasswords() else emptyList()

                // Which app is asking, by the name the user knows it by.
                val appLabel = InstalledApps.find(applicationContext, parsedStructure.packageName)?.name

                val response = responseBuilder.buildResponse(
                    parsedStructure = parsedStructure,
                    passwords = passwords,
                    isAuthenticated = isAuthenticated,
                    inline = inline,
                    appLabel = appLabel,
                )
                if (!cancellationSignal.isCanceled) callback.onSuccess(response)
            } catch (e: Exception) {
                Log.e(TAG, "Error building fill response", e)
                if (!cancellationSignal.isCanceled) callback.onSuccess(null)
            }
        }
        // The user moved on (e.g. left the screen): stop, and don't answer a dead request.
        cancellationSignal.setOnCancelListener { job.cancel() }
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        val structure = request.fillContexts.lastOrNull()?.structure
        if (structure == null) {
            callback.onSuccess()
            return
        }

        val parsedStructure = StructureParser(structure).parse()
        if (!parsedStructure.hasValidFields) {
            callback.onSuccess()
            return
        }

        var username: String? = null
        var email: String? = null
        var password: String? = null

        for (i in 0 until structure.windowNodeCount) {
            structure.getWindowNodeAt(i).rootViewNode?.let { node ->
                extractValues(node, parsedStructure) { field, value ->
                    when (field) {
                        FIELD_USERNAME -> username = value
                        FIELD_EMAIL -> email = value
                        FIELD_PASSWORD -> password = value
                    }
                }
            }
        }

        val login = email ?: username
        val secret = password
        if (login.isNullOrEmpty() || secret.isNullOrEmpty()) {
            callback.onSuccess()
            return
        }

        serviceScope.launch {
            try {
                // A website's password belongs to the site, not to the browser showing it.
                val app = if (parsedStructure.webDomain == null) {
                    InstalledApps.find(applicationContext, parsedStructure.packageName)
                } else null

                saveOrUpdate(
                    appName = app?.name ?: appNameFor(parsedStructure),
                    link = app?.let { appLink(it.packageName) }.orEmpty(),
                    login = login,
                    secret = secret,
                    source = parsedStructure.identifier,
                )
                callback.onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "Error saving password", e)
                callback.onFailure("Failed to save password")
            }
        }
    }

    /**
     * Same app and login already saved: update its password instead of adding a
     * duplicate (or do nothing if it is unchanged).
     */
    private suspend fun saveOrUpdate(
        appName: String,
        link: String,
        login: String,
        secret: String,
        source: String,
    ) {
        val now = System.currentTimeMillis().toString()
        val existing = repository.getAllPasswords().firstOrNull {
            it.email == login &&
                    ((link.isNotEmpty() && it.appIcon == link) || it.appName.equals(appName, ignoreCase = true))
        }
        when {
            existing == null -> repository.savePassword(
                Passwords(
                    appName = appName,
                    appIcon = link,
                    email = login,
                    password = secret,
                    editTime = now,
                    edited = false,
                    notes = "Saved via Autofill from $source"
                )
            )
            existing.password != secret -> repository.savePassword(
                existing.copy(password = secret, editTime = now, edited = true)
            )
        }
    }

    /**
     * "github.com" → "Github"; "com.instagram.android" → "Instagram" (the last package
     * segment that isn't a generic word, so not "Android").
     */
    private fun appNameFor(parsed: ParsedStructure): String {
        val raw = parsed.webDomain?.substringBefore(".")
            ?: parsed.packageName.split('.').lastOrNull { it.isNotEmpty() && it !in GENERIC_PACKAGE_PARTS }
            ?: parsed.packageName.substringAfterLast(".")
        return raw.replaceFirstChar { it.uppercase() }
    }

    private fun extractValues(
        node: AssistStructure.ViewNode,
        parsedStructure: ParsedStructure,
        onValueFound: (String, String) -> Unit
    ) {
        val autofillId = node.autofillId
        val value = node.autofillValue?.takeIf { it.isText }?.textValue?.toString()

        if (autofillId != null && !value.isNullOrEmpty()) {
            when (autofillId) {
                parsedStructure.usernameField?.autofillId -> onValueFound(FIELD_USERNAME, value)
                parsedStructure.emailField?.autofillId -> onValueFound(FIELD_EMAIL, value)
                parsedStructure.passwordField?.autofillId -> onValueFound(FIELD_PASSWORD, value)
            }
        }

        for (i in 0 until node.childCount) {
            extractValues(node.getChildAt(i), parsedStructure, onValueFound)
        }
    }

    private fun isUserAuthenticated(): Boolean {
        val lastAuthTime = prefs.getLong(KEY_LAST_AUTH_TIME, 0)
        val authTimeout = prefs.getLong(KEY_AUTH_TIMEOUT, DEFAULT_AUTH_TIMEOUT)
        return (System.currentTimeMillis() - lastAuthTime) < authTimeout
    }

    companion object {
        private const val TAG = "HypeAutofillService"
        private const val FIELD_USERNAME = "username"
        private const val FIELD_EMAIL = "email"
        private const val FIELD_PASSWORD = "password"
        private val GENERIC_PACKAGE_PARTS = setOf(
            "com", "org", "net", "io", "co", "in", "app", "apps", "android", "mobile", "client", "main", "release"
        )

        const val PREFS_NAME = "autofill_prefs"
        const val KEY_LAST_AUTH_TIME = "last_auth_time"
        const val KEY_AUTH_TIMEOUT = "auth_timeout"
        const val DEFAULT_AUTH_TIMEOUT = 5 * 60 * 1000L // 5 minutes

        fun setAuthenticated(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
                putLong(KEY_LAST_AUTH_TIME, System.currentTimeMillis())
            }
        }

        fun clearAuthentication(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
                putLong(KEY_LAST_AUTH_TIME, 0)
            }
        }
    }
}
