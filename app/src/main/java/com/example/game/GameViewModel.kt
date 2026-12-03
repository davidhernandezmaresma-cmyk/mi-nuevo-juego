package com.example.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class GameViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(RpgUiState())
    val uiState: StateFlow<RpgUiState> = _uiState.asStateFlow()

    val soundPlayer = GameSoundPlayer()

    var renderTick by mutableLongStateOf(0L)
        private set

    val hero = RpgHero()
    val enemies = mutableListOf<RpgEnemy>()
    val enemyProjectiles = mutableListOf<EnemyProjectile>()
    val heroProjectiles = mutableListOf<HeroSlashProjectile>()
    val lootItems = mutableListOf<MapLoot>()
    val particles = mutableListOf<PixelParticle>()
    val afterimages = mutableListOf<AfterimageGhost>()
    val damagePopups = mutableListOf<DamageNumberPopup>()

    var elapsedTime: Float = 0f
        private set
    var screenShakeTime: Float = 0f
        private set
    var screenShakeStrength: Float = 0f
        private set

    // Virtual joystick input
    var joystickActive: Boolean = false
        private set
    var joystickOriginX: Float = 0f
        private set
    var joystickOriginY: Float = 0f
        private set
    var joystickCurrentX: Float = 0f
        private set
    var joystickCurrentY: Float = 0f
        private set
    private var moveInputX: Float = 0f
    private var moveInputY: Float = 0f

    private var nextId: Long = 1L
    private var enemiesPendingSpawn: Int = 0
    private var spawnTimer: Float = 0f
    private var waveBannerTimer: Float = 0f
    private var afterimageTimer: Float = 0f
    private var hapticsCallback: (() -> Unit)? = null

    fun setHapticsCallback(callback: () -> Unit) {
        hapticsCallback = callback
    }

    override fun onCleared() {
        soundPlayer.releaseAll()
        super.onCleared()
    }

    fun selectHeroClass(heroClass: HeroClass) {
        _uiState.update {
            it.copy(
                heroClass = heroClass,
                hp = heroClass.baseMaxHp,
                maxHp = heroClass.baseMaxHp,
                hpTrailRatio = 1f,
            )
        }
    }

    fun toggleMusic() {
        val next = !_uiState.value.musicEnabled
        soundPlayer.updateMusicEnabled(next)
        _uiState.update { it.copy(musicEnabled = next) }
    }

    fun toggleSfx() {
        val next = !_uiState.value.sfxEnabled
        soundPlayer.sfxEnabled = next
        _uiState.update { it.copy(sfxEnabled = next) }
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundPlayer.updateMusicVolume(clamped)
        _uiState.update { it.copy(musicVolume = clamped) }
    }

    fun setSfxVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundPlayer.updateSfxVolume(clamped)
        _uiState.update { it.copy(sfxVolume = clamped) }
    }

    fun toggleAllAudio() {
        val anyOn = _uiState.value.musicEnabled || _uiState.value.sfxEnabled
        val next = !anyOn
        soundPlayer.sfxEnabled = next
        soundPlayer.updateMusicEnabled(next)
        _uiState.update { it.copy(musicEnabled = next, sfxEnabled = next) }
    }

    fun startNewRun() {
        val heroClass = _uiState.value.heroClass
        resetHeroAndWorld(heroClass)
        _uiState.update { state ->
            state.copy(
                phase = GamePhase.PLAYING,
                hp = heroClass.baseMaxHp,
                maxHp = heroClass.baseMaxHp,
                hpTrailRatio = 1f,
                manaRatio = 0.6f,
                staminaRatio = 1f,
                toxicLoadRatio = 0f,
                activeStatuses = emptyList(),
                score = 0,
                coins = 0,
                kills = 0,
                loopNumber = 1,
                waveNumber = 1,
                bossNameRes = null,
                bossHp = 0,
                bossMaxHp = 0,
                activeUpgrades = emptyMap(),
                draftOptions = emptyList(),
                isBossDraft = false,
                equippedSword = SwordTier.IRON,
                ownedSwords = setOf(SwordTier.IRON),
                equippedArmor = ArmorTier.APPRENTICE,
                ownedArmors = setOf(ArmorTier.APPRENTICE),
                spinReadyRatio = 1f,
                dashReadyRatio = 1f,
                frenzyActive = false,
            )
        }
        startWave(wave = 1, loop = 1)
    }

    fun pauseGame() {
        if (_uiState.value.phase == GamePhase.PLAYING) {
            clearJoystick()
            soundPlayer.playUiOpen()
            soundPlayer.setMusicTheme(MusicTheme.MENU)
            _uiState.update { it.copy(phase = GamePhase.PAUSED) }
        }
    }

    fun resumeGame() {
        if (_uiState.value.phase == GamePhase.PAUSED) {
            val hasBoss = enemies.any { it.isBoss }
            soundPlayer.playUiClose()
            soundPlayer.setMusicTheme(if (hasBoss) MusicTheme.BOSS else MusicTheme.COMBAT)
            _uiState.update { it.copy(phase = GamePhase.PLAYING) }
        }
    }

    fun returnToMenu() {
        clearJoystick()
        resetHeroAndWorld(_uiState.value.heroClass)
        soundPlayer.playUiClose()
        soundPlayer.setMusicTheme(MusicTheme.MENU)
        _uiState.update {
            it.copy(
                phase = GamePhase.MENU,
                bossNameRes = null,
                waveAnnouncement = null,
                activeStatuses = emptyList(),
            )
        }
    }

    fun onJoystickDown(x: Float, y: Float) {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        joystickActive = true
        joystickOriginX = x
        joystickOriginY = y
        joystickCurrentX = x
        joystickCurrentY = y
        moveInputX = 0f
        moveInputY = 0f
    }

    fun onJoystickMove(x: Float, y: Float) {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        joystickCurrentX = x
        joystickCurrentY = y
        val dx = x - joystickOriginX
        val dy = y - joystickOriginY
        val dist = hypot(dx, dy)
        val maxRadius = 110f
        if (dist > 8f) {
            val mag = (dist / maxRadius).coerceIn(0.22f, 1f)
            moveInputX = (dx / dist) * mag
            moveInputY = (dy / dist) * mag
        } else {
            moveInputX = 0f
            moveInputY = 0f
        }
    }

    fun clearJoystick() {
        joystickActive = false
        moveInputX = 0f
        moveInputY = 0f
    }

    /**
     * Active manual attack button: fires faster than passive auto-attack,
     * aims toward nearest enemy if close or facing direction, and builds 3-hit combo.
     */
    fun triggerManualAttack() {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        if (hero.manualAttackCooldown > 0f) return

        val nearest = findNearestEnemy(maxDist = getSwordRange() * 1.45f)
        val aimAngle = if (nearest != null) {
            atan2(nearest.y - hero.y, nearest.x - hero.x)
        } else {
            hero.facingAngle
        }
        performSwordSwing(aimAngle = aimAngle, isManualBonus = true)
        hero.manualAttackCooldown = 0.28f
        hero.attackCooldown = (hero.attackCooldown + 0.12f).coerceAtMost(0.45f)
    }

    fun triggerSpinSlash() {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        if (hero.spinSlashCooldown > 0f) return

        val hasteLv = upgradeLevel(LoopUpgradeId.ARCANE_HASTE)
        val spinLv = upgradeLevel(LoopUpgradeId.SPIN_MASTER)
        val cooldownFactor = (1f - hasteLv * 0.14f - spinLv * 0.15f).coerceAtLeast(0.4f)
        hero.spinSlashMaxCooldown = 4.6f * cooldownFactor
        hero.spinSlashCooldown = hero.spinSlashMaxCooldown
        hero.spinSlashTimer = 0.40f
        // Spend accumulated arcane mana for amplified elemental burst if >= 35
        val manaEmpower = if (hero.mana >= 35f) {
            hero.mana = (hero.mana - 35f).coerceAtLeast(0f)
            1.28f
        } else 1f
        soundPlayer.playSpinSlash()
        hapticsCallback?.invoke()

        val spinRadius = getSwordRange() * 1.45f
        val spinDamage = (getSwordDamage() * (1.85f + spinLv * 0.40f) * manaEmpower).toInt()
        val emberLv = upgradeLevel(LoopUpgradeId.EMBER_AURA)
        val poisonLv = upgradeLevel(LoopUpgradeId.POISON_BLADE)
        val swordStatus = _uiState.value.equippedSword.inflictedStatus

        for (enemy in enemies) {
            val dist = hypot(enemy.x - hero.x, enemy.y - hero.y)
            if (dist <= spinRadius + enemy.radius) {
                applyDamageToEnemy(enemy, spinDamage, isCrit = true, knockbackForce = 300f, playHitSfx = true)
                if (emberLv > 0 || manaEmpower > 1f) {
                    applyStatusToEnemy(enemy, StatusEffectType.BURN, duration = 3.5f)
                }
                if (poisonLv > 0) {
                    applyStatusToEnemy(enemy, StatusEffectType.POISON, duration = 4.0f)
                }
                if (swordStatus != null) {
                    applyStatusToEnemy(enemy, swordStatus, duration = 3.6f)
                }
            }
        }
        spawnPixelBurst(hero.x, hero.y, _uiState.value.equippedSword.trailColorArgb, count = 20, speed = 260f)
    }

    fun triggerDash() {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        if (hero.dashCooldown > 0f) return

        val windLv = upgradeLevel(LoopUpgradeId.WIND_BOOTS)
        val hasteLv = upgradeLevel(LoopUpgradeId.ARCANE_HASTE)
        val cooldownFactor = (1f - hasteLv * 0.12f - windLv * 0.10f).coerceAtLeast(0.45f)
        hero.dashMaxCooldown = 2.2f * cooldownFactor
        hero.dashCooldown = hero.dashMaxCooldown
        hero.dashTimer = 0.24f
        hero.invulnTimer = maxOf(hero.invulnTimer, 0.30f)
        // Quick dash shakes off 0.8s of burn/bleed cleanly
        if (hero.burnTimer > 0f) hero.burnTimer = (hero.burnTimer - 0.8f).coerceAtLeast(0f)
        soundPlayer.playDash()
        spawnPixelBurst(hero.x, hero.y, COLOR_GOLD, count = 12, speed = 150f)
    }

    // --- BLACKSMITH SHOP ACTIONS ---
    fun buyOrEquipSword(tier: SwordTier) {
        val state = _uiState.value
        if (tier in state.ownedSwords) {
            _uiState.update { it.copy(equippedSword = tier) }
            soundPlayer.playLootPickup(isHeal = false)
        } else if (state.coins >= tier.cost) {
            _uiState.update {
                it.copy(
                    coins = it.coins - tier.cost,
                    ownedSwords = it.ownedSwords + tier,
                    equippedSword = tier,
                )
            }
            soundPlayer.playShopPurchase()
        }
    }

    fun buyOrEquipArmor(tier: ArmorTier) {
        val state = _uiState.value
        if (tier in state.ownedArmors) {
            val prevBonus = state.equippedArmor.bonusHp
            val nextBonus = tier.bonusHp
            val diff = nextBonus - prevBonus
            hero.maxHp = recalculateMaxHp(state.heroClass, tier, state.activeUpgrades)
            hero.hp = (hero.hp + maxOf(0, diff)).coerceIn(1, hero.maxHp)
            hero.hpTrail = hero.hp.toFloat()
            _uiState.update {
                it.copy(
                    equippedArmor = tier,
                    hp = hero.hp,
                    maxHp = hero.maxHp,
                    hpTrailRatio = if (hero.maxHp > 0) hero.hp.toFloat() / hero.maxHp else 1f,
                )
            }
            soundPlayer.playLootPickup(isHeal = false)
        } else if (state.coins >= tier.cost) {
            val prevBonus = state.equippedArmor.bonusHp
            val diff = tier.bonusHp - prevBonus
            hero.maxHp = recalculateMaxHp(state.heroClass, tier, state.activeUpgrades)
            hero.hp = (hero.hp + maxOf(0, diff)).coerceIn(1, hero.maxHp)
            hero.hpTrail = hero.hp.toFloat()
            _uiState.update {
                it.copy(
                    coins = it.coins - tier.cost,
                    ownedArmors = it.ownedArmors + tier,
                    equippedArmor = tier,
                    hp = hero.hp,
                    maxHp = hero.maxHp,
                    hpTrailRatio = if (hero.maxHp > 0) hero.hp.toFloat() / hero.maxHp else 1f,
                )
            }
            soundPlayer.playShopPurchase()
        }
    }

    fun buyShopPotion() {
        val cost = SHOP_POTION_COST
        val state = _uiState.value
        if (state.coins >= cost && (hero.hp < hero.maxHp || hero.bleedTimer > 0f)) {
            hero.hp = (hero.hp + 60).coerceAtMost(hero.maxHp)
            hero.hpTrail = hero.hp.toFloat()
            hero.bleedTimer = 0f
            _uiState.update {
                it.copy(
                    coins = it.coins - cost,
                    hp = hero.hp,
                    hpTrailRatio = hero.hp.toFloat() / hero.maxHp,
                    activeStatuses = buildHeroStatusBadges(),
                )
            }
            soundPlayer.playLootPickup(isHeal = true)
        }
    }

    fun buyAntidotePotion() {
        val cost = SHOP_ANTIDOTE_COST
        val state = _uiState.value
        val hasDebuffs = hero.poisonTimer > 0f || hero.burnTimer > 0f || hero.bleedTimer > 0f || hero.curseTimer > 0f
        if (state.coins >= cost && (hasDebuffs || hero.wardTimer < 6f)) {
            cleanseHeroDebuffs()
            hero.wardTimer = maxOf(hero.wardTimer, 12f)
            _uiState.update {
                it.copy(
                    coins = it.coins - cost,
                    toxicLoadRatio = 0f,
                    activeStatuses = buildHeroStatusBadges(),
                )
            }
            soundPlayer.playLootPickup(isHeal = true)
        }
    }

    fun buyGoldenElixir() {
        val cost = SHOP_ELIXIR_COST
        val state = _uiState.value
        if (state.coins >= cost) {
            cleanseHeroDebuffs()
            hero.hp = hero.maxHp
            hero.hpTrail = hero.maxHp.toFloat()
            hero.mana = hero.maxMana
            hero.frenzyTimer = maxOf(hero.frenzyTimer, 8f)
            hero.wardTimer = maxOf(hero.wardTimer, 8f)
            _uiState.update {
                it.copy(
                    coins = it.coins - cost,
                    hp = hero.hp,
                    hpTrailRatio = 1f,
                    manaRatio = 1f,
                    toxicLoadRatio = 0f,
                    frenzyActive = true,
                    activeStatuses = buildHeroStatusBadges(),
                )
            }
            soundPlayer.playShopPurchase()
        }
    }

    fun selectLoopUpgrade(option: LoopUpgradeOption) {
        val currentMap = _uiState.value.activeUpgrades.toMutableMap()
        val nextLevel = (currentMap[option.id] ?: 0) + 1
        currentMap[option.id] = nextLevel

        val state = _uiState.value
        val newMaxHp = recalculateMaxHp(state.heroClass, state.equippedArmor, currentMap)
        var newHp = hero.hp
        if (option.id == LoopUpgradeId.IRON_HEART) {
            newHp = (newHp + 45).coerceAtMost(newMaxHp)
            hero.wardTimer = maxOf(hero.wardTimer, 8f)
        } else if (state.isBossDraft) {
            newHp = (newHp + (newMaxHp * 0.35f).toInt()).coerceAtMost(newMaxHp)
            cleanseHeroDebuffs()
        }
        if (state.equippedArmor.waveRegen > 0) {
            newHp = (newHp + state.equippedArmor.waveRegen).coerceAtMost(newMaxHp)
        }

        hero.maxHp = newMaxHp
        hero.hp = newHp
        hero.hpTrail = newHp.toFloat()

        val nextWave = state.waveNumber + 1
        val nextLoop = if (state.isBossDraft) state.loopNumber + 1 else state.loopNumber

        _uiState.update {
            it.copy(
                phase = GamePhase.PLAYING,
                activeUpgrades = currentMap,
                draftOptions = emptyList(),
                hp = newHp,
                maxHp = newMaxHp,
                hpTrailRatio = if (newMaxHp > 0) newHp.toFloat() / newMaxHp else 1f,
                waveNumber = nextWave,
                loopNumber = nextLoop,
                bestLoop = maxOf(it.bestLoop, nextLoop),
                bestWave = maxOf(it.bestWave, nextWave),
            )
        }
        soundPlayer.playUiClose()
        startWave(wave = nextWave, loop = nextLoop)
    }

    fun stepFrame(deltaSeconds: Float) {
        val dt = deltaSeconds.coerceIn(0.001f, 0.05f)
        elapsedTime += dt

        if (_uiState.value.phase != GamePhase.PLAYING) {
            renderTick++
            return
        }

        updateHero(dt)
        updateHeroStatuses(dt)
        updatePassiveAutoSword(dt)
        updateOrbitalBlades(dt)
        updateSpawning(dt)
        updateEnemies(dt)
        updateProjectiles(dt)
        updateLoot(dt)
        updateEffects(dt)

        if (waveBannerTimer > 0f) {
            waveBannerTimer -= dt
            if (waveBannerTimer <= 0f) {
                _uiState.update { it.copy(waveAnnouncement = null) }
            }
        }

        syncHudState()
        checkWaveCompletion()
        renderTick++
    }

    private fun recalculateMaxHp(
        heroClass: HeroClass,
        armor: ArmorTier,
        upgrades: Map<LoopUpgradeId, Int>,
    ): Int {
        val heartLv = upgrades[LoopUpgradeId.IRON_HEART] ?: 0
        return heroClass.baseMaxHp + armor.bonusHp + heartLv * 35
    }

    private fun resetHeroAndWorld(heroClass: HeroClass) {
        hero.x = DungeonTilemap.WORLD_WIDTH / 2f
        hero.y = DungeonTilemap.WORLD_HEIGHT / 2f
        hero.vx = 0f
        hero.vy = 0f
        hero.facingAngle = PI.toFloat() / 2f
        hero.facingLeft = false
        hero.radius = 20f
        hero.maxHp = heroClass.baseMaxHp
        hero.hp = heroClass.baseMaxHp
        hero.hpTrail = heroClass.baseMaxHp.toFloat()
        hero.mana = 60f
        hero.maxMana = 100f
        hero.invulnTimer = 0f
        hero.walkAnimTimer = 0f
        hero.isMoving = false
        hero.attackCooldown = 0f
        hero.manualAttackCooldown = 0f
        hero.swingTimer = 0f
        hero.comboStep = 0
        hero.spinSlashTimer = 0f
        hero.spinSlashCooldown = 0f
        hero.dashTimer = 0f
        hero.dashCooldown = 0f
        hero.frenzyTimer = 0f
        hero.orbitalAngle = 0f
        hero.hitSquashTimer = 0f
        cleanseHeroDebuffs()
        hero.wardTimer = 0f

        enemies.clear()
        enemyProjectiles.clear()
        heroProjectiles.clear()
        lootItems.clear()
        particles.clear()
        afterimages.clear()
        damagePopups.clear()
        enemiesPendingSpawn = 0
        spawnTimer = 0f
        screenShakeTime = 0f
    }

    private fun cleanseHeroDebuffs() {
        hero.poisonTimer = 0f
        hero.poisonTickTimer = 0f
        hero.poisonStacks = 0
        hero.burnTimer = 0f
        hero.burnTickTimer = 0f
        hero.bleedTimer = 0f
        hero.bleedTickTimer = 0f
        hero.curseTimer = 0f
    }

    private fun startWave(wave: Int, loop: Int) {
        val isBossWave = wave % 3 == 0
        if (isBossWave) {
            val bossKind = when ((wave / 3) % 3) {
                1 -> EnemyKind.BOSS_KRAG
                2 -> EnemyKind.BOSS_MALAKOR
                else -> EnemyKind.BOSS_IGNIS
            }
            spawnBoss(bossKind, loop, wave)
            enemiesPendingSpawn = 3 + loop * 2
            spawnTimer = 2.2f
            soundPlayer.playBossSpawn()
            soundPlayer.setMusicTheme(MusicTheme.BOSS)
            waveBannerTimer = 2.6f
            val bossTitleRes = when (bossKind) {
                EnemyKind.BOSS_KRAG -> R.string.boss_orco_krag
                EnemyKind.BOSS_MALAKOR -> R.string.boss_malakor
                else -> R.string.boss_ignis
            }
            _uiState.update {
                it.copy(
                    bossNameRes = bossTitleRes,
                    waveAnnouncement = "¡OLEADA $wave — JEFE!",
                )
            }
        } else {
            val count = 6 + wave * 3 + (loop - 1) * 4
            enemiesPendingSpawn = count
            spawnTimer = 0.1f
            soundPlayer.setMusicTheme(MusicTheme.COMBAT)
            waveBannerTimer = 2.0f
            _uiState.update {
                it.copy(
                    bossNameRes = null,
                    bossHp = 0,
                    bossMaxHp = 0,
                    waveAnnouncement = "BUCLE $loop • OLEADA $wave",
                )
            }
        }
    }

    private fun updateHero(dt: Float) {
        val heroClass = _uiState.value.heroClass
        val windLv = upgradeLevel(LoopUpgradeId.WIND_BOOTS)
        val speedMult = 1f + windLv * 0.15f
        val frenzyMult = if (hero.frenzyTimer > 0f) 1.25f else 1f
        val curseSlow = if (hero.curseTimer > 0f) 0.84f else 1f

        val dirX: Float
        val dirY: Float
        if (hero.dashTimer > 0f) {
            val dashAngle = if (hypot(moveInputX, moveInputY) > 0.1f) {
                atan2(moveInputY, moveInputX)
            } else {
                hero.facingAngle
            }
            dirX = cos(dashAngle) * 2.8f
            dirY = sin(dashAngle) * 2.8f

            afterimageTimer -= dt
            if (afterimageTimer <= 0f) {
                afterimageTimer = 0.045f
                afterimages.add(
                    AfterimageGhost(
                        x = hero.x,
                        y = hero.y,
                        facingLeft = hero.facingLeft,
                        life = 0.22f,
                        tintArgb = _uiState.value.equippedSword.trailColorArgb,
                    )
                )
            }
        } else {
            dirX = moveInputX
            dirY = moveInputY
        }

        val moveSpeed = heroClass.baseSpeed * speedMult * frenzyMult * curseSlow
        hero.vx = dirX * moveSpeed
        hero.vy = dirY * moveSpeed

        val mag = hypot(hero.vx, hero.vy)
        hero.isMoving = mag > 15f
        if (hero.isMoving) {
            hero.walkAnimTimer += dt * 10f
            hero.facingAngle = atan2(hero.vy, hero.vx)
            if (abs(hero.vx) > 8f) {
                hero.facingLeft = hero.vx < 0f
            }
        }

        val resolved = DungeonTilemap.resolveCircleCollision(
            hero.x + hero.vx * dt,
            hero.y + hero.vy * dt,
            hero.radius,
        )
        hero.x = resolved.first
        hero.y = resolved.second

        // Smooth damage trail bar catch-up
        if (hero.hpTrail > hero.hp.toFloat()) {
            hero.hpTrail = (hero.hpTrail - maxOf(18f, hero.maxHp * 0.35f) * dt).coerceAtLeast(hero.hp.toFloat())
        } else {
            hero.hpTrail = hero.hp.toFloat()
        }

        // Passive mana regeneration
        hero.mana = (hero.mana + 5.5f * dt).coerceAtMost(hero.maxMana)

        if (hero.invulnTimer > 0f) hero.invulnTimer = (hero.invulnTimer - dt).coerceAtLeast(0f)
        if (hero.manualAttackCooldown > 0f) hero.manualAttackCooldown = (hero.manualAttackCooldown - dt).coerceAtLeast(0f)
        if (hero.swingTimer > 0f) hero.swingTimer = (hero.swingTimer - dt).coerceAtLeast(0f)
        if (hero.spinSlashTimer > 0f) hero.spinSlashTimer = (hero.spinSlashTimer - dt).coerceAtLeast(0f)
        if (hero.spinSlashCooldown > 0f) hero.spinSlashCooldown = (hero.spinSlashCooldown - dt).coerceAtLeast(0f)
        if (hero.dashTimer > 0f) hero.dashTimer = (hero.dashTimer - dt).coerceAtLeast(0f)
        if (hero.dashCooldown > 0f) hero.dashCooldown = (hero.dashCooldown - dt).coerceAtLeast(0f)
        if (hero.frenzyTimer > 0f) hero.frenzyTimer = (hero.frenzyTimer - dt).coerceAtLeast(0f)
        if (hero.hitSquashTimer > 0f) hero.hitSquashTimer = (hero.hitSquashTimer - dt).coerceAtLeast(0f)
        if (screenShakeTime > 0f) screenShakeTime = (screenShakeTime - dt).coerceAtLeast(0f)
    }

    private fun updateHeroStatuses(dt: Float) {
        if (hero.wardTimer > 0f) {
            hero.wardTimer = (hero.wardTimer - dt).coerceAtLeast(0f)
        }
        if (hero.curseTimer > 0f) {
            hero.curseTimer = (hero.curseTimer - dt).coerceAtLeast(0f)
        }

        if (hero.poisonTimer > 0f) {
            hero.poisonTimer = (hero.poisonTimer - dt).coerceAtLeast(0f)
            hero.poisonTickTimer -= dt
            if (hero.poisonTickTimer <= 0f) {
                hero.poisonTickTimer = 0.85f
                val dmg = (2 + hero.poisonStacks).coerceAtMost(7)
                applyHeroDotDamage(dmg, StatusEffectType.POISON)
            }
            if (hero.poisonTimer <= 0f) hero.poisonStacks = 0
        }

        if (hero.burnTimer > 0f) {
            hero.burnTimer = (hero.burnTimer - dt).coerceAtLeast(0f)
            hero.burnTickTimer -= dt
            if (hero.burnTickTimer <= 0f) {
                hero.burnTickTimer = 0.65f
                applyHeroDotDamage(4, StatusEffectType.BURN)
            }
        }

        if (hero.bleedTimer > 0f) {
            hero.bleedTimer = (hero.bleedTimer - dt).coerceAtLeast(0f)
            hero.bleedTickTimer -= dt
            if (hero.bleedTickTimer <= 0f) {
                hero.bleedTickTimer = 0.72f
                val dmg = if (hero.isMoving) 4 else 2
                applyHeroDotDamage(dmg, StatusEffectType.BLEED)
            }
        }
    }

    private fun applyHeroStatus(type: StatusEffectType, duration: Float) {
        if (hero.wardTimer > 0f) return
        val resist = _uiState.value.equippedArmor.statusResist
        val effectiveDur = duration * (1f - resist)
        if (effectiveDur <= 0.35f) return

        soundPlayer.playStatusEffectSound(type.name.lowercase())

        when (type) {
            StatusEffectType.POISON -> {
                hero.poisonTimer = maxOf(hero.poisonTimer, effectiveDur)
                hero.poisonStacks = (hero.poisonStacks + 1).coerceAtMost(4)
                if (hero.poisonTickTimer <= 0f) hero.poisonTickTimer = 0.65f
            }
            StatusEffectType.BURN -> {
                hero.burnTimer = maxOf(hero.burnTimer, effectiveDur)
                if (hero.burnTickTimer <= 0f) hero.burnTickTimer = 0.55f
            }
            StatusEffectType.BLEED -> {
                hero.bleedTimer = maxOf(hero.bleedTimer, effectiveDur)
                if (hero.bleedTickTimer <= 0f) hero.bleedTickTimer = 0.65f
            }
            StatusEffectType.CURSE -> {
                hero.curseTimer = maxOf(hero.curseTimer, effectiveDur)
            }
            StatusEffectType.WARD -> {
                hero.wardTimer = maxOf(hero.wardTimer, duration)
            }
        }
    }

    private fun applyHeroDotDamage(amount: Int, type: StatusEffectType) {
        if (hero.hp <= 0 || _uiState.value.phase != GamePhase.PLAYING) return
        hero.hp = (hero.hp - amount).coerceAtLeast(0)
        val popupStyle = when (type) {
            StatusEffectType.POISON -> PopupStyle.TOXIC
            StatusEffectType.BURN -> PopupStyle.CRIT
            else -> PopupStyle.NORMAL
        }
        damagePopups.add(
            DamageNumberPopup(
                id = nextId++,
                x = hero.x + Random.nextFloat() * 16f - 8f,
                y = hero.y - hero.radius - 14f,
                text = "-$amount",
                colorArgb = type.colorArgb,
                style = popupStyle,
            )
        )
        spawnPixelBurst(hero.x, hero.y, type.colorArgb, count = 4, speed = 80f)
        if (hero.hp <= 0) {
            triggerGameOver()
        }
    }

    private fun applyStatusToEnemy(enemy: RpgEnemy, type: StatusEffectType, duration: Float) {
        when (type) {
            StatusEffectType.POISON -> {
                enemy.poisonTimer = maxOf(enemy.poisonTimer, duration)
                enemy.poisonStacks = (enemy.poisonStacks + 1).coerceAtMost(5)
                if (enemy.poisonTickTimer <= 0f) enemy.poisonTickTimer = 0.55f
            }
            StatusEffectType.BURN -> {
                enemy.burnTimer = maxOf(enemy.burnTimer, duration)
                if (enemy.burnTickTimer <= 0f) enemy.burnTickTimer = 0.45f
            }
            StatusEffectType.BLEED -> {
                enemy.bleedTimer = maxOf(enemy.bleedTimer, duration)
                if (enemy.bleedTickTimer <= 0f) enemy.bleedTickTimer = 0.55f
            }
            StatusEffectType.CURSE -> {
                enemy.curseTimer = maxOf(enemy.curseTimer, duration)
            }
            StatusEffectType.WARD -> Unit
        }
    }

    private fun updateEnemyStatuses(enemy: RpgEnemy, dt: Float) {
        if (enemy.curseTimer > 0f) {
            enemy.curseTimer = (enemy.curseTimer - dt).coerceAtLeast(0f)
        }
        if (enemy.poisonTimer > 0f) {
            enemy.poisonTimer = (enemy.poisonTimer - dt).coerceAtLeast(0f)
            enemy.poisonTickTimer -= dt
            if (enemy.poisonTickTimer <= 0f && enemy.hp > 0) {
                enemy.poisonTickTimer = 0.65f
                val dmg = (5 + enemy.poisonStacks * 3 + _uiState.value.loopNumber * 2)
                applyDotDamageToEnemy(enemy, dmg, StatusEffectType.POISON, PopupStyle.TOXIC)
            }
            if (enemy.poisonTimer <= 0f) enemy.poisonStacks = 0
        }
        if (enemy.burnTimer > 0f) {
            enemy.burnTimer = (enemy.burnTimer - dt).coerceAtLeast(0f)
            enemy.burnTickTimer -= dt
            if (enemy.burnTickTimer <= 0f && enemy.hp > 0) {
                enemy.burnTickTimer = 0.50f
                val dmg = (9 + _uiState.value.loopNumber * 3)
                applyDotDamageToEnemy(enemy, dmg, StatusEffectType.BURN, PopupStyle.CRIT)
            }
        }
        if (enemy.bleedTimer > 0f) {
            enemy.bleedTimer = (enemy.bleedTimer - dt).coerceAtLeast(0f)
            enemy.bleedTickTimer -= dt
            if (enemy.bleedTickTimer <= 0f && enemy.hp > 0) {
                enemy.bleedTickTimer = 0.60f
                val movingBonus = if (hypot(enemy.vx, enemy.vy) > 40f) 4 else 0
                val dmg = 7 + movingBonus + _uiState.value.loopNumber * 2
                applyDotDamageToEnemy(enemy, dmg, StatusEffectType.BLEED, PopupStyle.NORMAL)
            }
        }
    }

    private fun applyDotDamageToEnemy(
        enemy: RpgEnemy,
        amount: Int,
        status: StatusEffectType,
        style: PopupStyle,
    ) {
        val cursedMult = if (enemy.curseTimer > 0f) 1.25f else 1f
        val finalDmg = (amount * cursedMult).toInt().coerceAtLeast(1)
        enemy.hp = (enemy.hp - finalDmg).coerceAtLeast(0)
        damagePopups.add(
            DamageNumberPopup(
                id = nextId++,
                x = enemy.x + Random.nextFloat() * 14f - 7f,
                y = enemy.y - enemy.radius - 10f,
                text = "-$finalDmg",
                colorArgb = status.colorArgb,
                isCrit = style == PopupStyle.CRIT,
                style = style,
            )
        )
        spawnPixelBurst(enemy.x, enemy.y, status.colorArgb, count = 4, speed = 95f)
    }

    private fun updatePassiveAutoSword(dt: Float) {
        if (hero.attackCooldown > 0f) {
            hero.attackCooldown = (hero.attackCooldown - dt).coerceAtLeast(0f)
        }
        if (hero.attackCooldown > 0f || enemies.isEmpty()) return

        val swordRange = getSwordRange()
        val halfForwardCone = (64f * PI.toFloat() / 180f)
        var targetInFront: RpgEnemy? = null
        var bestDist = Float.MAX_VALUE

        for (enemy in enemies) {
            val dx = enemy.x - hero.x
            val dy = enemy.y - hero.y
            val dist = hypot(dx, dy)
            if (dist <= swordRange + enemy.radius + 10f) {
                val angleDiff = abs(normalizeAngle(atan2(dy, dx) - hero.facingAngle))
                if (angleDiff <= halfForwardCone || dist <= hero.radius + enemy.radius + 16f) {
                    if (dist < bestDist) {
                        bestDist = dist
                        targetInFront = enemy
                    }
                }
            }
        }

        if (targetInFront != null) {
            val aim = atan2(targetInFront.y - hero.y, targetInFront.x - hero.x)
            performSwordSwing(aimAngle = aim, isManualBonus = false)
        }
    }

    private fun performSwordSwing(aimAngle: Float, isManualBonus: Boolean) {
        val state = _uiState.value
        val heroClass = state.heroClass
        val swordTier = state.equippedSword
        val hasteLv = upgradeLevel(LoopUpgradeId.ARCANE_HASTE)
        val attackSpeedMult = (1f + hasteLv * 0.18f + swordTier.speedBonus) * (if (hero.frenzyTimer > 0f) 1.38f else 1f)
        hero.attackCooldown = (heroClass.baseAttackInterval / attackSpeedMult).coerceAtLeast(0.24f)

        hero.facingAngle = aimAngle
        hero.facingLeft = cos(aimAngle) < 0f

        val step = hero.comboStep
        hero.comboStep = (hero.comboStep + 1) % 3
        val isFinisher = (step == 2)

        val arcHalfSpan = ((if (isFinisher) 74f else 56f) + upgradeLevel(LoopUpgradeId.WIDE_ARC) * 11f)
            .coerceAtMost(112f) * (PI.toFloat() / 180f)
        if (step % 2 == 0) {
            hero.swingStartAngle = aimAngle - arcHalfSpan
            hero.swingEndAngle = aimAngle + arcHalfSpan
        } else {
            hero.swingStartAngle = aimAngle + arcHalfSpan
            hero.swingEndAngle = aimAngle - arcHalfSpan
        }
        hero.swingDuration = if (isFinisher) 0.27f else 0.21f
        hero.swingTimer = hero.swingDuration
        soundPlayer.playSwordSwing(step)

        val swordRange = getSwordRange() * (if (isFinisher) 1.15f else 1f)
        val baseDmg = (getSwordDamage() * (if (isFinisher) 1.42f else 1f) * (if (isManualBonus) 1.12f else 1f)).toInt()
        val maxConeAngle = arcHalfSpan * 1.16f
        val poisonLv = upgradeLevel(LoopUpgradeId.POISON_BLADE)
        val emberLv = upgradeLevel(LoopUpgradeId.EMBER_AURA)
        val sharpLv = upgradeLevel(LoopUpgradeId.SHARP_BLADE)

        for (enemy in enemies) {
            val dx = enemy.x - hero.x
            val dy = enemy.y - hero.y
            val dist = hypot(dx, dy)
            if (dist <= swordRange + enemy.radius) {
                val angleToEnemy = atan2(dy, dx)
                val diff = abs(normalizeAngle(angleToEnemy - aimAngle))
                if (diff <= maxConeAngle || dist <= hero.radius + enemy.radius + 10f) {
                    val critChance = 0.12f + swordTier.critBonus + sharpLv * 0.05f
                    val isCrit = isFinisher || Random.nextFloat() < critChance
                    val dmg = if (isCrit) (baseDmg * 1.48f).toInt() else baseDmg
                    val kb = if (isFinisher) 210f else 135f
                    applyDamageToEnemy(enemy, dmg, isCrit = isCrit, knockbackForce = kb, playHitSfx = true)
                    hero.mana = (hero.mana + 7f).coerceAtMost(hero.maxMana)

                    // Weapon & Upgrade Status Effects
                    val swordStatus = swordTier.inflictedStatus
                    if (swordStatus != null && (isFinisher || Random.nextFloat() < 0.45f)) {
                        applyStatusToEnemy(enemy, swordStatus, duration = 3.8f)
                        if (swordTier == SwordTier.DRAGONSLAYER && isCrit) {
                            applyStatusToEnemy(enemy, StatusEffectType.BLEED, duration = 3.5f)
                        }
                    }
                    if (poisonLv > 0) {
                        applyStatusToEnemy(enemy, StatusEffectType.POISON, duration = 3.5f + poisonLv * 0.6f)
                    }
                    if (emberLv > 0 && isFinisher) {
                        applyStatusToEnemy(enemy, StatusEffectType.BURN, duration = 3.4f)
                    }
                    if (sharpLv > 0 && isCrit) {
                        applyStatusToEnemy(enemy, StatusEffectType.BLEED, duration = 3.2f)
                    }
                }
            }
        }

        val waveLv = upgradeLevel(LoopUpgradeId.SWORD_WAVE)
        if (waveLv > 0 && (isFinisher || isManualBonus)) {
            val speed = 490f
            heroProjectiles.add(
                HeroSlashProjectile(
                    id = nextId++,
                    x = hero.x + cos(aimAngle) * 24f,
                    y = hero.y + sin(aimAngle) * 24f,
                    vx = cos(aimAngle) * speed,
                    vy = sin(aimAngle) * speed,
                    angle = aimAngle,
                    radius = 22f + waveLv * 4f,
                    damage = (baseDmg * (0.65f + waveLv * 0.20f)).toInt(),
                    colorArgb = swordTier.trailColorArgb,
                )
            )
        }
    }

    private fun updateOrbitalBlades(dt: Float) {
        val orbitalCount = upgradeLevel(LoopUpgradeId.ORBITAL_BLADE)
        if (orbitalCount <= 0) return

        hero.orbitalAngle = (hero.orbitalAngle + 3.4f * dt) % (2f * PI.toFloat())
        val orbitRadius = 74f
        val bladeDmg = (getSwordDamage() * 0.62f).toInt().coerceAtLeast(10)

        for (enemy in enemies) {
            if (enemy.orbitalHitCooldown > 0f) continue
            for (i in 0 until orbitalCount.coerceAtMost(4)) {
                val angle = hero.orbitalAngle + i * (2f * PI.toFloat() / orbitalCount.coerceAtMost(4))
                val bx = hero.x + cos(angle) * orbitRadius
                val by = hero.y + sin(angle) * orbitRadius
                if (hypot(enemy.x - bx, enemy.y - by) <= enemy.radius + 18f) {
                    enemy.orbitalHitCooldown = 0.42f
                    applyDamageToEnemy(enemy, bladeDmg, isCrit = false, knockbackForce = 75f, playHitSfx = true)
                    break
                }
            }
        }
    }

    private fun updateSpawning(dt: Float) {
        if (enemiesPendingSpawn <= 0) return
        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            val wave = _uiState.value.waveNumber
            val loop = _uiState.value.loopNumber
            val batch = if (enemiesPendingSpawn >= 3 && wave >= 2) 2 else 1
            repeat(batch) {
                if (enemiesPendingSpawn > 0) {
                    spawnWaveEnemy(wave, loop)
                    enemiesPendingSpawn--
                }
            }
            spawnTimer = (1.10f - loop * 0.10f).coerceAtLeast(0.45f)
        }
    }

    private fun updateEnemies(dt: Float) {
        val iterator = enemies.iterator()
        while (iterator.hasNext()) {
            val enemy = iterator.next()
            updateEnemyStatuses(enemy, dt)
            if (enemy.hp <= 0) {
                onEnemyKilled(enemy)
                iterator.remove()
                continue
            }

            if (enemy.hitFlashTimer > 0f) enemy.hitFlashTimer = (enemy.hitFlashTimer - dt).coerceAtLeast(0f)
            if (enemy.orbitalHitCooldown > 0f) enemy.orbitalHitCooldown = (enemy.orbitalHitCooldown - dt).coerceAtLeast(0f)
            if (enemy.attackAnimTimer > 0f) enemy.attackAnimTimer = (enemy.attackAnimTimer - dt).coerceAtLeast(0f)

            val dx = hero.x - enemy.x
            val dy = hero.y - enemy.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            enemy.facingLeft = dx < 0f
            enemy.animTimer += dt * 7.5f

            if (enemy.isBoss) {
                updateBossAi(enemy, dx, dy, dist, dt)
            } else {
                updateStandardEnemyAi(enemy, dx, dy, dist, dt)
            }

            if (enemy.curseTimer > 0f) {
                enemy.vx *= 0.82f
                enemy.vy *= 0.82f
            }

            enemy.knockbackVx *= (1f - 9f * dt).coerceAtLeast(0f)
            enemy.knockbackVy *= (1f - 9f * dt).coerceAtLeast(0f)

            val resolved = DungeonTilemap.resolveCircleCollision(
                enemy.x + enemy.vx * dt,
                enemy.y + enemy.vy * dt,
                enemy.radius,
            )
            enemy.x = resolved.first
            enemy.y = resolved.second

            if (!enemy.isBoss) {
                for (other in enemies) {
                    if (other.id == enemy.id) continue
                    val sx = enemy.x - other.x
                    val sy = enemy.y - other.y
                    val sDist = hypot(sx, sy)
                    val minSep = enemy.radius + other.radius
                    if (sDist in 0.5f..minSep) {
                        enemy.x += (sx / sDist) * 35f * dt
                        enemy.y += (sy / sDist) * 35f * dt
                    }
                }
            }

            val hitDist = hypot(hero.x - enemy.x, hero.y - enemy.y)
            if (!enemy.isBoss && hitDist <= hero.radius + enemy.radius + 26f && enemy.attackAnimTimer <= 0f && enemy.telegraphTimer <= 0f) {
                enemy.attackAnimTimer = 0.42f
            }
            if (hitDist <= hero.radius + enemy.radius * 0.85f) {
                val contactStatus = statusForEnemyKind(enemy.kind)
                damageHero(enemy.contactDamage, enemy.x, enemy.y, contactStatus)
            }
        }
    }

    private fun statusForEnemyKind(kind: EnemyKind): StatusEffectType? = when (kind) {
        EnemyKind.SLIME, EnemyKind.SPIDER -> StatusEffectType.POISON
        EnemyKind.FIRE_IMP, EnemyKind.BOSS_IGNIS -> StatusEffectType.BURN
        EnemyKind.SKELETON, EnemyKind.WEREWOLF, EnemyKind.IRON_KNIGHT -> StatusEffectType.BLEED
        EnemyKind.CULTIST, EnemyKind.VOID_MAGE, EnemyKind.BOSS_MALAKOR -> StatusEffectType.CURSE
        else -> null
    }

    private fun updateStandardEnemyAi(enemy: RpgEnemy, dx: Float, dy: Float, dist: Float, dt: Float) {
        val nx = dx / dist
        val ny = dy / dist
        val perpX = -ny * enemy.flankSign
        val perpY = nx * enemy.flankSign

        when (enemy.kind) {
            EnemyKind.CULTIST, EnemyKind.BAT -> {
                val flankWeight = if (dist < 180f) 0.65f else 0.22f
                enemy.vx = (nx + perpX * flankWeight) * enemy.speed + enemy.knockbackVx
                enemy.vy = (ny + perpY * flankWeight) * enemy.speed + enemy.knockbackVy
            }

            EnemyKind.ZOMBIE -> {
                enemy.vx = (nx + perpX * 0.14f) * enemy.speed + enemy.knockbackVx
                enemy.vy = (ny + perpY * 0.14f) * enemy.speed + enemy.knockbackVy
            }

            EnemyKind.SLIME -> {
                val hopMult = 0.68f + 0.65f * abs(sin(enemy.animTimer * 0.55f))
                enemy.vx = nx * enemy.speed * hopMult + enemy.knockbackVx
                enemy.vy = ny * enemy.speed * hopMult + enemy.knockbackVy
            }

            EnemyKind.SKELETON, EnemyKind.IRON_KNIGHT -> {
                enemy.attackTimer -= dt
                when (enemy.aiState) {
                    EnemyAiState.WINDUP_ATTACK -> {
                        enemy.telegraphTimer -= dt
                        enemy.vx = enemy.knockbackVx * 0.25f
                        enemy.vy = enemy.knockbackVy * 0.25f
                        if (enemy.telegraphTimer <= 0f) {
                            enemy.aiState = EnemyAiState.CHARGING
                            enemy.aiTimer = 0.24f
                            enemy.attackAnimTimer = 0.44f
                        }
                    }
                    EnemyAiState.CHARGING -> {
                        enemy.aiTimer -= dt
                        val lungeMult = if (enemy.kind == EnemyKind.IRON_KNIGHT) 2.25f else 2.55f
                        enemy.vx = enemy.chargeDirX * enemy.speed * lungeMult
                        enemy.vy = enemy.chargeDirY * enemy.speed * lungeMult
                        if (enemy.aiTimer <= 0f) {
                            enemy.aiState = EnemyAiState.CHASE
                            enemy.attackTimer = if (enemy.kind == EnemyKind.IRON_KNIGHT) 2.1f else 1.75f
                        }
                    }
                    else -> {
                        val flank = if (dist < 150f) 0.35f else 0.12f
                        enemy.vx = (nx + perpX * flank) * enemy.speed + enemy.knockbackVx
                        enemy.vy = (ny + perpY * flank) * enemy.speed + enemy.knockbackVy
                        if (enemy.attackTimer <= 0f && dist <= 135f) {
                            enemy.aiState = EnemyAiState.WINDUP_ATTACK
                            enemy.telegraphTimer = 0.34f
                            enemy.telegraphDuration = 0.34f
                            enemy.telegraphX = hero.x
                            enemy.telegraphY = hero.y
                            enemy.chargeDirX = nx
                            enemy.chargeDirY = ny
                            enemy.facingLeft = nx < 0f
                        }
                    }
                }
            }

            EnemyKind.WEREWOLF -> {
                enemy.attackTimer -= dt
                when (enemy.aiState) {
                    EnemyAiState.WINDUP_ATTACK -> {
                        enemy.telegraphTimer -= dt
                        enemy.vx = 0f
                        enemy.vy = 0f
                        if (enemy.telegraphTimer <= 0f) {
                            enemy.aiState = EnemyAiState.CHARGING
                            enemy.aiTimer = 0.34f
                            enemy.attackAnimTimer = 0.46f
                        }
                    }
                    EnemyAiState.CHARGING -> {
                        enemy.aiTimer -= dt
                        enemy.vx = enemy.chargeDirX * enemy.speed * 2.65f
                        enemy.vy = enemy.chargeDirY * enemy.speed * 2.65f
                        if (enemy.aiTimer <= 0f) {
                            enemy.aiState = EnemyAiState.FLANK
                            enemy.attackTimer = 2.0f
                        }
                    }
                    else -> {
                        enemy.vx = (nx * 0.85f + perpX * 0.55f) * enemy.speed + enemy.knockbackVx
                        enemy.vy = (ny * 0.85f + perpY * 0.55f) * enemy.speed + enemy.knockbackVy
                        if (enemy.attackTimer <= 0f && dist in 85f..230f) {
                            enemy.aiState = EnemyAiState.WINDUP_ATTACK
                            enemy.telegraphTimer = 0.42f
                            enemy.telegraphDuration = 0.42f
                            enemy.telegraphX = hero.x
                            enemy.telegraphY = hero.y
                            enemy.chargeDirX = nx
                            enemy.chargeDirY = ny
                            enemy.facingLeft = nx < 0f
                        }
                    }
                }
            }

            EnemyKind.SPIDER -> {
                enemy.attackTimer -= dt
                if (enemy.telegraphTimer > 0f) {
                    enemy.telegraphTimer -= dt
                    enemy.vx = 0f
                    enemy.vy = 0f
                    if (enemy.telegraphTimer <= 0f) {
                        val shootAngle = atan2(enemy.telegraphY - enemy.y, enemy.telegraphX - enemy.x)
                        enemy.attackAnimTimer = 0.44f
                        enemyProjectiles.add(
                            EnemyProjectile(
                                id = nextId++,
                                x = enemy.x,
                                y = enemy.y,
                                vx = cos(shootAngle) * 245f,
                                vy = sin(shootAngle) * 245f,
                                radius = 7f,
                                damage = enemy.contactDamage,
                                colorArgb = StatusEffectType.POISON.colorArgb,
                                life = 1.4f,
                                statusEffect = StatusEffectType.POISON,
                            )
                        )
                        enemy.attackTimer = 2.2f
                    }
                } else {
                    enemy.vx = (nx * 0.80f + perpX * 0.50f) * enemy.speed + enemy.knockbackVx
                    enemy.vy = (ny * 0.80f + perpY * 0.50f) * enemy.speed + enemy.knockbackVy
                    if (enemy.attackTimer <= 0f && dist in 115f..255f) {
                        enemy.aiState = EnemyAiState.WINDUP_ATTACK
                        enemy.telegraphTimer = 0.42f
                        enemy.telegraphDuration = 0.42f
                        enemy.telegraphX = hero.x
                        enemy.telegraphY = hero.y
                    }
                }
            }

            EnemyKind.FIRE_IMP, EnemyKind.VOID_MAGE -> {
                enemy.attackTimer -= dt
                if (enemy.telegraphTimer > 0f) {
                    enemy.telegraphTimer -= dt
                    enemy.vx = enemy.knockbackVx * 0.3f
                    enemy.vy = enemy.knockbackVy * 0.3f
                    if (enemy.telegraphTimer <= 0f) {
                        val shootAngle = atan2(enemy.telegraphY - enemy.y, enemy.telegraphX - enemy.x)
                        val isImp = enemy.kind == EnemyKind.FIRE_IMP
                        enemy.attackAnimTimer = 0.46f
                        enemyProjectiles.add(
                            EnemyProjectile(
                                id = nextId++,
                                x = enemy.x,
                                y = enemy.y,
                                vx = cos(shootAngle) * (if (isImp) 275f else 255f),
                                vy = sin(shootAngle) * (if (isImp) 275f else 255f),
                                radius = if (isImp) 8f else 9f,
                                damage = enemy.contactDamage,
                                colorArgb = if (isImp) COLOR_EMBER else COLOR_PURPLE,
                                statusEffect = if (isImp) StatusEffectType.BURN else StatusEffectType.CURSE,
                            )
                        )
                        enemy.attackTimer = if (isImp) 2.0f else 2.25f
                    }
                } else if (dist < 120f) {
                    enemy.aiState = EnemyAiState.KITE_RETREAT
                    enemy.vx = (-nx * 0.85f + perpX * 0.42f) * enemy.speed + enemy.knockbackVx
                    enemy.vy = (-ny * 0.85f + perpY * 0.42f) * enemy.speed + enemy.knockbackVy
                } else if (dist <= 285f && enemy.attackTimer <= 0f) {
                    enemy.aiState = EnemyAiState.WINDUP_ATTACK
                    enemy.telegraphTimer = 0.56f
                    enemy.telegraphDuration = 0.56f
                    enemy.telegraphX = hero.x
                    enemy.telegraphY = hero.y
                    enemy.vx = 0f
                    enemy.vy = 0f
                } else {
                    enemy.aiState = EnemyAiState.CHASE
                    val moveFactor = if (dist < 190f) 0.30f else 1f
                    enemy.vx = (nx * moveFactor + perpX * 0.48f) * enemy.speed + enemy.knockbackVx
                    enemy.vy = (ny * moveFactor + perpY * 0.48f) * enemy.speed + enemy.knockbackVy
                }
            }

            EnemyKind.BRUTE -> {
                enemy.attackTimer -= dt
                when (enemy.aiState) {
                    EnemyAiState.WINDUP_ATTACK -> {
                        enemy.telegraphTimer -= dt
                        enemy.vx = 0f
                        enemy.vy = 0f
                        if (enemy.telegraphTimer <= 0f) {
                            enemy.aiState = EnemyAiState.CHARGING
                            enemy.aiTimer = 0.52f
                            enemy.attackAnimTimer = 0.55f
                        }
                    }
                    EnemyAiState.CHARGING -> {
                        enemy.aiTimer -= dt
                        enemy.vx = enemy.chargeDirX * enemy.speed * 3.05f
                        enemy.vy = enemy.chargeDirY * enemy.speed * 3.05f
                        if (enemy.aiTimer <= 0f) {
                            enemy.aiState = EnemyAiState.CHASE
                            enemy.attackTimer = 2.9f
                            spawnPixelBurst(enemy.x, enemy.y, COLOR_EMBER, count = 10, speed = 140f)
                        }
                    }
                    else -> {
                        enemy.vx = nx * enemy.speed + enemy.knockbackVx * 0.28f
                        enemy.vy = ny * enemy.speed + enemy.knockbackVy * 0.28f
                        if (enemy.attackTimer <= 0f && dist < 245f) {
                            enemy.aiState = EnemyAiState.WINDUP_ATTACK
                            enemy.telegraphTimer = 0.68f
                            enemy.telegraphDuration = 0.68f
                            enemy.telegraphX = enemy.x + nx * 210f
                            enemy.telegraphY = enemy.y + ny * 210f
                            enemy.chargeDirX = nx
                            enemy.chargeDirY = ny
                        }
                    }
                }
            }

            else -> Unit
        }
    }

    private fun updateBossAi(boss: RpgEnemy, dx: Float, dy: Float, dist: Float, dt: Float) {
        if (!boss.enraged && boss.hp <= boss.maxHp / 2) {
            boss.enraged = true
            soundPlayer.playRageUp()
            spawnPixelBurst(boss.x, boss.y, COLOR_CRIMSON, count = 24, speed = 260f)
            enemiesPendingSpawn += 2
            spawnTimer = 0.05f
        }
        val enrageMult = if (boss.enraged) 1.32f else 1f

        when (boss.kind) {
            EnemyKind.BOSS_KRAG -> {
                if (boss.telegraphTimer > 0f) {
                    boss.telegraphTimer -= dt
                    boss.vx = 0f
                    boss.vy = 0f
                    if (boss.telegraphTimer <= 0f) {
                        val slamRadius = if (boss.enraged) 172f else 148f
                        spawnPixelBurst(boss.x, boss.y, COLOR_EMBER, count = 26, speed = 300f)
                        screenShakeTime = 0.28f
                        screenShakeStrength = 11f
                        if (hypot(hero.x - boss.x, hero.y - boss.y) <= slamRadius + hero.radius) {
                            damageHero(boss.contactDamage + 10, boss.x, boss.y, StatusEffectType.BLEED)
                        }
                    }
                } else {
                    boss.vx = (dx / dist) * boss.speed * enrageMult + boss.knockbackVx * 0.25f
                    boss.vy = (dy / dist) * boss.speed * enrageMult + boss.knockbackVy * 0.25f
                    boss.attackTimer -= dt
                    if (boss.attackTimer <= 0f && dist < 215f) {
                        boss.telegraphTimer = if (boss.enraged) 0.68f else 0.85f
                        boss.telegraphDuration = boss.telegraphTimer
                        boss.telegraphX = boss.x
                        boss.telegraphY = boss.y
                        boss.attackTimer = if (boss.enraged) 2.3f else 3.0f
                    }
                }
            }

            EnemyKind.BOSS_MALAKOR -> {
                val desiredSpeed = if (dist < 175f) -boss.speed * 0.5f else boss.speed
                boss.vx = (dx / dist) * desiredSpeed * enrageMult + boss.knockbackVx * 0.25f
                boss.vy = (dy / dist) * desiredSpeed * enrageMult + boss.knockbackVy * 0.25f
                boss.attackTimer -= dt
                if (boss.attackTimer <= 0f) {
                    boss.attackTimer = if (boss.enraged) 1.75f else 2.3f
                    val baseAngle = atan2(dy, dx)
                    val spread = if (boss.enraged) listOf(-0.42f, -0.21f, 0f, 0.21f, 0.42f) else listOf(-0.3f, 0f, 0.3f)
                    for (offset in spread) {
                        val angle = baseAngle + offset
                        enemyProjectiles.add(
                            EnemyProjectile(
                                id = nextId++,
                                x = boss.x,
                                y = boss.y,
                                vx = cos(angle) * 260f,
                                vy = sin(angle) * 260f,
                                radius = 11f,
                                damage = 18 + _uiState.value.loopNumber * 4,
                                colorArgb = COLOR_PURPLE,
                                statusEffect = StatusEffectType.CURSE,
                            )
                        )
                    }
                }
            }

            EnemyKind.BOSS_IGNIS -> {
                boss.vx = (dx / dist) * boss.speed * enrageMult + boss.knockbackVx * 0.25f
                boss.vy = (dy / dist) * boss.speed * enrageMult + boss.knockbackVy * 0.25f
                boss.attackTimer -= dt
                if (boss.attackTimer <= 0f) {
                    boss.attackTimer = if (boss.enraged) 1.55f else 2.0f
                    val baseAngle = atan2(dy, dx)
                    val countRange = if (boss.enraged) -3..3 else -2..2
                    for (i in countRange) {
                        val angle = baseAngle + i * 0.20f
                        enemyProjectiles.add(
                            EnemyProjectile(
                                id = nextId++,
                                x = boss.x,
                                y = boss.y,
                                vx = cos(angle) * 290f,
                                vy = sin(angle) * 290f,
                                radius = 12f,
                                damage = 20 + _uiState.value.loopNumber * 5,
                                colorArgb = COLOR_EMBER,
                                statusEffect = StatusEffectType.BURN,
                            )
                        )
                    }
                }
            }

            else -> Unit
        }
    }

    private fun updateProjectiles(dt: Float) {
        val eIter = enemyProjectiles.iterator()
        while (eIter.hasNext()) {
            val p = eIter.next()
            p.life -= dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.life <= 0f || DungeonTilemap.isPointInsideWall(p.x, p.y)) {
                eIter.remove()
                continue
            }
            if (hypot(hero.x - p.x, hero.y - p.y) <= hero.radius + p.radius) {
                damageHero(p.damage, p.x, p.y, p.statusEffect)
                eIter.remove()
            }
        }

        val hIter = heroProjectiles.iterator()
        while (hIter.hasNext()) {
            val p = hIter.next()
            p.life -= dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.life <= 0f || DungeonTilemap.isPointInsideWall(p.x, p.y)) {
                hIter.remove()
                continue
            }
            for (enemy in enemies) {
                if (enemy.id !in p.hitEnemyIds && hypot(enemy.x - p.x, enemy.y - p.y) <= enemy.radius + p.radius) {
                    p.hitEnemyIds.add(enemy.id)
                    applyDamageToEnemy(enemy, p.damage, isCrit = false, knockbackForce = 95f, playHitSfx = true)
                    applyStatusToEnemy(enemy, StatusEffectType.CURSE, duration = 3.0f)
                }
            }
        }
    }

    private fun updateLoot(dt: Float) {
        val iter = lootItems.iterator()
        while (iter.hasNext()) {
            val item = iter.next()
            item.bobPhase += dt * 5.0f
            item.life -= dt
            if (item.life <= 0f) {
                iter.remove()
                continue
            }

            val dx = hero.x - item.x
            val dy = hero.y - item.y
            val dist = hypot(dx, dy)
            if (dist in 1f..125f) {
                item.x += (dx / dist) * 240f * dt
                item.y += (dy / dist) * 240f * dt
            }
            if (dist <= hero.radius + 22f) {
                iter.remove()
                when (item.kind) {
                    LootKind.POTION_HP -> {
                        val healAmt = (hero.maxHp * 0.24f).toInt().coerceAtLeast(24)
                        hero.hp = (hero.hp + healAmt).coerceAtMost(hero.maxHp)
                        hero.hpTrail = maxOf(hero.hpTrail, hero.hp.toFloat())
                        // Potions ease poison slightly
                        if (hero.poisonTimer > 0f) hero.poisonTimer = (hero.poisonTimer - 1.5f).coerceAtLeast(0f)
                        soundPlayer.playLootPickup(isHeal = true)
                        damagePopups.add(
                            DamageNumberPopup(
                                id = nextId++,
                                x = hero.x,
                                y = hero.y - 26f,
                                text = "+$healAmt",
                                colorArgb = COLOR_EMERALD,
                                style = PopupStyle.HEAL,
                            )
                        )
                    }
                    LootKind.GOLD_COIN -> {
                        _uiState.update { it.copy(coins = it.coins + item.value, score = it.score + item.value * 2) }
                        soundPlayer.playCoinPickup()
                        damagePopups.add(
                            DamageNumberPopup(
                                id = nextId++,
                                x = hero.x,
                                y = hero.y - 26f,
                                text = "+${item.value}",
                                colorArgb = COLOR_GOLD,
                                style = PopupStyle.CRIT,
                            )
                        )
                    }
                    LootKind.FRENZY_SHARD -> {
                        hero.frenzyTimer = 6.5f
                        hero.mana = (hero.mana + 30f).coerceAtMost(hero.maxMana)
                        soundPlayer.playRageUp()
                        damagePopups.add(
                            DamageNumberPopup(
                                id = nextId++,
                                x = hero.x,
                                y = hero.y - 26f,
                                text = "¡FRENESÍ!",
                                colorArgb = COLOR_CYAN,
                                isCrit = true,
                            )
                        )
                    }
                }
            }
        }
    }

    private fun updateEffects(dt: Float) {
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.life -= dt
            if (p.life <= 0f) pIter.remove() else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vx *= 0.92f
                p.vy *= 0.92f
            }
        }

        val aIter = afterimages.iterator()
        while (aIter.hasNext()) {
            val a = aIter.next()
            a.life -= dt
            if (a.life <= 0f) aIter.remove()
        }

        val dIter = damagePopups.iterator()
        while (dIter.hasNext()) {
            val d = dIter.next()
            d.life -= dt
            if (d.life <= 0f) dIter.remove() else {
                d.y -= 48f * dt
            }
        }
    }

    private fun applyDamageToEnemy(
        enemy: RpgEnemy,
        amount: Int,
        isCrit: Boolean,
        knockbackForce: Float,
        playHitSfx: Boolean = true,
    ) {
        val cursedMult = if (enemy.curseTimer > 0f) 1.25f else 1f
        val finalDmg = (amount * cursedMult).toInt().coerceAtLeast(1)
        enemy.hp = (enemy.hp - finalDmg).coerceAtLeast(0)
        enemy.hitFlashTimer = 0.13f

        val dx = enemy.x - hero.x
        val dy = enemy.y - hero.y
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        val kbScale = when {
            enemy.isBoss -> 0.16f
            enemy.kind == EnemyKind.BRUTE || enemy.kind == EnemyKind.IRON_KNIGHT -> 0.28f
            else -> 0.85f
        }
        enemy.knockbackVx = (dx / dist) * knockbackForce * kbScale
        enemy.knockbackVy = (dy / dist) * knockbackForce * kbScale

        if (playHitSfx) {
            soundPlayer.playEnemyHit(isCrit)
        }
        damagePopups.add(
            DamageNumberPopup(
                id = nextId++,
                x = enemy.x + Random.nextFloat() * 14f - 7f,
                y = enemy.y - enemy.radius - 8f,
                text = "-$finalDmg",
                colorArgb = if (isCrit) COLOR_GOLD else COLOR_WHITE,
                isCrit = isCrit,
                style = if (isCrit) PopupStyle.CRIT else PopupStyle.NORMAL,
            )
        )
        spawnPixelBurst(enemy.x, enemy.y, if (isCrit) COLOR_GOLD else _uiState.value.equippedSword.trailColorArgb, count = 6, speed = 155f)
    }

    private fun onEnemyKilled(enemy: RpgEnemy) {
        val vampLv = upgradeLevel(LoopUpgradeId.VAMPIRIC_EDGE)
        if (vampLv > 0) {
            hero.hp = (hero.hp + vampLv * 4).coerceAtMost(hero.maxHp)
            hero.hpTrail = maxOf(hero.hpTrail, hero.hp.toFloat())
            if (hero.poisonTimer > 0f) {
                hero.poisonTimer = (hero.poisonTimer - 0.8f * vampLv).coerceAtLeast(0f)
            }
        }

        if (enemy.kind == EnemyKind.IRON_KNIGHT || enemy.kind == EnemyKind.SKELETON) {
            soundPlayer.playWeaponBreak()
        }

        val burstColor = when (enemy.kind) {
            EnemyKind.SLIME -> 0xFF4ADE80
            EnemyKind.CULTIST -> 0xFFE63946
            EnemyKind.SKELETON, EnemyKind.IRON_KNIGHT -> 0xFFE2E8F0
            EnemyKind.ZOMBIE -> 0xFF84CC16
            EnemyKind.WEREWOLF -> 0xFF94A3B8
            EnemyKind.SPIDER, EnemyKind.BAT, EnemyKind.VOID_MAGE -> 0xFFD946EF
            EnemyKind.FIRE_IMP, EnemyKind.BRUTE -> 0xFFFF7B00
            else -> COLOR_GOLD
        }
        spawnPixelBurst(enemy.x, enemy.y, burstColor, count = if (enemy.isBoss) 30 else 12, speed = 220f)

        _uiState.update {
            it.copy(
                score = it.score + enemy.scoreValue,
                kills = it.kills + 1,
                hp = hero.hp,
            )
        }

        if (enemy.isBoss) {
            repeat(4) { idx ->
                lootItems.add(
                    MapLoot(
                        id = nextId++,
                        kind = LootKind.GOLD_COIN,
                        value = (enemy.coinDrop / 4).coerceAtLeast(15),
                        x = enemy.x + (idx - 1.5f) * 18f,
                        y = enemy.y + (if (idx % 2 == 0) -10f else 10f),
                    )
                )
            }
            lootItems.add(MapLoot(id = nextId++, kind = LootKind.POTION_HP, x = enemy.x, y = enemy.y - 22f))
        } else {
            val roll = Random.nextFloat()
            if (roll < 0.58f) {
                lootItems.add(MapLoot(id = nextId++, kind = LootKind.GOLD_COIN, value = enemy.coinDrop, x = enemy.x, y = enemy.y))
            } else if (roll < 0.72f) {
                lootItems.add(MapLoot(id = nextId++, kind = LootKind.POTION_HP, x = enemy.x, y = enemy.y))
            } else if (roll < 0.78f) {
                lootItems.add(MapLoot(id = nextId++, kind = LootKind.FRENZY_SHARD, x = enemy.x, y = enemy.y))
            }
        }
    }

    private fun damageHero(
        rawDamage: Int,
        sourceX: Float,
        sourceY: Float,
        statusEffect: StatusEffectType? = null,
    ) {
        if (hero.invulnTimer > 0f) return
        val armorReduction = _uiState.value.equippedArmor.damageReduction
        val wardMult = if (hero.wardTimer > 0f) 0.70f else 1f
        val curseMult = if (hero.curseTimer > 0f) 1.25f else 1f
        val finalDmg = (rawDamage * (1f - armorReduction) * wardMult * curseMult).toInt().coerceAtLeast(2)

        hero.hp = (hero.hp - finalDmg).coerceAtLeast(0)
        hero.invulnTimer = 0.70f
        hero.hitSquashTimer = 0.18f
        screenShakeTime = 0.24f
        screenShakeStrength = 11f
        soundPlayer.playHeroHurt()
        hapticsCallback?.invoke()

        if (statusEffect != null) {
            applyStatusToHeroFromHit(statusEffect)
        }

        val dx = hero.x - sourceX
        val dy = hero.y - sourceY
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        val pushed = DungeonTilemap.resolveCircleCollision(
            hero.x + (dx / dist) * 20f,
            hero.y + (dy / dist) * 20f,
            hero.radius,
        )
        hero.x = pushed.first
        hero.y = pushed.second

        damagePopups.add(
            DamageNumberPopup(
                id = nextId++,
                x = hero.x,
                y = hero.y - hero.radius - 10f,
                text = "-$finalDmg",
                colorArgb = COLOR_CRIMSON,
                style = PopupStyle.CRIT,
            )
        )
        spawnPixelBurst(hero.x, hero.y, COLOR_CRIMSON, count = 10, speed = 180f)

        if (hero.hp <= 0) {
            triggerGameOver()
        }
    }

    private fun applyStatusToHeroFromHit(statusEffect: StatusEffectType) {
        val duration = when (statusEffect) {
            StatusEffectType.POISON -> 3.6f
            StatusEffectType.BURN -> 2.8f
            StatusEffectType.BLEED -> 3.2f
            StatusEffectType.CURSE -> 4.0f
            StatusEffectType.WARD -> 0f
        }
        if (duration > 0f) {
            applyHeroStatus(statusEffect, duration)
        }
    }

    private fun triggerGameOver() {
        clearJoystick()
        soundPlayer.setMusicTheme(MusicTheme.MENU)
        _uiState.update {
            it.copy(
                hp = 0,
                phase = GamePhase.GAME_OVER,
                activeStatuses = buildHeroStatusBadges(),
            )
        }
    }

    private fun checkWaveCompletion() {
        if (enemiesPendingSpawn <= 0 && enemies.isEmpty() && _uiState.value.phase == GamePhase.PLAYING) {
            clearJoystick()
            soundPlayer.playWaveCleared()
            soundPlayer.setMusicTheme(MusicTheme.MENU)
            val wasBossWave = _uiState.value.waveNumber % 3 == 0
            val options = buildDraftOptions(preferRelics = wasBossWave)
            _uiState.update {
                it.copy(
                    phase = GamePhase.LOOP_DRAFT,
                    draftOptions = options,
                    isBossDraft = wasBossWave,
                    bossNameRes = null,
                    bossHp = 0,
                    bossMaxHp = 0,
                )
            }
        }
    }

    private fun buildDraftOptions(preferRelics: Boolean): List<LoopUpgradeOption> {
        val active = _uiState.value.activeUpgrades
        val pool = if (preferRelics) {
            val relics = LoopUpgradeId.entries.filter { it.isRelic }.shuffled()
            val normals = LoopUpgradeId.entries.filter { !it.isRelic }.shuffled()
            (relics + normals).take(3)
        } else {
            LoopUpgradeId.entries.shuffled().take(3)
        }
        return pool.map { id -> LoopUpgradeOption(id = id, currentLevel = active[id] ?: 0) }
    }

    private fun buildHeroStatusBadges(): List<ActiveStatusBadge> {
        val list = mutableListOf<ActiveStatusBadge>()
        if (hero.poisonTimer > 0f) list.add(ActiveStatusBadge(StatusEffectType.POISON, hero.poisonTimer, hero.poisonStacks.coerceAtLeast(1)))
        if (hero.burnTimer > 0f) list.add(ActiveStatusBadge(StatusEffectType.BURN, hero.burnTimer))
        if (hero.bleedTimer > 0f) list.add(ActiveStatusBadge(StatusEffectType.BLEED, hero.bleedTimer))
        if (hero.curseTimer > 0f) list.add(ActiveStatusBadge(StatusEffectType.CURSE, hero.curseTimer))
        if (hero.wardTimer > 0f) list.add(ActiveStatusBadge(StatusEffectType.WARD, hero.wardTimer))
        return list
    }

    private fun syncHudState() {
        val activeBoss = enemies.firstOrNull { it.isBoss }
        val spinReady = if (hero.spinSlashMaxCooldown > 0f) {
            1f - (hero.spinSlashCooldown / hero.spinSlashMaxCooldown).coerceIn(0f, 1f)
        } else 1f
        val dashReady = if (hero.dashMaxCooldown > 0f) {
            1f - (hero.dashCooldown / hero.dashMaxCooldown).coerceIn(0f, 1f)
        } else 1f
        val trailRatio = if (hero.maxHp > 0) (hero.hpTrail / hero.maxHp.toFloat()).coerceIn(0f, 1f) else 0f
        val manaRatio = if (hero.maxMana > 0f) (hero.mana / hero.maxMana).coerceIn(0f, 1f) else 0f
        val toxicLoad = (hero.poisonTimer / 4.5f).coerceIn(0f, 1f)

        _uiState.update { state ->
            state.copy(
                hp = hero.hp,
                maxHp = hero.maxHp,
                hpTrailRatio = trailRatio,
                manaRatio = manaRatio,
                staminaRatio = dashReady,
                toxicLoadRatio = toxicLoad,
                activeStatuses = buildHeroStatusBadges(),
                enemiesRemaining = enemies.size + enemiesPendingSpawn,
                bossHp = activeBoss?.hp ?: 0,
                bossMaxHp = activeBoss?.maxHp ?: 0,
                spinReadyRatio = spinReady,
                dashReadyRatio = dashReady,
                frenzyActive = hero.frenzyTimer > 0f,
            )
        }
    }

    fun spawnWaveEnemy(wave: Int, loop: Int) {
        val pool = when {
            wave == 1 -> listOf(EnemyKind.ZOMBIE, EnemyKind.SLIME, EnemyKind.CULTIST, EnemyKind.ZOMBIE)
            wave == 2 -> listOf(EnemyKind.CULTIST, EnemyKind.SKELETON, EnemyKind.SPIDER, EnemyKind.BAT, EnemyKind.ZOMBIE)
            wave == 3 -> listOf(EnemyKind.CULTIST, EnemyKind.SKELETON, EnemyKind.FIRE_IMP, EnemyKind.BAT)
            wave == 4 -> listOf(EnemyKind.WEREWOLF, EnemyKind.SPIDER, EnemyKind.FIRE_IMP, EnemyKind.IRON_KNIGHT, EnemyKind.SKELETON)
            else -> listOf(
                EnemyKind.CULTIST,
                EnemyKind.SKELETON,
                EnemyKind.WEREWOLF,
                EnemyKind.SPIDER,
                EnemyKind.BAT,
                EnemyKind.FIRE_IMP,
                EnemyKind.IRON_KNIGHT,
                EnemyKind.VOID_MAGE,
                EnemyKind.BRUTE,
            )
        }
        val kind = pool.random()

        if ((kind == EnemyKind.BRUTE || kind == EnemyKind.WEREWOLF) && Random.nextFloat() < 0.28f) {
            soundPlayer.playMonsterRoar(force = false)
        }

        val scaleFactor = 1f + (loop - 1) * 0.36f + (wave - 1) * 0.10f
        val (baseHp, baseSpeed, radius, dmg, scoreVal, coinDrop) = when (kind) {
            EnemyKind.SLIME -> EnemyStats(32, 108f, 20f, 10, 16, 6)
            EnemyKind.ZOMBIE -> EnemyStats(44, 102f, 22f, 12, 20, 8)
            EnemyKind.CULTIST -> EnemyStats(38, 146f, 22f, 13, 24, 10)
            EnemyKind.SKELETON -> EnemyStats(50, 124f, 22f, 15, 28, 12)
            EnemyKind.SPIDER -> EnemyStats(42, 138f, 24f, 14, 28, 11)
            EnemyKind.BAT -> EnemyStats(34, 162f, 22f, 12, 24, 9)
            EnemyKind.WEREWOLF -> EnemyStats(64, 154f, 25f, 18, 38, 15)
            EnemyKind.FIRE_IMP -> EnemyStats(46, 118f, 22f, 16, 34, 14)
            EnemyKind.IRON_KNIGHT -> EnemyStats(88, 106f, 26f, 20, 48, 18)
            EnemyKind.VOID_MAGE -> EnemyStats(54, 114f, 22f, 18, 40, 16)
            EnemyKind.BRUTE -> EnemyStats(125, 84f, 30f, 25, 60, 24)
            else -> EnemyStats(42, 115f, 22f, 13, 25, 10)
        }

        val (sx, sy) = pickSpawnPositionFarFromHero(minDist = 290f, radius = radius)
        val hp = (baseHp * scaleFactor).toInt()
        enemies.add(
            RpgEnemy(
                id = nextId++,
                kind = kind,
                x = sx,
                y = sy,
                radius = radius,
                hp = hp,
                maxHp = hp,
                speed = baseSpeed * (1f + (loop - 1) * 0.08f).coerceAtMost(1.5f),
                contactDamage = (dmg * (1f + (loop - 1) * 0.22f)).toInt(),
                scoreValue = scoreVal * loop,
                coinDrop = coinDrop + (loop - 1) * 3,
                flankSign = if (Random.nextBoolean()) 1f else -1f,
                attackTimer = 1.0f + Random.nextFloat() * 1.1f,
            )
        )
    }

    fun spawnBoss(kind: EnemyKind, loop: Int, wave: Int) {
        val scaleFactor = 1f + (loop - 1) * 0.45f + (wave / 3 - 1) * 0.25f
        val (baseHp, baseSpeed, radius, dmg, scoreVal, coinDrop) = when (kind) {
            EnemyKind.BOSS_KRAG -> EnemyStats(360, 106f, 36f, 24, 250, 75)
            EnemyKind.BOSS_MALAKOR -> EnemyStats(440, 96f, 36f, 22, 350, 95)
            else -> EnemyStats(540, 118f, 40f, 28, 480, 120)
        }
        val (sx, sy) = pickSpawnPositionFarFromHero(minDist = 340f, radius = radius)
        val hp = (baseHp * scaleFactor).toInt()
        enemies.add(
            RpgEnemy(
                id = nextId++,
                kind = kind,
                x = sx,
                y = sy,
                radius = radius,
                hp = hp,
                maxHp = hp,
                speed = baseSpeed,
                contactDamage = (dmg * (1f + (loop - 1) * 0.22f)).toInt(),
                scoreValue = scoreVal * loop,
                coinDrop = coinDrop + (loop - 1) * 20,
            )
        )
    }

    private fun findNearestEnemy(maxDist: Float): RpgEnemy? {
        var best: RpgEnemy? = null
        var bestDist = maxDist
        for (e in enemies) {
            val d = hypot(e.x - hero.x, e.y - hero.y)
            if (d < bestDist) {
                bestDist = d
                best = e
            }
        }
        return best
    }

    private fun pickSpawnPositionFarFromHero(minDist: Float, radius: Float): Pair<Float, Float> {
        val minCoord = DungeonTilemap.TILE_SIZE * 1.5f + radius
        val maxX = DungeonTilemap.WORLD_WIDTH - minCoord
        val maxY = DungeonTilemap.WORLD_HEIGHT - minCoord
        for (attempt in 0..16) {
            val x = minCoord + Random.nextFloat() * (maxX - minCoord)
            val y = minCoord + Random.nextFloat() * (maxY - minCoord)
            if (!DungeonTilemap.isPointInsideWall(x, y) && hypot(x - hero.x, y - hero.y) >= minDist) {
                return DungeonTilemap.resolveCircleCollision(x, y, radius)
            }
        }
        return DungeonTilemap.resolveCircleCollision(DungeonTilemap.TILE_SIZE * 2.5f, DungeonTilemap.TILE_SIZE * 2.5f, radius)
    }

    private fun spawnPixelBurst(x: Float, y: Float, colorArgb: Long, count: Int, speed: Float) {
        repeat(count) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val spd = speed * (0.4f + Random.nextFloat() * 0.75f)
            val life = 0.24f + Random.nextFloat() * 0.24f
            particles.add(
                PixelParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    sizePx = (5f + Random.nextFloat() * 5f),
                    life = life,
                    maxLife = life,
                    colorArgb = colorArgb,
                )
            )
        }
    }

    private fun upgradeLevel(id: LoopUpgradeId): Int = _uiState.value.activeUpgrades[id] ?: 0

    private fun getSwordDamage(): Int {
        val state = _uiState.value
        val base = state.heroClass.baseDamage + state.equippedSword.bonusDamage
        val sharpLv = upgradeLevel(LoopUpgradeId.SHARP_BLADE)
        return (base * (1f + sharpLv * 0.25f)).toInt()
    }

    private fun getSwordRange(): Float {
        val state = _uiState.value
        val base = state.heroClass.baseSwordRange + state.equippedSword.rangeBonus
        val wideLv = upgradeLevel(LoopUpgradeId.WIDE_ARC)
        return base * (1f + wideLv * 0.20f)
    }

    private fun normalizeAngle(angle: Float): Float {
        var a = angle
        while (a > PI) a -= (2f * PI.toFloat())
        while (a < -PI) a += (2f * PI.toFloat())
        return a
    }

    private data class EnemyStats(
        val hp: Int,
        val speed: Float,
        val radius: Float,
        val dmg: Int,
        val score: Int,
        val coins: Int,
    )

    companion object {
        const val SHOP_POTION_COST = 35
        const val SHOP_ANTIDOTE_COST = 30
        const val SHOP_ELIXIR_COST = 75
        const val COLOR_CYAN = 0xFF47E5FF
        const val COLOR_GOLD = 0xFFFFC857
        const val COLOR_CRIMSON = 0xFFE63946
        const val COLOR_EMERALD = 0xFF38D399
        const val COLOR_PURPLE = 0xFFC026D3
        const val COLOR_EMBER = 0xFFFF7B00
        const val COLOR_WHITE = 0xFFF8FAFC
    }
}
