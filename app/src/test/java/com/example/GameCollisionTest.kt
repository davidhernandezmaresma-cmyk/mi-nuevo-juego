package com.example

import com.example.game.ArmorTier
import com.example.game.EnemyKind
import com.example.game.GamePhase
import com.example.game.GameViewModel
import com.example.game.LootKind
import com.example.game.MapLoot
import com.example.game.RpgEnemy
import com.example.game.SwordTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameCollisionTest {

    private fun createTestViewModel(): GameViewModel {
        val vm = GameViewModel()
        vm.soundPlayer.sfxEnabled = false
        vm.soundPlayer.updateMusicEnabled(false)
        vm.startNewRun()
        return vm
    }

    @Test
    fun `forward auto sword swing damages enemy in front and awards score on kill`() {
        val vm = createTestViewModel()

        vm.enemies.clear()
        vm.hero.facingAngle = 0f // facing right (+x)
        vm.enemies.add(
            RpgEnemy(
                id = 500L,
                kind = EnemyKind.CULTIST,
                x = vm.hero.x + 42f,
                y = vm.hero.y,
                radius = 18f,
                hp = 18,
                maxHp = 18,
                speed = 0f,
                contactDamage = 0,
                scoreValue = 25,
                coinDrop = 0,
            )
        )

        vm.stepFrame(0.016f)
        assertTrue(vm.hero.swingTimer > 0f)
        vm.stepFrame(0.016f)

        assertEquals(25, vm.uiState.value.score)
        assertEquals(1, vm.uiState.value.kills)
    }

    @Test
    fun `auto sword swing ignores enemy far behind hero facing direction`() {
        val vm = createTestViewModel()

        vm.enemies.clear()
        vm.hero.facingAngle = 0f // facing right (+x)
        vm.enemies.add(
            RpgEnemy(
                id = 501L,
                kind = EnemyKind.CULTIST,
                x = vm.hero.x - 80f, // behind hero
                y = vm.hero.y,
                radius = 18f,
                hp = 40,
                maxHp = 40,
                speed = 0f,
                contactDamage = 0,
                scoreValue = 20,
                coinDrop = 8,
            )
        )

        vm.stepFrame(0.016f)
        assertEquals(40, vm.enemies.first().hp)
    }

    @Test
    fun `blacksmith shop purchases and equips sword and armor using collected coins`() {
        val vm = createTestViewModel()

        // Drop coins on hero and collect them
        vm.enemies.clear()
        vm.lootItems.add(
            MapLoot(
                id = 800L,
                kind = LootKind.GOLD_COIN,
                value = 120,
                x = vm.hero.x,
                y = vm.hero.y,
            )
        )
        vm.stepFrame(0.016f)
        assertEquals(120, vm.uiState.value.coins)

        // Buy Elven Sword (60) and Steel Armor (55)
        vm.buyOrEquipSword(SwordTier.ELVEN)
        assertEquals(SwordTier.ELVEN, vm.uiState.value.equippedSword)
        assertEquals(60, vm.uiState.value.coins)

        val baseHp = vm.uiState.value.maxHp
        vm.buyOrEquipArmor(ArmorTier.STEEL)
        assertEquals(ArmorTier.STEEL, vm.uiState.value.equippedArmor)
        assertEquals(5, vm.uiState.value.coins)
        assertEquals(baseHp + ArmorTier.STEEL.bonusHp, vm.uiState.value.maxHp)
    }

    @Test
    fun `spin slash damages boss and triggers enrage below half hp`() {
        val vm = createTestViewModel()

        vm.enemies.clear()
        vm.spawnBoss(EnemyKind.BOSS_KRAG, loop = 1, wave = 3)
        val boss = vm.enemies.first()
        boss.x = vm.hero.x + 65f
        boss.y = vm.hero.y
        boss.hp = boss.maxHp / 2 - 5

        vm.triggerSpinSlash()
        vm.stepFrame(0.016f)

        assertTrue(boss.enraged)
        assertTrue(vm.uiState.value.bossMaxHp > 0)
        assertTrue(vm.uiState.value.phase == GamePhase.PLAYING)
    }

    @Test
    fun `poison status ticks damage enemy over time`() {
        val vm = createTestViewModel()
        vm.enemies.clear()
        val slime = RpgEnemy(
            id = 900L,
            kind = EnemyKind.SLIME,
            x = vm.hero.x + 260f,
            y = vm.hero.y,
            radius = 20f,
            hp = 80,
            maxHp = 80,
            speed = 0f,
            contactDamage = 0,
            scoreValue = 16,
            coinDrop = 6,
            poisonTimer = 3.0f,
            poisonTickTimer = 0.05f,
            poisonStacks = 2,
        )
        vm.enemies.add(slime)

        repeat(4) { vm.stepFrame(0.03f) }

        assertTrue(slime.hp < 80)
    }

    @Test
    fun `antidote cleanses hero debuffs and golden elixir restores hp and mana`() {
        val vm = createTestViewModel()
        vm.enemies.clear()
        vm.lootItems.add(MapLoot(id = 901L, kind = LootKind.GOLD_COIN, value = 200, x = vm.hero.x, y = vm.hero.y))
        vm.stepFrame(0.016f)

        vm.hero.hp = 40
        vm.hero.mana = 15f
        vm.hero.poisonTimer = 4f
        vm.hero.poisonStacks = 2
        vm.hero.burnTimer = 3f
        vm.hero.bleedTimer = 3f
        vm.hero.curseTimer = 4f

        vm.buyAntidotePotion()
        assertEquals(0f, vm.hero.poisonTimer, 0.001f)
        assertEquals(0f, vm.hero.burnTimer, 0.001f)
        assertEquals(0f, vm.hero.bleedTimer, 0.001f)
        assertEquals(0f, vm.hero.curseTimer, 0.001f)
        assertTrue(vm.hero.wardTimer >= 11f)

        vm.buyGoldenElixir()
        assertEquals(vm.hero.maxHp, vm.hero.hp)
        assertEquals(vm.hero.maxMana, vm.hero.mana, 0.01f)
        assertTrue(vm.uiState.value.frenzyActive)
    }

    @Test
    fun `audio volume setters clamp to unit range`() {
        val vm = createTestViewModel()
        vm.setMusicVolume(1.4f)
        vm.setSfxVolume(-0.2f)
        assertEquals(1f, vm.uiState.value.musicVolume, 0.001f)
        assertEquals(0f, vm.uiState.value.sfxVolume, 0.001f)
    }
}
