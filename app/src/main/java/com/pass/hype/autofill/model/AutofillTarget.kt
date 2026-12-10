package com.pass.hype.autofill.model

import android.content.Intent
import android.os.Build
import android.view.autofill.AutofillId
import androidx.annotation.RequiresApi
import androidx.core.content.IntentCompat
import com.pass.hype.autofill.builder.ResponseBuilder

/**
 * The screen being filled, as passed from the autofill service to its activities:
 * which app or site, and which fields to fill.
 */
@RequiresApi(Build.VERSION_CODES.O)
data class AutofillTarget(
    val packageName: String?,
    val webDomain: String?,
    val usernameId: AutofillId?,
    val emailId: AutofillId?,
    val passwordId: AutofillId?,
) {
    /** Website if there is one, else the app's package name. */
    val identifier: String get() = webDomain ?: packageName.orEmpty()

    /** Writes this into [intent]; [from] (Intent) reads it back. */
    fun putInto(intent: Intent) {
        intent.putExtra(ResponseBuilder.EXTRA_PACKAGE_NAME, packageName)
        intent.putExtra(ResponseBuilder.EXTRA_WEB_DOMAIN, webDomain)
        usernameId?.let { intent.putExtra(ResponseBuilder.EXTRA_USERNAME_ID, it) }
        emailId?.let { intent.putExtra(ResponseBuilder.EXTRA_EMAIL_ID, it) }
        passwordId?.let { intent.putExtra(ResponseBuilder.EXTRA_PASSWORD_ID, it) }
    }

    companion object {
        fun from(parsed: ParsedStructure) = AutofillTarget(
            packageName = parsed.packageName,
            webDomain = parsed.webDomain,
            usernameId = parsed.usernameField?.autofillId,
            emailId = parsed.emailField?.autofillId,
            passwordId = parsed.passwordField?.autofillId,
        )

        /** Reads what [ResponseBuilder] put in the intent, with the type-safe getter. */
        fun from(intent: Intent) = AutofillTarget(
            packageName = intent.getStringExtra(ResponseBuilder.EXTRA_PACKAGE_NAME),
            webDomain = intent.getStringExtra(ResponseBuilder.EXTRA_WEB_DOMAIN),
            usernameId = intent.autofillId(ResponseBuilder.EXTRA_USERNAME_ID),
            emailId = intent.autofillId(ResponseBuilder.EXTRA_EMAIL_ID),
            passwordId = intent.autofillId(ResponseBuilder.EXTRA_PASSWORD_ID),
        )

        private fun Intent.autofillId(key: String): AutofillId? =
            IntentCompat.getParcelableExtra(this, key, AutofillId::class.java)
    }
}
