package com.mubeen.chess

data class ChessMove(val from: Int, val to: Int, val promotion: Char? = null)
data class ChessGameSnapshot(
    val board: List<Char>,
    val whiteToMove: Boolean,
    val whiteKingSide: Boolean,
    val whiteQueenSide: Boolean,
    val blackKingSide: Boolean,
    val blackQueenSide: Boolean,
    val enPassant: Int?
)

class ChessGame {
    private val start = "rnbqkbnrpppppppp................................PPPPPPPPRNBQKBNR"
    var board: List<Char> = start.toList()
        private set
    var whiteToMove = true
        private set
    private var wk = true
    private var wq = true
    private var bk = true
    private var bq = true
    private var ep: Int? = null
    var lastMove: ChessMove? = null
        private set

    fun snapshot() = ChessGameSnapshot(board.toList(), whiteToMove, wk, wq, bk, bq, ep)

    fun restore(state: ChessGameSnapshot) {
        board = state.board.toList()
        whiteToMove = state.whiteToMove
        wk = state.whiteKingSide
        wq = state.whiteQueenSide
        bk = state.blackKingSide
        bq = state.blackQueenSide
        ep = state.enPassant
        lastMove = null
    }

    fun reset() {
        board = start.toList()
        whiteToMove = true
        wk = true; wq = true; bk = true; bq = true
        ep = null
        lastMove = null
    }

    fun legalMoves(from: Int? = null): List<ChessMove> {
        val out = mutableListOf<ChessMove>()
        for (i in 0..63) {
            if (from != null && from != i) continue
            val p = board[i]
            if (p == '.' || p.isUpperCase() != whiteToMove) continue
            for (m in pseudo(i, board, true)) {
                val next = applyTo(board, m, false)
                if (!inCheck(next, whiteToMove)) out.add(m)
            }
        }
        return out
    }

    fun play(move: ChessMove): Boolean {
        if (move !in legalMoves(move.from)) return false
        val p = board[move.from]
        val next = board.toMutableList()
        val target = next[move.to]
        if (p.lowercaseChar() == 'k' && kotlin.math.abs(move.to - move.from) == 2) {
            if (move.to > move.from) {
                next[move.from + 1] = next[move.from + 3]
                next[move.from + 3] = '.'
            } else {
                next[move.from - 1] = next[move.from - 4]
                next[move.from - 4] = '.'
            }
        }
        if (p.lowercaseChar() == 'p' && move.to == ep && target == '.') {
            next[if (p.isUpperCase()) move.to + 8 else move.to - 8] = '.'
        }
        next[move.to] = move.promotion ?: p
        next[move.from] = '.'
        if (p == 'K') { wk = false; wq = false }
        if (p == 'k') { bk = false; bq = false }
        if (move.from == 63 || move.to == 63) wk = false
        if (move.from == 56 || move.to == 56) wq = false
        if (move.from == 7 || move.to == 7) bk = false
        if (move.from == 0 || move.to == 0) bq = false
        ep = if (p.lowercaseChar() == 'p' && kotlin.math.abs(move.to - move.from) == 16)
            (move.from + move.to) / 2 else null
        board = next
        lastMove = move
        whiteToMove = !whiteToMove
        return true
    }

    // Offline opponent with selectable strength. Every selected move is checked by legalMoves().
    fun playComputerMove(difficulty: String = "Medium"): Boolean {
        if (whiteToMove) return false
        val moves = legalMoves()
        if (moves.isEmpty()) return false
        if (difficulty == "Easy") return play(moves.random())

        fun pieceValue(piece: Char): Int = when (piece.lowercaseChar()) {
            'p' -> 100
            'n', 'b' -> 320
            'r' -> 500
            'q' -> 900
            'k' -> 20000
            else -> 0
        }
        fun evaluate(position: List<Char>): Int {
            var total = 0
            for (i in position.indices) {
                val piece = position[i]
                if (piece == '.') continue
                val sign = if (piece.isLowerCase()) 1 else -1
                total += sign * pieceValue(piece)
                if (piece.lowercaseChar() != 'k') {
                    val row = i / 8
                    val col = i % 8
                    total += sign * (7 - kotlin.math.abs(3 - row) - kotlin.math.abs(3 - col)) * 2
                }
            }
            return total
        }
        val best = moves.maxByOrNull { move ->
            val next = applyTo(board, move, false)
            var score = evaluate(next)
            if (inCheck(next, true)) score += 80
            if (difficulty == "Hard" && move.promotion != null) score += 40
            if (difficulty == "Hard" && next[move.to].lowercaseChar() != 'k' && attacked(next, move.to, true)) {
                score -= pieceValue(next[move.to]) / 2
            }
            score
        } ?: return false
        return play(best)
    }

    fun isCheck(): Boolean = inCheck(board, whiteToMove)
    fun status(): String {
        val moves = legalMoves()
        if (moves.isEmpty()) return if (isCheck()) "Checkmate — ${if (whiteToMove) "Black" else "White"} wins" else "Draw — stalemate"
        return if (isCheck()) "${if (whiteToMove) "White" else "Black"} is in check" else "${if (whiteToMove) "White" else "Black"} to move"
    }

    private fun inCheck(b: List<Char>, white: Boolean): Boolean {
        val king = if (white) 'K' else 'k'
        val k = b.indexOf(king)
        return k < 0 || attacked(b, k, !white)
    }

