package com.androdevs.luckysevens.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.androdevs.luckysevens.R
import com.androdevs.luckysevens.ui.components.BalanceTopBar
import com.androdevs.luckysevens.ui.theme.BetPanelBorder
import com.androdevs.luckysevens.ui.theme.BetPanelFill
import com.androdevs.luckysevens.ui.theme.BetStepButtonFill
import com.androdevs.luckysevens.ui.theme.SpinGreenBottom
import com.androdevs.luckysevens.ui.theme.SpinGreenTop
import com.androdevs.luckysevens.ui.theme.TextLight
import com.androdevs.luckysevens.ui.theme.PrizeCardBorder
import com.androdevs.luckysevens.ui.theme.PrizeCardFill
import androidx.compose.ui.BiasAlignment
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import com.androdevs.luckysevens.ui.theme.ButtonAmber
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.androdevs.luckysevens.ui.theme.ButtonAmberText
import com.androdevs.luckysevens.ui.theme.StatPositive
import com.androdevs.luckysevens.ui.util.formatNumber
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.androdevs.luckysevens.domain.PayoutTable
import com.androdevs.luckysevens.domain.SpinOutcome
import com.androdevs.luckysevens.domain.SpinResult
import com.androdevs.luckysevens.domain.Symbol
import com.androdevs.luckysevens.notifications.WinNotifications
import com.androdevs.luckysevens.ui.state.GameUiState
import com.androdevs.luckysevens.ui.state.GameWarning
import com.androdevs.luckysevens.ui.util.drawableRes
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.androdevs.luckysevens.location.WinLocation

private const val FRAME_WIDTH = 612f
private const val FRAME_HEIGHT = 408f
private const val FRAME_VISIBLE_TOP = 42f
private const val FRAME_VISIBLE_HEIGHT = 300f
private const val FRAME_CROP_BIAS =
    2f * FRAME_VISIBLE_TOP / (FRAME_HEIGHT - FRAME_VISIBLE_HEIGHT) - 1f
private const val WINDOW_TOP = 76f
private const val WINDOW_HEIGHT = 228f
private val WINDOW_LEFT = floatArrayOf(89f, 243f, 395f)
private val WINDOW_WIDTH = floatArrayOf(127f, 125f, 126f)

// Los seis símbolos posibles de un rodillo.
private val ALL_SYMBOLS = listOf(
    R.drawable.symbol_cherry,
    R.drawable.symbol_lemon,
    R.drawable.symbol_grape,
    R.drawable.symbol_orange,
    R.drawable.symbol_bell,
    R.drawable.symbol_seven
)

// Celdas que recorre cada rodillo durante el giro y su duración. El primero para antes y el
// último después, así los rodillos se detienen de forma progresiva.
private val REEL_CELLS = intArrayOf(10, 16, 22)
private val REEL_DURATION_MS = intArrayOf(1200, 1700, 2200)

// Franja de un rodillo: el símbolo con el que estaba, símbolos al azar y, al final, el
// resultado. La animación la desliza hasta que el resultado queda a la vista.
private fun buildStrip(from: Int, result: Int, cells: Int): List<Int> =
    listOf(from) + List(cells - 1) { ALL_SYMBOLS.random() } + result

// Tamaño de los dibujos de la tabla de premios. La columna de dibujos mide lo que cuatro
// de ellos (la fila más ancha), para que todos los textos empiecen en la misma columna.
private val PRIZE_SYMBOL_SIZE = 22.dp
private val PRIZE_SYMBOLS_COLUMN_WIDTH = PRIZE_SYMBOL_SIZE * 4
// Una línea de la tabla de premios: dibujos de la combinación, texto y multiplicador.
private data class PrizeLine(
    val symbols: List<Int>,
    val descriptionRes: Int?,
    val multiplier: Int
)

