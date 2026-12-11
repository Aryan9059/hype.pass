package com.pass.hype.components.dialog

import com.pass.hype.ui.icons.HypeIcons

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.toColorInt
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.offset
import kotlin.math.roundToInt
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.pass.hype.components.LocalImage
import com.pass.hype.components.compressPhoto
import com.pass.hype.components.card.GenericCardBack
import com.pass.hype.components.card.GenericCardDesign
import com.pass.hype.components.kit.HypeBottomSheet
import com.pass.hype.components.kit.HypeDropdownRow
import com.pass.hype.components.kit.HypeListItem
import com.pass.hype.ui.theme.GroupPosition
import com.pass.hype.components.kit.HypeFullScreenDialog
import com.pass.hype.components.kit.HypeOverflowMenu
import com.pass.hype.components.kit.HypePrimaryButton
import com.pass.hype.components.kit.HypeTonalButton
import com.pass.hype.data.room.model.Card
import com.pass.hype.data.room.model.CardNetwork
import com.pass.hype.data.room.model.CardSubType
import com.pass.hype.data.room.model.CardType
import com.pass.hype.presentation.cards.CardScanActivity
import com.pass.hype.utils.CardUtils
import com.pass.hype.utils.GroupingTransformation
import com.pass.hype.utils.formatDate
import com.pass.hype.utils.numberFormat
import androidx.compose.ui.text.input.VisualTransformation
import java.io.File

/**
 * Add / edit a card, as a full-screen dialog. Compose it only while it should show:
 * it animates in on entry, and Save / ✕ / Back animate it out, then call [onDismiss].
 */
