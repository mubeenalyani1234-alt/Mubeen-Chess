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

private val boardLight = Color(0xFFF0D9B5)
private val boardDark = Color(0xFFB58863)
private val initialBoard = listOf(
    "♜","♞","♝","♛","♚","♝","♞","♜",
    "♟","♟","♟","♟","♟","♟","♟","♟",
    "","","","","","","","",
    "","","","","","","","",
    "","","","","","","","",
    "","","","","","","","",
    "♙","♙","♙","♙","♙","♙","♙","♙",
    "♖","♘","♗","♕","♔","♗","♘","♖"
)

@Composable
private fun MubeenChessScreen() {
    var board by remember { mutableStateOf(initialBoard) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var turn by remember { mutableStateOf("White to move") }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFFD6A85F),
        background = Color(0xFF111827),
        surface = Color(0xFF1F2937)
    )) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF111827)) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text("MUBEEN CHESS", color = Color(0xFFF5D08A), fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("A classic game, your own arena", color = Color.LightGray, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AssistChip(onClick = { }, label = { Text("OFFLINE") })
                    AssistChip(onClick = { }, label = { Text("ONLINE · SOON") })
                }
                Text(turn, color = Color.White, fontWeight = FontWeight.SemiBold)
                Column(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                    for (row in 0..7) {
                        Row(modifier = Modifier.weight(1f)) {
                            for (col in 0..7) {
                                val index = row * 8 + col
                                val isSelected = selected == index
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                        .background(if (isSelected) Color(0xFFE7C66B) else if ((row + col) % 2 == 0) boardLight else boardDark)
                                        .clickable {
                                            if (selected == null) {
                                                if (board[index].isNotEmpty()) selected = index
                                            } else {
                                                if (selected != index) {
                                                    val mutable = board.toMutableList()
                                                    mutable[index] = mutable[selected!!]
                                                    mutable[selected!!] = ""
                                                    board = mutable
                                                    turn = if (turn.startsWith("White")) "Black to move" else "White to move"
                                                }
                                                selected = null
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(board[index], fontSize = 29.sp, color = if (board[index] in listOf("♔","♕","♖","♗","♘","♙")) Color.White else Color(0xFF202020))
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { board = initialBoard; selected = null; turn = "White to move" }) { Text("New game") }
                    OutlinedButton(onClick = { selected = null }) { Text("Deselect") }
                }
                Text("Early preview — legal chess rules and online play are still being implemented.", color = Color.LightGray, fontSize = 11.sp)
            }
        }
    }
}
