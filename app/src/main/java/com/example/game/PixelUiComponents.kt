package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DungeonObsidian
import com.example.ui.theme.DungeonStoneDark
import com.example.ui.theme.HeroGold
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMutedSlate
import kotlin.math.roundToInt

enum class PixelPanelStyle {
    BLIGHT_PURPLE,
    RUSTED_BLOOD,
    VENOM_STONE,
    TRANSLUCENT_STONE,
    DIALOG_BOX,
    TOOLTIP,
}

enum class PixelButtonVariant {
    PURPLE,
    IRON,
    BLOOD,
    VENOM,
}

@Composable
fun rememberPixelUiBundle(): PixelUiSheetBundle {
    val context = LocalContext.current
    return remember(context) { PixelUiAssets.get(context) }
}

/**
 * Draws an ImageBitmap as a crisp pixel-art 9-slice grid using FilterQuality.None,
 * keeping corners/borders sharp while stretching only the inner stone regions.
 */
fun DrawScope.drawNineSlice(
    image: ImageBitmap,
    srcCapLeft: Int,
    srcCapTop: Int,
    srcCapRight: Int,
    srcCapBottom: Int,
    dstBorderScale: Float = 1.0f,
    alpha: Float = 1f,
) {
    val sw = image.width
    val sh = image.height
    val dw = size.width.roundToInt().coerceAtLeast(1)
    val dh = size.height.roundToInt().coerceAtLeast(1)
    if (sw <= 2 || sh <= 2) return

    val scl = srcCapLeft.coerceIn(1, sw / 3)
    val scr = srcCapRight.coerceIn(1, sw / 3)
    val sct = srcCapTop.coerceIn(1, sh / 3)
    val scb = srcCapBottom.coerceIn(1, sh / 3)

    val rawDcl = (scl * dstBorderScale).roundToInt().coerceAtLeast(1)
    val rawDcr = (scr * dstBorderScale).roundToInt().coerceAtLeast(1)
    val rawDct = (sct * dstBorderScale).roundToInt().coerceAtLeast(1)
    val rawDcb = (scb * dstBorderScale).roundToInt().coerceAtLeast(1)

    val dcl = rawDcl.coerceAtMost(dw / 2)
    val dcr = rawDcr.coerceAtMost(dw - dcl)
    val dct = rawDct.coerceAtMost(dh / 2)
    val dcb = rawDcb.coerceAtMost(dh - dct)

    val sx = intArrayOf(0, scl, sw - scr, sw)
    val sy = intArrayOf(0, sct, sh - scb, sh)
    val dx = intArrayOf(0, dcl, dw - dcr, dw)
    val dy = intArrayOf(0, dct, dh - dcb, dh)

    for (r in 0..2) {
        val srcH = sy[r + 1] - sy[r]
        val dstH = dy[r + 1] - dy[r]
        if (srcH <= 0 || dstH <= 0) continue
        for (c in 0..2) {
            val srcW = sx[c + 1] - sx[c]
            val dstW = dx[c + 1] - dx[c]
            if (srcW <= 0 || dstW <= 0) continue
            drawImage(
                image = image,
                srcOffset = IntOffset(sx[c], sy[r]),
                srcSize = IntSize(srcW, srcH),
                dstOffset = IntOffset(dx[c], dy[r]),
                dstSize = IntSize(dstW, dstH),
                alpha = alpha,
                filterQuality = FilterQuality.None,
            )
        }
    }
}

