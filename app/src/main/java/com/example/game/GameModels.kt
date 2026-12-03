package com.example.game

import androidx.annotation.StringRes
import com.example.R

enum class GamePhase {
    MENU,
    PLAYING,
    LOOP_DRAFT,
    PAUSED,
    GAME_OVER,
}

enum class HeroClass(
    @StringRes val nameRes: Int,
    @StringRes val descRes: Int,
    val baseMaxHp: Int,
    val baseSpeed: Float,
    val baseDamage: Int,
    val baseAttackInterval: Float,
    val baseSwordRange: Float,
) {
    PALADIN(
        nameRes = R.string.class_knight,
        descRes = R.string.class_knight_desc,
        baseMaxHp = 130,
        baseSpeed = 228f,
        baseDamage = 22,
        baseAttackInterval = 0.70f,
        baseSwordRange = 108f,
    ),
    BLADEMASTER(
        nameRes = R.string.class_blademaster,
        descRes = R.string.class_blademaster_desc,
        baseMaxHp = 102,
        baseSpeed = 264f,
        baseDamage = 18,
        baseAttackInterval = 0.54f,
        baseSwordRange = 102f,
    ),
}

enum class ItemRarity {
    COMMON,
    UNCOMMON,
    RARE,
    EPIC,
    LEGENDARY,
}

enum class SwordTier(
    val title: String,
    val statsDesc: String,
    val cost: Int,
    val bonusDamage: Int,
    val speedBonus: Float,
    val rangeBonus: Float,
    val critBonus: Float,
    val trailColorArgb: Long,
    val rarity: ItemRarity,
    val iconIndex: Int,
    val inflictedStatus: StatusEffectType? = null,
) {
    IRON(
        title = "Espada de Hierro",
        statsDesc = "Hoja equilibrada inicial",
        cost = 0,
        bonusDamage = 0,
        speedBonus = 0f,
        rangeBonus = 0f,
        critBonus = 0f,
        trailColorArgb = 0xFF47E5FF,
        rarity = ItemRarity.COMMON,
        iconIndex = 1,
    ),
    ELVEN(
        title = "Hoja Ponzoñosa",
        statsDesc = "+10 Daño • +12% Vel • Aplica Veneno",
        cost = 60,
        bonusDamage = 10,
        speedBonus = 0.12f,
        rangeBonus = 8f,
        critBonus = 0.05f,
        trailColorArgb = 0xFF4ADE80,
        rarity = ItemRarity.UNCOMMON,
        iconIndex = 2,
        inflictedStatus = StatusEffectType.POISON,
    ),
    RUNIC(
        title = "Espada Maldita",
        statsDesc = "+22 Daño • +18 Alcance • Maldición",
        cost = 140,
        bonusDamage = 22,
        speedBonus = 0.18f,
        rangeBonus = 18f,
        critBonus = 0.10f,
        trailColorArgb = 0xFFD946EF,
        rarity = ItemRarity.EPIC,
        iconIndex = 4,
        inflictedStatus = StatusEffectType.CURSE,
    ),
    DRAGONSLAYER(
        title = "Hoja Carmesí",
        statsDesc = "+40 Daño • +16% Crít • Fuego y Sangre",
        cost = 260,
        bonusDamage = 40,
        speedBonus = 0.24f,
        rangeBonus = 26f,
        critBonus = 0.16f,
        trailColorArgb = 0xFFFF7B00,
        rarity = ItemRarity.LEGENDARY,
        iconIndex = 3,
        inflictedStatus = StatusEffectType.BURN,
    ),
}

enum class ArmorTier(
    val title: String,
    val statsDesc: String,
    val cost: Int,
    val bonusHp: Int,
    val damageReduction: Float,
    val waveRegen: Int,
    val statusResist: Float,
    val accentArgb: Long,
    val rarity: ItemRarity,
    val iconIndex: Int,
) {
    APPRENTICE(
        title = "Cota Ligera",
        statsDesc = "Protección básica del viajero",
        cost = 0,
        bonusHp = 0,
        damageReduction = 0f,
        waveRegen = 0,
        statusResist = 0f,
        accentArgb = 0xFF94A3B8,
        rarity = ItemRarity.COMMON,
        iconIndex = 13,
    ),
    STEEL(
        title = "Coraza de Hierro",
        statsDesc = "+40 Vida • -15% Daño • -20% Estados",
        cost = 55,
        bonusHp = 40,
        damageReduction = 0.15f,
        waveRegen = 0,
        statusResist = 0.20f,
        accentArgb = 0xFF60A5FA,
        rarity = ItemRarity.RARE,
        iconIndex = 15,
    ),
    ROYAL_GOLD(
        title = "Manto Ponzoñoso",
        statsDesc = "+85 Vida • -28% Daño • +8 Regen • -45% Veneno",
        cost = 130,
        bonusHp = 85,
        damageReduction = 0.28f,
        waveRegen = 8,
        statusResist = 0.45f,
        accentArgb = 0xFF4ADE80,
        rarity = ItemRarity.EPIC,
        iconIndex = 18,
    ),
    ARCANE_AEGIS(
        title = "Armadura Carmesí",
        statsDesc = "+145 Vida • -40% Daño • +20 Regen • -65% Estados",
        cost = 240,
        bonusHp = 145,
        damageReduction = 0.40f,
        waveRegen = 20,
        statusResist = 0.65f,
        accentArgb = 0xFFE63946,
        rarity = ItemRarity.LEGENDARY,
        iconIndex = 16,
    ),
}

