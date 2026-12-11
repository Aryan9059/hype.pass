package com.pass.hype.presentation.passwords

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.pass.hype.R
import com.pass.hype.components.AppIcon
import com.pass.hype.components.InstalledApp
import com.pass.hype.components.InstalledApps
import com.pass.hype.components.kit.HypeBottomSheet
import com.pass.hype.components.kit.HypeCollapsingPage
import com.pass.hype.components.kit.HypeListItem
import com.pass.hype.components.kit.HypeOpenRow
import com.pass.hype.components.kit.HypeSearchField
import com.pass.hype.components.kit.HypePrimaryButton
import com.pass.hype.components.kit.HypeSwitchItem
import com.pass.hype.components.kit.HypeTonalButton
import com.pass.hype.components.kit.TopBarNav
import com.pass.hype.components.kit.rememberSheetCloser
import com.pass.hype.data.room.model.Passwords
import com.pass.hype.data.room.model.appLink
import com.pass.hype.data.room.model.linkedPackage
import com.pass.hype.ui.icons.HypeIcons
import com.pass.hype.ui.theme.GroupPosition
import com.pass.hype.ui.theme.PasswordFont
import com.pass.hype.ui.theme.groupPosition
import com.pass.hype.utils.PasswordAnalysis
import com.pass.hype.utils.PasswordConfig
import com.pass.hype.utils.PasswordUtils
import kotlin.math.roundToInt