// Las seis líneas. Los multiplicadores se leen de PayoutTable, así la tarjeta no puede
// desincronizarse de la lógica.
private val PRIZE_LINES = listOf(
    PrizeLine(
        listOf(R.drawable.symbol_seven, R.drawable.symbol_seven, R.drawable.symbol_seven),
        R.string.game_prize_three_sevens,
        PayoutTable.THREE_SEVENS
    ),
    PrizeLine(
        listOf(R.drawable.symbol_bell, R.drawable.symbol_bell, R.drawable.symbol_bell),
        R.string.game_prize_three_bells,
        PayoutTable.THREE_BELLS
    ),
    PrizeLine(
        listOf(
            R.drawable.symbol_cherry,
            R.drawable.symbol_lemon,
            R.drawable.symbol_grape,
            R.drawable.symbol_orange
        ),
        R.string.game_prize_three_same,
        PayoutTable.THREE_OF_A_KIND
    ),
    PrizeLine(
        listOf(R.drawable.symbol_seven, R.drawable.symbol_bell, R.drawable.symbol_cherry),
        R.string.game_prize_two_same,
        PayoutTable.PAIR
    ),
    PrizeLine(
        listOf(R.drawable.symbol_cherry),
        R.string.game_prize_one_cherry,
        PayoutTable.SINGLE_CHERRY
    ),
    PrizeLine(emptyList(), R.string.game_prize_other, PayoutTable.NO_PRIZE)
)