enum class StatusEffectType(
    val label: String,
    val colorArgb: Long,
    val iconIndex: Int,
) {
    POISON("Veneno", 0xFF4ADE80, 52),
    BURN("Fuego", 0xFFFF7B00, 47),
    BLEED("Sangrado", 0xFFE63946, 51),
    CURSE("Maldición", 0xFFC026D3, 50),
    WARD("Égida", 0xFF38BDF8, 56),
}

data class ActiveStatusBadge(
    val type: StatusEffectType,
    val remainingSeconds: Float,
    val stacks: Int = 1,
)

enum class EnemyKind {
    CULTIST,
    SKELETON,
    ZOMBIE,
    WEREWOLF,
    SPIDER,
    SLIME,
    BAT,
    FIRE_IMP,
    IRON_KNIGHT,
    VOID_MAGE,
    BRUTE,
    BOSS_KRAG,
    BOSS_MALAKOR,
    BOSS_IGNIS,
}

enum class EnemyAiState {
    CHASE,
    FLANK,
    KITE_RETREAT,
    WINDUP_ATTACK,
    CHARGING,
}

enum class LootKind {
    POTION_HP,
    GOLD_COIN,
    FRENZY_SHARD,
}

enum class TileType {
    FLOOR_STONE,
    FLOOR_STONE_ALT,
    FLOOR_MOSS,
    FLOOR_RUNE,
    WALL_TOP,
    WALL_PILLAR,
}

enum class LoopUpgradeId(
    val title: String,
    val description: String,
    val iconIndex: Int,
    val isRelic: Boolean = false,
) {
    SHARP_BLADE("Hoja Filosa", "+25% daño y aplica Sangrado en críticos", iconIndex = 45),
    WIDE_ARC("Tajo Amplio", "+20% alcance y amplitud del arco", iconIndex = 49),
    ARCANE_HASTE("Prisa Arcana", "+18% velocidad de ataque y recarga", iconIndex = 53),
    POISON_BLADE("Tajo Tóxico", "Los golpes envenenan al enemigo acumulando daño", iconIndex = 46),
    EMBER_AURA("Furia Ígnea", "Tajo Giratorio y remates infligen Fuego ardiente", iconIndex = 47, isRelic = true),
    ORBITAL_BLADE("Espada Orbital", "Hoja espectral giratoria a tu alrededor", iconIndex = 48, isRelic = true),
    SWORD_WAVE("Onda Cortante", "El 3.er golpe lanza onda perforante maldita", iconIndex = 55, isRelic = true),
    IRON_HEART("Corazón de Hierro", "+35 Vida máx., restaura +45 HP y otorga Égida", iconIndex = 54),
    VAMPIRIC_EDGE("Filo Vampírico", "Recupera +4 HP y reduce veneno por cada baja", iconIndex = 51),
    WIND_BOOTS("Botas del Viento", "+15% velocidad y esquiva más rápida", iconIndex = 19),
    SPIN_MASTER("Furia Giratoria", "+40% daño de Tajo Giratorio y menos recarga", iconIndex = 56, isRelic = true),
}

data class LoopUpgradeOption(
    val id: LoopUpgradeId,
    val currentLevel: Int,
)

data class RpgHero(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facingAngle: Float = 0f,
    var facingLeft: Boolean = false,
    var radius: Float = 20f,
    var hp: Int = 130,
    var maxHp: Int = 130,
    var hpTrail: Float = 130f,
    var mana: Float = 60f,
    var maxMana: Float = 100f,
    var invulnTimer: Float = 0f,
    var walkAnimTimer: Float = 0f,
    var isMoving: Boolean = false,
    var attackCooldown: Float = 0f,
    var manualAttackCooldown: Float = 0f,
    var swingTimer: Float = 0f,
    var swingDuration: Float = 0.24f,
    var swingStartAngle: Float = 0f,
    var swingEndAngle: Float = 0f,
    var comboStep: Int = 0,
    var spinSlashTimer: Float = 0f,
    var spinSlashCooldown: Float = 0f,
    var spinSlashMaxCooldown: Float = 4.6f,
    var dashTimer: Float = 0f,
    var dashCooldown: Float = 0f,
    var dashMaxCooldown: Float = 2.2f,
    var frenzyTimer: Float = 0f,
    var orbitalAngle: Float = 0f,
    var hitSquashTimer: Float = 0f,
    // Hero status effects
    var poisonTimer: Float = 0f,
    var poisonTickTimer: Float = 0f,
    var poisonStacks: Int = 0,
    var burnTimer: Float = 0f,
    var burnTickTimer: Float = 0f,
    var bleedTimer: Float = 0f,
    var bleedTickTimer: Float = 0f,
    var curseTimer: Float = 0f,
    var wardTimer: Float = 0f,
)

