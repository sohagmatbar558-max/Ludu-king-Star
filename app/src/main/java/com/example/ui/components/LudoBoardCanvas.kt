package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.BoardCoord
import com.example.game.BoardThemeId
import com.example.game.LudoBoardGeometry
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.TokenState
import com.example.game.TurnPhase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LudoBoardView(
    gameState: LudoGameState,
    theme: BoardThemeId,
    onTokenClick: (Int, PlayerColor) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = gameState.currentPlayer.color
    val canSelectHumanToken =
        gameState.phase == TurnPhase.SELECTING_TOKEN && !gameState.currentPlayer.isAi

    val pulseTransition = rememberInfiniteTransition(label = "token_pulse")
    val highlightPulse by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "highlight_pulse"
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(14.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(theme.frameColor)
            .border(3.dp, Color(0xFFFFB800).copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .padding(6.dp)
            .testTag("ludo_board_canvas")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
        ) {
            val boardPx = constraints.maxWidth.toFloat()
            val cellPx = boardPx / 15f

            // Layer 1: Static 15x15 Ludo Board Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLudoBoardGrid(
                    theme = theme,
                    activeColor = activeColor,
                    activeColorsInMatch = gameState.players.map { it.color }.toSet()
                )
            }

            // Layer 2: Precompute stacking offsets so multiple tokens on the same square stay clear & visible
            val stackGroups = remember(gameState.tokens) {
                gameState.tokens.groupBy { token ->
                    if (token.isInYard || token.isHome) {
                        "unique_${token.color}_${token.id}"
                    } else if (token.isOnHomeStretch) {
                        "stretch_${token.color}_${token.progress}"
                    } else {
                        "track_${LudoBoardGeometry.globalTrackIndex(token.color, token.progress)}"
                    }
                }
            }

            // Draw non-movable tokens first, then active/movable tokens on top for easy tapping
            val sortedTokens = remember(gameState.tokens, activeColor, gameState.movableTokenIds) {
                gameState.tokens.sortedBy { token ->
                    when {
                        token.color == activeColor && token.id in gameState.movableTokenIds -> 2
                        token.color == activeColor -> 1
                        else -> 0
                    }
                }
            }

            sortedTokens.forEach { token ->
                val baseCoord = LudoBoardGeometry.tokenBoardCoord(token)
                val groupKey = when {
                    token.isInYard || token.isHome -> "unique_${token.color}_${token.id}"
                    token.isOnHomeStretch -> "stretch_${token.color}_${token.progress}"
                    else -> "track_${LudoBoardGeometry.globalTrackIndex(token.color, token.progress)}"
                }
                val group = stackGroups[groupKey].orEmpty()
                val idxInGroup = group.indexOfFirst { it.color == token.color && it.id == token.id }
                    .coerceAtLeast(0)
                val (offsetXCells, offsetYCells, stackScale) = stackLayoutFor(group.size, idxInGroup)

                val targetRow = baseCoord.row + offsetYCells
                val targetCol = baseCoord.col + offsetXCells

                val isMovable = canSelectHumanToken &&
                    token.color == activeColor &&
                    token.id in gameState.movableTokenIds

                AnimatedPawnToken(
                    token = token,
                    targetRow = targetRow,
                    targetCol = targetCol,
                    cellPx = cellPx,
                    stackScale = stackScale,
                    isMovable = isMovable,
                    highlightPulse = highlightPulse,
                    onClick = { onTokenClick(token.id, token.color) }
                )
            }
        }
    }
}

private fun stackLayoutFor(count: Int, index: Int): Triple<Float, Float, Float> {
    if (count <= 1) return Triple(0f, 0f, 1f)
    val delta = 0.18f
    val offset = when (index % 4) {
        0 -> -delta to -delta
        1 -> delta to -delta
        2 -> -delta to delta
        else -> delta to delta
    }
    return Triple(offset.first, offset.second, 0.78f)
}

