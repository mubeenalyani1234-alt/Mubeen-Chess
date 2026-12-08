package com.mubeen.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
    val board = remember(refresh) { game.board }
    val legal = remember(refresh, selected) { selected?.let { game.legalMoves(it) } ?: emptyList() }
    val legalTargets = legal.map { it.to }.toSet()
    val gameStatus = remember(refresh) { game.status() }

    LaunchedEffect(refresh, vsComputer, gameStatus) {
        if (vsComputer && !game.whiteToMove && !gameStatus.startsWith("Checkmate") && !gameStatus.startsWith("Draw")) {
            delay(350)
            if (game.playComputerMove()) { selected = null; refresh++ }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFFD6A85F),
        background = Color(0xFF111827),
        surface = Color(0xFF1F2937)
    )) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF111827)) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("MUBEEN CHESS", color = Color(0xFFF5D08A), fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("Your own chess arena", color = Color.LightGray, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !vsComputer, onClick = { vsComputer = false; selected = null; game.reset(); refresh++ }, label = { Text("2 Players") })
                    FilterChip(selected = vsComputer, onClick = { vsComputer = true; selected = null; game.reset(); refresh++ }, label = { Text("Vs Computer") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = { }, label = { Text("OFFLINE PLAY") })
                    AssistChip(onClick = { }, enabled = false, label = { Text("ONLINE · COMING SOON") })
                }
                Text(gameStatus, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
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
                                                (row + col) % 2 == 0 -> lightSquare
                                                else -> darkSquare
                                            }
                                        )
                                        .clickable {
                                            if (selected == null) {
                                                if (piece != '.' && ((piece.isUpperCase() && gameStatus.startsWith("White")) ||
                                                    (!vsComputer && piece.isLowerCase() && gameStatus.startsWith("Black")))) selected = index
                                            } else {
                                                val move = legal.firstOrNull { it.to == index }
                                                if (move != null) {
                                                    game.play(move)
                                                    selected = null
                                                    refresh++
                                                } else if (piece != '.' &&
                                                    ((piece.isUpperCase() && gameStatus.startsWith("White")) ||
                                                     (piece.isLowerCase() && gameStatus.startsWith("Black")))) {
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
                    Button(onClick = {
                        game.reset()
                        selected = null
                        refresh++
                    }) { Text("New game") }
                    OutlinedButton(onClick = { selected = null }) { Text("Deselect") }
                }
                Text(
                    "Legal moves • Check • Checkmate • Castling • En passant • Queen promotion",
                    color = Color.LightGray,
                    fontSize = 10.sp
                )
                Text(if (vsComputer) "Play against the computer · Offline" else "Offline two-player mode", color = Color(0xFFF5D08A), fontSize = 12.sp)
            }
        }
    }
}
