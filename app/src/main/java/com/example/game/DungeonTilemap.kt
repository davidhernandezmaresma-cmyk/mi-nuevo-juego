package com.example.game

import kotlin.math.floor

/**
 * 22x26 top-down dungeon courtyard tilemap with perimeter stone walls,
 * 4 tactical interior stone pillars, moss patches, arcane rune tiles, and wall torches.
 */
object DungeonTilemap {
    const val COLS = 22
    const val ROWS = 26
    const val TILE_SIZE = 64f
    const val WORLD_WIDTH = COLS * TILE_SIZE
    const val WORLD_HEIGHT = ROWS * TILE_SIZE

    val grid: Array<Array<TileType>> = Array(ROWS) { r ->
        Array(COLS) { c ->
            when {
                r == 0 || r == ROWS - 1 || c == 0 || c == COLS - 1 -> TileType.WALL_TOP
                // 4 symmetrical courtyard pillars
                (r == 6 || r == ROWS - 7) && (c == 5 || c == COLS - 6) -> TileType.WALL_PILLAR
                // Center grand arcane rune circle
                (r in 11..14) && (c in 9..12) && ((r == 11 || r == 14) || (c == 9 || c == 12)) -> TileType.FLOOR_RUNE
                // Corner mossy patches
                ((r + c * 3) % 11 == 0) || (r in 2..3 && c in 2..4) || (r in ROWS - 4..ROWS - 3 && c in COLS - 5..COLS - 3) -> TileType.FLOOR_MOSS
                ((r * 7 + c * 5) % 4 == 0) -> TileType.FLOOR_STONE_ALT
                else -> TileType.FLOOR_STONE
            }
        }
    }

    val torchPositions: List<Pair<Float, Float>> = listOf(
        // Top wall torches
        Pair(4.5f * TILE_SIZE, 0.82f * TILE_SIZE),
        Pair(10.5f * TILE_SIZE, 0.82f * TILE_SIZE),
        Pair(11.5f * TILE_SIZE, 0.82f * TILE_SIZE),
        Pair(17.5f * TILE_SIZE, 0.82f * TILE_SIZE),
        // Pillar torches
        Pair(5.5f * TILE_SIZE, 6.75f * TILE_SIZE),
        Pair((COLS - 5.5f) * TILE_SIZE, 6.75f * TILE_SIZE),
        Pair(5.5f * TILE_SIZE, (ROWS - 6.25f) * TILE_SIZE),
        Pair((COLS - 5.5f) * TILE_SIZE, (ROWS - 6.25f) * TILE_SIZE),
    )

    fun isSolidAt(col: Int, row: Int): Boolean {
        if (col < 0 || col >= COLS || row < 0 || row >= ROWS) return true
        val tile = grid[row][col]
        return tile == TileType.WALL_TOP || tile == TileType.WALL_PILLAR
    }

    /**
     * Resolves circle-vs-tile collision cleanly so the hero and enemies slide along walls/pillars.
     */
    fun resolveCircleCollision(x: Float, y: Float, radius: Float): Pair<Float, Float> {
        var rx = x.coerceIn(TILE_SIZE + radius, WORLD_WIDTH - TILE_SIZE - radius)
        var ry = y.coerceIn(TILE_SIZE + radius, WORLD_HEIGHT - TILE_SIZE - radius)

        val minCol = floor((rx - radius) / TILE_SIZE).toInt().coerceIn(0, COLS - 1)
        val maxCol = floor((rx + radius) / TILE_SIZE).toInt().coerceIn(0, COLS - 1)
        val minRow = floor((ry - radius) / TILE_SIZE).toInt().coerceIn(0, ROWS - 1)
        val maxRow = floor((ry + radius) / TILE_SIZE).toInt().coerceIn(0, ROWS - 1)

        for (r in minRow..maxRow) {
            for (c in minCol..maxCol) {
                if (!isSolidAt(c, r)) continue
                val left = c * TILE_SIZE
                val right = left + TILE_SIZE
                val top = r * TILE_SIZE
                val bottom = top + TILE_SIZE

                val closestX = rx.coerceIn(left, right)
                val closestY = ry.coerceIn(top, bottom)
                val dx = rx - closestX
                val dy = ry - closestY
                val distSq = dx * dx + dy * dy

                if (distSq < radius * radius) {
                    val dist = kotlin.math.sqrt(distSq)
                    if (dist > 0.0001f) {
                        val overlap = radius - dist
                        rx += (dx / dist) * overlap
                        ry += (dy / dist) * overlap
                    } else {
                        rx += radius * 0.5f
                    }
                }
            }
        }
        return Pair(rx, ry)
    }

    fun isPointInsideWall(x: Float, y: Float): Boolean {
        val col = floor(x / TILE_SIZE).toInt()
        val row = floor(y / TILE_SIZE).toInt()
        return isSolidAt(col, row)
    }
}