@Composable
private fun AnimatedPawnToken(
    token: TokenState,
    targetRow: Float,
    targetCol: Float,
    cellPx: Float,
    stackScale: Float,
    isMovable: Boolean,
    highlightPulse: Float,
    onClick: () -> Unit
) {
    val animRow by animateFloatAsState(
        targetValue = targetRow,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "token_row_${token.color}_${token.id}"
    )
    val animCol by animateFloatAsState(
        targetValue = targetCol,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "token_col_${token.color}_${token.id}"
    )

    val touchBoxDp = 48.dp
    val density = androidx.compose.ui.platform.LocalDensity.current
    val touchBoxPx = with(density) { touchBoxDp.toPx() }
    val centerX = (animCol + 0.5f) * cellPx
    val centerY = (animRow + 0.5f) * cellPx

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (centerX - touchBoxPx / 2f).roundToInt(),
                    y = (centerY - touchBoxPx / 2f).roundToInt()
                )
            }
            .size(touchBoxDp)
            .testTag("token_${token.color.name.lowercase()}_${token.id}")
            .semantics {
                contentDescription = "${token.color.displayName} token ${token.id + 1}" +
                    if (isMovable) ", movable" else ""
            }
            .clickable(
                enabled = isMovable,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = (cellPx * 0.36f * stackScale).coerceAtLeast(8f)

            if (isMovable) {
                drawCircle(
                    color = Color(0xFFFFD84D).copy(alpha = 0.55f),
                    radius = baseRadius * 1.48f * highlightPulse,
                    center = c
                )
                drawCircle(
                    color = Color.White,
                    radius = baseRadius * 1.24f,
                    center = c,
                    style = Stroke(width = 2.6f)
                )
            }

            // Ground shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = baseRadius * 0.96f,
                center = Offset(c.x, c.y + baseRadius * 0.22f)
            )

            // Outer pawn base
            drawCircle(
                color = token.color.darkColor,
                radius = baseRadius,
                center = c
            )

            // White crisp collar
            drawCircle(
                color = Color.White,
                radius = baseRadius * 0.84f,
                center = c
            )

            // Vibrant inner dome
            drawCircle(
                color = token.color.primaryColor,
                radius = baseRadius * 0.68f,
                center = c
            )

            // Specular highlight dot
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = baseRadius * 0.22f,
                center = Offset(c.x - baseRadius * 0.2f, c.y - baseRadius * 0.22f)
            )
        }
    }
}