@Composable
fun PixelPanel(
    bundle: PixelUiSheetBundle,
    style: PixelPanelStyle,
    modifier: Modifier = Modifier,
    contentPadding: Dp = 14.dp,
    alpha: Float = 1f,
    content: @Composable BoxScope.() -> Unit,
) {
    val bgBitmap = when (style) {
        PixelPanelStyle.BLIGHT_PURPLE -> bundle.panelBlightPurple
        PixelPanelStyle.RUSTED_BLOOD -> bundle.panelRustedBlood
        PixelPanelStyle.VENOM_STONE -> bundle.panelVenomStone
        PixelPanelStyle.TRANSLUCENT_STONE -> bundle.panelTranslucentStone
        PixelPanelStyle.DIALOG_BOX -> bundle.dialogBox
        PixelPanelStyle.TOOLTIP -> bundle.tooltipBg
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            if (bgBitmap != null) {
                val borderScale = (density * 0.68f).coerceIn(1.1f, 2.2f)
                when (style) {
                    PixelPanelStyle.DIALOG_BOX -> drawNineSlice(
                        image = bgBitmap,
                        srcCapLeft = 24,
                        srcCapTop = 40,
                        srcCapRight = 24,
                        srcCapBottom = 22,
                        dstBorderScale = borderScale,
                        alpha = alpha,
                    )
                    PixelPanelStyle.TOOLTIP -> drawNineSlice(
                        image = bgBitmap,
                        srcCapLeft = 16,
                        srcCapTop = 16,
                        srcCapRight = 16,
                        srcCapBottom = 16,
                        dstBorderScale = borderScale,
                        alpha = alpha,
                    )
                    else -> drawNineSlice(
                        image = bgBitmap,
                        srcCapLeft = 22,
                        srcCapTop = 22,
                        srcCapRight = 22,
                        srcCapBottom = 22,
                        dstBorderScale = borderScale,
                        alpha = alpha,
                    )
                }
            } else {
                drawRect(DungeonStoneDark.copy(alpha = 0.9f * alpha))
            }
        }
        Box(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun PixelSpriteIcon(
    bundle: PixelUiSheetBundle,
    iconIndex: Int,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    contentDescription: String? = null,
) {
    val bmp = bundle.icon(iconIndex)
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }
    Canvas(
        modifier = semanticsModifier.size(size)
    ) {
        if (bmp != null) {
            drawImage(
                image = bmp,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()),
                alpha = alpha,
                filterQuality = FilterQuality.None,
            )
        }
    }
}

@Composable
fun PixelArrowIcon(
    bundle: PixelUiSheetBundle,
    direction: Int, // 0=up, 1=right, 2=down, 3=left
    size: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    val bmp = when (direction) {
        0 -> bundle.arrowUp
        1 -> bundle.arrowRight
        2 -> bundle.arrowDown
        else -> bundle.arrowLeft
    }
    Canvas(modifier = modifier.size(size)) {
        if (bmp != null) {
            drawImage(
                image = bmp,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()),
                filterQuality = FilterQuality.None,
            )
        }
    }
}

@Composable
fun PixelButton(
    bundle: PixelUiSheetBundle,
    text: String,
    variant: PixelButtonVariant,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    iconIndex: Int? = null,
    textColor: Color? = null,
    testTag: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val bmp = when (variant) {
        PixelButtonVariant.PURPLE -> when {
            !enabled -> bundle.btnPurpleDisabled
            pressed -> bundle.btnPurplePressed
            selected -> bundle.btnPurpleSelected
            else -> bundle.btnPurpleNormal
        }
        PixelButtonVariant.IRON -> when {
            !enabled -> bundle.btnIronDisabled
            pressed -> bundle.btnIronPressed
            selected -> bundle.btnIronSelected
            else -> bundle.btnIronNormal
        }
        PixelButtonVariant.BLOOD -> when {
            !enabled -> bundle.btnBloodDisabled
            pressed -> bundle.btnBloodPressed
            selected -> bundle.btnBloodSelected
            else -> bundle.btnBloodNormal
        }
        PixelButtonVariant.VENOM -> when {
            !enabled -> bundle.btnVenomDisabled
            pressed -> bundle.btnVenomPressed
            selected -> bundle.btnVenomSelected
            else -> bundle.btnVenomNormal
        }
    }

    val resolvedTextColor = textColor ?: when {
        !enabled -> TextMutedSlate.copy(alpha = 0.55f)
        variant == PixelButtonVariant.BLOOD -> Color(0xFFFFE5B8)
        variant == PixelButtonVariant.VENOM -> Color(0xFFE7FFE8)
        variant == PixelButtonVariant.PURPLE -> Color(0xFFF3E2FF)
        else -> TextIvory
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            if (bmp != null) {
                val borderScale = (density * 0.58f).coerceIn(1.0f, 1.9f)
                drawNineSlice(
                    image = bmp,
                    srcCapLeft = 22,
                    srcCapTop = 12,
                    srcCapRight = 22,
                    srcCapBottom = 14,
                    dstBorderScale = borderScale,
                )
            } else {
                drawRect(if (enabled) DungeonStoneDark else DungeonObsidian)
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (iconIndex != null) {
                PixelSpriteIcon(
                    bundle = bundle,
                    iconIndex = iconIndex,
                    size = 18.dp,
                    alpha = if (enabled) 1f else 0.45f,
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = resolvedTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun PixelTab(
    bundle: PixelUiSheetBundle,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = HeroGold,
    testTag: String? = null,
) {
    val bmp = if (selected) bundle.tabActive else bundle.tabNormal
    Box(
        modifier = modifier
            .height(48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            if (bmp != null) {
                val borderScale = (density * 0.65f).coerceIn(1.1f, 2.0f)
                drawNineSlice(
                    image = bmp,
                    srcCapLeft = 14,
                    srcCapTop = 10,
                    srcCapRight = 14,
                    srcCapBottom = 8,
                    dstBorderScale = borderScale,
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) accentColor else TextMutedSlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
    }
}

@Composable
fun PixelItemSlot(
    bundle: PixelUiSheetBundle,
    rarity: ItemRarity,
    iconIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    equipped: Boolean = false,
    selected: Boolean = false,
    alpha: Float = 1f,
) {
    val rarityBg = bundle.raritySlot(rarity) ?: bundle.slotEmpty
    val overlay = when {
        equipped -> bundle.slotEquipped
        selected -> bundle.slotSelected
        else -> null
    }
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dst = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt())
            if (rarityBg != null) {
                drawImage(
                    image = rarityBg,
                    dstOffset = IntOffset.Zero,
                    dstSize = dst,
                    alpha = alpha,
                    filterQuality = FilterQuality.None,
                )
            }
            if (overlay != null) {
                drawImage(
                    image = overlay,
                    dstOffset = IntOffset.Zero,
                    dstSize = dst,
                    alpha = 0.88f * alpha,
                    filterQuality = FilterQuality.None,
                )
            }
        }
        PixelSpriteIcon(
            bundle = bundle,
            iconIndex = iconIndex,
            size = size * 0.56f,
            alpha = alpha,
        )
    }
}

@Composable
fun PixelIconBadgeButton(
    bundle: PixelUiSheetBundle,
    iconIndex: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    active: Boolean = true,
    useCloseSprite: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        if (useCloseSprite) {
            val closeBmp = if (pressed) bundle.btnCloseHover else bundle.btnCloseNormal
            Canvas(modifier = Modifier.size(size * 0.72f)) {
                if (closeBmp != null) {
                    drawImage(
                        image = closeBmp,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()),
                        filterQuality = FilterQuality.None,
                    )
                }
            }
        } else {
            val slotBmp = if (pressed) bundle.slotSelected else bundle.slotEmpty
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (slotBmp != null) {
                    drawImage(
                        image = slotBmp,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()),
                        alpha = if (active) 1f else 0.72f,
                        filterQuality = FilterQuality.None,
                    )
                }
            }
            PixelSpriteIcon(
                bundle = bundle,
                iconIndex = iconIndex,
                size = size * 0.52f,
                alpha = if (active) 1f else 0.55f,
            )
        }
    }
}