@Composable
fun AddCardDialog(
    existingCard: Card? = null,
    onDismiss: () -> Unit,
    onSave: (Card) -> Unit
) {
    val context = LocalContext.current

    // ---- Photo state ----
    var frontPhotoUri by rememberSaveable { mutableStateOf(existingCard?.frontImageUri) }
    var backPhotoUri by rememberSaveable { mutableStateOf(existingCard?.backImageUri) }
    // Saved, as the screen may be recreated while the camera is open.
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var cameraSide by rememberSaveable { mutableStateOf("front") }

    fun setPhoto(side: String, uri: String?) {
        if (side == "front") frontPhotoUri = uri else backPhotoUri = uri
    }

    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringExtra(CardScanActivity.EXTRA_FRONT_IMAGE_PATH)?.let { frontPhotoUri = it }
            result.data?.getStringExtra(CardScanActivity.EXTRA_BACK_IMAGE_PATH)?.let { backPhotoUri = it }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val path = pendingPath
        if (success && path != null) {
            val side = cameraSide
            scope.launch {
                // If compressing fails, the full-size photo is kept.
                withContext(Dispatchers.IO) { compressPhoto(context, path, File(path)) }
                setPhoto(side, path)
            }
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            // Saved into the app, because access to the picked URI doesn't outlast its process.
            val side = cameraSide
            scope.launch {
                val file = newPhotoFile(context, side)
                val saved = withContext(Dispatchers.IO) { compressPhoto(context, it.toString(), file) }
                if (saved) setPhoto(side, file.absolutePath)
            }
        }
    }
    val startCamera = {
        val file = newPhotoFile(context, cameraSide)
        pendingPath = file.absolutePath
        cameraLauncher.launch(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file))
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera()
    }
    val openCamera: (String) -> Unit = { side ->
        cameraSide = side
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) startCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
    val openGallery: (String) -> Unit = { side ->
        cameraSide = side
        galleryLauncher.launch("image/*")
    }

    // ---- Form state ----
    val isEditing = existingCard != null
    var cardName by rememberSaveable { mutableStateOf(existingCard?.cardName ?: "") }
    var selectedCardType by rememberSaveable { mutableStateOf(existingCard?.cardType ?: CardType.FINANCIAL) }
    var selectedSubType by rememberSaveable { mutableStateOf(existingCard?.cardSubType ?: CardSubType.DEBIT_CARD) }
    var cardNumber by rememberSaveable { mutableStateOf(existingCard?.cardNumber ?: "") }
    var holderName by rememberSaveable { mutableStateOf(existingCard?.holderName ?: "") }
    var expiryMonth by rememberSaveable { mutableStateOf(existingCard?.expiryDate?.split("/")?.getOrNull(0) ?: "") }
    var expiryYear by rememberSaveable { mutableStateOf(existingCard?.expiryDate?.split("/")?.getOrNull(1) ?: "") }
    var cvv by rememberSaveable { mutableStateOf(existingCard?.cvv ?: "") }
    var issuer by rememberSaveable { mutableStateOf(existingCard?.issuer ?: "") }
    var notes by rememberSaveable { mutableStateOf(existingCard?.notes ?: "") }
    var dateOfBirth by rememberSaveable { mutableStateOf(existingCard?.dateOfBirth ?: "") }
    var gender by rememberSaveable { mutableStateOf(existingCard?.gender ?: "") }
    var address by rememberSaveable { mutableStateOf(existingCard?.address ?: "") }
    var issueDate by rememberSaveable { mutableStateOf(existingCard?.issueDate ?: "") }
    var validUntil by rememberSaveable { mutableStateOf(existingCard?.validUntil ?: "") }
    var authorityName by rememberSaveable { mutableStateOf(existingCard?.authorityName ?: "") }
    var detectedNetwork by remember { mutableStateOf(existingCard?.cardNetwork) }
    /** The side whose photo options are showing: "front", "back" or none. */
    var baseColor by rememberSaveable { mutableStateOf(existingCard?.baseColor ?: CardUtils.getRandomCardColor()) }
    var photoSheetSide by rememberSaveable { mutableStateOf<String?>(null) }
    var showingBack by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(cardNumber) {
        if (selectedCardType == CardType.FINANCIAL && cardNumber.length >= 4) {
            detectedNetwork = CardUtils.detectCardNetwork(cardNumber)
        }
    }
    // A card saved with a type no longer offered still lists it, so editing doesn't change it.
    val availableCategories = (CardUtils.cardCategories + listOfNotNull(existingCard?.cardType)).distinct()
    val availableSubTypes = (
        CardUtils.getSubTypesForType(selectedCardType) +
            listOfNotNull(existingCard?.takeIf { it.cardType == selectedCardType }?.cardSubType)
        ).distinct()
    LaunchedEffect(selectedCardType) {
        if (!availableSubTypes.contains(selectedSubType)) {
            selectedSubType = availableSubTypes.firstOrNull() ?: CardSubType.CUSTOM
        }
    }

    val isFinancial = selectedCardType == CardType.FINANCIAL
    val format = numberFormat(selectedCardType, selectedSubType, detectedNetwork)
    val cvvLength = if (detectedNetwork == CardNetwork.AMEX) 4 else 3
    val isValid = cardName.isNotBlank() && cardNumber.isNotBlank() && holderName.isNotBlank()

    fun buildCard() = Card(
        cardId = existingCard?.cardId ?: 0,
        cardName = cardName,
        cardType = selectedCardType,
        cardSubType = selectedSubType,
        cardNumber = cardNumber,
        cardNumberMasked = CardUtils.maskCardNumber(cardNumber),
        holderName = holderName,
        expiryDate = if (expiryMonth.isNotBlank() && expiryYear.isNotBlank()) "$expiryMonth/$expiryYear" else null,
        cvv = cvv.ifBlank { null },
        issuer = issuer.ifBlank { null },
        cardNetwork = detectedNetwork,
        dateOfBirth = dateOfBirth.ifBlank { null },
        gender = gender.ifBlank { null },
        address = address.ifBlank { null },
        fatherName = existingCard?.fatherName,
        issueDate = issueDate.ifBlank { null },
        validUntil = validUntil.ifBlank { null },
        authorityName = authorityName.ifBlank { null },
        notes = notes,
        baseColor = baseColor,
        frontImageUri = frontPhotoUri,
        backImageUri = backPhotoUri,
        createdAt = existingCard?.createdAt ?: System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis()
    )

    HypeFullScreenDialog(
        title = cardName.ifBlank { if (isEditing) "Edit card" else "Add card" },
        onDismissRequest = onDismiss,
        bottomBar = { close ->
            // Scan has the bar to itself until there's enough to save; then Save slides in beside it.
            BoxWithConstraints {
                val gap = 8.dp
                val half = (maxWidth - gap) / 2
                Row(Modifier.fillMaxWidth()) {
                    HypeTonalButton(
                        text = "Scan card",
                        onClick = { scanLauncher.launch(Intent(context, CardScanActivity::class.java)) },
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
                            onClick = {
                                onSave(buildCard())
                                close()
                            },
                            modifier = Modifier.padding(start = gap).width(half),
                        )
                    }
                }
            }
        },
        actions = {
            val side = if (showingBack) "back" else "front"
            HypeOverflowMenu(
                listOf<Pair<String, () -> Unit>>(
                    (if (showingBack) "Show front" else "Show back") to { showingBack = !showingBack },
                    "Add $side photo" to { photoSheetSide = side },
                )
            )
        },
        preview = { topInset ->
            val typed = buildCard()
            CardPreview(
                // Placeholders stand in for what hasn't been typed yet.
                card = typed.copy(
                    holderName = holderName.ifBlank { "Your name" },
                    cardNumberMasked = if (cardNumber.isBlank()) "•••• •••• •••• ••••" else typed.cardNumberMasked,
                    validUntil = if (isFinancial) typed.expiryDate else typed.validUntil,
                ),
                front = frontPhotoUri,
                back = backPhotoUri,
                showingBack = showingBack,
                onPickPhoto = { photoSheetSide = if (showingBack) "back" else "front" },
                topInset = topInset,
            )
        },
    ) {
        Column {
            HypeDropdownRow(
                title = "Category",
                selected = selectedCardType,
                options = availableCategories,
                label = { CardUtils.getCardTypeDisplayName(it) },
                onSelect = { selectedCardType = it },
            )
            // Nothing to choose with a single type; it's selected by itself.
            AnimatedVisibility(visible = availableSubTypes.size > 1) {
                HypeDropdownRow(
                    title = "Type",
                    selected = selectedSubType,
                    options = availableSubTypes,
                    label = { CardUtils.getCardSubTypeDisplayName(it) },
                    onSelect = { selectedSubType = it },
                )
            }
            CardColorRow(selected = baseColor, onSelect = { baseColor = it })
        }

        // ---- Details ----
        Field(cardName, { cardName = it.take(30) }, "Card name / nickname", capitalization = KeyboardCapitalization.Words)
        Field(
            value = cardNumber,
            onChange = {
                // The network is known from the first digits, and it decides the length.
                val network = if (isFinancial && it.length >= 4) CardUtils.detectCardNetwork(it) else detectedNetwork
                cardNumber = numberFormat(selectedCardType, selectedSubType, network).clean(it)
            },
            label = when (selectedSubType) {
                CardSubType.AADHAAR -> "Aadhaar number"
                CardSubType.PAN -> "PAN number"
                CardSubType.DRIVING_LICENSE -> "License number"
                CardSubType.VOTER_ID -> "Voter ID"
                CardSubType.PASSPORT -> "Passport number"
                else -> "Card number"
            },
            keyboardType = if (format.digitsOnly) KeyboardType.Number else KeyboardType.Text,
            capitalization = KeyboardCapitalization.Characters,
            visualTransformation = GroupingTransformation(format.breaks),
        )
        Field(holderName, { holderName = it.take(if (isFinancial) 26 else 50) }, "Holder name", capitalization = KeyboardCapitalization.Words)

        AnimatedVisibility(visible = isFinancial) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Field(
                        value = expiryMonth,
                        onChange = {
                            val f = it.filter(Char::isDigit).take(2)
                            expiryMonth = if ((f.toIntOrNull() ?: 0) > 12) "12" else f
                        },
                        label = "MM", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f),
                    )
                    Field(expiryYear, { expiryYear = it.filter(Char::isDigit).take(2) }, "YY",
                        keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    Field(cvv, { cvv = it.filter(Char::isDigit).take(cvvLength) }, "CVV",
                        keyboardType = KeyboardType.NumberPassword, modifier = Modifier.weight(1f))
                }
                Field(issuer, { issuer = it.take(30) }, "Issuing bank", capitalization = KeyboardCapitalization.Words)
            }
        }

        AnimatedVisibility(visible = selectedCardType == CardType.GOVERNMENT_ID) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DateField(dateOfBirth, { dateOfBirth = it }, "Date of birth", Modifier.weight(1f))
                    Field(gender, { gender = it.take(12) }, "Gender", modifier = Modifier.weight(1f))
                }
                if (selectedSubType == CardSubType.AADHAAR) {
                    Field(address, { address = it.take(150) }, "Address", singleLine = false)
                }
                if (selectedSubType == CardSubType.DRIVING_LICENSE || selectedSubType == CardSubType.PASSPORT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DateField(issueDate, { issueDate = it }, "Issue date", Modifier.weight(1f))
                        DateField(validUntil, { validUntil = it }, "Valid until", Modifier.weight(1f))
                    }
                    Field(authorityName, { authorityName = it.take(50) }, "Issuing authority")
                }
            }
        }

        Field(notes, { notes = it.take(200) }, "Notes (optional)", singleLine = false)

        photoSheetSide?.let { side ->
            val isFront = side == "front"
            fun pick(action: () -> Unit) {
                photoSheetSide = null
                action()
            }
            HypeBottomSheet(
                onDismissRequest = { photoSheetSide = null },
                title = if (isFront) "Front of card" else "Back of card",
            ) {
                HypeListItem("Take photo", GroupPosition.Single, onClick = { pick { openCamera(side) } })
                HypeListItem("Choose from gallery", GroupPosition.Single, onClick = { pick { openGallery(side) } })
                if (isFinancial) {
                    HypeListItem(
                        "Scan front and back",
                        GroupPosition.Single,
                        onClick = { pick { scanLauncher.launch(Intent(context, CardScanActivity::class.java)) } },
                    )
                }
                if ((if (isFront) frontPhotoUri else backPhotoUri) != null) {
                    HypeListItem("Remove photo", GroupPosition.Single, onClick = { pick { setPhoto(side, null) } })
                }
            }
        }
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    placeholder: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        visualTransformation = visualTransformation,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, capitalization = capitalization),
    )
}

