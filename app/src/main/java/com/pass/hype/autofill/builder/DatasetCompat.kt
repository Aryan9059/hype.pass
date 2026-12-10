package com.pass.hype.autofill.builder

import android.content.IntentSender
import android.os.Build
import android.service.autofill.Dataset
import android.service.autofill.Field
import android.service.autofill.InlinePresentation
import android.service.autofill.Presentations
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import androidx.annotation.RequiresApi

/**
 * Builds a [Dataset] with the current API where the device has it.
 *
 * Android 13 (API 33) replaced `Dataset.Builder(RemoteViews)`, `setValue()` and
 * `setInlinePresentation()` with [Presentations] and [Field]. Older releases
 * only have the old calls, so they are used there, and only there.
 */
@RequiresApi(Build.VERSION_CODES.O)
internal object DatasetCompat {

    /**
     * @param menu the drop-down row shown under the focused field
     * @param inline the keyboard (inline) chip, or null when the keyboard doesn't ask for one
     * @param values the value to fill for each field; a null value leaves the field
     *        to be filled after [authentication] completes
     * @param authentication sent when the user picks this dataset, before anything is filled
     */
    fun build(
        menu: RemoteViews,
        inline: InlinePresentation?,
        values: Map<AutofillId, AutofillValue?>,
        authentication: IntentSender? = null,
    ): Dataset = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        buildWithPresentations(menu, inline, values, authentication)
    } else {
        buildLegacy(menu, inline, values, authentication)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun buildWithPresentations(
        menu: RemoteViews,
        inline: InlinePresentation?,
        values: Map<AutofillId, AutofillValue?>,
        authentication: IntentSender?,
    ): Dataset {
        val presentations = Presentations.Builder()
            .setMenuPresentation(menu)
            .apply { if (inline != null) setInlinePresentation(inline) }
            .build()

        val builder = Dataset.Builder(presentations)
        values.forEach { (id, value) ->
            val field = Field.Builder()
                .apply { if (value != null) setValue(value) }
                .build()
            builder.setField(id, field)
        }
        if (authentication != null) builder.setAuthentication(authentication)
        return builder.build()
    }

    /** Android 8–12: these calls are deprecated on 13+, but they are the only ones that exist here. */
    @Suppress("DEPRECATION")
    private fun buildLegacy(
        menu: RemoteViews,
        inline: InlinePresentation?,
        values: Map<AutofillId, AutofillValue?>,
        authentication: IntentSender?,
    ): Dataset {
        val builder = Dataset.Builder(menu)
        if (inline != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setInlinePresentation(inline)
        }
        values.forEach { (id, value) -> builder.setValue(id, value) }
        if (authentication != null) builder.setAuthentication(authentication)
        return builder.build()
    }
}
