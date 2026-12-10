package com.pass.hype.autofill.builder

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.autofill.InlinePresentation
import android.view.inputmethod.InlineSuggestionsRequest
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.autofill.inline.UiVersions
import androidx.autofill.inline.v1.InlineSuggestionUi
import com.pass.hype.MainActivity

/**
 * Makes the chips that keyboards (Gboard and others, Android 11+) show in their
 * suggestion strip, in place of the drop-down under the field.
 *
 * The keyboard says how many chips it can take and how each should look
 * ([InlineSuggestionsRequest]); one is made per call to [create] until that runs out.
 */
@RequiresApi(Build.VERSION_CODES.R)
class InlineSuggestionFactory(
    private val context: Context,
    request: InlineSuggestionsRequest,
) {
    private val specs = request.inlinePresentationSpecs
    private val maxCount = request.maxSuggestionCount
    private var used = 0

    /** Long-pressing a chip opens HypePass. */
    private val attribution: PendingIntent by lazy {
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    /** Chips still available after keeping [reserve] for entries that come later. */
    fun remaining(reserve: Int = 0): Int = (maxCount - used - reserve).coerceAtLeast(0)

    /**
     * @param reserve chips to keep for entries added after this one, so that
     *        e.g. "Search HypePass" still shows when there are many matches
     * @return the chip, or null when no chips are left or the keyboard's style
     *         is not one this library can render
     */
    fun create(
        title: CharSequence,
        subtitle: CharSequence?,
        @DrawableRes icon: Int,
        contentDescription: CharSequence,
        reserve: Int = 0,
    ): InlinePresentation? {
        if (specs.isEmpty() || remaining(reserve) == 0) return null

        // The keyboard may send fewer specs than chips; the last spec applies to the rest.
        val spec = specs[minOf(used, specs.lastIndex)]
        if (UiVersions.INLINE_UI_VERSION_1 !in UiVersions.getVersions(spec.style)) return null

        val content = InlineSuggestionUi.newContentBuilder(attribution)
            .setTitle(title)
            .apply { if (!subtitle.isNullOrEmpty()) setSubtitle(subtitle) }
            .setStartIcon(Icon.createWithResource(context, icon))
            .setContentDescription(contentDescription)
            .build()

        used++
        return InlinePresentation(content.slice, spec, /* pinned = */ false)
    }
}