/**
 * One side of the card filling the whole preview: its photo, or else the drawn card. Tapping it
 * sets that side's photo.
 */
@Composable
private fun CardPreview(
    card: Card,
    front: String?,
    back: String?,
    showingBack: Boolean,
    onPickPhoto: () -> Unit,
    topInset: () -> Float,
) {
    val turn by animateFloatAsState(
        targetValue = if (showingBack) 180f else 0f,
        animationSpec = tween(450),
        label = "card turn",
    )
    // Past halfway the other side is facing us.
    val backFacing = turn > 90f
    val side = if (backFacing) "Back" else "Front"
    val imageUri = if (backFacing) back else front
    var showNumber by rememberSaveable { mutableStateOf(false) }
    // Keeps the text clear of the title row as the card slides up behind it.
    val belowTitle = Modifier.layout { measurable, constraints ->
        val inset = topInset().roundToInt()
        val placeable = measurable.measure(constraints.offset(vertical = -inset))
        layout(placeable.width, placeable.height + inset) { placeable.place(0, inset) }
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // The back is turned a further half so it isn't mirrored.
                    rotationY = if (backFacing) turn - 180f else turn
                    cameraDistance = 12f * density
                }
                .clickable(onClickLabel = "Set $side photo", onClick = onPickPhoto),
        ) {
            when {
                imageUri != null -> LocalImage(
                    source = imageUri,
                    contentDescription = "$side of card",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                backFacing -> GenericCardBack(
                    card = card,
                    modifier = Modifier.fillMaxSize(),
                    shape = RectangleShape,
                    contentModifier = belowTitle,
                )
                else -> GenericCardDesign(
                    card = card,
                    showFullNumber = showNumber,
                    onToggleVisibility = { showNumber = !showNumber },
                    modifier = Modifier.fillMaxSize(),
                    shape = RectangleShape,
                    contentModifier = belowTitle,
                )
            }
        }
        // Darkens the top of a light photo, so the title stays readable over it.
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .graphicsLayer { alpha = if (topInset() > 0f) 1f else 0f }
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)))
        )
    }
}