/** Add / edit a password: what it's for, the account, the password and notes, then Save. */
@Composable
fun AddPasswordScreen(
    existingPassword: Passwords? = null,
    onSave: (Passwords) -> Unit,
    onBack: () -> Unit
) {
    val isEditing = existingPassword != null

    // ---- Form state ----
    var app by rememberSaveable { mutableStateOf(existingPassword?.appName ?: "") }
    // Set when the name was picked from the phone's apps, so autofill can match it.
    var appPackage by rememberSaveable { mutableStateOf(existingPassword?.linkedPackage.orEmpty()) }
    var email by rememberSaveable { mutableStateOf(existingPassword?.email ?: "") }
    var password by rememberSaveable { mutableStateOf(existingPassword?.password ?: "") }
    var notes by rememberSaveable { mutableStateOf(existingPassword?.notes ?: "") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var showAppPicker by rememberSaveable { mutableStateOf(false) }
    var showGeneratorOptions by rememberSaveable { mutableStateOf(false) }

    // ---- Generator state ----
    var length by rememberSaveable { mutableIntStateOf(16) }
    var numbers by rememberSaveable { mutableStateOf(true) }
    var symbols by rememberSaveable { mutableStateOf(true) }

    fun generate() {
        password = PasswordUtils.generatePassword(
            PasswordConfig(
                length = length,
                includeUppercase = true,
                includeLowercase = true,
                includeNumbers = numbers,
                includeSymbols = symbols,
                excludeAmbiguous = false
            )
        )
        passwordVisible = true // show what was just made
    }

    val isValid = app.isNotBlank() && email.isNotBlank() && password.isNotBlank()

    fun save() {
        onSave(
            Passwords(
                passwordId = existingPassword?.passwordId ?: 0,
                appName = app.trim(),
                appIcon = if (appPackage.isNotEmpty()) appLink(appPackage) else "",
                email = email.trim(),
                password = password,
                editTime = System.currentTimeMillis().toString(),
                edited = isEditing,
                notes = notes
            )
        )
    }

    HypeCollapsingPage(
        title = if (isEditing) "Edit password" else "New password",
        navigation = TopBarNav.Close,
        onNavigate = onBack,
        actions = {
            if (password.isNotEmpty()) {
                val analysis = remember(password) { PasswordUtils.analyzePassword(password) }
                StrengthChip(analysis)
            }
        },
        horizontalPadding = 16.dp,
        verticalSpacing = 12.dp,
        bottomBar = {
            // Generate has the bar to itself until there's enough to save; then Save slides in beside it.
            BoxWithConstraints {
                val gap = 8.dp
                val half = (maxWidth - gap) / 2
                Row(Modifier.fillMaxWidth()) {
                    HypeTonalButton(
                        text = "Generate",
                        onClick = ::generate,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    )
                    AnimatedVisibility(
                        visible = isValid,
                        // Anchored by its start, so it slides in from the end instead of unrolling.
                        enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                        exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(),
                    ) {
                        HypePrimaryButton(
                            text = if (isEditing) "Update" else "Save",
                            onClick = ::save,
                            // Off while it slides away, so a late tap can't save a blank field.
                            enabled = isValid,
                            modifier = Modifier.padding(start = gap).width(half),
                        )
                    }
                }
            }
        },
    ) {
        // One field: type any name, or pick one of the phone's apps.
        OutlinedTextField(
            value = app,
            onValueChange = {
                app = it
                appPackage = ""
            },
            label = { Text("App or website") },
            leadingIcon = {
                if (appPackage.isNotEmpty()) AppIcon(app, size = 24.dp, packageName = appPackage)
                else FieldIcon(R.drawable.search)
            },
            trailingIcon = {
                TextButton(onClick = { showAppPicker = true }, modifier = Modifier.padding(end = 4.dp)) {
                    Text("Pick")
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email or username") },
            leadingIcon = { FieldIcon(R.drawable.email) },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            leadingIcon = { FieldIcon(R.drawable.password) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        if (passwordVisible) HypeIcons.VisibilityOff else HypeIcons.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        modifier = Modifier.size(22.dp),
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = PasswordFont),
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes (optional)") },
            leadingIcon = { FieldIcon(R.drawable.edit) },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )

        HypeOpenRow(
            title = "Password generator",
            value = "$length characters",
            onClick = { showGeneratorOptions = true },
        )
    }

    // Every change here makes a new password right away.
    if (showGeneratorOptions) {
        HypeBottomSheet(
            onDismissRequest = { showGeneratorOptions = false },
            title = "Password generator",
        ) {
            Column(Modifier.padding(horizontal = 12.dp)) {
                Text("$length characters", style = MaterialTheme.typography.bodyLarge)
                Slider(
                    value = length.toFloat(),
                    onValueChange = {
                        val value = it.roundToInt()
                        if (value != length) {
                            length = value
                            generate()
                        }
                    },
                    valueRange = 8f..32f,
                    steps = 23,
                )
            }
            HypeSwitchItem(
                headline = "Numbers",
                checked = numbers,
                onCheckedChange = { numbers = it; generate() },
                position = GroupPosition.Single,
            )
            HypeSwitchItem(
                headline = "Symbols",
                checked = symbols,
                onCheckedChange = { symbols = it; generate() },
                position = GroupPosition.Single,
            )
        }
    }

    if (showAppPicker) {
        AppPickerSheet(
            selectedPackage = appPackage,
            onPick = {
                app = it.name
                appPackage = it.packageName
            },
            onDismiss = { showAppPicker = false },
        )
    }
}

/** Search and pick one of the phone's apps. */
@Composable
private fun AppPickerSheet(
    selectedPackage: String,
    onPick: (InstalledApp) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val apps by produceState<List<InstalledApp>?>(initialValue = null) {
        value = InstalledApps.load(context, refresh = true)
    }
    var query by remember { mutableStateOf("") }
    val results = remember(apps, query) {
        apps.orEmpty().filter { it.name.contains(query.trim(), ignoreCase = true) }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val close = rememberSheetCloser(sheetState, onDismiss)

    HypeBottomSheet(
        onDismissRequest = onDismiss,
        title = "Choose an app",
        sheetState = sheetState,
        scrollable = false,
    ) {
        HypeSearchField(hint = "Search apps", query = query, onQueryChange = { query = it })
        LazyColumn(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.8f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (apps != null && results.isEmpty()) {
                item { Text("No app found", modifier = Modifier.padding(16.dp)) }
            }
            itemsIndexed(results, key = { _, it -> it.packageName }) { index, installed ->
                HypeListItem(
                    headline = installed.name,
                    position = groupPosition(index, results.size),
                    leading = { AppIcon(installed.name, size = 32.dp, packageName = installed.packageName) },
                    trailing = if (installed.packageName == selectedPackage) {
                        { Icon(HypeIcons.Check, contentDescription = "Selected") }
                    } else null,
                    onClick = { close { onPick(installed) } },
                )
            }
        }
    }
}

@Composable
private fun FieldIcon(iconRes: Int) {
    Icon(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(20.dp))
}

/** The password's strength: a ring and a word, on a card as tall as the header's close button. */
@Composable
private fun StrengthChip(analysis: PasswordAnalysis) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(colors.surfaceContainerHighest)
            .padding(start = 12.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CircularProgressIndicator(
            progress = { analysis.score / 100f },
            color = Color(analysis.strength.color),
            trackColor = colors.outlineVariant,
            strokeWidth = 3.dp,
            modifier = Modifier.size(20.dp),
        )
        // One word, so the chip stays clear of the title.
        Text(
            analysis.strength.label.substringAfterLast(' '),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface,
            maxLines = 1,
        )
    }
}
