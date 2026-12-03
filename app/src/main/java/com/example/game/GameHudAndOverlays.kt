package com.example.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BladeCyan
import com.example.ui.theme.DungeonObsidian
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HeroGold
import com.example.ui.theme.PotionEmerald
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMutedSlate
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Pixel-Art Dark-Fantasy RPG HUD powered by the custom UI asset atlas:
 * - Top-Left: Blood HP Orb + Icon-Socketed HP Bar (with damage trail) + MP/Stamina + Coins/Score + Status Strip
 * - Top-Right: Loop/Wave/Alive Panel + Pixel Sound & Settings/Pause Badges
 * - Top-Center: Boss Rusted-Blood Bar or Wave Banner
 * - Bottom-Right: Abyssal Mana Orb + Tactile Rarity-Framed Action Slots (Esquiva, Tajo, Atacar)
 */
@Composable
fun RpgHudOverlay(
    uiState: RpgUiState,
    onPauseClick: () -> Unit,
    onToggleAudio: () -> Unit,
    onManualAttackClick: () -> Unit,
    onSpinSlashClick: () -> Unit,
    onDashClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bundle = rememberPixelUiBundle()
    val anyAudioOn = uiState.musicEnabled || uiState.sfxEnabled
    val isPoisoned = uiState.activeStatuses.any { it.type == StatusEffectType.POISON }
    val hpRatio = if (uiState.maxHp > 0) (uiState.hp.toFloat() / uiState.maxHp.toFloat()).coerceIn(0f, 1f) else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // TOP-LEFT: Pixel RPG Vitrine (Blood Orb + Bars + Coins/Score + Status Effects)
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            PixelPanel(
                bundle = bundle,
                style = PixelPanelStyle.TRANSLUCENT_STONE,
                contentPadding = 8.dp,
                alpha = 0.94f,
                modifier = Modifier
                    .widthIn(min = 216.dp, max = 262.dp)
                    .testTag("top_left_score_card"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PixelOrbMeter(
                        bundle = bundle,
                        ratio = hpRatio,
                        emptyImg = bundle.orbHpEmpty,
                        halfImg = bundle.orbHpHalf,
                        fullImg = bundle.orbHpFull,
                        size = 46.dp,
                        badgeText = uiState.hp.toString(),
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PixelResourceBar(
                            bundle = bundle,
                            valueRatio = hpRatio,
                            trailRatio = uiState.hpTrailRatio,
                            fillImage = bundle.barFillHp,
                            iconIndex = if (isPoisoned) PixelUiAssets.ICON_HEART_POISON else PixelUiAssets.ICON_HEART_FULL,
                            barHeight = 20.dp,
                            overlayText = stringResource(id = R.string.hud_hp_short, uiState.hp, uiState.maxHp),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            PixelResourceBar(
                                bundle = bundle,
                                valueRatio = uiState.manaRatio,
                                fillImage = bundle.barFillMp,
                                barHeight = 11.dp,
                                modifier = Modifier.weight(1f),
                            )
                            PixelResourceBar(
                                bundle = bundle,
                                valueRatio = uiState.staminaRatio,
                                fillImage = bundle.barFillStamina,
                                barHeight = 11.dp,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                PixelSpriteIcon(
                                    bundle = bundle,
                                    iconIndex = PixelUiAssets.ICON_GOLD_COIN,
                                    size = 14.dp,
                                )
                                Text(
                                    text = uiState.coins.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HeroGold,
                                    modifier = Modifier.testTag("hud_coins_text"),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                PixelSpriteIcon(
                                    bundle = bundle,
                                    iconIndex = PixelUiAssets.ICON_STAR_GOLD,
                                    size = 13.dp,
                                )
                                Text(
                                    text = "${uiState.score} pts",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextIvory,
                                    modifier = Modifier.testTag("total_score_text"),
                                )
                            }
                        }
                    }
                }
            }

            // Active Status Effects + Toxic Load Gauge
            if (uiState.activeStatuses.isNotEmpty() || uiState.toxicLoadRatio > 0f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (uiState.toxicLoadRatio > 0f) {
                        PixelOrbMeter(
                            bundle = bundle,
                            ratio = uiState.toxicLoadRatio,
                            emptyImg = bundle.orbToxicEmpty,
                            halfImg = bundle.orbToxicHalf,
                            fullImg = bundle.orbToxicFull,
                            size = 34.dp,
                        )
                    }
                    uiState.activeStatuses.forEach { badge ->
                        PixelPanel(
                            bundle = bundle,
                            style = PixelPanelStyle.TOOLTIP,
                            contentPadding = 5.dp,
                            alpha = 0.94f,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                PixelSpriteIcon(
                                    bundle = bundle,
                                    iconIndex = badge.type.iconIndex,
                                    size = 14.dp,
                                )
                                val sec = ceil(badge.remainingSeconds).toInt().coerceAtLeast(1)
                                val stackSuffix = if (badge.stacks > 1) "x${badge.stacks} " else ""
                                Text(
                                    text = "${badge.type.label} $stackSuffix${sec}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(badge.type.colorArgb),
                                )
                            }
                        }
                    }
                }
            }
        }

        // TOP-RIGHT: Wave/Loop Panel + Sound & Pause Pixel Slots
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PixelPanel(
                bundle = bundle,
                style = PixelPanelStyle.TRANSLUCENT_STONE,
                contentPadding = 8.dp,
                alpha = 0.92f,
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(id = R.string.hud_wave_short, uiState.loopNumber, uiState.waveNumber),
                        style = MaterialTheme.typography.labelLarge,
                        color = BladeCyan,
                    )
                    Text(
                        text = stringResource(id = R.string.hud_enemies_short, uiState.enemiesRemaining),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMutedSlate,
                    )
                }
            }

            PixelIconBadgeButton(
                bundle = bundle,
                iconIndex = if (anyAudioOn) PixelUiAssets.ICON_SOUND_ON else PixelUiAssets.ICON_SOUND_OFF,
                contentDescription = stringResource(
                    id = if (anyAudioOn) R.string.cd_sound_on else R.string.cd_sound_off
                ),
                onClick = onToggleAudio,
                active = anyAudioOn,
                size = 48.dp,
                modifier = Modifier.testTag("hud_sound_button"),
            )

            PixelIconBadgeButton(
                bundle = bundle,
                iconIndex = PixelUiAssets.ICON_SETTINGS,
                contentDescription = stringResource(id = R.string.cd_pause),
                onClick = onPauseClick,
                size = 48.dp,
                modifier = Modifier.testTag("hud_pause_button"),
            )
        }

        // TOP-CENTER: Boss Rusted-Blood Bar or Wave Announcement Tooltip
        val bossNameRes = uiState.bossNameRes
        if (bossNameRes != null && uiState.bossMaxHp > 0) {
            PixelPanel(
                bundle = bundle,
                style = PixelPanelStyle.RUSTED_BLOOD,
                contentPadding = 10.dp,
                alpha = 0.96f,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 82.dp)
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .testTag("boss_health_bar"),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PixelSpriteIcon(
                                bundle = bundle,
                                iconIndex = PixelUiAssets.ICON_SKILL_BLOOD_PACT,
                                size = 16.dp,
                            )
                            Text(
                                text = stringResource(id = bossNameRes),
                                style = MaterialTheme.typography.labelLarge,
                                color = HeroGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "${uiState.bossHp}/${uiState.bossMaxHp}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextIvory,
                        )
                    }
                    val bossRatio = (uiState.bossHp.toFloat() / uiState.bossMaxHp.toFloat()).coerceIn(0f, 1f)
                    PixelResourceBar(
                        bundle = bundle,
                        valueRatio = bossRatio,
                        fillImage = bundle.barFillHp,
                        barHeight = 16.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        val announcement = uiState.waveAnnouncement
        if (announcement != null && bossNameRes == null) {
            PixelPanel(
                bundle = bundle,
                style = PixelPanelStyle.TOOLTIP,
                contentPadding = 10.dp,
                alpha = 0.95f,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 86.dp),
            ) {
                Text(
                    text = announcement,
                    style = MaterialTheme.typography.titleLarge,
                    color = HeroGold,
                )
            }
        }

        // BOTTOM-RIGHT: Abyssal MP Orb + Tactile Rarity-Framed Action Slots
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            PixelOrbMeter(
                bundle = bundle,
                ratio = uiState.manaRatio,
                emptyImg = bundle.orbMpEmpty,
                halfImg = bundle.orbMpHalf,
                fullImg = bundle.orbMpFull,
                size = 44.dp,
                badgeText = "${(uiState.manaRatio * 100).roundToInt()}%",
            )

            PixelSkillSlotButton(
                bundle = bundle,
                label = stringResource(id = R.string.btn_dash),
                iconIndex = PixelUiAssets.ICON_SKILL_LIGHTNING,
                rarity = ItemRarity.RARE,
                readyRatio = uiState.dashReadyRatio,
                accentColor = HeroGold,
                size = 56.dp,
                onClick = onDashClick,
                testTag = "dash_button",
            )

            val hasEmber = (uiState.activeUpgrades[LoopUpgradeId.EMBER_AURA] ?: 0) > 0
            PixelSkillSlotButton(
                bundle = bundle,
                label = stringResource(id = R.string.btn_spin_slash),
                iconIndex = if (hasEmber) PixelUiAssets.ICON_SKILL_FIRE else PixelUiAssets.ICON_SKILL_SLASH,
                rarity = ItemRarity.EPIC,
                readyRatio = uiState.spinReadyRatio,
                accentColor = if (hasEmber) EmberOrange else BladeCyan,
                size = 60.dp,
                onClick = onSpinSlashClick,
                testTag = "spin_slash_button",
            )

            PixelSkillSlotButton(
                bundle = bundle,
                label = stringResource(id = R.string.btn_attack),
                iconIndex = uiState.equippedSword.iconIndex,
                rarity = uiState.equippedSword.rarity,
                readyRatio = 1f,
                accentColor = Color(uiState.equippedSword.trailColorArgb),
                size = 68.dp,
                onClick = onManualAttackClick,
                testTag = "attack_button",
            )
        }

        if (uiState.waveNumber == 1 && uiState.kills < 3) {
            PixelPanel(
                bundle = bundle,
                style = PixelPanelStyle.TOOLTIP,
                contentPadding = 8.dp,
                alpha = 0.90f,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 8.dp, end = 228.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.controls_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMutedSlate,
                )
            }
        }
    }
}

