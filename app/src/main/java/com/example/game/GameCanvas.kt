package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.BladeCyan
import com.example.ui.theme.BladeWhite
import com.example.ui.theme.DungeonObsidian
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HeroGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun RpgTilemapCanvas(
    viewModel: GameViewModel,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val knightSprites = remember(context) { PixelArtAtlas.getKnightSprites(context) }
    val mobSprites = remember(context) { PixelArtAtlas.getMobSprites(context) }
    val uiAssets = remember(context) { PixelUiAssets.get(context) }
    val particleAtlas = remember(context) { PixelArtAtlas.getParticles(context) }

    val pixelTypeface = remember(context) {
        try {
            ResourcesCompat.getFont(context, R.font.silkscreen) ?: Typeface.DEFAULT_BOLD
        } catch (_: Throwable) {
            Typeface.DEFAULT_BOLD
        }
    }
    val dmgPaint = remember(pixelTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = pixelTypeface
            isFakeBoldText = true
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(DungeonObsidian)
            .pointerInput(isPlaying) {
                if (!isPlaying) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    viewModel.onJoystickDown(down.position.x, down.position.y)
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            viewModel.clearJoystick()
                            break
                        }
                        viewModel.onJoystickMove(change.position.x, change.position.y)
                        change.consume()
                    }
                }
            }
    ) {
        val tick = viewModel.renderTick
        if (tick < 0L) return@Canvas

        val uiState = viewModel.uiState.value
        val minDim = min(size.width, size.height)
        val zoom = (minDim / 520f).coerceIn(0.85f, 1.85f)

        val shakeX = if (viewModel.screenShakeTime > 0f) {
            (Random.nextFloat() * 2f - 1f) * viewModel.screenShakeStrength
        } else 0f
        val shakeY = if (viewModel.screenShakeTime > 0f) {
            (Random.nextFloat() * 2f - 1f) * viewModel.screenShakeStrength
        } else 0f

        val camX = viewModel.hero.x - (size.width / (2f * zoom)) + shakeX
        val camY = viewModel.hero.y - (size.height / (2f * zoom)) + shakeY

        scale(scale = zoom, pivot = Offset.Zero) {
            translate(left = -camX, top = -camY) {
                val viewW = size.width / zoom
                val viewH = size.height / zoom

                drawVisibleTilemap(camX, camY, viewW, viewH, viewModel.elapsedTime)
                drawWallTorches(viewModel.elapsedTime)
                drawEnemyTelegraphs(viewModel.enemies)
                drawLootItems(viewModel.lootItems, viewModel.elapsedTime)
                drawAfterimages(viewModel.afterimages, knightSprites)
                drawEnemiesAndHealthBars(viewModel.enemies, viewModel.elapsedTime, mobSprites, uiAssets, particleAtlas, dmgPaint)
                drawHeroAndSword(viewModel, uiState, knightSprites, particleAtlas, dmgPaint)
                drawHeroSlashProjectiles(viewModel.heroProjectiles)
                drawEnemyProjectiles(viewModel.enemyProjectiles)
                drawPixelParticles(viewModel.particles)
                drawDamagePopups(viewModel.damagePopups, dmgPaint, uiAssets)
            }
        }

        if (isPlaying && viewModel.joystickActive) {
            val ox = viewModel.joystickOriginX
            val oy = viewModel.joystickOriginY
            val dx = viewModel.joystickCurrentX - ox
            val dy = viewModel.joystickCurrentY - oy
            val maxR = 92f
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val clampedX = if (dist > maxR) ox + (dx / dist) * maxR else viewModel.joystickCurrentX
            val clampedY = if (dist > maxR) oy + (dy / dist) * maxR else viewModel.joystickCurrentY

            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = maxR,
                center = Offset(ox, oy),
            )
            drawCircle(
                color = HeroGold.copy(alpha = 0.36f),
                radius = maxR,
                center = Offset(ox, oy),
                style = Stroke(width = 2f),
            )
            drawCircle(
                color = HeroGold.copy(alpha = 0.68f),
                radius = 26f,
                center = Offset(clampedX, clampedY),
            )
        }
    }
}

