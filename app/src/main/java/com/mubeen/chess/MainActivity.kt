package com.mubeen.chess

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MubeenChessScreen() }
    }
}

private val lightSquare = Color(0xFFF0D9B5)
private val darkSquare = Color(0xFFB58863)

private fun squareName(index: Int): String = "${'a' + index % 8}${8 - index / 8}"
private fun clockText(millis: Long): String { val seconds = millis.coerceAtLeast(0L) / 1000L; return "%02d:%02d".format(seconds / 60, seconds % 60) }

private fun glyph(piece: Char): String = when (piece) {
    'K' -> "♔"; 'Q' -> "♕"; 'R' -> "♖"; 'B' -> "♗"; 'N' -> "♘"; 'P' -> "♙"
    'k' -> "♚"; 'q' -> "♛"; 'r' -> "♜"; 'b' -> "♝"; 'n' -> "♞"; 'p' -> "♟"
    else -> ""
}

@Composable
private fun MubeenChessScreen() {
    val game = remember { ChessGame() }
    var refresh by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var vsComputer by remember { mutableStateOf(false) }
    val tone = remember { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }
    DisposableEffect(Unit) { onDispose { tone.release() } }
    var difficulty by remember { mutableStateOf("Medium") }
    var soundOn by remember { mutableStateOf(true) }
    var paused by remember { mutableStateOf(false) }
    var clockStarted by remember { mutableStateOf(false) }
    var whiteMillis by remember { mutableLongStateOf(300000L) }
    var blackMillis by remember { mutableLongStateOf(300000L) }
    var timeResult by remember { mutableStateOf("") }
    var moveHistory by remember { mutableStateOf(emptyList<String>()) }
    var undoStates by remember { mutableStateOf(listOf(game.snapshot())) }
    var redoStates by remember { mutableStateOf(emptyList<ChessGameSnapshot>()) }
    var redoMoves by remember { mutableStateOf(emptyList<String>()) }
    val board = remember(refresh) { game.board }
    val lastMove = remember(refresh) { game.lastMove }
    val checkedKingSquare = remember(refresh) {
        if (game.isCheck()) board.indexOf(if (game.whiteToMove) 'K' else 'k') else -1
    }
    val legal = remember(refresh, selected) { selected?.let { game.legalMoves(it) } ?: emptyList() }
    val legalTargets = legal.map { it.to }.toSet()
    val gameStatus = remember(refresh) { game.status() }
    val computerTurn = vsComputer && !game.whiteToMove
    val finished = timeResult.isNotEmpty() || gameStatus.startsWith("Checkmate") || gameStatus.startsWith("Draw")

    fun resetGame() {
        game.reset()
        selected = null
        moveHistory = emptyList()
        undoStates = listOf(game.snapshot())
        redoStates = emptyList()
        redoMoves = emptyList()
        whiteMillis = 300000L
        blackMillis = 300000L
        timeResult = ""
        clockStarted = false
        paused = false
        refresh++
    }

    fun saveMove(move: ChessMove, label: String) {
        val notation = "${label}: ${squareName(move.from)} → ${squareName(move.to)}" +
            (move.promotion?.let { "=${it.uppercaseChar()}" } ?: "")
        moveHistory = moveHistory + notation
        undoStates = undoStates + game.snapshot()
        redoStates = emptyList()
        redoMoves = emptyList()
        selected = null
        clockStarted = true
        refresh++
        if (soundOn) tone.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
    }

    fun playMove(move: ChessMove) {
        val mover = if (game.whiteToMove) "White" else "Black"
        if (game.play(move)) saveMove(move, mover)
    }

    LaunchedEffect(clockStarted, paused, refresh, timeResult, gameStatus) {
        while (clockStarted && !paused && timeResult.isEmpty() &&
            !gameStatus.startsWith("Checkmate") && !gameStatus.startsWith("Draw")) {
            delay(1000)
            if (game.whiteToMove) {
                whiteMillis = (whiteMillis - 1000L).coerceAtLeast(0L)
                if (whiteMillis == 0L) timeResult = "Black wins on time"
            } else {
                blackMillis = (blackMillis - 1000L).coerceAtLeast(0L)
                if (blackMillis == 0L) timeResult = "White wins on time"
            }
        }
    }

    LaunchedEffect(refresh, vsComputer, difficulty, gameStatus, timeResult) {
        if (computerTurn && !finished) {
            delay(450)
            if (game.playComputerMove(difficulty)) {
                game.lastMove?.let { saveMove(it, "Computer") }
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFFD6A85F),
        background = Color(0xFF111827),
        surface = Color(0xFF1F2937)
    )) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF111827)) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("MUBEEN CHESS", color = Color(0xFFF5D08A), fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("Your own chess arena", color = Color.LightGray, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !vsComputer, onClick = { vsComputer = false; resetGame() }, label = { Text("2 Players") })
                    FilterChip(selected = vsComputer, onClick = { vsComputer = true; resetGame() }, label = { Text("Vs Computer") })
                }
                if (vsComputer) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("AI:", color = Color.LightGray, fontSize = 12.sp)
                        listOf("Easy", "Medium", "Hard").forEach { level ->
                            FilterChip(selected = difficulty == level, onClick = { difficulty = level }, label = { Text(level) })
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("WHITE", color = Color.LightGray, fontSize = 11.sp)
                        Text(clockText(whiteMillis), color = if (game.whiteToMove) Color(0xFFF5D08A) else Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("BLACK", color = Color.LightGray, fontSize = 11.sp)
                        Text(clockText(blackMillis), color = if (!game.whiteToMove) Color(0xFFF5D08A) else Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(if (timeResult.isNotEmpty()) timeResult else if (paused) "Game paused" else gameStatus, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = { }, label = { Text("OFFLINE PLAY") })
                    AssistChip(onClick = { }, enabled = false, label = { Text("ONLINE · COMING SOON") })
                }
                Column(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                    for (row in 0..7) {
                        Row(modifier = Modifier.weight(1f)) {
                            for (col in 0..7) {
                                val index = row * 8 + col
                                val piece = board[index]
                                val isSelected = selected == index
                                val isTarget = index in legalTargets
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                        .background(
                                            when {
                                                isSelected -> Color(0xFFE7C66B)
                                                index == checkedKingSquare -> Color(0xFFE57373)
                                                lastMove != null && (index == lastMove.from || index == lastMove.to) -> Color(0xFFB7C98B)
                                                (row + col) % 2 == 0 -> lightSquare
                                                else -> darkSquare
                                            }
                                        )
                                        .clickable(enabled = !finished && !paused && !computerTurn) {
                                            if (selected == null) {
                                                if (piece != '.' && ((piece.isUpperCase() && game.whiteToMove) ||
                                                    (piece.isLowerCase() && !game.whiteToMove))) selected = index
                                            } else {
                                                val move = legal.firstOrNull { it.to == index }
                                                if (move != null) {
                                                    playMove(move)
                                                } else if (piece != '.' &&
                                                    ((piece.isUpperCase() && game.whiteToMove) ||
                                                     (piece.isLowerCase() && !game.whiteToMove))) {
                                                    selected = index
                                                } else {
                                                    selected = null
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isTarget && piece == '.') {
                                        Box(Modifier.size(11.dp).background(Color(0x88402010), RoundedCornerShape(50)))
                                    }
                                    if (piece != '.') {
                                        Text(
                                            glyph(piece),
                                            fontSize = 29.sp,
                                            color = if (piece.isUpperCase()) Color.White else Color(0xFF202020)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { resetGame() }) { Text("New game") }
                    OutlinedButton(onClick = { paused = !paused }, enabled = clockStarted && !finished) { Text(if (paused) "Resume" else "Pause") }
                    OutlinedButton(onClick = { selected = null }) { Text("Deselect") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val steps = if (vsComputer && moveHistory.lastOrNull()?.startsWith("Computer:") == true && moveHistory.size >= 2) 2 else 1
                        repeat(steps) {
                            if (undoStates.size > 1) {
                                val current = game.snapshot()
                                val previous = undoStates[undoStates.lastIndex - 1]
                                game.restore(previous)
                                undoStates = undoStates.dropLast(1)
                                redoStates = redoStates + current
                                if (moveHistory.isNotEmpty()) {
                                    redoMoves = redoMoves + moveHistory.last()
                                    moveHistory = moveHistory.dropLast(1)
                                }
                            }
                        }
                        selected = null
                        timeResult = ""
                        refresh++
                    }, enabled = undoStates.size > 1 && !computerTurn) { Text("Undo") }
                    OutlinedButton(onClick = {
                        val steps = if (vsComputer && redoMoves.size >= 2 && !redoMoves.last().startsWith("Computer:")) 2 else 1
                        repeat(steps) {
                            if (redoStates.isNotEmpty()) {
                                val state = redoStates.last()
                                game.restore(state)
                                undoStates = undoStates + state
                                redoStates = redoStates.dropLast(1)
                                if (redoMoves.isNotEmpty()) {
                                    moveHistory = moveHistory + redoMoves.last()
                                    redoMoves = redoMoves.dropLast(1)
                                }
                            }
                        }
                        selected = null
                        refresh++
                    }, enabled = redoStates.isNotEmpty() && !computerTurn) { Text("Redo") }
                    FilterChip(selected = soundOn, onClick = { soundOn = !soundOn }, label = { Text(if (soundOn) "Sound on" else "Sound off") })
                }
                Text("MOVE HISTORY", color = Color(0xFFF5D08A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(if (moveHistory.isEmpty()) "No moves yet" else moveHistory.takeLast(12).joinToString("   •   "), color = Color.LightGray, fontSize = 11.sp)
                Text(
                    "Legal moves • Check • Checkmate • Castling • En passant • Queen promotion",
                    color = Color.LightGray,
                    fontSize = 10.sp
                )
                Text(if (vsComputer) "Offline computer opponent · $difficulty difficulty" else "Offline two-player mode", color = Color(0xFFF5D08A), fontSize = 12.sp)
                Text("mubeen.cc45.00125.non001", color = Color.Gray, fontSize = 10.sp)
            }
        }
    }
}