@Composable
private fun PixelSkillSlotButton(
    bundle: PixelUiSheetBundle,
    label: String,
    iconIndex: Int,
    rarity: ItemRarity,
    readyRatio: Float,
    accentColor: Color,
    size: Dp,
    onClick: () -> Unit,
    testTag: String,
) {
    val clamped = readyRatio.coerceIn(0f, 1f)
    val ready = clamped >= 0.99f
    val slotBmp = bundle.raritySlot(rarity) ?: bundle.slotEmpty
    val activeFrame = bundle.slotSelected

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clickable(enabled = ready, onClick = onClick)
                .testTag(testTag),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dst = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt())
                if (slotBmp != null) {
                    drawImage(
                        image = slotBmp,
                        dstOffset = IntOffset.Zero,
                        dstSize = dst,
                        alpha = if (ready) 1f else 0.62f,
                        filterQuality = FilterQuality.None,
                    )
                }
                if (!ready) {
                    val cooldownTop = this.size.height * (1f - clamped)
                    drawRect(
                        color = DungeonObsidian.copy(alpha = 0.66f),
                        topLeft = Offset.Zero,
                        size = Size(this.size.width, cooldownTop),
                    )
                } else if (activeFrame != null) {
                    drawImage(
                        image = activeFrame,
                        dstOffset = IntOffset.Zero,
                        dstSize = dst,
                        alpha = 0.35f,
                        filterQuality = FilterQuality.None,
                    )
                }
            }
            PixelSpriteIcon(
                bundle = bundle,
                iconIndex = iconIndex,
                size = size * 0.52f,
                alpha = if (ready) 1f else 0.42f,
                contentDescription = label,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (ready) accentColor else TextMutedSlate.copy(alpha = 0.65f),
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Between-Wave Screen built with pixel Dialog Box, Pixel Tabs, Venom/Blight Upgrade Panels,
 * and Blacksmith Shop with Rarity Slots, Supplies (Heal, Antidote, Elixir), Swords & Armors.
 */
@Composable
fun LoopUpgradeDraftOverlay(
    uiState: RpgUiState,
    onSelectUpgrade: (LoopUpgradeOption) -> Unit,
    onBuyOrEquipSword: (SwordTier) -> Unit,
    onBuyOrEquipArmor: (ArmorTier) -> Unit,
    onBuyPotion: () -> Unit,
    onBuyAntidote: () -> Unit,
    onBuyElixir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bundle = rememberPixelUiBundle()
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DungeonObsidian.copy(alpha = 0.84f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        PixelPanel(
            bundle = bundle,
            style = PixelPanelStyle.DIALOG_BOX,
            contentPadding = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .testTag("loop_draft_overlay"),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header positioned inside the dialog top ribbon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PixelSpriteIcon(
                            bundle = bundle,
                            iconIndex = if (selectedTab == 1) PixelUiAssets.ICON_CHEST else PixelUiAssets.ICON_STAR_GOLD,
                            size = 20.dp,
                        )
                        Text(
                            text = stringResource(id = R.string.loop_draft_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = HeroGold,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        PixelSpriteIcon(
                            bundle = bundle,
                            iconIndex = PixelUiAssets.ICON_GOLD_COIN,
                            size = 18.dp,
                        )
                        Text(
                            text = uiState.coins.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = HeroGold,
                        )
                    }
                }

                Text(
                    text = if (uiState.isBossDraft) {
                        stringResource(id = R.string.boss_relic_subtitle, uiState.loopNumber + 1)
                    } else {
                        stringResource(id = R.string.loop_draft_subtitle, uiState.waveNumber)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMutedSlate,
                    textAlign = TextAlign.Center,
                )

                // Pixel Tab Switcher: Potenciadores | Herrería
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PixelTab(
                        bundle = bundle,
                        title = stringResource(id = R.string.tab_upgrades),
                        selected = selectedTab == 0,
                        accentColor = BladeCyan,
                        onClick = { selectedTab = 0 },
                        testTag = "tab_upgrades_button",
                        modifier = Modifier.weight(1f),
                    )
                    PixelTab(
                        bundle = bundle,
                        title = stringResource(id = R.string.tab_shop, uiState.coins),
                        selected = selectedTab == 1,
                        accentColor = HeroGold,
                        onClick = { selectedTab = 1 },
                        testTag = "tab_shop_button",
                        modifier = Modifier.weight(1f),
                    )
                }

                if (selectedTab == 0) {
                    uiState.draftOptions.forEachIndexed { index, option ->
                        val panelStyle = if (option.id.isRelic) {
                            PixelPanelStyle.BLIGHT_PURPLE
                        } else {
                            PixelPanelStyle.VENOM_STONE
                        }
                        PixelPanel(
                            bundle = bundle,
                            style = panelStyle,
                            contentPadding = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectUpgrade(option) }
                                .testTag("upgrade_card_$index"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                PixelItemSlot(
                                    bundle = bundle,
                                    rarity = if (option.id.isRelic) ItemRarity.LEGENDARY else ItemRarity.RARE,
                                    iconIndex = option.id.iconIndex,
                                    size = 50.dp,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = option.id.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (option.id.isRelic) HeroGold else TextIvory,
                                        )
                                        Text(
                                            text = stringResource(id = R.string.upgrade_level_format, option.currentLevel + 1),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PotionEmerald,
                                        )
                                    }
                                    Text(
                                        text = option.id.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMutedSlate,
                                    )
                                }
                                PixelArrowIcon(bundle = bundle, direction = 1, size = 16.dp)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.shop_consumable_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = PotionEmerald,
                        )

                        val canBuyHeal = uiState.coins >= GameViewModel.SHOP_POTION_COST &&
                            (uiState.hp < uiState.maxHp || uiState.activeStatuses.any { it.type == StatusEffectType.BLEED })
                        ShopSupplyRow(
                            bundle = bundle,
                            title = stringResource(id = R.string.shop_heal_potion),
                            desc = stringResource(id = R.string.shop_heal_potion_desc),
                            cost = GameViewModel.SHOP_POTION_COST,
                            iconIndex = PixelUiAssets.ICON_HP_POTION,
                            rarity = ItemRarity.RARE,
                            enabled = canBuyHeal,
                            variant = PixelButtonVariant.VENOM,
                            onClick = onBuyPotion,
                            testTag = "shop_potion_card",
                        )

                        val hasDebuffs = uiState.activeStatuses.any { it.type != StatusEffectType.WARD }
                        val wardActive = uiState.activeStatuses.any { it.type == StatusEffectType.WARD && it.remainingSeconds >= 6f }
                        val canBuyAntidote = uiState.coins >= GameViewModel.SHOP_ANTIDOTE_COST && (hasDebuffs || !wardActive)
                        ShopSupplyRow(
                            bundle = bundle,
                            title = stringResource(id = R.string.shop_antidote_potion),
                            desc = stringResource(id = R.string.shop_antidote_potion_desc),
                            cost = GameViewModel.SHOP_ANTIDOTE_COST,
                            iconIndex = PixelUiAssets.ICON_TOXIC_POTION,
                            rarity = ItemRarity.UNCOMMON,
                            enabled = canBuyAntidote,
                            variant = PixelButtonVariant.VENOM,
                            onClick = onBuyAntidote,
                            testTag = "shop_antidote_card",
                        )

                        val canBuyElixir = uiState.coins >= GameViewModel.SHOP_ELIXIR_COST
                        ShopSupplyRow(
                            bundle = bundle,
                            title = stringResource(id = R.string.shop_elixir_gold),
                            desc = stringResource(id = R.string.shop_elixir_gold_desc),
                            cost = GameViewModel.SHOP_ELIXIR_COST,
                            iconIndex = PixelUiAssets.ICON_ELIXIR_GOLD,
                            rarity = ItemRarity.LEGENDARY,
                            enabled = canBuyElixir,
                            variant = PixelButtonVariant.BLOOD,
                            onClick = onBuyElixir,
                            testTag = "shop_elixir_card",
                        )

                        Text(
                            text = stringResource(id = R.string.shop_swords_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = BladeCyan,
                        )
                        SwordTier.entries.forEach { sword ->
                            val owned = sword in uiState.ownedSwords
                            val equipped = sword == uiState.equippedSword
                            val affordable = uiState.coins >= sword.cost
                            ShopGearRow(
                                bundle = bundle,
                                title = sword.title,
                                subtitle = sword.statsDesc,
                                cost = sword.cost,
                                iconIndex = sword.iconIndex,
                                rarity = sword.rarity,
                                owned = owned,
                                equipped = equipped,
                                affordable = affordable,
                                statusTag = sword.inflictedStatus,
                                onAction = { onBuyOrEquipSword(sword) },
                                testTag = "shop_sword_${sword.name.lowercase()}",
                            )
                        }

                        Text(
                            text = stringResource(id = R.string.shop_armors_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = HeroGold,
                        )
                        ArmorTier.entries.forEach { armor ->
                            val owned = armor in uiState.ownedArmors
                            val equipped = armor == uiState.equippedArmor
                            val affordable = uiState.coins >= armor.cost
                            ShopGearRow(
                                bundle = bundle,
                                title = armor.title,
                                subtitle = armor.statsDesc,
                                cost = armor.cost,
                                iconIndex = armor.iconIndex,
                                rarity = armor.rarity,
                                owned = owned,
                                equipped = equipped,
                                affordable = affordable,
                                statusTag = null,
                                onAction = { onBuyOrEquipArmor(armor) },
                                testTag = "shop_armor_${armor.name.lowercase()}",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopSupplyRow(
    bundle: PixelUiSheetBundle,
    title: String,
    desc: String,
    cost: Int,
    iconIndex: Int,
    rarity: ItemRarity,
    enabled: Boolean,
    variant: PixelButtonVariant,
    onClick: () -> Unit,
    testTag: String,
) {
    PixelPanel(
        bundle = bundle,
        style = PixelPanelStyle.VENOM_STONE,
        contentPadding = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PixelItemSlot(
                bundle = bundle,
                rarity = rarity,
                iconIndex = iconIndex,
                size = 46.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextIvory)
                Text(text = desc, style = MaterialTheme.typography.bodyMedium, color = TextMutedSlate)
            }
            PixelButton(
                bundle = bundle,
                text = cost.toString(),
                variant = variant,
                enabled = enabled,
                iconIndex = PixelUiAssets.ICON_GOLD_COIN,
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun ShopGearRow(
    bundle: PixelUiSheetBundle,
    title: String,
    subtitle: String,
    cost: Int,
    iconIndex: Int,
    rarity: ItemRarity,
    owned: Boolean,
    equipped: Boolean,
    affordable: Boolean,
    statusTag: StatusEffectType?,
    onAction: () -> Unit,
    testTag: String,
) {
    PixelPanel(
        bundle = bundle,
        style = if (equipped) PixelPanelStyle.BLIGHT_PURPLE else PixelPanelStyle.TRANSLUCENT_STONE,
        contentPadding = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PixelItemSlot(
                bundle = bundle,
                rarity = rarity,
                iconIndex = iconIndex,
                equipped = equipped,
                size = 48.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextIvory)
                    if (statusTag != null) {
                        PixelSpriteIcon(bundle = bundle, iconIndex = statusTag.iconIndex, size = 14.dp)
                    }
                }
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMutedSlate)
            }

            when {
                equipped -> {
                    PixelButton(
                        bundle = bundle,
                        text = stringResource(id = R.string.shop_equipped),
                        variant = PixelButtonVariant.PURPLE,
                        selected = true,
                        onClick = onAction,
                    )
                }
                owned -> {
                    PixelButton(
                        bundle = bundle,
                        text = stringResource(id = R.string.shop_owned_equip),
                        variant = PixelButtonVariant.IRON,
                        onClick = onAction,
                    )
                }
                else -> {
                    PixelButton(
                        bundle = bundle,
                        text = stringResource(id = R.string.shop_buy_format, cost),
                        variant = PixelButtonVariant.BLOOD,
                        enabled = affordable,
                        iconIndex = PixelUiAssets.ICON_GOLD_COIN,
                        onClick = onAction,
                    )
                }
            }
        }
    }
}

@Composable
fun RpgMainMenuOverlay(
    uiState: RpgUiState,
    onSelectClass: (HeroClass) -> Unit,
    onStartAdventure: () -> Unit,
    onToggleAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bundle = rememberPixelUiBundle()
    val anyAudioOn = uiState.musicEnabled || uiState.sfxEnabled

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DungeonObsidian.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        PixelPanel(
            bundle = bundle,
            style = PixelPanelStyle.BLIGHT_PURPLE,
            contentPadding = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(162.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_rpg_banner),
                        contentDescription = stringResource(id = R.string.cd_rpg_banner),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    PixelPanel(
                        bundle = bundle,
                        style = PixelPanelStyle.TOOLTIP,
                        contentPadding = 6.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.rpg_tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = HeroGold,
                        )
                    }

                    PixelIconBadgeButton(
                        bundle = bundle,
                        iconIndex = if (anyAudioOn) PixelUiAssets.ICON_SOUND_ON else PixelUiAssets.ICON_SOUND_OFF,
                        contentDescription = stringResource(
                            id = if (anyAudioOn) R.string.cd_sound_on else R.string.cd_sound_off
                        ),
                        onClick = onToggleAudio,
                        active = anyAudioOn,
                        size = 48.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .testTag("menu_sound_button"),
                    )
                }

                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.displayLarge,
                    color = HeroGold,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(id = R.string.menu_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextMutedSlate,
                    textAlign = TextAlign.Center,
                )

                if (uiState.bestWave > 1 || uiState.bestLoop > 1) {
                    PixelPanel(
                        bundle = bundle,
                        style = PixelPanelStyle.TOOLTIP,
                        contentPadding = 8.dp,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PixelSpriteIcon(bundle = bundle, iconIndex = PixelUiAssets.ICON_STAR_GOLD, size = 16.dp)
                            Text(
                                text = stringResource(id = R.string.best_loop_format, uiState.bestLoop, uiState.bestWave),
                                style = MaterialTheme.typography.labelLarge,
                                color = BladeCyan,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.hero_class_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = HeroGold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HeroClass.entries.forEach { heroClass ->
                            val selected = heroClass == uiState.heroClass
                            PixelPanel(
                                bundle = bundle,
                                style = if (selected) PixelPanelStyle.VENOM_STONE else PixelPanelStyle.TRANSLUCENT_STONE,
                                contentPadding = 10.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectClass(heroClass) }
                                    .testTag("class_${heroClass.name.lowercase()}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PixelItemSlot(
                                        bundle = bundle,
                                        rarity = if (heroClass == HeroClass.PALADIN) ItemRarity.RARE else ItemRarity.EPIC,
                                        iconIndex = if (heroClass == HeroClass.PALADIN) {
                                            PixelUiAssets.ICON_SKILL_WARD
                                        } else {
                                            PixelUiAssets.ICON_SKILL_SLASH
                                        },
                                        selected = selected,
                                        size = 44.dp,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stringResource(id = heroClass.nameRes),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) HeroGold else TextIvory,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = stringResource(id = heroClass.descRes),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMutedSlate,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PixelButton(
                    bundle = bundle,
                    text = stringResource(id = R.string.start_adventure),
                    variant = PixelButtonVariant.BLOOD,
                    iconIndex = PixelUiAssets.ICON_BLOOD_SWORD,
                    onClick = onStartAdventure,
                    testTag = "play_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                )
            }
        }
    }
}

@Composable
fun RpgPauseOverlay(
    uiState: RpgUiState,
    onToggleMusic: () -> Unit,
    onToggleSfx: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onReturnMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bundle = rememberPixelUiBundle()

    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DungeonObsidian.copy(alpha = 0.78f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            PixelPanel(
                bundle = bundle,
                style = PixelPanelStyle.DIALOG_BOX,
                contentPadding = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 410.dp),
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(modifier = Modifier.width(36.dp))
                        Text(
                            text = stringResource(id = R.string.paused_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = HeroGold,
                        )
                        PixelIconBadgeButton(
                            bundle = bundle,
                            iconIndex = PixelUiAssets.ICON_SETTINGS,
                            contentDescription = stringResource(id = R.string.resume_button),
                            onClick = onResume,
                            useCloseSprite = true,
                            size = 48.dp,
                        )
                    }

                    PixelCheckboxRow(
                        bundle = bundle,
                        checked = uiState.musicEnabled,
                        label = stringResource(id = R.string.music_label),
                        iconIndex = PixelUiAssets.ICON_SOUND_ON,
                        onToggle = onToggleMusic,
                    )
                    PixelSlider(
                        bundle = bundle,
                        value = uiState.musicVolume,
                        onValueChange = onMusicVolumeChange,
                        label = stringResource(id = R.string.volume_music_label),
                    )

                    PixelCheckboxRow(
                        bundle = bundle,
                        checked = uiState.sfxEnabled,
                        label = stringResource(id = R.string.sfx_label),
                        iconIndex = PixelUiAssets.ICON_SKILL_SLASH,
                        onToggle = onToggleSfx,
                    )
                    PixelSlider(
                        bundle = bundle,
                        value = uiState.sfxVolume,
                        onValueChange = onSfxVolumeChange,
                        label = stringResource(id = R.string.volume_sfx_label),
                    )

                    PixelButton(
                        bundle = bundle,
                        text = stringResource(id = R.string.resume_button),
                        variant = PixelButtonVariant.BLOOD,
                        iconIndex = PixelUiAssets.ICON_IRON_SWORD,
                        onClick = onResume,
                        testTag = "resume_button",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    )

                    PixelButton(
                        bundle = bundle,
                        text = stringResource(id = R.string.restart_button),
                        variant = PixelButtonVariant.IRON,
                        iconIndex = PixelUiAssets.ICON_HP_POTION,
                        onClick = onRestart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    )

                    PixelButton(
                        bundle = bundle,
                        text = stringResource(id = R.string.menu_button),
                        variant = PixelButtonVariant.PURPLE,
                        iconIndex = PixelUiAssets.ICON_CHEST,
                        onClick = onReturnMenu,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun RpgGameOverOverlay(
    uiState: RpgUiState,
    onRetry: () -> Unit,
    onReturnMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bundle = rememberPixelUiBundle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DungeonObsidian.copy(alpha = 0.84f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(22.dp),
        contentAlignment = Alignment.Center,
    ) {
        PixelPanel(
            bundle = bundle,
            style = PixelPanelStyle.RUSTED_BLOOD,
            contentPadding = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PixelItemSlot(
                    bundle = bundle,
                    rarity = ItemRarity.EPIC,
                    iconIndex = PixelUiAssets.ICON_HEART_EMPTY,
                    size = 54.dp,
                )

                Text(
                    text = stringResource(id = R.string.gameover_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = HealthCrimson,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(id = R.string.gameover_loop_stats, uiState.loopNumber, uiState.waveNumber),
                    style = MaterialTheme.typography.bodyLarge,
                    color = HeroGold,
                    textAlign = TextAlign.Center,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RpgStatBox(
                        bundle = bundle,
                        iconIndex = PixelUiAssets.ICON_STAR_GOLD,
                        label = stringResource(id = R.string.hud_score_label),
                        value = uiState.score.toString(),
                        accent = HeroGold,
                        modifier = Modifier.weight(1f),
                    )
                    RpgStatBox(
                        bundle = bundle,
                        iconIndex = PixelUiAssets.ICON_SKILL_SLASH,
                        label = stringResource(id = R.string.hud_kills_label),
                        value = uiState.kills.toString(),
                        accent = BladeCyan,
                        modifier = Modifier.weight(1f),
                    )
                    RpgStatBox(
                        bundle = bundle,
                        iconIndex = PixelUiAssets.ICON_GOLD_COIN,
                        label = stringResource(id = R.string.hud_coins_label),
                        value = uiState.coins.toString(),
                        accent = PotionEmerald,
                        modifier = Modifier.weight(1f),
                    )
                }

                PixelButton(
                    bundle = bundle,
                    text = stringResource(id = R.string.play_again_button),
                    variant = PixelButtonVariant.BLOOD,
                    iconIndex = PixelUiAssets.ICON_BLOOD_SWORD,
                    onClick = onRetry,
                    testTag = "play_again_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                )

                PixelButton(
                    bundle = bundle,
                    text = stringResource(id = R.string.menu_button),
                    variant = PixelButtonVariant.IRON,
                    iconIndex = PixelUiAssets.ICON_CHEST,
                    onClick = onReturnMenu,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                )
            }
        }
    }
}

@Composable
private fun RpgStatBox(
    bundle: PixelUiSheetBundle,
    iconIndex: Int,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    PixelPanel(
        bundle = bundle,
        style = PixelPanelStyle.TRANSLUCENT_STONE,
        contentPadding = 10.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            PixelSpriteIcon(bundle = bundle, iconIndex = iconIndex, size = 18.dp)
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = accent)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMutedSlate)
        }
    }
}