data class RpgEnemy(
    val id: Long,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val radius: Float,
    var hp: Int,
    val maxHp: Int,
    val speed: Float,
    val contactDamage: Int,
    val scoreValue: Int,
    val coinDrop: Int,
    var facingLeft: Boolean = false,
    var animTimer: Float = 0f,
    var attackAnimTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var aiState: EnemyAiState = EnemyAiState.CHASE,
    var aiTimer: Float = 0f,
    var attackTimer: Float = 1.6f,
    var flankSign: Float = 1f,
    var telegraphTimer: Float = 0f,
    var telegraphDuration: Float = 0.85f,
    var telegraphX: Float = 0f,
    var telegraphY: Float = 0f,
    var chargeDirX: Float = 0f,
    var chargeDirY: Float = 0f,
    var knockbackVx: Float = 0f,
    var knockbackVy: Float = 0f,
    var orbitalHitCooldown: Float = 0f,
    var enraged: Boolean = false,
    // Enemy status effects
    var poisonTimer: Float = 0f,
    var poisonTickTimer: Float = 0f,
    var poisonStacks: Int = 0,
    var burnTimer: Float = 0f,
    var burnTickTimer: Float = 0f,
    var bleedTimer: Float = 0f,
    var bleedTickTimer: Float = 0f,
    var curseTimer: Float = 0f,
) {
    val isBoss: Boolean
        get() = kind == EnemyKind.BOSS_KRAG || kind == EnemyKind.BOSS_MALAKOR || kind == EnemyKind.BOSS_IGNIS
}

data class EnemyProjectile(
    val id: Long,
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val damage: Int,
    val colorArgb: Long,
    var life: Float = 3.6f,
    val statusEffect: StatusEffectType? = null,
)

data class HeroSlashProjectile(
    val id: Long,
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val angle: Float,
    val radius: Float,
    val damage: Int,
    val colorArgb: Long,
    var life: Float = 0.95f,
    val hitEnemyIds: MutableSet<Long> = mutableSetOf(),
)

data class MapLoot(
    val id: Long,
    val kind: LootKind,
    val value: Int = 10,
    var x: Float,
    var y: Float,
    var bobPhase: Float = 0f,
    var life: Float = 18f,
)

data class PixelParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val sizePx: Float,
    var life: Float,
    val maxLife: Float,
    val colorArgb: Long,
)

data class AfterimageGhost(
    val x: Float,
    val y: Float,
    val facingLeft: Boolean,
    var life: Float,
    val maxLife: Float = 0.22f,
    val tintArgb: Long,
)

enum class PopupStyle {
    NORMAL,
    CRIT,
    TOXIC,
    HEAL,
}

data class DamageNumberPopup(
    val id: Long,
    var x: Float,
    var y: Float,
    val text: String,
    val colorArgb: Long,
    var life: Float = 0.78f,
    val maxLife: Float = 0.78f,
    val isCrit: Boolean = false,
    val style: PopupStyle = if (isCrit) PopupStyle.CRIT else PopupStyle.NORMAL,
)

data class RpgUiState(
    val phase: GamePhase = GamePhase.MENU,
    val heroClass: HeroClass = HeroClass.PALADIN,
    val hp: Int = 130,
    val maxHp: Int = 130,
    val hpTrailRatio: Float = 1f,
    val manaRatio: Float = 0.6f,
    val staminaRatio: Float = 1f,
    val toxicLoadRatio: Float = 0f,
    val activeStatuses: List<ActiveStatusBadge> = emptyList(),
    val score: Int = 0,
    val coins: Int = 0,
    val kills: Int = 0,
    val loopNumber: Int = 1,
    val waveNumber: Int = 1,
    val bestLoop: Int = 1,
    val bestWave: Int = 1,
    val enemiesRemaining: Int = 0,
    val bossNameRes: Int? = null,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val waveAnnouncement: String? = null,
    val draftOptions: List<LoopUpgradeOption> = emptyList(),
    val isBossDraft: Boolean = false,
    val activeUpgrades: Map<LoopUpgradeId, Int> = emptyMap(),
    val equippedSword: SwordTier = SwordTier.IRON,
    val ownedSwords: Set<SwordTier> = setOf(SwordTier.IRON),
    val equippedArmor: ArmorTier = ArmorTier.APPRENTICE,
    val ownedArmors: Set<ArmorTier> = setOf(ArmorTier.APPRENTICE),
    val spinReadyRatio: Float = 1f,
    val dashReadyRatio: Float = 1f,
    val frenzyActive: Boolean = false,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.85f,
    val sfxVolume: Float = 0.90f,
)
