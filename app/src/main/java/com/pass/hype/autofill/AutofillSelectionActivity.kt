package com.pass.hype.autofill

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.autofill.Dataset
import android.view.autofill.AutofillManager
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pass.hype.R
import com.pass.hype.autofill.builder.DatasetCompat
import com.pass.hype.autofill.builder.ResponseBuilder
import com.pass.hype.autofill.builder.matchPasswords
import com.pass.hype.autofill.model.AutofillTarget
import com.pass.hype.autofill.repository.AutofillRepository
import com.pass.hype.components.AppIcon
import com.pass.hype.components.InstalledApps
import com.pass.hype.components.kit.HypeBottomSheet
import com.pass.hype.components.kit.HypeSectionHeader
import com.pass.hype.data.room.model.Passwords
import com.pass.hype.data.room.model.linkedPackage
import com.pass.hype.ui.icons.HypeIcons
import com.pass.hype.ui.theme.HypepassTheme
import kotlinx.coroutines.launch

/**
 * Full-list picker. Opened from the "Search HypePass" entry, or right after unlocking.
 * The chosen password goes back to the autofill framework as a [Dataset], which fills
 * the fields straight away.
 */
@RequiresApi(Build.VERSION_CODES.O)
class AutofillSelectionActivity : ComponentActivity() {

    private lateinit var repository: AutofillRepository
    private lateinit var target: AutofillTarget

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        repository = AutofillRepository(applicationContext)
        target = AutofillTarget.from(intent)

        setContent {
            HypepassTheme {
                AutofillBottomSheetScreen(
                    repository = repository,
                    target = target,
                    onPasswordSelected = { returnSelectedPassword(it) },
                    onDismiss = { cancelSelection() }
                )
            }
        }
    }

    private fun returnSelectedPassword(password: Passwords) {
        val values = ResponseBuilder.credentialValues(password, target)
        if (values.isEmpty()) {
            cancelSelection()
            return
        }

        // The menu row is required by the API but never shown: the framework fills at once.
        val menu = RemoteViews(packageName, R.layout.autofill_item).apply {
            setTextViewText(R.id.autofill_title, password.appName)
            setTextViewText(R.id.autofill_subtitle, password.email)
            setImageViewResource(R.id.autofill_icon, R.drawable.password)
        }
        val dataset = DatasetCompat.build(menu = menu, inline = null, values = values)

        setResult(
            Activity.RESULT_OK,
            Intent().putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, dataset)
        )
        finish()
    }

    private fun cancelSelection() {
        setResult(Activity.RESULT_CANCELED)
        finish()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutofillBottomSheetScreen(
    repository: AutofillRepository,
    target: AutofillTarget,
    onPasswordSelected: (Passwords) -> Unit,
    onDismiss: () -> Unit
) {
    var appLabel by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current.applicationContext
    var allPasswords by remember { mutableStateOf<List<Passwords>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        appLabel = target.packageName?.let { InstalledApps.find(context, it)?.name }
        allPasswords = repository.getAllPasswords()
        isLoading = false
    }

    val matches = remember(allPasswords, appLabel) {
        matchPasswords(allPasswords, target.packageName.orEmpty(), target.webDomain, appLabel)
    }

    val suggestedPasswords = if (searchQuery.isBlank()) matches else emptyList()

    val otherPasswords = remember(allPasswords, matches, searchQuery) {
        val query = searchQuery.lowercase().trim()
        if (query.isEmpty()) {
            allPasswords - matches.toSet()
        } else {
            allPasswords.filter { password ->
                password.appName.lowercase().contains(query) ||
                        password.email.lowercase().contains(query)
            }
        }
    }

    // Shown only once the list is ready, so the sheet slides up once, at its final size.
    if (isLoading) return

    val scope = rememberCoroutineScope()

    HypeBottomSheet(
        onDismissRequest = onDismiss,
        title = "Choose password",
        sheetState = sheetState,
        scrollable = false,
    ) {
        BottomSheetContent(
            identifier = target.webDomain ?: appLabel ?: target.identifier,
            suggestedPasswords = suggestedPasswords,
            otherPasswords = otherPasswords,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            // The sheet slides away before the fields are filled.
            onPasswordSelected = { password ->
                scope.launch { sheetState.hide() }.invokeOnCompletion { onPasswordSelected(password) }
            },
        )
    }
}

@Composable
private fun ColumnScope.BottomSheetContent(
    identifier: String,
    suggestedPasswords: List<Passwords>,
    otherPasswords: List<Passwords>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onPasswordSelected: (Passwords) -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    if (identifier.isNotEmpty()) {
        Text(
            "for $identifier",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    // The same pill as the app's search.
    TextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainerHighest,
            unfocusedContainerColor = colors.surfaceContainerHighest,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        placeholder = { Text("Search passwords") },
        leadingIcon = { Icon(painterResource(R.drawable.search), contentDescription = null, Modifier.size(24.dp)) },
        trailingIcon = if (searchQuery.isNotEmpty()) {
            {
                IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(HypeIcons.Close, contentDescription = "Clear search")
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )

    // One height whatever is found, so the sheet doesn't jump around while typing.
    val results = Modifier
        .fillMaxWidth()
        .weight(1f, fill = false)
        .height(360.dp)

    if (suggestedPasswords.isEmpty() && otherPasswords.isEmpty()) {
        Box(results, contentAlignment = Alignment.Center) {
            Text(
                if (searchQuery.isEmpty()) "No passwords saved yet" else "No matching passwords",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
        }
    } else {
        LazyColumn(
            modifier = results,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (suggestedPasswords.isNotEmpty()) {
                item { HypeSectionHeader("Suggested") }
                items(suggestedPasswords, key = { "s_${it.passwordId}" }) { password ->
                    PasswordSelectionItem(password) { onPasswordSelected(password) }
                }
                if (otherPasswords.isNotEmpty()) {
                    item { HypeSectionHeader("All passwords") }
                }
            }
            items(otherPasswords, key = { "o_${it.passwordId}" }) { password ->
                PasswordSelectionItem(password) { onPasswordSelected(password) }
            }
        }
    }
}

/** Looks like a closed entry in the app's password list. */
@Composable
private fun PasswordSelectionItem(
    password: Passwords,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainerHigh)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(appName = password.appName, size = 40.dp, packageName = password.linkedPackage)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                password.appName,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                password.email,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
