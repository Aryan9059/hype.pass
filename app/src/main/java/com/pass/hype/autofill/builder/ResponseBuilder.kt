package com.pass.hype.autofill.builder

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.os.Build
import android.service.autofill.Dataset
import android.service.autofill.FillResponse
import android.service.autofill.InlinePresentation
import android.service.autofill.SaveInfo
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import androidx.annotation.RequiresApi
import com.pass.hype.R
import com.pass.hype.autofill.AutofillAuthActivity
import com.pass.hype.autofill.AutofillSelectionActivity
import com.pass.hype.autofill.model.AutofillTarget
import com.pass.hype.autofill.model.ParsedStructure
import com.pass.hype.data.room.model.Passwords
import java.util.concurrent.atomic.AtomicInteger

/**
 * Turns a parsed screen and the saved passwords into a [FillResponse].
 *
 * Every entry has a drop-down row and, when the keyboard asks for them
 * (Android 11+), an inline chip as well.
 */
@RequiresApi(Build.VERSION_CODES.O)
class ResponseBuilder(
    private val context: Context
) {
    fun buildResponse(
        parsedStructure: ParsedStructure,
        passwords: List<Passwords>,
        isAuthenticated: Boolean,
        inline: InlineSuggestionFactory? = null,
        appLabel: String? = null,
    ): FillResponse? {
        if (!parsedStructure.hasValidFields) return null

        val responseBuilder = FillResponse.Builder()

        if (!isAuthenticated) {
            // Locked: one entry that opens the PIN / biometric screen, then the picker.
            responseBuilder.addDataset(buildUnlockDataset(parsedStructure, inline))
        } else {
            val matching = matchPasswords(
                passwords, parsedStructure.packageName, parsedStructure.webDomain, appLabel
            )
            val shown = matching.take(MAX_DIRECT_SUGGESTIONS)
            val needsSearch = shown.isEmpty() || passwords.size > shown.size

            shown.forEach { password ->
                // Keep one chip free for "Search HypePass" when it follows.
                buildPasswordDataset(password, parsedStructure, inline, reserve = if (needsSearch) 1 else 0)
                    ?.let(responseBuilder::addDataset)
            }
            if (needsSearch) {
                responseBuilder.addDataset(buildSearchDataset(parsedStructure, inline))
            }
        }

        // Offer to save new logins whether or not the vault is unlocked.
        buildSaveInfo(parsedStructure)?.let(responseBuilder::setSaveInfo)

        return try {
            responseBuilder.build()
        } catch (e: Exception) {
            null
        }
    }

    // ---- Datasets ---------------------------------------------------------------------------

    private fun buildUnlockDataset(
        parsedStructure: ParsedStructure,
        inline: InlineSuggestionFactory?,
    ): Dataset {
        val title = "Unlock HypePass"
        val subtitle = "Tap to authenticate"
        return DatasetCompat.build(
            menu = menuRow(R.layout.autofill_auth_item, title, subtitle, R.drawable.lock),
            inline = inlineChip(inline, title, null, R.drawable.lock, "$title. $subtitle"),
            values = parsedStructure.fieldIds().associateWith { null },
            authentication = pendingIntentFor(AutofillAuthActivity::class.java, parsedStructure),
        )
    }

    private fun buildPasswordDataset(
        password: Passwords,
        parsedStructure: ParsedStructure,
        inline: InlineSuggestionFactory?,
        reserve: Int,
    ): Dataset? {
        val values = credentialValues(password, parsedStructure)
        if (values.isEmpty()) return null

        return try {
            DatasetCompat.build(
                menu = menuRow(R.layout.autofill_item, password.appName, password.email, R.drawable.password),
                inline = inlineChip(
                    inline, password.email.ifEmpty { password.appName }, password.appName,
                    R.drawable.password, "${password.appName}, ${password.email}", reserve,
                ),
                values = values,
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun buildSearchDataset(
        parsedStructure: ParsedStructure,
        inline: InlineSuggestionFactory?,
    ): Dataset {
        val title = "Search HypePass"
        val subtitle = "Find more passwords"
        return DatasetCompat.build(
            menu = menuRow(R.layout.autofill_item, title, subtitle, R.drawable.search),
            inline = inlineChip(inline, title, null, R.drawable.search, "$title. $subtitle"),
            values = parsedStructure.fieldIds().associateWith { null },
            authentication = pendingIntentFor(AutofillSelectionActivity::class.java, parsedStructure),
        )
    }

    // ---- Presentations ----------------------------------------------------------------------

    private fun menuRow(
        @LayoutRes layout: Int,
        title: String,
        subtitle: String,
        @DrawableRes icon: Int,
    ) = RemoteViews(context.packageName, layout).apply {
        setTextViewText(R.id.autofill_title, title)
        setTextViewText(R.id.autofill_subtitle, subtitle)
        setImageViewResource(R.id.autofill_icon, icon)
    }

    private fun inlineChip(
        inline: InlineSuggestionFactory?,
        title: String,
        subtitle: String?,
        @DrawableRes icon: Int,
        contentDescription: String,
        reserve: Int = 0,
    ): InlinePresentation? {
        if (inline == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return inline.create(title, subtitle, icon, contentDescription, reserve)
    }

    // ---- Intents ----------------------------------------------------------------------------

    /**
     * The autofill framework adds its own extras (the screen structure) when it fires this,
     * so the PendingIntent has to be mutable. Each one gets its own request code so a newer
     * response never cancels the intent of one still on screen.
     */
    private fun pendingIntentFor(
        activity: Class<*>,
        parsedStructure: ParsedStructure,
    ): IntentSender {
        val intent = Intent(context, activity)
        AutofillTarget.from(parsedStructure).putInto(intent)
        return PendingIntent.getActivity(
            context,
            nextRequestCode.incrementAndGet(),
            intent,
            PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_MUTABLE,
        ).intentSender
    }

    // ---- Save -------------------------------------------------------------------------------

    private fun buildSaveInfo(parsedStructure: ParsedStructure): SaveInfo? {
        val password = parsedStructure.passwordField ?: return null

        var saveType = SaveInfo.SAVE_DATA_TYPE_PASSWORD
        val optionalIds = mutableListOf<AutofillId>()
        parsedStructure.usernameField?.let {
            saveType = saveType or SaveInfo.SAVE_DATA_TYPE_USERNAME
            optionalIds += it.autofillId
        }
        parsedStructure.emailField?.let {
            saveType = saveType or SaveInfo.SAVE_DATA_TYPE_EMAIL_ADDRESS
            optionalIds += it.autofillId
        }

        return SaveInfo.Builder(saveType, arrayOf(password.autofillId))
            .apply { if (optionalIds.isNotEmpty()) setOptionalIds(optionalIds.toTypedArray()) }
            // Many login screens never "finish": they hide the form or swap fragments.
            // This still offers to save once every tracked field is gone from screen.
            .setFlags(SaveInfo.FLAG_SAVE_ON_ALL_VIEWS_INVISIBLE)
            .build()
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "package_name"
        const val EXTRA_WEB_DOMAIN = "web_domain"
        const val EXTRA_USERNAME_ID = "username_id"
        const val EXTRA_EMAIL_ID = "email_id"
        const val EXTRA_PASSWORD_ID = "password_id"

        private const val MAX_DIRECT_SUGGESTIONS = 5
        private val nextRequestCode = AtomicInteger(0)

        /** The username / email / password values a saved entry fills into this screen. */
        fun credentialValues(
            password: Passwords,
            target: AutofillTarget,
        ): Map<AutofillId, AutofillValue> = buildMap {
            target.usernameId?.let { put(it, AutofillValue.forText(password.email)) }
            target.emailId?.let { put(it, AutofillValue.forText(password.email)) }
            target.passwordId?.let { put(it, AutofillValue.forText(password.password)) }
        }

        private fun credentialValues(
            password: Passwords,
            parsed: ParsedStructure,
        ): Map<AutofillId, AutofillValue> = credentialValues(password, AutofillTarget.from(parsed))

        private fun ParsedStructure.fieldIds(): List<AutofillId> =
            listOfNotNull(usernameField?.autofillId, emailField?.autofillId, passwordField?.autofillId)
    }
}