private fun DrawScope.drawVisibleTilemap(
    camX: Float,
    camY: Float,
    viewW: Float,
    viewH: Float,
    elapsedTime: Float,
) {
    val tilePx = DungeonTilemap.TILE_SIZE
    val startCol = floor(camX / tilePx).toInt().coerceIn(0, DungeonTilemap.COLS - 1)
    val endCol = floor((camX + viewW) / tilePx).toInt().coerceIn(0, DungeonTilemap.COLS - 1)
    val startRow = floor(camY / tilePx).toInt().coerceIn(0, DungeonTilemap.ROWS - 1)
    val endRow = floor((camY + viewH) / tilePx).toInt().coerceIn(0, DungeonTilemap.ROWS - 1)
    val tileIntSize = IntSize(tilePx.roundToInt() + 1, tilePx.roundToInt() + 1)
    val runePulse = 0.14f + 0.10f * sin(elapsedTime * 3.2f)

    for (r in startRow..endRow) {
        for (c in startCol..endCol) {
            val tileType = DungeonTilemap.grid[r][c]
            val bmp = when (tileType) {
                TileType.FLOOR_STONE -> PixelArtAtlas.tileStone
                TileType.FLOOR_STONE_ALT -> PixelArtAtlas.tileStoneAlt
                TileType.FLOOR_MOSS -> PixelArtAtlas.tileMoss
                TileType.FLOOR_RUNE -> PixelArtAtlas.tileRune
                TileType.WALL_TOP, TileType.WALL_PILLAR -> PixelArtAtlas.tileWall
            }
            val x = (c * tilePx).roundToInt()
            val y = (r * tilePx).roundToInt()
            drawImage(
                image = bmp,
                dstOffset = IntOffset(x, y),
                dstSize = tileIntSize,
                filterQuality = FilterQuality.None,
            )

            if (tileType == TileType.FLOOR_RUNE) {
                drawCircle(
                    color = BladeCyan.copy(alpha = runePulse),
                    radius = tilePx * 0.45f,
                    center = Offset((c + 0.5f) * tilePx, (r + 0.5f) * tilePx),
                )
            }

            if ((tileType == TileType.WALL_PILLAR || (tileType == TileType.WALL_TOP && r == 0)) && r + 1 < DungeonTilemap.ROWS) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent),
                        startY = (r + 1) * tilePx,
                        endY = (r + 1) * tilePx + 18f,
                    ),
                    topLeft = Offset(c * tilePx, (r + 1) * tilePx),
                    size = Size(tilePx, 18f),
                )
            }
        }
    }
}

private fun DrawScope.drawWallTorches(elapsedTime: Float) {
    val frame = ((elapsedTime * 8f).toInt()) % PixelArtAtlas.torchFrames.size
    val torchImg = PixelArtAtlas.torchFrames[frame]
    val flicker = 0.90f + 0.10f * sin(elapsedTime * 15f)

    for ((tx, ty) in DungeonTilemap.torchPositions) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(EmberOrange.copy(alpha = 0.28f * flicker), Color.Transparent),
                center = Offset(tx, ty),
                radius = 128f * flicker,
            ),
            radius = 128f * flicker,
            center = Offset(tx, ty),
        )
        drawPixelSprite(
            image = torchImg,
            centerX = tx,
            centerY = ty,
            drawSize = 32f,
            flipX = false,
        )
    }
}