    private fun attacked(b: List<Char>, sq: Int, byWhite: Boolean): Boolean {
        for (i in 0..63) {
            val p = b[i]
            if (p == '.' || p.isUpperCase() != byWhite) continue
            if (p.lowercaseChar() == 'p') {
                val direction = if (byWhite) -1 else 1
                val row = i / 8 + direction
                val col = i % 8
                if (row in 0..7 && kotlin.math.abs(sq % 8 - col) == 1 && sq / 8 == row) return true
            } else if (pseudo(i, b, false, includeCastle = false).any { it.to == sq }) return true
        }
        return false
    }

    private fun pseudo(from: Int, b: List<Char>, castles: Boolean, includeCastle: Boolean = castles): List<ChessMove> {
        val p = b[from]
        if (p == '.') return emptyList()
        val white = p.isUpperCase()
        val kind = p.lowercaseChar()
        val r = from / 8
        val c = from % 8
        val out = mutableListOf<ChessMove>()
        fun add(to: Int) {
            if (to !in 0..63) return
            val tr = to / 8; val tc = to % 8
            if (kotlin.math.abs(tr-r) > 2 || kotlin.math.abs(tc-c) > 2) return
            val q = b[to]
            if (q == '.' || q.isUpperCase() != white) out.add(ChessMove(from, to))
        }
        when (kind) {
            'p' -> {
                val d = if (white) -1 else 1
                val nr = r + d
                if (nr in 0..7 && b[nr*8+c] == '.') {
                    val to = nr*8+c
                    out.add(ChessMove(from, to, if (nr == 0 || nr == 7) if (white) 'Q' else 'q' else null))
                    val startRow = if (white) 6 else 1
                    if (r == startRow && b[(r+2*d)*8+c] == '.') out.add(ChessMove(from, (r+2*d)*8+c))
                }
                for (dc in listOf(-1,1)) {
                    val nc=c+dc
                    if (nr in 0..7 && nc in 0..7) {
                        val to=nr*8+nc
                        if (b[to] != '.' && b[to].isUpperCase() != white) out.add(ChessMove(from,to, if (nr == 0 || nr == 7) if (white) 'Q' else 'q' else null))
                        if (to == ep) out.add(ChessMove(from,to))
                    }
                }
            }
            'n' -> for ((dr,dc) in listOf(-2 to -1,-2 to 1,-1 to -2,-1 to 2,1 to -2,1 to 2,2 to -1,2 to 1)) {
                val nr=r+dr; val nc=c+dc
                if (nr in 0..7 && nc in 0..7) add(nr*8+nc)
            }
            'k' -> {
                for (dr in -1..1) for (dc in -1..1) if (dr != 0 || dc != 0) {
                    val nr=r+dr; val nc=c+dc
                    if (nr in 0..7 && nc in 0..7) add(nr*8+nc)
                }
                if (includeCastle && castles && !inCheck(b, white)) {
                    if (white && from == 60 && wk && b[61]=='.' && b[62]=='.' && b[63]=='R' &&
                        !attacked(b,61,false) && !attacked(b,62,false)) out.add(ChessMove(60,62))
                    if (white && from == 60 && wq && b[59]=='.' && b[58]=='.' && b[57]=='.' && b[56]=='R' &&
                        !attacked(b,59,false) && !attacked(b,58,false)) out.add(ChessMove(60,58))
                    if (!white && from == 4 && bk && b[5]=='.' && b[6]=='.' && b[7]=='r' &&
                        !attacked(b,5,true) && !attacked(b,6,true)) out.add(ChessMove(4,6))
                    if (!white && from == 4 && b[3]=='.' && b[2]=='.' && b[1]=='.' && b[0]=='r' &&
                        !attacked(b,3,true) && !attacked(b,2,true)) out.add(ChessMove(4,2))
                }
            }
            else -> {
                val dirs = when(kind) {
                    'r' -> listOf(-1 to 0,1 to 0,0 to -1,0 to 1)
                    'b' -> listOf(-1 to -1,-1 to 1,1 to -1,1 to 1)
                    else -> listOf(-1 to 0,1 to 0,0 to -1,0 to 1,-1 to -1,-1 to 1,1 to -1,1 to 1)
                }
                for ((dr,dc) in dirs) {
                    var nr=r+dr; var nc=c+dc
                    while (nr in 0..7 && nc in 0..7) {
                        val to=nr*8+nc; val q=b[to]
                        if (q == '.') out.add(ChessMove(from,to))
                        else { if (q.isUpperCase() != white) out.add(ChessMove(from,to)); break }
                        nr+=dr; nc+=dc
                    }
                }
            }
        }
        return out
    }

    private fun applyTo(source: List<Char>, move: ChessMove, unused: Boolean): List<Char> {
        val b=source.toMutableList()
        val p=b[move.from]
        if (p.lowercaseChar()=='k' && kotlin.math.abs(move.to-move.from)==2) {
            if (move.to>move.from) { b[move.from+1]=b[move.from+3]; b[move.from+3]='.' }
            else { b[move.from-1]=b[move.from-4]; b[move.from-4]='.' }
        }
        if (p.lowercaseChar()=='p' && move.to==ep && b[move.to]=='.')
            b[if(p.isUpperCase()) move.to+8 else move.to-8]='.'
        b[move.to]=move.promotion ?: p
        b[move.from]='.'
        return b
    }
}