private fun DrawScope.drawLudoBoardGrid(
    theme: BoardThemeId,
    activeColor: PlayerColor,
    activeColorsInMatch: Set<PlayerColor>
) {
    val cell = size.width / 15f

    // 1. Base board background
    drawRect(color = theme.cellLight, size = size)

    // 2. Draw all 52 outer track cells
    LudoBoardGeometry.outerTrackCoords.forEachIndexed { idx, coord ->
        val topLeft = Offset(coord.col * cell, coord.row * cell)
        val cellSize = Size(cell, cell)

        val startColor = when (idx) {
            1 -> PlayerColor.RED
            14 -> PlayerColor.GREEN
            27 -> PlayerColor.YELLOW
            40 -> PlayerColor.BLUE
            else -> null
        }

        val bgColor = when {
            startColor != null -> startColor.primaryColor
            idx % 2 == 0 -> theme.cellLight
            else -> theme.cellAlt
        }

        drawRect(color = bgColor, topLeft = topLeft, size = cellSize)
        drawRect(
            color = theme.gridLineColor,
            topLeft = topLeft,
            size = cellSize,
            style = Stroke(width = 1.2f)
        )

        if (idx in LudoBoardGeometry.starSafeIndices) {
            drawStar(
                center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f),
                outerRadius = cell * 0.34f,
                innerRadius = cell * 0.16f,
                color = theme.safeStarTint
            )
        } else if (startColor != null) {
            drawStar(
                center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f),
                outerRadius = cell * 0.32f,
                innerRadius = cell * 0.15f,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
    }

    // 3. Draw 4 colored Home Stretches
    PlayerColor.entries.forEach { color ->
        for (step in 0..4) {
            val coord = LudoBoardGeometry.homeStretchCoord(color, step)
            val topLeft = Offset(coord.col * cell, coord.row * cell)
            drawRect(color = color.primaryColor, topLeft = topLeft, size = Size(cell, cell))
            drawRect(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = topLeft,
                size = Size(cell, cell),
                style = Stroke(width = 1.2f)
            )
        }
    }

    // 4. Draw 4 Corner 6x6 Yards
    drawCornerYard(PlayerColor.RED, 0, 0, cell, theme, activeColor == PlayerColor.RED, PlayerColor.RED in activeColorsInMatch)
    drawCornerYard(PlayerColor.GREEN, 0, 9, cell, theme, activeColor == PlayerColor.GREEN, PlayerColor.GREEN in activeColorsInMatch)
    drawCornerYard(PlayerColor.YELLOW, 9, 9, cell, theme, activeColor == PlayerColor.YELLOW, PlayerColor.YELLOW in activeColorsInMatch)
    drawCornerYard(PlayerColor.BLUE, 9, 0, cell, theme, activeColor == PlayerColor.BLUE, PlayerColor.BLUE in activeColorsInMatch)

    // 5. Draw Center 3x3 Home Triangles
    val cx = 7.5f * cell
    val cy = 7.5f * cell
    val left = 6f * cell
    val top = 6f * cell
    val right = 9f * cell
    val bottom = 9f * cell

    drawTriangle(Offset(left, top), Offset(left, bottom), Offset(cx, cy), PlayerColor.RED.primaryColor)
    drawTriangle(Offset(left, top), Offset(right, top), Offset(cx, cy), PlayerColor.GREEN.primaryColor)
    drawTriangle(Offset(right, top), Offset(right, bottom), Offset(cx, cy), PlayerColor.YELLOW.primaryColor)
    drawTriangle(Offset(left, bottom), Offset(right, bottom), Offset(cx, cy), PlayerColor.BLUE.primaryColor)

    drawRect(
        color = Color.White,
        topLeft = Offset(left, top),
        size = Size(cell * 3f, cell * 3f),
        style = Stroke(width = 2.5f)
    )

    // Center Royal Star Medallion
    drawCircle(
        color = Color(0xFFFFD84D),
        radius = cell * 0.44f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color(0xFF1F185E),
        radius = cell * 0.36f,
        center = Offset(cx, cy)
    )
    drawStar(
        center = Offset(cx, cy),
        outerRadius = cell * 0.28f,
        innerRadius = cell * 0.13f,
        color = Color(0xFFFFD84D)
    )
}

private fun DrawScope.drawCornerYard(
    color: PlayerColor,
    startRow: Int,
    startCol: Int,
    cell: Float,
    theme: BoardThemeId,
    isActiveTurn: Boolean,
    isInMatch: Boolean
) {
    val left = startCol * cell
    val top = startRow * cell
    val yardSize = 6f * cell

    drawRect(
        color = if (isInMatch) color.primaryColor else color.primaryColor.copy(alpha = 0.45f),
        topLeft = Offset(left, top),
        size = Size(yardSize, yardSize)
    )

    if (isActiveTurn) {
        drawRect(
            color = Color(0xFFFFD84D),
            topLeft = Offset(left + 3f, top + 3f),
            size = Size(yardSize - 6f, yardSize - 6f),
            style = Stroke(width = 6f)
        )
    }

    // Inner rounded dock card
    val pad = cell * 0.85f
    drawRoundRect(
        color = theme.cellLight,
        topLeft = Offset(left + pad, top + pad),
        size = Size(yardSize - pad * 2f, yardSize - pad * 2f),
        cornerRadius = CornerRadius(cell * 0.55f, cell * 0.55f)
    )

    // 4 token base circles
    for (tokenId in 0..3) {
        val coord: BoardCoord = LudoBoardGeometry.yardCoord(color, tokenId)
        val center = Offset((coord.col + 0.5f) * cell, (coord.row + 0.5f) * cell)
        drawCircle(
            color = color.primaryColor.copy(alpha = 0.25f),
            radius = cell * 0.52f,
            center = center
        )
        drawCircle(
            color = color.primaryColor,
            radius = cell * 0.46f,
            center = center,
            style = Stroke(width = 2.4f)
        )
    }
}

private fun DrawScope.drawTriangle(p1: Offset, p2: Offset, p3: Offset, color: Color) {
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        close()
    }
    drawPath(path = path, color = color)
    drawPath(path = path, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 1.6f))
}

private fun DrawScope.drawStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path()
    for (i in 0 until 10) {
        val angle = -PI / 2.0 + i * (PI / 5.0)
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}