/**
 * Pixel-art RPG Resource Bar supporting:
 * - Standard 250x30 bar frame (`iconIndex == null`)
 * - 282x34 socketed icon + bar frame (`iconIndex != null`)
 * - Damage trail behind current value (`trailRatio` + `barTrailDamage`)
 */
@Composable
fun PixelResourceBar(
    bundle: PixelUiSheetBundle,
    valueRatio: Float,
    fillImage: ImageBitmap?,
    modifier: Modifier = Modifier,
    trailRatio: Float? = null,
    iconIndex: Int? = null,
    barHeight: Dp = 24.dp,
    overlayText: String? = null,
) {
    val clampedValue = valueRatio.coerceIn(0f, 1f)
    val clampedTrail = (trailRatio ?: clampedValue).coerceIn(clampedValue, 1f)

    Box(
        modifier = modifier.height(barHeight),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (iconIndex != null && bundle.barWithIconFrame != null) {
                // Socket sits on left 12.1% of 282px; fill bar spans 16.2%..96.8%, y=18%..82%
                val fillLeft = (w * 0.162f).roundToInt()
                val fillRight = (w * 0.968f).roundToInt()
                val fillTop = (h * 0.18f).roundToInt()
                val fillBottom = (h * 0.82f).roundToInt()
                val fillW = (fillRight - fillLeft).coerceAtLeast(1)
                val fillH = (fillBottom - fillTop).coerceAtLeast(1)

                // Dark interior behind socket and bar
                drawRect(
                    color = DungeonObsidian.copy(alpha = 0.88f),
                    topLeft = androidx.compose.ui.geometry.Offset(fillLeft.toFloat(), fillTop.toFloat()),
                    size = androidx.compose.ui.geometry.Size(fillW.toFloat(), fillH.toFloat()),
                )

                // Damage trail bar
                if (trailRatio != null && clampedTrail > clampedValue && bundle.barTrailDamage != null) {
                    val trailW = (fillW * clampedTrail).roundToInt().coerceAtLeast(1)
                    clipRect(
                        left = fillLeft.toFloat(),
                        top = fillTop.toFloat(),
                        right = (fillLeft + trailW).toFloat(),
                        bottom = fillBottom.toFloat(),
                    ) {
                        drawImage(
                            image = bundle.barTrailDamage,
                            dstOffset = IntOffset(fillLeft, fillTop),
                            dstSize = IntSize(fillW, fillH),
                            filterQuality = FilterQuality.None,
                        )
                    }
                }

                // Active resource fill
                if (fillImage != null && clampedValue > 0.005f) {
                    val activeW = (fillW * clampedValue).roundToInt().coerceAtLeast(1)
                    clipRect(
                        left = fillLeft.toFloat(),
                        top = fillTop.toFloat(),
                        right = (fillLeft + activeW).toFloat(),
                        bottom = fillBottom.toFloat(),
                    ) {
                        drawImage(
                            image = fillImage,
                            dstOffset = IntOffset(fillLeft, fillTop),
                            dstSize = IntSize(fillW, fillH),
                            filterQuality = FilterQuality.None,
                        )
                    }
                }

                // Ornate bar + socket frame over top
                drawImage(
                    image = bundle.barWithIconFrame,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                    filterQuality = FilterQuality.None,
                )

                // Pixel icon inside socket (x ≈ 0..12.1% of width)
                val iconBmp = bundle.icon(iconIndex)
                if (iconBmp != null) {
                    val iconSide = (h * 0.62f).roundToInt().coerceAtLeast(8)
                    val socketCenterX = w * 0.060f
                    val iconLeft = (socketCenterX - iconSide / 2f).roundToInt()
                    val iconTop = ((h - iconSide) / 2f).roundToInt()
                    drawImage(
                        image = iconBmp,
                        dstOffset = IntOffset(iconLeft, iconTop),
                        dstSize = IntSize(iconSide, iconSide),
                        filterQuality = FilterQuality.None,
                    )
                }
            } else {
                // Standard 250x30 bar: inner fill sits at 4%..96% x, 20%..80% y
                val fillLeft = (w * 0.04f).roundToInt()
                val fillRight = (w * 0.96f).roundToInt()
                val fillTop = (h * 0.20f).roundToInt()
                val fillBottom = (h * 0.80f).roundToInt()
                val fillW = (fillRight - fillLeft).coerceAtLeast(1)
                val fillH = (fillBottom - fillTop).coerceAtLeast(1)

                if (bundle.barBg != null) {
                    drawImage(
                        image = bundle.barBg,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                        filterQuality = FilterQuality.None,
                    )
                }

                if (trailRatio != null && clampedTrail > clampedValue && bundle.barTrailDamage != null) {
                    val trailW = (fillW * clampedTrail).roundToInt().coerceAtLeast(1)
                    clipRect(
                        left = fillLeft.toFloat(),
                        top = fillTop.toFloat(),
                        right = (fillLeft + trailW).toFloat(),
                        bottom = fillBottom.toFloat(),
                    ) {
                        drawImage(
                            image = bundle.barTrailDamage,
                            dstOffset = IntOffset(fillLeft, fillTop),
                            dstSize = IntSize(fillW, fillH),
                            filterQuality = FilterQuality.None,
                        )
                    }
                }

                if (fillImage != null && clampedValue > 0.005f) {
                    val activeW = (fillW * clampedValue).roundToInt().coerceAtLeast(1)
                    clipRect(
                        left = fillLeft.toFloat(),
                        top = fillTop.toFloat(),
                        right = (fillLeft + activeW).toFloat(),
                        bottom = fillBottom.toFloat(),
                    ) {
                        drawImage(
                            image = fillImage,
                            dstOffset = IntOffset(fillLeft, fillTop),
                            dstSize = IntSize(fillW, fillH),
                            filterQuality = FilterQuality.None,
                        )
                    }
                }

                if (bundle.barFrame != null) {
                    drawImage(
                        image = bundle.barFrame,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                        filterQuality = FilterQuality.None,
                    )
                }
            }
        }

        if (overlayText != null) {
            val startPad = if (iconIndex != null) barHeight * 0.95f else 6.dp
            Text(
                text = overlayText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = TextIvory,
                maxLines = 1,
                modifier = Modifier.padding(start = startPad, end = 6.dp),
            )
        }
    }
}

