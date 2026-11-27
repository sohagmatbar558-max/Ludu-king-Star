package com.example.game

data class BoardCoord(val row: Float, val col: Float)

object LudoBoardGeometry {

    // 52 outer track cells mapped clockwise around the 15x15 Ludo grid.
    val outerTrackCoords: List<BoardCoord> = listOf(
        // 0..5: Left arm top row (row 6, cols 0..5)
        BoardCoord(6f, 0f),
        BoardCoord(6f, 1f), // 1: RED START
        BoardCoord(6f, 2f),
        BoardCoord(6f, 3f),
        BoardCoord(6f, 4f),
        BoardCoord(6f, 5f),
        // 6..11: Top arm left col (col 6, rows 5..0)
        BoardCoord(5f, 6f),
        BoardCoord(4f, 6f),
        BoardCoord(3f, 6f),
        BoardCoord(2f, 6f), // 9: STAR SAFE
        BoardCoord(1f, 6f),
        BoardCoord(0f, 6f),
        // 12: Top middle turn
        BoardCoord(0f, 7f),
        // 13..18: Top arm right col (col 8, rows 0..5)
        BoardCoord(0f, 8f),
        BoardCoord(1f, 8f), // 14: GREEN START
        BoardCoord(2f, 8f),
        BoardCoord(3f, 8f),
        BoardCoord(4f, 8f),
        BoardCoord(5f, 8f),
        // 19..24: Right arm top row (row 6, cols 9..14)
        BoardCoord(6f, 9f),
        BoardCoord(6f, 10f),
        BoardCoord(6f, 11f),
        BoardCoord(6f, 12f), // 22: STAR SAFE
        BoardCoord(6f, 13f),
        BoardCoord(6f, 14f),
        // 25: Right middle turn
        BoardCoord(7f, 14f),
        // 26..31: Right arm bottom row (row 8, cols 14..9)
        BoardCoord(8f, 14f),
        BoardCoord(8f, 13f), // 27: YELLOW START
        BoardCoord(8f, 12f),
        BoardCoord(8f, 11f),
        BoardCoord(8f, 10f),
        BoardCoord(8f, 9f),
        // 32..37: Bottom arm right col (col 8, rows 9..14)
        BoardCoord(9f, 8f),
        BoardCoord(10f, 8f),
        BoardCoord(11f, 8f),
        BoardCoord(12f, 8f), // 35: STAR SAFE
        BoardCoord(13f, 8f),
        BoardCoord(14f, 8f),
        // 38: Bottom middle turn
        BoardCoord(14f, 7f),
        // 39..44: Bottom arm left col (col 6, rows 14..9)
        BoardCoord(14f, 6f),
        BoardCoord(13f, 6f), // 40: BLUE START
        BoardCoord(12f, 6f),
        BoardCoord(11f, 6f),
        BoardCoord(10f, 6f),
        BoardCoord(9f, 6f),
        // 45..50: Left arm bottom row (row 8, cols 5..0)
        BoardCoord(8f, 5f),
        BoardCoord(8f, 4f),
        BoardCoord(8f, 3f),
        BoardCoord(8f, 2f), // 48: STAR SAFE
        BoardCoord(8f, 1f),
        BoardCoord(8f, 0f),
        // 51: Left middle turn
        BoardCoord(7f, 0f)
    )

    val starSafeIndices: Set<Int> = setOf(9, 22, 35, 48)
    val startSafeIndices: Set<Int> = setOf(1, 14, 27, 40)
    val allSafeOuterIndices: Set<Int> = starSafeIndices + startSafeIndices

    fun startIndex(color: PlayerColor): Int = when (color) {
        PlayerColor.RED -> 1
        PlayerColor.GREEN -> 14
        PlayerColor.YELLOW -> 27
        PlayerColor.BLUE -> 40
    }

    fun globalTrackIndex(color: PlayerColor, progress: Int): Int? {
        if (progress !in 0..50) return null
        return (startIndex(color) + progress) % 52
    }

    fun isSafePosition(color: PlayerColor, progress: Int): Boolean {
        if (progress in 51..56) return true
        val globalIdx = globalTrackIndex(color, progress) ?: return true
        return globalIdx in allSafeOuterIndices
    }

    fun homeStretchCoord(color: PlayerColor, stretchStep: Int): BoardCoord {
        // stretchStep is 0..4 corresponding to progress 51..55
        val s = stretchStep.coerceIn(0, 4)
        return when (color) {
            PlayerColor.RED -> BoardCoord(7f, (1 + s).toFloat())
            PlayerColor.GREEN -> BoardCoord((1 + s).toFloat(), 7f)
            PlayerColor.YELLOW -> BoardCoord(7f, (13 - s).toFloat())
            PlayerColor.BLUE -> BoardCoord((13 - s).toFloat(), 7f)
        }
    }

    fun yardCoord(color: PlayerColor, tokenId: Int): BoardCoord {
        val baseRow = if (color == PlayerColor.RED || color == PlayerColor.GREEN) 0f else 9f
        val baseCol = if (color == PlayerColor.RED || color == PlayerColor.BLUE) 0f else 9f
        val localRow = if (tokenId < 2) 1.75f else 3.25f
        val localCol = if (tokenId % 2 == 0) 1.75f else 3.25f
        return BoardCoord(baseRow + localRow, baseCol + localCol)
    }

    fun homeGoalCoord(color: PlayerColor, tokenId: Int): BoardCoord {
        val jitter = (tokenId - 1.5f) * 0.22f
        return when (color) {
            PlayerColor.RED -> BoardCoord(7f + jitter, 6.28f)
            PlayerColor.GREEN -> BoardCoord(6.28f, 7f + jitter)
            PlayerColor.YELLOW -> BoardCoord(7f + jitter, 7.72f)
            PlayerColor.BLUE -> BoardCoord(7.72f, 7f + jitter)
        }
    }

    fun tokenBoardCoord(token: TokenState): BoardCoord = when {
        token.progress == -1 -> yardCoord(token.color, token.id)
        token.progress in 0..50 -> {
            val idx = globalTrackIndex(token.color, token.progress)!!
            outerTrackCoords[idx]
        }
        token.progress in 51..55 -> homeStretchCoord(token.color, token.progress - 51)
        else -> homeGoalCoord(token.color, token.id)
    }
}
