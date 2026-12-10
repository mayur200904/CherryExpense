package com.cherryexpense.app.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.cherryexpense.app.data.Account
import com.cherryexpense.app.data.AppCategories
import com.cherryexpense.app.data.DraftExpenseItem
import com.cherryexpense.app.data.SpeechExpenseParser
import com.cherryexpense.app.data.TransactionItem
import com.cherryexpense.app.data.TxType
import com.cherryexpense.app.data.formatInr
import kotlin.math.PI
import kotlin.math.sin

private data class SpeechLanguageOption(
    val label: String,
    val tag: String
)

private val speechLanguages = listOf(
    SpeechLanguageOption("English", "en-IN"),
    SpeechLanguageOption("Hindi", "hi-IN"),
    SpeechLanguageOption("Marathi", "mr-IN"),
    SpeechLanguageOption("Tamil", "ta-IN"),
    SpeechLanguageOption("Telugu", "te-IN"),
    SpeechLanguageOption("Bengali", "bn-IN"),
    SpeechLanguageOption("Gujarati", "gu-IN"),
    SpeechLanguageOption("Kannada", "kn-IN")
)

private const val WAVE_BAR_COUNT = 27

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoiceExpenseSheet(
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onApproveBatch: (List<TransactionItem>) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalCherryColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedLang by remember { mutableStateOf(speechLanguages.first()) }
    var isListening by remember { mutableStateOf(false) }
    var currentAmplitude by remember { mutableFloatStateOf(0.08f) }
    val waveBars = remember {
        mutableStateListOf<Float>().apply {
            repeat(WAVE_BAR_COUNT) { add(0.08f) }
        }
    }

    var liveTranscript by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }
    var drafts by remember { mutableStateOf<List<DraftExpenseItem>>(emptyList()) }
    var nextDraftId by remember { mutableLongStateOf(1L) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 1L) }

    var recognizerRef by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun resetWave() {
        currentAmplitude = 0.08f
        for (i in 0 until waveBars.size) {
            waveBars[i] = 0.08f
        }
    }

    fun handleTranscribedSpeech(spoken: String) {
        val cleaned = spoken.trim()
        if (cleaned.isBlank()) return
        liveTranscript = cleaned
        val parsed = SpeechExpenseParser.parse(cleaned, startId = nextDraftId)
        if (parsed.isNotEmpty()) {
            nextDraftId += parsed.size
            drafts = drafts + parsed
            isErrorStatus = false
            statusMessage = "Detected ${parsed.size} item${if (parsed.size == 1) "" else "s"} — review, edit, or tap mic to add more."
        } else {
            isErrorStatus = true
            statusMessage = "No amounts detected in \"$cleaned\". Try saying item & price like \"Chai 20, SIP 5000\"."
        }
    }

    val fallbackSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListening = false
        resetWave()
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                handleTranscribedSpeech(spoken)
            }
        }
    }

    fun buildSpeechIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLang.tag)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, selectedLang.tag)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
    }

    fun stopListeningSession() {
        runCatching { recognizerRef?.stopListening() }
        isListening = false
        resetWave()
    }

    fun startListeningSession() {
        statusMessage = null
        isErrorStatus = false
        liveTranscript = ""

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching {
                fallbackSpeechLauncher.launch(buildSpeechIntent())
            }.onFailure {
                isErrorStatus = true
                statusMessage = "Speech recognition service is not available on this device."
            }
            return
        }

        val recognizer = recognizerRef ?: SpeechRecognizer.createSpeechRecognizer(context).also {
            recognizerRef = it
        }

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                isErrorStatus = false
                statusMessage = null
            }

            override fun onBeginningOfSpeech() {
                isListening = true
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (!isListening) return
                val normalized = ((rmsdB + 2f) / 11f).coerceIn(0.08f, 1.0f)
                currentAmplitude = normalized
                val mid = WAVE_BAR_COUNT / 2
                for (i in 0 until mid) {
                    waveBars[i] = waveBars[i + 1]
                }
                for (i in WAVE_BAR_COUNT - 1 downTo mid + 1) {
                    waveBars[i] = waveBars[i - 1]
                }
                waveBars[mid] = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                isListening = false
                resetWave()
            }

            override fun onError(error: Int) {
                isListening = false
                resetWave()
                if (liveTranscript.isNotBlank()) {
                    val partialParsed = SpeechExpenseParser.parse(liveTranscript, startId = nextDraftId)
                    if (partialParsed.isNotEmpty()) {
                        nextDraftId += partialParsed.size
                        drafts = drafts + partialParsed
                        isErrorStatus = false
                        statusMessage = "Detected ${partialParsed.size} item${if (partialParsed.size == 1) "" else "s"} — review & approve below."
                        return
                    }
                }
                isErrorStatus = true
                statusMessage = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — tap the mic and speak clearly."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected — tap the mic when ready."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                    SpeechRecognizer.ERROR_AUDIO -> "Couldn't access microphone audio. Try again."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Speech service needs network or an offline voice pack installed in Android settings."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Mic is busy — wait a moment and tap again."
                    else -> "Voice transcription stopped (code $error). Tap mic to retry."
                }
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                resetWave()
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val finalText = matches?.firstOrNull().orEmpty().ifBlank { liveTranscript }
                if (finalText.isNotBlank()) {
                    handleTranscribedSpeech(finalText)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    liveTranscript = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        runCatching {
            isListening = true
            recognizer.startListening(buildSpeechIntent())
        }.onFailure {
            isListening = false
            resetWave()
            isErrorStatus = true
            statusMessage = "Could not start voice listener: ${it.localizedMessage ?: "unknown error"}"
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startListeningSession()
        } else {
            isErrorStatus = true
            statusMessage = "Microphone permission denied. Allow mic access to record expenses by voice."
        }
    }

    fun onMicButtonClick() {
        if (isListening) {
            stopListeningSession()
            return
        }
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            startListeningSession()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                recognizerRef?.cancel()
                recognizerRef?.destroy()
            }
            recognizerRef = null
        }
    }

    val approvedItems = drafts.mapNotNull { item ->
        val amt = item.amountText.replace(",", "").toDoubleOrNull()
        if (item.selected && amt != null && amt > 0.0) item to amt else null
    }
    val approvedTotal = approvedItems.sumOf { it.second }

    ModalBottomSheet(
        onDismissRequest = {
            stopListeningSession()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Voice Expense Tracker",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = "Speak expenses & savings naturally — auto-builds your checklist",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(speechLanguages) { lang ->
                    val active = selectedLang == lang
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) colors.accent else colors.surfaceSubtle,
                        border = BorderStroke(
                            1.dp,
                            if (active) colors.accent else colors.hairline
                        ),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isListening) { selectedLang = lang }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = lang.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else colors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceSubtle,
                border = BorderStroke(
                    1.dp,
                    if (isListening) colors.accent.copy(alpha = 0.45f) else colors.hairline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LiveVoiceWaveform(
                        amplitudes = waveBars,
                        isListening = isListening,
                        activeColor = colors.accent,
                        secondaryColor = colors.saving,
                        idleColor = colors.textMuted.copy(alpha = 0.28f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                    )

                    Text(
                        text = when {
                            liveTranscript.isNotBlank() -> "“$liveTranscript”"
                            isListening -> "Listening in ${selectedLang.label}…"
                            else -> "Try saying: “Chai 20, auto 50, lunch 150, SIP 5000, gold 2000”"
                        },
                        style = if (liveTranscript.isNotBlank()) {
                            MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = if (liveTranscript.isNotBlank()) colors.textPrimary else colors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    PulsingMicButton(
                        isListening = isListening,
                        amplitude = currentAmplitude,
                        accentColor = colors.accent,
                        onClick = ::onMicButtonClick
                    )

                    Text(
                        text = when {
                            isListening -> "Tap to finish speaking"
                            drafts.isNotEmpty() -> "Tap mic to speak more items"
                            else -> "Tap mic & start speaking"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isListening) colors.accent else colors.textSecondary
                    )
                }
            }

            if (statusMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isErrorStatus) colors.expenseSoft else colors.accentSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMessage!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isErrorStatus) colors.expense else colors.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            if (drafts.isNotEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = colors.hairline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Approval Checklist",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${approvedItems.size} of ${drafts.size} selected · Edit item or price anytime",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    TextButton(
                        onClick = {
                            val id = nextDraftId++
                            drafts = drafts + DraftExpenseItem(
                                draftId = id,
                                selected = true,
                                title = "",
                                amountText = "",
                                type = TxType.EXPENSE,
                                category = "Other"
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.accent
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Add Item", color = colors.accent)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    drafts.forEach { item ->
                        DraftChecklistCard(
                            item = item,
                            onUpdate = { updated ->
                                drafts = drafts.map { if (it.draftId == item.draftId) updated else it }
                            },
                            onRemove = {
                                drafts = drafts.filterNot { it.draftId == item.draftId }
                            }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Record under Account",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        accounts.forEach { acc ->
                            val selected = selectedAccountId == acc.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) colors.accentSoft else colors.surfaceSubtle,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.accent else Color.Transparent
                                ),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedAccountId = acc.id }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.accent else colors.textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val now = System.currentTimeMillis()
                        val toSave = approvedItems.mapIndexed { idx, (draft, amt) ->
                            TransactionItem(
                                amount = amt,
                                type = draft.type,
                                category = draft.category,
                                payee = draft.title.trim().ifBlank { draft.category },
                                accountId = selectedAccountId,
                                note = "Voice checklist",
                                timestamp = now + idx
                            )
                        }
                        if (toSave.isNotEmpty()) {
                            onApproveBatch(toSave)
                        }
                    },
                    enabled = approvedItems.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (approvedItems.isEmpty()) {
                            "Select items to record"
                        } else {
                            "Approve & Record ${approvedItems.size} · ${formatInr(approvedTotal)}"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun LiveVoiceWaveform(
    amplitudes: List<Float>,
    isListening: Boolean,
    activeColor: Color,
    secondaryColor: Color,
    idleColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "voice_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier) {
        val barCount = amplitudes.size
        if (barCount == 0) return@Canvas

        val centerY = size.height / 2f
        val maxHalfHeight = (size.height * 0.44f).coerceAtLeast(6f)
        val spacing = size.width / barCount
        val strokeWidth = (spacing * 0.44f).coerceIn(4f, 10f)

        val brush = if (isListening) {
            Brush.horizontalGradient(
                colors = listOf(secondaryColor, activeColor, activeColor, secondaryColor)
            )
        } else {
            Brush.horizontalGradient(colors = listOf(idleColor, idleColor))
        }

        for (i in 0 until barCount) {
            val t = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val envelope = sin(t * PI).toFloat().coerceIn(0.22f, 1f)
            val rawAmp = amplitudes[i].coerceIn(0.06f, 1f)

            val barFraction = if (isListening) {
                val liveRipple = (0.5f + 0.5f * sin(phase + i * 0.48f))
                ((rawAmp * 0.78f + liveRipple * 0.22f) * envelope).coerceIn(0.10f, 1f)
            } else {
                (0.14f + 0.10f * envelope)
            }

            val halfH = (maxHalfHeight * barFraction).coerceAtLeast(3f)
            val x = spacing * i + spacing / 2f

            drawLine(
                brush = brush,
                start = Offset(x, centerY - halfH),
                end = Offset(x, centerY + halfH),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun PulsingMicButton(
    isListening: Boolean,
    amplitude: Float,
    accentColor: Color,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mic_ripple"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(112.dp)
    ) {
        if (isListening) {
            val dynamicScale = 1f + pulse * (0.34f + amplitude * 0.20f)
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .scale(dynamicScale)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = (1f - pulse) * 0.28f))
            )
            val innerScale = 1.06f + amplitude * 0.16f
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .scale(innerScale)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.10f))
            )
        }

        Surface(
            shape = CircleShape,
            color = accentColor,
            shadowElevation = if (isListening) 8.dp else 4.dp,
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isListening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                    contentDescription = if (isListening) "Stop listening" else "Start listening",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
private fun DraftChecklistCard(
    item: DraftExpenseItem,
    onUpdate: (DraftExpenseItem) -> Unit,
    onRemove: () -> Unit
) {
    val colors = LocalCherryColors.current
    var showCategoryMenu by remember { mutableStateOf(false) }
    val selectableTypes = listOf(TxType.EXPENSE, TxType.SAVING, TxType.INCOME, TxType.REFUND)
    val categories = AppCategories.forType(item.type)

    val typeColor = when (item.type) {
        TxType.SAVING -> colors.saving
        TxType.INCOME, TxType.REFUND -> colors.income
        else -> colors.expense
    }
    val typeBg = when (item.type) {
        TxType.SAVING -> colors.savingSoft
        TxType.INCOME, TxType.REFUND -> colors.incomeSoft
        else -> colors.expenseSoft
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (item.selected) colors.surfaceCard else colors.surfaceSubtle.copy(alpha = 0.6f),
        border = BorderStroke(
            1.dp,
            if (item.selected) colors.hairline else colors.hairline.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = item.selected,
                    onCheckedChange = { onUpdate(item.copy(selected = it)) }
                )

                OutlinedTextField(
                    value = item.title,
                    onValueChange = { onUpdate(item.copy(title = it)) },
                    label = { Text("Item") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.35f)
                )

                Spacer(Modifier.width(8.dp))

                OutlinedTextField(
                    value = item.amountText,
                    onValueChange = { onUpdate(item.copy(amountText = it)) },
                    label = { Text("₹ Price") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.95f)
                )

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove item",
                        tint = colors.textMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = typeBg,
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val nextIdx = (selectableTypes.indexOf(item.type) + 1) % selectableTypes.size
                            val nextType = selectableTypes[nextIdx]
                            val nextCat = AppCategories.forType(nextType).first()
                            onUpdate(item.copy(type = nextType, category = nextCat))
                        }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = item.type.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = typeColor,
                            maxLines = 1
                        )
                    }
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(1.dp, colors.hairline),
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showCategoryMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Outlined.ExpandMore,
                                contentDescription = "Choose category",
                                tint = colors.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    onUpdate(item.copy(category = cat))
                                    showCategoryMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