/**
 * Dark-fantasy glass RPG Orb Meter (HP Blood, MP Abyss, or Toxic Venom)
 * with liquid rise clipping and ornate glass highlight ring.
 */
@Composable
fun PixelOrbMeter(
    bundle: PixelUiSheetBundle,
    ratio: Float,
    emptyImg: ImageBitmap?,
    halfImg: ImageBitmap?,
    fullImg: ImageBitmap?,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp,
    badgeText: String? = null,
) {
    val clamped = ratio.coerceIn(0f, 1f)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fullW = this.size.width.roundToInt()
            val fullH = this.size.height.roundToInt()
            if (bundle.orbSocketBg != null) {
                drawImage(
                    image = bundle.orbSocketBg,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(fullW, fullH),
                    filterQuality = FilterQuality.None,
                )
            }

            // Inner liquid sphere occupies 9%..91% of the 100x100 socket
            val innerLeft = (this.size.width * 0.09f).roundToInt()
            val innerTop = (this.size.height * 0.09f).roundToInt()
            val innerW = (this.size.width * 0.82f).roundToInt().coerceAtLeast(1)
            val innerH = (this.size.height * 0.82f).roundToInt().coerceAtLeast(1)

            if (emptyImg != null) {
                drawImage(
                    image = emptyImg,
                    dstOffset = IntOffset(innerLeft, innerTop),
                    dstSize = IntSize(innerW, innerH),
                    filterQuality = FilterQuality.None,
                )
            }

            val activeFill = if (clamped > 0.55f) (fullImg ?: halfImg) else (halfImg ?: fullImg)
            if (activeFill != null && clamped > 0.02f) {
                val clipTop = innerTop + innerH * (1f - clamped)
                clipRect(
                    left = innerLeft.toFloat(),
                    top = clipTop,
                    right = (innerLeft + innerW).toFloat(),
                    bottom = (innerTop + innerH).toFloat(),
                ) {
                    drawImage(
                        image = activeFill,
                        dstOffset = IntOffset(innerLeft, innerTop),
                        dstSize = IntSize(innerW, innerH),
                        filterQuality = FilterQuality.None,
                    )
                }
            }

            if (bundle.orbFrameOverlay != null) {
                drawImage(
                    image = bundle.orbFrameOverlay,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(fullW, fullH),
                    filterQuality = FilterQuality.None,
                )
            }
        }

        if (badgeText != null) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = TextIvory,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp),
            )
        }
    }
}