/** A DD/MM/YYYY field: only digits are typed, the slashes appear by themselves. */
@Composable
private fun DateField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier) {
    Field(
        value = value.filter(Char::isDigit).take(8),
        onChange = { onChange(formatDate(it)) },
        label = label,
        placeholder = "DD/MM/YYYY",
        keyboardType = KeyboardType.Number,
        visualTransformation = GroupingTransformation(listOf(2, 4), separator = '/'),
        modifier = modifier,
    )
}

/** The drawn card's colour: a row of swatches, the current one ticked. */
@Composable
private fun CardColorRow(selected: String, onSelect: (String) -> Unit) {
    val haptics = LocalHapticFeedback.current
    // A card saved with a colour outside the palette still shows it, first.
    val options = if (selected in CardUtils.cardColors) CardUtils.cardColors else listOf(selected) + CardUtils.cardColors

    Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Card colour",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(options) { hex ->
                val color = runCatching { Color(hex.toColorInt()) }.getOrDefault(Color.Gray)
                val isSelected = hex == selected
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .selectable(selected = isSelected, role = Role.RadioButton) {
                            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onSelect(hex)
                        }
                        .semantics { contentDescription = "Card colour $hex" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            HypeIcons.Check,
                            contentDescription = null,
                            tint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun newPhotoFile(context: Context, side: String): File {
    val dir = File(context.filesDir, "card_photos").also { it.mkdirs() }
    return File(dir, "${side}_${System.currentTimeMillis()}.jpg")
}