@Composable
fun GameScreen(
    uiState: GameUiState,
    onBackClick: () -> Unit,
    onDecreaseBet: () -> Unit,
    onIncreaseBet: () -> Unit,
    onSpinClick: () -> Unit,
    onSpinAnimationFinished: () -> Unit,
    onPlaySpinSound: () -> Unit,                    // NUEVO
    onPlayResultSound: (SpinOutcome) -> Unit,
    onEffectsLaunched: () -> Unit,
    onWinLocationFound: (Long, Double, Double) -> Unit,
    wasPermissionAsked: () -> Boolean,
    onPermissionAsked: () -> Unit,
    onResultDismissed: () -> Unit
) {
    // Estado SOLO de la animación (presentación): lo que se ve en reposo y las franjas al girar.
    // El saldo, la apuesta y el resultado viven en el GameViewModel.
    var restSymbols by remember {
        mutableStateOf(
            listOf(R.drawable.symbol_cherry, R.drawable.symbol_seven, R.drawable.symbol_bell)
        )
    }
    var strips by remember { mutableStateOf<List<List<Int>>>(emptyList()) }
    // Un Animatable por rodillo: guarda cuántas celdas se ha desplazado su franja.
    val offsets = remember { List(3) { Animatable(0f) } }

    // Corrutina del giro: arranca cuando el ViewModel ya tiene el resultado (calculado y guardado
    // antes de animar. La animación solo lo representa y nunca lo determina.
    LaunchedEffect(uiState.isSpinning, uiState.lastResult) {
        val finalResult = uiState.lastResult
        if (!uiState.isSpinning || finalResult == null) return@LaunchedEffect
        val finalSymbols = finalResult.symbols.map { it.drawableRes() }
        strips = finalSymbols.mapIndexed { index, final ->
            buildStrip(restSymbols[index], final, REEL_CELLS[index])
        }
        onPlaySpinSound() // NUEVO
        coroutineScope {
            offsets.forEachIndexed { index, offset ->
                launch {
                    offset.animateTo(
                        targetValue = REEL_CELLS[index].toFloat(),
                        animationSpec = tween(
                            durationMillis = REEL_DURATION_MS[index],
                            easing = LinearOutSlowInEasing
                        )
                    )
                }
            }
        }
        delay(300) // pausa breve para ver la combinación antes del panel
        // Fin del giro: cada rodillo vuelve a un solo símbolo, el resultado.
        restSymbols = finalSymbols
        strips = emptyList()
        offsets.forEach { it.snapTo(0f) }
        // Sonido del resultado: una sola vez por giro, justo cuando se abre el panel. // NUEVO
        onPlayResultSound(finalResult.outcome) // NUEVO
        //avisa al ViewModel (cambia isSpinning, lo que cancela esta corrutina).
        onSpinAnimationFinished()
    }
    // Efectos de victoria: una sola vez por victoria, aunque se recree la Activity.
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shown = uiState.resultToShow
    // Textos de la notificación, resueltos aquí en la composición con stringResource.
    val winTitle = stringResource(R.string.result_win)
    val winText = shown?.let {
        stringResource(R.string.result_prize_line, formatNumber(it.prize), it.prize / it.bet)
    }
    // Id de la fila del historial de esta victoria. Se lee aquí, con el panel abierto:
    // «Continuar» borra el resultado y después ya no estaría.
    val winHistoryId = shown?.historyId
    // Lanza los efectos de la victoria una sola vez (D-18): la notificación y la ubicación.
    val launchWinEffects: () -> Unit = {
        if (winText != null && !uiState.effectsLaunched) {
            WinNotifications.showWin(context, winTitle, winText)
            // Ubicación aproximada (RF-24). Solo si el jugador ya dio el permiso. Va en `scope`
            // para que siga esperando aunque se cierre el panel con «Continuar».
            if (winHistoryId != null && WinLocation.hasPermission(context)) {
                scope.launch {
                    val location = WinLocation.getApproximate(context)
                    if (location != null) {
                        onWinLocationFound(winHistoryId, location.latitude, location.longitude)
                    }
                }
            }
            onEffectsLaunched()
        }
    }
    // Diálogo propio previo a la petición. rememberSaveable: sobrevive a la recreación.
    var showPermissionDialog by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // Lo hayan concedido o no, ya se preguntó: se lanzan los efectos de esta victoria.
        launchWinEffects()
    }
    LaunchedEffect(shown) {
        if (shown != null && shown.outcome == SpinOutcome.WIN && !uiState.effectsLaunched) {
            if (!wasPermissionAsked() && permissionsToRequest(context).isNotEmpty()) {
                // Los efectos se lanzan cuando el jugador responde.
                showPermissionDialog = true
            } else {
                launchWinEffects()
            }
        }
    }
    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { }, // no se cierra tocando fuera: hay que elegir
            title = { Text(stringResource(R.string.permission_dialog_title)) },
            text = { Text(stringResource(R.string.permission_dialog_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showPermissionDialog = false
                    onPermissionAsked()
                    permissionLauncher.launch(permissionsToRequest(context))
                }) { Text(stringResource(R.string.result_continue)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPermissionDialog = false
                    onPermissionAsked()
                    launchWinEffects()
                }) { Text(stringResource(R.string.permission_dialog_decline)) }
            }
        )
    }

    // Con el panel de resultado visible, Atrás equivale a Continuar.
    BackHandler(enabled = uiState.resultToShow != null) { onResultDismissed() }
    // Girando: el botón Atrás del sistema no hace nada.
    BackHandler(enabled = uiState.isSpinning) { }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                BalanceTopBar(
                    balance = uiState.balance,
                    onBackClick = onBackClick,
                    backEnabled = !uiState.isSpinning
                )
                Image(
                    painter = painterResource(R.drawable.logo_lucky_sevens),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 42.dp)
                        .width(109.dp),
                    contentScale = ContentScale.FillWidth
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            ReelsView(
                // En reposo, un solo símbolo por rodillo; girando, la franja completa.
                strips = if (strips.isEmpty()) restSymbols.map { listOf(it) } else strips,
                offsetOf = { index -> offsets[index].value },
                modifier = Modifier.fillMaxWidth(0.82f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            BetPanel(
                bet = uiState.shownBet,
                selectorEnabled = uiState.canPlay && !uiState.isSpinning,
                canDecrease = uiState.canDecrease,
                canIncrease = uiState.canIncrease,
                canSpin = uiState.canSpin,
                warning = uiState.warning,
                onDecreaseClick = onDecreaseBet,
                onIncreaseClick = onIncreaseBet,
                onSpinClick = onSpinClick,
                modifier = Modifier.fillMaxWidth(0.82f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            PrizesCard(modifier = Modifier.fillMaxWidth(0.82f))
        }

        // El panel va después del contenido, así que se dibuja encima de él.
        uiState.resultToShow?.let { shown ->
            // Los textos del evento se resuelven aquí, en la composición, con stringResource.
            val calendarTitle = stringResource(R.string.calendar_event_title)
            val prizeLine = stringResource(
                R.string.result_prize_line,
                formatNumber(shown.prize),
                shown.prize / shown.bet
            )
            // Segunda línea: la combinación ganadora en emojis.
            val calendarDescription =
                prizeLine + "\n" + shown.symbols.joinToString(" ") { it.emoji() }
            val savedText = stringResource(R.string.capture_saved)
            val failedText = stringResource(R.string.capture_failed)
            ResultOverlay(
                result = shown,
                onContinueClick = onResultDismissed,
                onSaveCaptureClick = { layer ->
                    // Corrutina: convertir y guardar la imagen no debe bloquear la pantalla.
                    scope.launch {
                        val saved = saveCaptureToGallery(context, layer)
                        Toast.makeText(
                            context,
                            if (saved) savedText else failedText,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                onAddToCalendarClick = {
                    openCalendarWithWin(context, calendarTitle, calendarDescription)
                }
            )
        }
    }
}
// Marco de los rodillos con una ventana por rodillo. Solo se muestra la parte visible del marco
// (sin sus márgenes transparentes). Cada ventana recibe su franja de símbolos y cuánto se desplaza.
@Composable
private fun ReelsView(
    strips: List<List<Int>>,
    offsetOf: (Int) -> Float,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.aspectRatio(FRAME_WIDTH / FRAME_VISIBLE_HEIGHT)) {
        Image(
            painter = painterResource(R.drawable.reel_frame),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(horizontalBias = 0f, verticalBias = FRAME_CROP_BIAS)
        )
        strips.forEachIndexed { index, strip ->
            ReelWindow(
                symbols = strip,
                offsetCells = { offsetOf(index) },
                modifier = Modifier
                    .offset(
                        x = maxWidth * (WINDOW_LEFT[index] / FRAME_WIDTH),
                        y = maxHeight * ((WINDOW_TOP - FRAME_VISIBLE_TOP) / FRAME_VISIBLE_HEIGHT)
                    )
                    .size(
                        width = maxWidth * (WINDOW_WIDTH[index] / FRAME_WIDTH),
                        height = maxHeight * (WINDOW_HEIGHT / FRAME_VISIBLE_HEIGHT)
                    )
            )
        }
    }
}

// Una ventana: muestra una franja vertical de símbolos y solo deja ver lo que cabe dentro
// (clipToBounds). El desplazamiento se mide en celdas: 1 celda = el alto de la ventana.
@Composable
private fun ReelWindow(
    symbols: List<Int>,
    offsetCells: () -> Float,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val cellHeight = maxHeight
        Column(
            modifier = Modifier
                // Sin este modificador, la columna no podría ser más alta que la ventana.
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .offset {
                    // Se lee dentro de offset { }: se aplica al colocar, sin recomponer.
                    val cells = offsetCells().coerceIn(0f, (symbols.size - 1).toFloat())
                    IntOffset(0, -(cells * cellHeight.toPx()).roundToInt())
                }
        ) {
            symbols.forEach { symbolRes ->
                Image(
                    painter = painterResource(symbolRes),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cellHeight)
                        .padding(8.dp)
                )
            }
        }
    }
}

// Panel de apuesta: etiqueta, selector − / +, botón Girar y, si hace falta, el aviso.
// No guarda estado: recibe la apuesta y los permisos y avisa de lo que pulsa el jugador.
@Composable
private fun BetPanel(
    bet: Int,
    selectorEnabled: Boolean,
    canDecrease: Boolean,
    canIncrease: Boolean,
    canSpin: Boolean,
    warning: GameWarning?,
    onDecreaseClick: () -> Unit,
    onIncreaseClick: () -> Unit,
    onSpinClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectorAlpha = if (selectorEnabled) 1f else 0.4f
    Column(
        modifier = modifier
            .background(BetPanelFill, RoundedCornerShape(14.dp))
            .border(3.dp, BetPanelBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 28.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.game_bet_label),
            style = MaterialTheme.typography.bodyMedium,
            color = TextLight.copy(alpha = selectorAlpha)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BetStepButton(text = "−", enabled = canDecrease, onClick = onDecreaseClick)
            Text(
                text = bet.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextLight.copy(alpha = selectorAlpha)
            )
            BetStepButton(text = "+", enabled = canIncrease, onClick = onIncreaseClick)
        }
        Spacer(modifier = Modifier.height(16.dp))
        SpinButton(enabled = canSpin, onClick = onSpinClick)
        if (warning != null) {
            Spacer(modifier = Modifier.height(12.dp))
            WarningBox(warning = warning)
        }
    }
}

