package com.vxnkat.coveup.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.Check
import com.vxnkat.coveup.AppState
import kotlinx.coroutines.delay
import kotlin.math.abs

// ------------------------------------------------------------------ building blocks

@Composable
fun PinDots(length: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until maxOf(length, 4)) {
            Box(
                Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (i < length) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}

@Composable
private fun KeyCap(modifier: Modifier = Modifier, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun PinKeypad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onOk: () -> Unit,
    okEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'))
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        for (r in rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                for (d in r) {
                    KeyCap(onClick = { onDigit(d) }) { Text(d.toString(), style = MaterialTheme.typography.headlineMedium) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            KeyCap(onClick = onBackspace) { Icon(PhosphorIcons.Regular.ArrowLeft, "Delete", Modifier.size(26.dp)) }
            KeyCap(onClick = { onDigit('0') }) { Text("0", style = MaterialTheme.typography.headlineMedium) }
            KeyCap(Modifier.alpha(if (okEnabled) 1f else 0.35f), onClick = { if (okEnabled) onOk() }) {
                Icon(PhosphorIcons.Regular.Check, "OK", Modifier.size(28.dp))
            }
        }
    }
}

/** 3 x 3 dots. Draw a path through at least 4 dots. [resetKey] clears the drawing when it changes. */
@Composable
fun PatternPad(resetKey: Int, error: Boolean, onComplete: (List<Int>) -> Unit, modifier: Modifier = Modifier) {
    var path by remember { mutableStateOf(listOf<Int>()) }
    var finger by remember { mutableStateOf<Offset?>(null) }
    val done by rememberUpdatedState(onComplete)
    LaunchedEffect(resetKey) {
        path = emptyList()
        finger = null
    }
    val ink = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
    val dim = MaterialTheme.colorScheme.outline

    Canvas(
        modifier = modifier
            .size(280.dp)
            .pointerInput(Unit) {
                fun center(i: Int): Offset {
                    val cell = size.width / 3f
                    return Offset((i % 3 + 0.5f) * cell, (i / 3 + 0.5f) * cell)
                }

                fun hit(p: Offset): Int {
                    val cell = size.width / 3f
                    for (i in 0..8) {
                        if ((center(i) - p).getDistance() < cell * 0.32f) return i
                    }
                    return -1
                }

                detectDragGestures(
                    onDragStart = { p ->
                        finger = p
                        val h = hit(p)
                        path = if (h >= 0) listOf(h) else emptyList()
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val p = change.position
                        finger = p
                        val h = hit(p)
                        if (h >= 0 && h !in path) {
                            val next = ArrayList(path)
                            if (next.isNotEmpty()) {
                                val a = next.last()
                                val ar = a / 3
                                val ac = a % 3
                                val br = h / 3
                                val bc = h % 3
                                // jumping over a dot in a straight line picks that dot up too
                                if ((ar + br) % 2 == 0 && (ac + bc) % 2 == 0 && (abs(ar - br) == 2 || abs(ac - bc) == 2)) {
                                    val mid = ((ar + br) / 2) * 3 + (ac + bc) / 2
                                    if (mid !in next) next.add(mid)
                                }
                            }
                            next.add(h)
                            path = next
                        }
                    },
                    onDragEnd = {
                        finger = null
                        if (path.isNotEmpty()) done(path.toList())
                    },
                    onDragCancel = {
                        finger = null
                        path = emptyList()
                    },
                )
            },
    ) {
        val cell = size.width / 3f
        fun c(i: Int) = Offset((i % 3 + 0.5f) * cell, (i / 3 + 0.5f) * cell)
        for (k in 0 until path.size - 1) {
            drawLine(ink, c(path[k]), c(path[k + 1]), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        }
        val f = finger
        if (f != null && path.isNotEmpty()) {
            drawLine(ink.copy(alpha = 0.6f), c(path.last()), f, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        }
        for (i in 0..8) {
            val on = i in path
            if (on) drawCircle(ink.copy(alpha = 0.22f), radius = 24.dp.toPx(), center = c(i))
            drawCircle(if (on) ink else dim, radius = (if (on) 11 else 8).dp.toPx(), center = c(i))
        }
    }
}

// ------------------------------------------------------------------ lock screen

/** What an unlock screen checks against: the app lock, or the own lock of one folder. */
private class AuthSpec(
    val pin: Boolean,
    val pattern: Boolean,
    val pinLength: Int,
    val biometric: Boolean,
    val checkPin: (String) -> Boolean,
    val checkPattern: (List<Int>) -> Boolean,
)

private fun appSpec(s: AppState) = AuthSpec(
    pin = s.pinOn,
    pattern = s.patternOn,
    pinLength = s.security.pinLength,
    biometric = true,
    checkPin = { s.tryPin(it) },
    checkPattern = { s.tryPattern(it) },
)

private fun folderSpec(s: AppState, folder: String): AuthSpec {
    return if (s.security.folderLockType(folder) == "pattern") {
        AuthSpec(
            pin = false, pattern = true, pinLength = 4, biometric = false,
            checkPin = { false },
            checkPattern = { dots -> s.tryFolderLock(folder, dots.joinToString("-")) },
        )
    } else {
        AuthSpec(
            pin = true, pattern = false, pinLength = s.security.folderPinLength(folder), biometric = false,
            checkPin = { pin -> s.tryFolderLock(folder, pin) },
            checkPattern = { false },
        )
    }
}

@Composable
fun LockScreen(s: AppState) {
    BackHandler(enabled = true) { s.activity.moveTaskToBack(true) }
    AuthScreen(s, "Cove Up is locked", appSpec(s), canCancel = false, onCancel = {}, onSuccess = { s.unlock() })
}

/** Asks for the app PIN / pattern / fingerprint before a locked folder opens. */
@Composable
fun GateScreen(s: AppState) {
    val g = s.gate ?: return
    BackHandler(enabled = true) { s.gate = null }
    val folder = g.folder
    AuthScreen(
        s, g.title, if (folder == null) appSpec(s) else folderSpec(s, folder), canCancel = true,
        onCancel = { s.gate = null },
        onSuccess = {
            s.gate = null
            g.onSuccess()
        },
    )
}

@Composable
private fun AuthScreen(s: AppState, title: String, spec: AuthSpec, canCancel: Boolean, onCancel: () -> Unit, onSuccess: () -> Unit) {
    val brush = LocalBackdrop.current
    var method by remember { mutableIntStateOf(if (spec.pin) 0 else 1) } // 0 = PIN, 1 = pattern
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var reset by remember { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(0L) }
    val bioReady = spec.biometric && s.bioOn && s.biometricAvailable()

    // ticks once a second so the "try again in N s" message counts down
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(500)
        }
    }
    // ask for fingerprint / face as soon as the lock screen is there
    LaunchedEffect(Unit) {
        if (bioReady) {
            delay(350)
            s.promptBiometric("Unlock Cove Up") { ok -> if (ok) onSuccess() }
        }
    }

    val wait = if (now >= 0L) s.lockoutSeconds() else 0

    fun submitPin(value: String) {
        if (spec.checkPin(value)) {
            onSuccess()
        } else {
            wrong = true
            pin = ""
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (brush != null) Modifier.background(brush) else Modifier.background(MaterialTheme.colorScheme.background),
            )
            .pointerInput(Unit) { detectTapGestures { } }, // swallow touches so nothing underneath can be tapped
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(16.dp))
            IconTile(72.dp)
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    wait > 0 -> "Too many tries. Try again in $wait s"
                    wrong && method == 0 -> "Wrong PIN. Try again."
                    wrong -> "Wrong pattern. Try again."
                    method == 0 -> "Enter your PIN"
                    else -> "Draw your pattern"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (wrong || wait > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

            if (method == 0) {
                PinDots(pin.length)
                Spacer(Modifier.height(24.dp))
                PinKeypad(
                    onDigit = { d ->
                        if (wait == 0 && pin.length < 10) {
                            wrong = false
                            pin += d
                            if (pin.length == spec.pinLength) submitPin(pin)
                        }
                    },
                    onBackspace = { pin = pin.dropLast(1) },
                    onOk = { if (wait == 0) submitPin(pin) },
                    okEnabled = pin.length >= 4,
                )
            } else {
                PatternPad(
                    resetKey = reset,
                    error = wrong,
                    onComplete = { dots ->
                        if (wait == 0) {
                            if (dots.size < 4) {
                                wrong = true
                            } else if (spec.checkPattern(dots)) {
                                wrong = false
                                onSuccess()
                            } else {
                                wrong = true
                            }
                        }
                        reset++
                    },
                )
            }

            Spacer(Modifier.height(16.dp))
            if (bioReady) {
                TextButton(onClick = {
                    s.promptBiometric("Unlock Cove Up") { ok -> if (ok) onSuccess() }
                }) { Text("Use fingerprint / face", color = MaterialTheme.colorScheme.onBackground) }
            }
            if (spec.pin && spec.pattern) {
                TextButton(onClick = {
                    method = if (method == 0) 1 else 0
                    wrong = false
                    pin = ""
                    reset++
                }) { Text(if (method == 0) "Use pattern instead" else "Use PIN instead", color = MaterialTheme.colorScheme.onBackground) }
            }
            if (canCancel) {
                TextButton(onClick = onCancel) { Text("Cancel", color = MaterialTheme.colorScheme.onBackground) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ------------------------------------------------------------------ set up screens

@Composable
fun SetupPinScreen(
    s: AppState,
    title: String = "PIN lock",
    doneText: String = "PIN lock is on",
    onSave: (String) -> Unit = { s.savePin(it) },
) {
    var first by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopBar(title, onBack = { s.pop() })
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(16.dp))
            Text(if (first == null) "Choose a PIN" else "Confirm your PIN", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                msg ?: "Use 4 to 10 digits",
                style = MaterialTheme.typography.bodyMedium,
                color = if (msg != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            PinDots(pin.length)
            Spacer(Modifier.height(24.dp))
            PinKeypad(
                onDigit = { d ->
                    if (pin.length < 10) {
                        msg = null
                        pin += d
                    }
                },
                onBackspace = { pin = pin.dropLast(1) },
                onOk = {
                    val f = first
                    if (pin.length < 4) {
                        msg = "Use at least 4 digits"
                    } else if (f == null) {
                        first = pin
                        pin = ""
                        msg = null
                    } else if (pin == f) {
                        onSave(pin)
                        s.pop()
                        s.toast(doneText)
                    } else {
                        msg = "PINs didn't match. Start again."
                        first = null
                        pin = ""
                    }
                },
                okEnabled = pin.length >= 4,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun SetupPatternScreen(
    s: AppState,
    title: String = "Pattern lock",
    doneText: String = "Pattern lock is on",
    onSave: (List<Int>) -> Unit = { s.savePattern(it) },
) {
    var first by remember { mutableStateOf<List<Int>?>(null) }
    var reset by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopBar(title, onBack = { s.pop() })
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(16.dp))
            Text(if (first == null) "Draw a pattern" else "Draw it again to confirm", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                msg ?: "Connect at least 4 dots",
                style = MaterialTheme.typography.bodyMedium,
                color = if (msg != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(32.dp))
            PatternPad(
                resetKey = reset,
                error = msg != null,
                onComplete = { dots ->
                    val f = first
                    if (dots.size < 4) {
                        msg = "Connect at least 4 dots"
                    } else if (f == null) {
                        first = dots
                        msg = null
                    } else if (dots == f) {
                        onSave(dots)
                        s.pop()
                        s.toast(doneText)
                    } else {
                        msg = "Patterns didn't match. Start again."
                        first = null
                    }
                    reset++
                },
            )
        }
    }
}