@Composable
fun PixelCheckboxRow(
    bundle: PixelUiSheetBundle,
    checked: Boolean,
    label: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    iconIndex: Int? = null,
    testTag: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (iconIndex != null) {
                PixelSpriteIcon(bundle = bundle, iconIndex = iconIndex, size = 20.dp)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = TextIvory,
            )
        }

        val checkBmp = if (checked) bundle.checkboxChecked else bundle.checkboxUnchecked
        Canvas(modifier = Modifier.size(26.dp)) {
            if (checkBmp != null) {
                drawImage(
                    image = checkBmp,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.None,
                )
            }
        }
    }
}

@Composable
fun PixelSlider(
    bundle: PixelUiSheetBundle,
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val clamped = value.coerceIn(0f, 1f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextMutedSlate,
            modifier = Modifier.widthIn(min = 66.dp),
        )
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange(ratio)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange(ratio)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackH = (size.height * 0.44f).roundToInt().coerceAtLeast(10)
                val trackTop = ((size.height - trackH) / 2f).roundToInt()
                val trackW = size.width.roundToInt().coerceAtLeast(1)

                if (bundle.sliderTrack != null) {
                    drawImage(
                        image = bundle.sliderTrack,
                        dstOffset = IntOffset(0, trackTop),
                        dstSize = IntSize(trackW, trackH),
                        filterQuality = FilterQuality.None,
                    )
                }

                if (bundle.sliderFill != null && clamped > 0.01f) {
                    val fillW = (trackW * clamped).roundToInt().coerceAtLeast(1)
                    clipRect(
                        left = 0f,
                        top = trackTop.toFloat(),
                        right = fillW.toFloat(),
                        bottom = (trackTop + trackH).toFloat(),
                    ) {
                        drawImage(
                            image = bundle.sliderFill,
                            dstOffset = IntOffset(0, trackTop),
                            dstSize = IntSize(trackW, trackH),
                            filterQuality = FilterQuality.None,
                        )
                    }
                }

                if (bundle.sliderGrabber != null) {
                    val grabH = (size.height * 0.82f).roundToInt().coerceAtLeast(18)
                    val grabW = (grabH * 16f / 22f).roundToInt().coerceAtLeast(12)
                    val grabX = ((trackW - grabW) * clamped).roundToInt()
                    val grabY = ((size.height - grabH) / 2f).roundToInt()
                    drawImage(
                        image = bundle.sliderGrabber,
                        dstOffset = IntOffset(grabX, grabY),
                        dstSize = IntSize(grabW, grabH),
                        filterQuality = FilterQuality.None,
                    )
                }
            }
        }
        Text(
            text = "${(clamped * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = HeroGold,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 38.dp),
        )
    }
}