// Recuadro de aviso bajo el botón Girar (diseño propio: sin mockup).
@Composable
private fun WarningBox(warning: GameWarning) {
    val textRes = when (warning) {
        GameWarning.NO_FUNDS_BONUS_AVAILABLE -> R.string.game_warning_no_funds_bonus_available
        GameWarning.NO_FUNDS_BONUS_CLAIMED -> R.string.game_warning_no_funds_bonus_claimed
    }
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.bodyMedium,
        color = TextLight,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(ButtonAmber.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .border(1.5.dp, ButtonAmber.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}

// Botón − o +; se atenúa cuando se llega al límite.
@Composable
private fun BetStepButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.width(50.dp).height(38.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = BetStepButtonFill,
            contentColor = TextLight,
            disabledContainerColor = BetStepButtonFill.copy(alpha = 0.4f),
            disabledContentColor = TextLight.copy(alpha = 0.4f)
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

// Botón Girar con degradado verde. El botón es transparente y el degradado va detrás.
// Desactivado se atenúa entero (alpha) porque el degradado no depende de los colores del botón.
@Composable
private fun SpinButton(enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(57.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .background(
                Brush.verticalGradient(listOf(SpinGreenTop, SpinGreenBottom)),
                RoundedCornerShape(percent = 50)
            ),
        shape = RoundedCornerShape(percent = 50),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = TextLight,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = TextLight
        )
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_refresh),
            contentDescription = null,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.game_spin_button),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

// Tarjeta con la tabla de premios completa, en seis líneas agrupadas.
@Composable
private fun PrizesCard(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(PrizeCardFill, RoundedCornerShape(14.dp))
            .border(2.dp, PrizeCardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.game_prizes_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextLight
        )
        Modifier.height(6.dp)
        PRIZE_LINES.forEach { line ->
            PrizeRow(line)
            Modifier.height(4.dp)
        }
    }
}

// Una fila: dibujos de la combinación, descripción (si la hay) y multiplicador a la derecha.
// Una fila: dibujos de la combinación, descripción y multiplicador a la derecha.
@Composable
private fun PrizeRow(line: PrizeLine) {
    val description = line.descriptionRes
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Columna de dibujos de ancho fijo: así todos los textos empiezan en la misma columna.
        Row(
            modifier = Modifier.width(PRIZE_SYMBOLS_COLUMN_WIDTH),
            verticalAlignment = Alignment.CenterVertically
        ) {
            line.symbols.forEach { symbolRes ->
                Image(
                    painter = painterResource(symbolRes),
                    contentDescription = null,
                    modifier = Modifier.size(PRIZE_SYMBOL_SIZE)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (description != null) {
            Text(
                text = stringResource(description),
                style = MaterialTheme.typography.bodyMedium,
                color = TextLight,
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        Text(
            text = stringResource(R.string.game_prize_multiplier, line.multiplier),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextLight
        )
    }
}

@Composable
private fun ResultOverlay(
    result: SpinResult,
    onContinueClick: () -> Unit,
    onSaveCaptureClick: (GraphicsLayer) -> Unit,
    onAddToCalendarClick: () -> Unit
) {
    // Todo sale del SpinResult: con un saldo real, el saldo visible ya es el nuevo
    // cuando se abre el panel, así que el saldo anterior se deriva del resultado.
    val prize = result.prize
    val multiplier = prize / result.bet
    val previousBalance = result.balanceAfter + result.bet - prize
    val finalBalance = result.balanceAfter
    // Capa donde se graba la parte superior del panel para la captura (sin los botones).
    val captureLayer = rememberGraphicsLayer()

    val iconRes = when (result.outcome) {
        SpinOutcome.WIN -> R.drawable.ic_trophy
        SpinOutcome.DRAW -> R.drawable.ic_handshake
        SpinOutcome.LOSS -> R.drawable.ic_defeat
    }
    val bannerTextRes = when (result.outcome) {
        SpinOutcome.WIN -> R.string.result_win
        SpinOutcome.DRAW -> R.string.result_draw
        SpinOutcome.LOSS -> R.string.result_loss
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            // Absorbe los toques para que nada del fondo responda con el panel abierto.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .background(BetPanelFill, RoundedCornerShape(16.dp))
                .border(3.dp, BetPanelBorder, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Parte superior del panel: es lo que se graba para la captura (sin botones).
            Column(
                modifier = Modifier
                    .drawWithContent {
                        // Graba lo que se dibuja dentro de la capa y lo pinta también en pantalla.
                        captureLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(captureLayer)
                    }
                    // El mismo fondo que el panel, para que la imagen no salga transparente.
                    .background(BetPanelFill, RoundedCornerShape(16.dp))
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.height(56.dp)
                )
                //Banner único sin texto: el texto se pone encima, sobre la cinta.
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.banner_result),
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.FillWidth
                    )
                    CurvedBannerText(
                        text = stringResource(bannerTextRes),
                        modifier = Modifier.matchParentSize()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row {
                    result.symbols.forEach { symbol ->
                        Image(
                            painter = painterResource(symbol.drawableRes()),
                            contentDescription = null,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
                if (multiplier > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            R.string.result_prize_line,
                            formatNumber(prize),
                            multiplier
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextLight
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                ResultRow(
                    label = stringResource(R.string.result_previous_balance),
                    value = formatNumber(previousBalance)
                )
                ResultRow(
                    label = stringResource(R.string.result_bet),
                    value = "−" + formatNumber(result.bet)
                )
                ResultRow(
                    label = stringResource(R.string.result_prize),
                    value = if (prize > 0) "+" + formatNumber(prize) else formatNumber(prize),
                    valueColor = if (prize > 0) StatPositive else TextLight
                )
                ResultRow(
                    label = stringResource(R.string.result_final_balance),
                    value = formatNumber(finalBalance),
                    valueColor = ButtonAmber,
                    highlighted = true
                )
            }
            if (result.outcome == SpinOutcome.WIN) {
                Spacer(modifier = Modifier.height(14.dp))
                ResultActionButton(
                    text = stringResource(R.string.result_save_capture),
                    onClick = { onSaveCaptureClick(captureLayer) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                ResultActionButton(
                    text = stringResource(R.string.result_add_calendar),
                    onClick = onAddToCalendarClick
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onContinueClick,
                modifier = Modifier.fillMaxWidth(0.7f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ButtonAmber,
                    contentColor = ButtonAmberText
                )
            ) {
                Text(
                    text = stringResource(R.string.result_continue),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// Una línea de la tabla del panel: etiqueta a la izquierda y valor a la derecha.
@Composable
private fun ResultRow(
    label: String,
    value: String,
    valueColor: Color = TextLight,
    highlighted: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
            color = TextLight,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

// Medidas de la cinta de banner_result.png (707×353 px), como fracción del tamaño de la imagen.
// La línea central de la cinta es una parábola con el vértice en el centro; se reproduce con una
// curva de Bézier cuadrática con los mismos extremos y el mismo vértice.
private const val RIBBON_START_X = 130f / 707f
private const val RIBBON_END_X = 577f / 707f
private const val RIBBON_EDGE_Y = 197.5f / 353f
private const val RIBBON_CONTROL_Y = 106.5f / 353f

// Texto que sigue el arco de la cinta del banner. Excepción sin Canvas, solo para esto.
// El texto no se parte en líneas: si no cabe en la cinta, se reduce hasta que quepa.
@Composable
private fun CurvedBannerText(text: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.semantics { contentDescription = text }) {
        val path = android.graphics.Path().apply {
            moveTo(size.width * RIBBON_START_X, size.height * RIBBON_EDGE_Y)
            quadTo(
                size.width * 0.5f, size.height * RIBBON_CONTROL_Y,
                size.width * RIBBON_END_X, size.height * RIBBON_EDGE_Y
            )
        }
        val pathLength = android.graphics.PathMeasure(path, false).length
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textSize = 22.sp.toPx()
            setShadowLayer(4f, 0f, 3f, android.graphics.Color.argb(160, 0, 0, 0))
        }
        // Si el texto no cabe en la cinta, se reduce hasta que quepa.
        val maxWidth = pathLength * 0.9f
        val textWidth = paint.measureText(text)
        if (textWidth > maxWidth) paint.textSize = paint.textSize * maxWidth / textWidth
        // Centrado a lo largo de la curva. El texto se apoya en ella por la base, así que se
        // baja un poco (vOffset) para que su centro visual quede sobre la línea central.
        val hOffset = (pathLength - paint.measureText(text)) / 2f
        val vOffset = paint.textSize * 0.35f
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawTextOnPath(text, path, hOffset, vOffset, paint)
        }
    }
}
// Duración del evento del calendario: 15 minutos.
private const val CALENDAR_EVENT_DURATION_MS = 15 * 60 * 1000L

// Abre la app de calendario con el evento de la victoria ya rellenado. No hace falta ningún
// permiso: el jugador decide allí si lo guarda, lo edita o lo cancela.
private fun openCalendarWithWin(context: Context, title: String, description: String) {
    val begin = System.currentTimeMillis()
    val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, begin + CALENDAR_EVENT_DURATION_MS)
        putExtra(CalendarContract.Events.TITLE, title)
        putExtra(CalendarContract.Events.DESCRIPTION, description)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // No hay ninguna app que sepa abrir un evento: se avisa y el juego sigue.
        Toast.makeText(context, R.string.calendar_not_found, Toast.LENGTH_LONG).show()
    }
}

// Convierte la capa grabada en una imagen PNG y la guarda en la galería (Imágenes/LuckySevens).
// MediaStore no necesita permiso desde Android 10 (minSdk 29). Devuelve true si se guardó.
private suspend fun saveCaptureToGallery(context: Context, layer: GraphicsLayer): Boolean {
    return try {
        val bitmap = layer.toImageBitmap().asAndroidBitmap()
        // Escribir el archivo es trabajo de disco: se hace fuera del hilo principal.
        withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "lucky_sevens_${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/LuckySevens")
                put(MediaStore.Images.Media.IS_PENDING, 1) // oculto hasta terminar de escribir
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            val written = resolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            } ?: false
            if (written) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0) // ya visible en la galería
                resolver.update(uri, values, null, null)
            } else {
                resolver.delete(uri, null, null) // no dejar un archivo a medias
            }
            written
        }
    } catch (e: Exception) {
        false
    }
}

// Botón secundario del panel de victoria: borde y texto ámbar, como «Elegir canción» de Ajustes.
@Composable
private fun ResultActionButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(0.85f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(2.dp, ButtonAmber),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = ButtonAmber)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

// Permisos que faltan por pedir en la primera victoria (D-18): las notificaciones (permiso de
// ejecución desde Android 13, API 33) y la ubicación aproximada (RF-24).
private fun permissionsToRequest(context: Context): Array<String> {
    val missing = mutableListOf<String>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED
    ) {
        missing.add(Manifest.permission.POST_NOTIFICATIONS)
    }
    if (!WinLocation.hasPermission(context)) {
        missing.add(Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    return missing.toTypedArray()
}

// Símbolo como emoji, para la descripción del evento del calendario (no depende del idioma).
// Los códigos son los emojis 🍒 🍋 🍇 🍊 🔔 y 7️⃣ escritos en Unicode.
private fun Symbol.emoji(): String = when (this) {
    Symbol.CHERRY -> "\uD83C\uDF52"
    Symbol.LEMON -> "\uD83C\uDF4B"
    Symbol.GRAPE -> "\uD83C\uDF47"
    Symbol.ORANGE -> "\uD83C\uDF4A"
    Symbol.BELL -> "\uD83D\uDD14"
    Symbol.SEVEN -> "7\uFE0F\u20E3"
}