private fun DrawScope.drawEnemyTelegraphs(enemies: List<RpgEnemy>) {
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
    for (enemy in enemies) {
        if (enemy.telegraphTimer <= 0f) continue
        val progress = 1f - (enemy.telegraphTimer / enemy.telegraphDuration).coerceIn(0f, 1f)

        if (enemy.isBoss && enemy.kind == EnemyKind.BOSS_KRAG) {
            val maxR = if (enemy.enraged) 172f else 148f
            drawCircle(
                color = HealthCrimson.copy(alpha = 0.15f + 0.16f * progress),
                radius = maxR,
                center = Offset(enemy.telegraphX, enemy.telegraphY),
            )
            drawCircle(
                color = HealthCrimson.copy(alpha = 0.88f),
                radius = maxR * progress,
                center = Offset(enemy.telegraphX, enemy.telegraphY),
                style = Stroke(width = 4f),
            )
            drawCircle(
                color = HeroGold.copy(alpha = 0.85f),
                radius = maxR,
                center = Offset(enemy.telegraphX, enemy.telegraphY),
                style = Stroke(width = 2.5f),
            )
        } else if (!enemy.isBoss) {
            val lineColor = when (enemy.kind) {
                EnemyKind.BRUTE, EnemyKind.FIRE_IMP -> EmberOrange
                EnemyKind.VOID_MAGE, EnemyKind.SPIDER -> Color(0xFFD946EF)
                else -> HealthCrimson
            }
            drawLine(
                color = lineColor.copy(alpha = 0.45f + 0.45f * progress),
                start = Offset(enemy.x, enemy.y),
                end = Offset(enemy.telegraphX, enemy.telegraphY),
                strokeWidth = if (enemy.kind == EnemyKind.BRUTE) 14f else 4f,
                pathEffect = if (enemy.kind == EnemyKind.BRUTE) null else dashEffect,
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawLootItems(items: List<MapLoot>, elapsedTime: Float) {
    for (item in items) {
        val bobY = sin(elapsedTime * 5f + item.bobPhase) * 4f
        val coinFrame = ((elapsedTime * 6f + item.bobPhase).toInt()) % PixelArtAtlas.goldCoinFrames.size
        val bmp = when (item.kind) {
            LootKind.POTION_HP -> PixelArtAtlas.potionHpSprite
            LootKind.GOLD_COIN -> PixelArtAtlas.goldCoinFrames[coinFrame]
            LootKind.FRENZY_SHARD -> PixelArtAtlas.frenzyShardSprite
        }
        val glowColor = when (item.kind) {
            LootKind.POTION_HP -> Color(0xFF38D399)
            LootKind.GOLD_COIN -> HeroGold
            LootKind.FRENZY_SHARD -> BladeCyan
        }
        drawCircle(
            color = glowColor.copy(alpha = 0.24f),
            radius = 20f,
            center = Offset(item.x, item.y + bobY),
        )
        drawOval(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(item.x - 9f, item.y + 10f),
            size = Size(18f, 6f),
        )
        drawPixelSprite(
            image = bmp,
            centerX = item.x,
            centerY = item.y + bobY,
            drawSize = 26f,
            flipX = false,
        )
    }
}

private fun DrawScope.drawAfterimages(
    afterimages: List<AfterimageGhost>,
    knightSprites: DarkKnightSpriteSet,
) {
    val img = knightSprites.rightFrames[0]
    for (ghost in afterimages) {
        val alpha = (ghost.life / ghost.maxLife).coerceIn(0f, 1f) * 0.48f
        drawPixelSprite(
            image = img,
            centerX = ghost.x,
            centerY = ghost.y,
            drawSize = 72f,
            flipX = ghost.facingLeft,
            colorFilter = ColorFilter.tint(Color(ghost.tintArgb).copy(alpha = alpha), BlendMode.SrcAtop),
            alpha = alpha,
            filterQuality = FilterQuality.Medium,
        )
    }
}

private fun mobMoveDrawSize(kind: EnemyKind): Float = when (kind) {
    EnemyKind.SLIME -> 94f
    EnemyKind.BAT, EnemyKind.SPIDER -> 112f
    EnemyKind.CULTIST, EnemyKind.SKELETON, EnemyKind.ZOMBIE, EnemyKind.FIRE_IMP, EnemyKind.VOID_MAGE -> 106f
    EnemyKind.WEREWOLF, EnemyKind.IRON_KNIGHT -> 122f
    EnemyKind.BRUTE -> 142f
    else -> 106f
}

private fun DrawScope.drawEnemiesAndHealthBars(
    enemies: List<RpgEnemy>,
    elapsedTime: Float,
    mobSprites: Map<EnemyKind, MobSpriteSet>,
    uiAssets: PixelUiSheetBundle,
    particleAtlas: List<List<ImageBitmap>>,
    dmgPaint: Paint,
) {
    for (enemy in enemies) {
        drawOval(
            color = Color.Black.copy(alpha = 0.44f),
            topLeft = Offset(enemy.x - enemy.radius * 0.90f, enemy.y + enemy.radius * 0.55f),
            size = Size(enemy.radius * 1.8f, enemy.radius * 0.58f),
        )

        // Draw Status Particles around enemy if affected
        val enemyStatuses = buildList {
            if (enemy.poisonTimer > 0f) add(Triple(StatusEffectType.POISON, enemy.poisonTimer, 4))
            if (enemy.burnTimer > 0f) add(Triple(StatusEffectType.BURN, enemy.burnTimer, 5))
            if (enemy.bleedTimer > 0f) add(Triple(StatusEffectType.BLEED, enemy.bleedTimer, 1))
            if (enemy.curseTimer > 0f) add(Triple(StatusEffectType.CURSE, enemy.curseTimer, 0))
        }
        if (enemyStatuses.isNotEmpty() && particleAtlas.isNotEmpty()) {
            drawStatusParticlesAndDurations(
                x = enemy.x,
                y = enemy.y,
                radius = enemy.radius,
                elapsedTime = elapsedTime,
                particleAtlas = particleAtlas,
                statuses = enemyStatuses,
                dmgPaint = dmgPaint,
            )
        }

        if (enemy.isBoss) {
            val spriteSize = enemy.radius * 2.65f
            if (enemy.enraged) {
                val pulse = 1f + 0.08f * sin(elapsedTime * 12f)
                drawCircle(
                    color = HealthCrimson.copy(alpha = 0.26f),
                    radius = enemy.radius * 1.65f * pulse,
                    center = Offset(enemy.x, enemy.y),
                )
            }
            val img = when (enemy.kind) {
                EnemyKind.BOSS_KRAG -> PixelArtAtlas.bossKragSprite
                EnemyKind.BOSS_MALAKOR -> PixelArtAtlas.bossMalakorSprite
                else -> PixelArtAtlas.bossIgnisSprite
            }
            val bobOffset = sin(enemy.animTimer) * 3.5f
            val flashFilter = if (enemy.hitFlashTimer > 0f) {
                ColorFilter.tint(Color.White.copy(alpha = 0.82f), BlendMode.SrcAtop)
            } else null

            drawPixelSprite(
                image = img,
                centerX = enemy.x,
                centerY = enemy.y + bobOffset,
                drawSize = spriteSize,
                flipX = enemy.facingLeft,
                colorFilter = flashFilter,
            )

            val barWidth = 84f
            val barHeight = 7f
            val barLeft = enemy.x - barWidth / 2f
            val barTop = enemy.y - spriteSize * 0.56f - 8f
            val ratio = (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f)

            drawRect(
                color = Color(0xFF0A0812),
                topLeft = Offset(barLeft - 1.5f, barTop - 1.5f),
                size = Size(barWidth + 3f, barHeight + 3f),
            )
            drawRect(
                color = Color(0xFF2D1924),
                topLeft = Offset(barLeft, barTop),
                size = Size(barWidth, barHeight),
            )
            drawRect(
                color = HeroGold,
                topLeft = Offset(barLeft, barTop),
                size = Size(barWidth * ratio, barHeight),
            )
            drawEnemyStatusIcons(enemy, barTop - 16f, uiAssets)
            continue
        }

        val spriteSet = mobSprites[enemy.kind]
        val isAttacking = enemy.attackAnimTimer > 0f ||
            enemy.aiState == EnemyAiState.WINDUP_ATTACK ||
            enemy.aiState == EnemyAiState.CHARGING
        val baseMoveSize = mobMoveDrawSize(enemy.kind)

        val (img, flipX, drawSize) = if (spriteSet != null) {
            if (isAttacking) {
                val atkIdx = if (enemy.attackAnimTimer > 0f) {
                    val prog = 1f - (enemy.attackAnimTimer / 0.46f).coerceIn(0f, 1f)
                    (prog * spriteSet.attackFrames.size).toInt().coerceIn(0, spriteSet.attackFrames.lastIndex)
                } else if (enemy.aiState == EnemyAiState.CHARGING) {
                    (2 + (enemy.animTimer.toInt() % 3)).coerceAtMost(spriteSet.attackFrames.lastIndex)
                } else {
                    ((enemy.animTimer.toInt()) % 2).coerceAtMost(spriteSet.attackFrames.lastIndex)
                }
                val atkScale = if (enemy.kind == EnemyKind.SPIDER) 1.0f else 1.333f
                Triple(spriteSet.attackFrames[atkIdx], enemy.facingLeft, baseMoveSize * atkScale)
            } else {
                val walkIdx = if (enemy.kind == EnemyKind.BAT) {
                    (enemy.animTimer.toInt() / 2) % 2
                } else {
                    (enemy.animTimer.toInt()) % 3
                }
                val vx = enemy.vx
                val vy = enemy.vy
                val dirFrames = when {
                    abs(vx) >= abs(vy) * 0.78f -> if (vx < 0f || (abs(vx) < 1f && enemy.facingLeft)) {
                        spriteSet.leftFrames
                    } else {
                        spriteSet.rightFrames
                    }
                    vy < 0f -> spriteSet.upFrames
                    else -> spriteSet.downFrames
                }
                Triple(dirFrames[walkIdx % dirFrames.size], false, baseMoveSize)
            }
        } else {
            Triple(PixelArtAtlas.goblinFrames[0], enemy.facingLeft, baseMoveSize)
        }

        val bobOffset = if (isAttacking) 0f else sin(enemy.animTimer * 1.4f) * 2.0f
        val statusTint = when {
            enemy.hitFlashTimer > 0f -> ColorFilter.tint(Color.White.copy(alpha = 0.80f), BlendMode.SrcAtop)
            enemy.poisonTimer > 0f -> ColorFilter.tint(Color(0xFF4ADE80).copy(alpha = 0.20f), BlendMode.SrcAtop)
            enemy.burnTimer > 0f -> ColorFilter.tint(Color(0xFFFF7B00).copy(alpha = 0.22f), BlendMode.SrcAtop)
            enemy.curseTimer > 0f -> ColorFilter.tint(Color(0xFFC026D3).copy(alpha = 0.20f), BlendMode.SrcAtop)
            else -> null
        }

        drawPixelSprite(
            image = img,
            centerX = enemy.x,
            centerY = enemy.y - drawSize * 0.16f + bobOffset,
            drawSize = drawSize,
            flipX = flipX,
            colorFilter = statusTint,
            filterQuality = FilterQuality.Medium,
        )

        val topAnchor = enemy.y - drawSize * 0.56f
        if (enemy.hp < enemy.maxHp) {
            val barWidth = (enemy.radius * 2.0f).coerceIn(42f, 64f)
            val barHeight = 5f
            val barLeft = enemy.x - barWidth / 2f
            val barTop = topAnchor
            val ratio = (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f)

            drawRect(
                color = Color(0xFF0A0812),
                topLeft = Offset(barLeft - 1.5f, barTop - 1.5f),
                size = Size(barWidth + 3f, barHeight + 3f),
            )
            drawRect(
                color = Color(0xFF2D1924),
                topLeft = Offset(barLeft, barTop),
                size = Size(barWidth, barHeight),
            )
            drawRect(
                color = HealthCrimson,
                topLeft = Offset(barLeft, barTop),
                size = Size(barWidth * ratio, barHeight),
            )
        }
        drawEnemyStatusIcons(enemy, topAnchor - 15f, uiAssets)
    }
}

private fun DrawScope.drawStatusParticlesAndDurations(
    x: Float,
    y: Float,
    radius: Float,
    elapsedTime: Float,
    particleAtlas: List<List<ImageBitmap>>,
    statuses: List<Triple<StatusEffectType, Float, Int>>,
    dmgPaint: Paint,
) {
    if (statuses.isEmpty() || particleAtlas.isEmpty()) return
    val pRow = (elapsedTime * 8f).toInt() % 9
    var idx = 0
    for ((type, timer, rowIdx) in statuses) {
        if (timer <= 0f) continue
        val row = particleAtlas.getOrNull(rowIdx)
        if (row != null && row.isNotEmpty()) {
            val pBmp = row[pRow % row.size]
            val angle = elapsedTime * 3.2f + idx * (2f * PI.toFloat() / statuses.size)
            val px = x + cos(angle) * (radius + 14f)
            val py = y + sin(angle) * (radius + 14f) - 6f
            drawImage(
                image = pBmp,
                dstOffset = IntOffset((px - 14f).roundToInt(), (py - 14f).roundToInt()),
                dstSize = IntSize(28, 28),
                filterQuality = FilterQuality.None,
            )
        }
        idx++
    }

    val textParts = statuses.filter { it.second > 0f }.map { "${it.first.label.take(3)}:${ceil(it.second).toInt()}s" }
    if (textParts.isNotEmpty()) {
        val labelStr = textParts.joinToString(" ")
        dmgPaint.color = android.graphics.Color.argb(220, 245, 242, 233)
        dmgPaint.textSize = 11f
        drawContext.canvas.nativeCanvas.drawText(
            labelStr,
            x,
            y - radius - 18f,
            dmgPaint,
        )
    }
}

private fun DrawScope.drawEnemyStatusIcons(
    enemy: RpgEnemy,
    yTop: Float,
    uiAssets: PixelUiSheetBundle,
) {
    val active = buildList {
        if (enemy.poisonTimer > 0f) add(PixelUiAssets.ICON_STATUS_POISON)
        if (enemy.burnTimer > 0f) add(PixelUiAssets.ICON_SKILL_FIRE)
        if (enemy.bleedTimer > 0f) add(PixelUiAssets.ICON_STATUS_BLEED)
        if (enemy.curseTimer > 0f) add(PixelUiAssets.ICON_STATUS_CURSE)
    }
    if (active.isEmpty()) return
    val iconSize = 13f
    val gap = 2f
    val totalW = active.size * iconSize + (active.size - 1) * gap
    var x = enemy.x - totalW / 2f
    for (iconIdx in active) {
        val bmp = uiAssets.icon(iconIdx)
        if (bmp != null) {
            drawImage(
                image = bmp,
                dstOffset = IntOffset(x.roundToInt(), yTop.roundToInt()),
                dstSize = IntSize(iconSize.roundToInt(), iconSize.roundToInt()),
                filterQuality = FilterQuality.None,
            )
        }
        x += iconSize + gap
    }
}

private fun selectHeroSpriteAndFlip(
    hero: RpgHero,
    sprites: DarkKnightSpriteSet,
    elapsedTime: Float,
): Pair<ImageBitmap, Boolean> {
    if (hero.spinSlashTimer > 0f) {
        val idx = ((elapsedTime * 15f).toInt()) % sprites.attackFrames.size
        val flip = ((elapsedTime * 8f).toInt()) % 2 == 1
        return sprites.attackFrames[idx] to flip
    }
    if (hero.swingTimer > 0f) {
        val progress = 1f - (hero.swingTimer / hero.swingDuration).coerceIn(0f, 1f)
        val idx = when {
            progress < 0.30f -> 0
            progress < 0.65f -> 1
            else -> 2
        }.coerceAtMost(sprites.attackFrames.lastIndex)
        val swingMidAngle = (hero.swingStartAngle + hero.swingEndAngle) * 0.5f
        val flip = if (abs(cos(swingMidAngle)) > 0.12f) cos(swingMidAngle) < 0f else hero.facingLeft
        return sprites.attackFrames[idx] to flip
    }

    val frameIdx = if (hero.isMoving) (hero.walkAnimTimer.toInt()) % 4 else 0
    val fx = cos(hero.facingAngle)
    val fy = sin(hero.facingAngle)
    return when {
        abs(fx) >= abs(fy) * 0.78f -> {
            sprites.rightFrames[frameIdx % sprites.rightFrames.size] to (fx < 0f)
        }
        fy < 0f -> sprites.upFrames[frameIdx % sprites.upFrames.size] to false
        else -> sprites.downFrames[frameIdx % sprites.downFrames.size] to false
    }
}

private fun DrawScope.drawHeroAndSword(
    viewModel: GameViewModel,
    uiState: RpgUiState,
    knightSprites: DarkKnightSpriteSet,
    particleAtlas: List<List<ImageBitmap>>,
    dmgPaint: Paint,
) {
    val hero = viewModel.hero
    val swordTier = uiState.equippedSword
    val armorTier = uiState.equippedArmor
    val slashColor = Color(swordTier.trailColorArgb)

    val heroStatuses = buildList {
        if (hero.poisonTimer > 0f) add(Triple(StatusEffectType.POISON, hero.poisonTimer, 4))
        if (hero.burnTimer > 0f) add(Triple(StatusEffectType.BURN, hero.burnTimer, 5))
        if (hero.bleedTimer > 0f) add(Triple(StatusEffectType.BLEED, hero.bleedTimer, 1))
        if (hero.curseTimer > 0f) add(Triple(StatusEffectType.CURSE, hero.curseTimer, 0))
        if (hero.wardTimer > 0f) add(Triple(StatusEffectType.WARD, hero.wardTimer, 2))
    }
    if (heroStatuses.isNotEmpty() && particleAtlas.isNotEmpty()) {
        drawStatusParticlesAndDurations(
            x = hero.x,
            y = hero.y,
            radius = hero.radius,
            elapsedTime = viewModel.elapsedTime,
            particleAtlas = particleAtlas,
            statuses = heroStatuses,
            dmgPaint = dmgPaint,
        )
    }

    val heroRingColor = when {
        hero.wardTimer > 0f -> BladeCyan
        hero.poisonTimer > 0f -> Color(0xFF4ADE80)
        hero.burnTimer > 0f -> EmberOrange
        armorTier != ArmorTier.APPRENTICE -> Color(armorTier.accentArgb)
        uiState.heroClass == HeroClass.BLADEMASTER -> BladeCyan
        else -> HeroGold
    }
    drawOval(
        color = heroRingColor.copy(alpha = 0.24f),
        topLeft = Offset(hero.x - 27f, hero.y + 11f),
        size = Size(54f, 18f),
    )
    drawOval(
        color = heroRingColor.copy(alpha = 0.78f),
        topLeft = Offset(hero.x - 27f, hero.y + 11f),
        size = Size(54f, 18f),
        style = Stroke(width = 2.0f),
    )

    if (hero.invulnTimer <= 0f || ((viewModel.elapsedTime * 18f).toInt() % 2 != 0)) {
        drawOval(
            color = Color.Black.copy(alpha = 0.55f),
            topLeft = Offset(hero.x - 21f, hero.y + 14f),
            size = Size(42f, 13f),
        )

        if (hero.frenzyTimer > 0f) {
            drawCircle(
                color = BladeCyan.copy(alpha = 0.16f),
                radius = hero.radius * 1.9f,
                center = Offset(hero.x, hero.y),
            )
        }

        val (heroImg, spriteFlipX) = selectHeroSpriteAndFlip(
            hero = hero,
            sprites = knightSprites,
            elapsedTime = viewModel.elapsedTime,
        )
        val bobY = if (hero.isMoving && hero.swingTimer <= 0f) {
            sin(hero.walkAnimTimer * 2f) * 2.2f
        } else {
            sin(viewModel.elapsedTime * 3.5f) * 1.1f
        }
        val squashScaleX = if (hero.hitSquashTimer > 0f) 1.16f else if (hero.dashTimer > 0f) 1.14f else 1f
        val squashScaleY = if (hero.hitSquashTimer > 0f) 0.85f else if (hero.dashTimer > 0f) 0.88f else 1f

        scale(scaleX = squashScaleX, scaleY = squashScaleY, pivot = Offset(hero.x, hero.y)) {
            drawPixelSprite(
                image = heroImg,
                centerX = hero.x,
                centerY = hero.y - 10f + bobY,
                drawSize = 84f,
                flipX = spriteFlipX,
                colorFilter = null,
                filterQuality = FilterQuality.Medium,
            )
        }
    }

    val wideLv = uiState.activeUpgrades[LoopUpgradeId.WIDE_ARC] ?: 0
    val swordRange = (uiState.heroClass.baseSwordRange + swordTier.rangeBonus) * (1f + wideLv * 0.20f)
    val swordImg = PixelArtAtlas.swordForTier(swordTier)

    if (hero.spinSlashTimer > 0f) {
        val t = 1f - (hero.spinSlashTimer / 0.40f).coerceIn(0f, 1f)
        val spinRadius = swordRange * 1.38f
        val spinAngleDeg = t * 720f
        drawCircle(
            color = slashColor.copy(alpha = (1f - t) * 0.36f),
            radius = spinRadius,
            center = Offset(hero.x, hero.y),
            style = Stroke(width = 20f * (1f - t * 0.45f)),
        )
        drawCircle(
            color = BladeWhite.copy(alpha = (1f - t) * 0.90f),
            radius = spinRadius * 0.92f,
            center = Offset(hero.x, hero.y),
            style = Stroke(width = 5f),
        )
        rotate(degrees = spinAngleDeg, pivot = Offset(hero.x, hero.y)) {
            drawPixelSprite(
                image = swordImg,
                centerX = hero.x,
                centerY = hero.y - 46f,
                drawSize = 48f,
                flipX = false,
            )
        }
    }

    if (hero.swingTimer > 0f) {
        val progress = 1f - (hero.swingTimer / hero.swingDuration).coerceIn(0f, 1f)
        val eased = 1f - (1f - progress) * (1f - progress)
        val currentAngle = hero.swingStartAngle + (hero.swingEndAngle - hero.swingStartAngle) * eased
        val alpha = (1f - progress * 0.50f).coerceIn(0f, 1f)

        val tailAngle = hero.swingStartAngle + (currentAngle - hero.swingStartAngle) * (progress * 0.45f)
        val outerR = swordRange * 0.94f
        val innerR = swordRange * 0.54f
        val crescentPath = buildCrescentSlashPath(
            cx = hero.x,
            cy = hero.y,
            startAngle = tailAngle,
            endAngle = currentAngle,
            innerR = innerR,
            outerR = outerR,
        )
        drawPath(path = crescentPath, color = slashColor.copy(alpha = alpha * 0.55f))

        val coreCrescent = buildCrescentSlashPath(
            cx = hero.x,
            cy = hero.y,
            startAngle = tailAngle + (currentAngle - tailAngle) * 0.25f,
            endAngle = currentAngle,
            innerR = swordRange * 0.72f,
            outerR = outerR * 0.98f,
        )
        drawPath(path = coreCrescent, color = BladeWhite.copy(alpha = alpha * 0.92f))

        val swordRotDeg = currentAngle * (180f / PI.toFloat()) + 90f
        rotate(degrees = swordRotDeg, pivot = Offset(hero.x, hero.y)) {
            drawPixelSprite(
                image = swordImg,
                centerX = hero.x,
                centerY = hero.y - 42f,
                drawSize = 48f,
                flipX = false,
            )
        }
    } else if (hero.spinSlashTimer <= 0f) {
        val idleOffset = if (hero.facingLeft) -20f else 20f
        val idleTilt = if (hero.facingLeft) -30f else 30f
        val carryBob = sin(viewModel.elapsedTime * 5f) * 2f
        rotate(degrees = idleTilt, pivot = Offset(hero.x + idleOffset, hero.y + 4f)) {
            drawPixelSprite(
                image = swordImg,
                centerX = hero.x + idleOffset,
                centerY = hero.y - 8f + carryBob,
                drawSize = 34f,
                flipX = hero.facingLeft,
            )
        }
    }

    val orbitalCount = (uiState.activeUpgrades[LoopUpgradeId.ORBITAL_BLADE] ?: 0).coerceAtMost(4)
    if (orbitalCount > 0) {
        val orbitRadius = 74f
        for (i in 0 until orbitalCount) {
            val angle = hero.orbitalAngle + i * (2f * PI.toFloat() / orbitalCount)
            val bx = hero.x + cos(angle) * orbitRadius
            val by = hero.y + sin(angle) * orbitRadius
            val rotDeg = angle * (180f / PI.toFloat()) + 180f
            drawCircle(
                color = slashColor.copy(alpha = 0.28f),
                radius = 18f,
                center = Offset(bx, by),
            )
            rotate(degrees = rotDeg, pivot = Offset(bx, by)) {
                drawPixelSprite(
                    image = swordImg,
                    centerX = bx,
                    centerY = by,
                    drawSize = 32f,
                    flipX = false,
                )
            }
        }
    }
}

private fun buildCrescentSlashPath(
    cx: Float,
    cy: Float,
    startAngle: Float,
    endAngle: Float,
    innerR: Float,
    outerR: Float,
): Path {
    val steps = 12
    val path = Path()
    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val a = startAngle + (endAngle - startAngle) * t
        val r = innerR + (outerR - innerR) * t
        val px = cx + cos(a) * r
        val py = cy + sin(a) * r
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    for (i in steps downTo 0) {
        val t = i.toFloat() / steps
        val a = startAngle + (endAngle - startAngle) * t
        val r = innerR + (outerR - innerR) * (t * 0.45f)
        val px = cx + cos(a) * r
        val py = cy + sin(a) * r
        path.lineTo(px, py)
    }
    path.close()
    return path
}

private fun DrawScope.drawHeroSlashProjectiles(projectiles: List<HeroSlashProjectile>) {
    for (p in projectiles) {
        val deg = p.angle * (180f / PI.toFloat())
        val c = Color(p.colorArgb)
        rotate(degrees = deg, pivot = Offset(p.x, p.y)) {
            drawArc(
                color = c,
                startAngle = -58f,
                sweepAngle = 116f,
                useCenter = false,
                topLeft = Offset(p.x - p.radius, p.y - p.radius),
                size = Size(p.radius * 2f, p.radius * 2f),
                style = Stroke(width = 9f, cap = StrokeCap.Round),
            )
            drawArc(
                color = BladeWhite,
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(p.x - p.radius * 0.85f, p.y - p.radius * 0.85f),
                size = Size(p.radius * 1.7f, p.radius * 1.7f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round),
            )
        }
    }
}

private fun DrawScope.drawEnemyProjectiles(projectiles: List<EnemyProjectile>) {
    for (p in projectiles) {
        val c = Color(p.colorArgb)
        drawCircle(color = c.copy(alpha = 0.35f), radius = p.radius * 1.75f, center = Offset(p.x, p.y))
        drawCircle(color = c, radius = p.radius, center = Offset(p.x, p.y))
        drawCircle(color = Color.White, radius = p.radius * 0.45f, center = Offset(p.x, p.y))
    }
}

private fun DrawScope.drawPixelParticles(particles: List<PixelParticle>) {
    for (p in particles) {
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val s = p.sizePx * (0.4f + 0.6f * alpha)
        drawRect(
            color = Color(p.colorArgb).copy(alpha = alpha),
            topLeft = Offset(p.x - s / 2f, p.y - s / 2f),
            size = Size(s, s),
        )
    }
}

private fun DrawScope.drawDamagePopups(
    popups: List<DamageNumberPopup>,
    paint: Paint,
    uiAssets: PixelUiSheetBundle,
) {
    for (popup in popups) {
        val alpha = (popup.life / popup.maxLife).coerceIn(0f, 1f)
        val isPureNumeric = popup.text.isNotEmpty() && popup.text.all { it in '0'..'9' || it == '+' || it == '-' }
        if (isPureNumeric && uiAssets.dmgRows.isNotEmpty()) {
            val charW = if (popup.isCrit) 16f else 13f
            val charH = if (popup.isCrit) 18f else 15f
            val spacing = if (popup.isCrit) -1f else -1f
            val totalW = popup.text.length * (charW + spacing)
            var cursorX = popup.x - totalW / 2f
            val yTop = popup.y - charH
            for (ch in popup.text) {
                val glyph = uiAssets.damageGlyph(popup.style, ch)
                if (glyph != null) {
                    drawImage(
                        image = glyph,
                        dstOffset = IntOffset(cursorX.roundToInt(), yTop.roundToInt()),
                        dstSize = IntSize(charW.roundToInt(), charH.roundToInt()),
                        alpha = alpha,
                        filterQuality = FilterQuality.None,
                    )
                }
                cursorX += charW + spacing
            }
        } else {
            paint.color = android.graphics.Color.argb(
                (alpha * 255).toInt(),
                ((popup.colorArgb shr 16) and 0xFF).toInt(),
                ((popup.colorArgb shr 8) and 0xFF).toInt(),
                (popup.colorArgb and 0xFF).toInt(),
            )
            paint.textSize = if (popup.isCrit) 22f else 16f
            drawContext.canvas.nativeCanvas.drawText(
                popup.text,
                popup.x,
                popup.y,
                paint,
            )
        }
    }
}

private fun DrawScope.drawPixelSprite(
    image: ImageBitmap,
    centerX: Float,
    centerY: Float,
    drawSize: Float,
    flipX: Boolean,
    colorFilter: ColorFilter? = null,
    alpha: Float = 1f,
    filterQuality: FilterQuality = FilterQuality.None,
) {
    val half = drawSize / 2f
    val dstSize = IntSize(drawSize.roundToInt(), drawSize.roundToInt())
    if (flipX) {
        scale(scaleX = -1f, scaleY = 1f, pivot = Offset(centerX, centerY)) {
            drawImage(
                image = image,
                dstOffset = IntOffset((centerX - half).roundToInt(), (centerY - half).roundToInt()),
                dstSize = dstSize,
                filterQuality = filterQuality,
                colorFilter = colorFilter,
                alpha = alpha,
            )
        }
    } else {
        drawImage(
            image = image,
            dstOffset = IntOffset((centerX - half).roundToInt(), (centerY - half).roundToInt()),
            dstSize = dstSize,
            filterQuality = filterQuality,
            colorFilter = colorFilter,
            alpha = alpha,
        )
    }
}
