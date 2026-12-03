package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.game.PixelArtAtlas
import com.example.game.SwordTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Espada y Bucle", appName)
    }

    @Test
    fun `all pixel art atlas bitmaps build cleanly without index errors`() {
        assertNotNull(PixelArtAtlas.tileStone)
        assertNotNull(PixelArtAtlas.tileStoneAlt)
        assertNotNull(PixelArtAtlas.tileMoss)
        assertNotNull(PixelArtAtlas.tileRune)
        assertNotNull(PixelArtAtlas.tileWall)
        PixelArtAtlas.heroPaladinFrames.forEach { assertNotNull(it) }
        PixelArtAtlas.heroBlademasterFrames.forEach { assertNotNull(it) }
        SwordTier.entries.forEach { assertNotNull(PixelArtAtlas.swordForTier(it)) }
        PixelArtAtlas.goblinFrames.forEach { assertNotNull(it) }
        PixelArtAtlas.skeletonFrames.forEach { assertNotNull(it) }
        PixelArtAtlas.specterFrames.forEach { assertNotNull(it) }
        PixelArtAtlas.golemFrames.forEach { assertNotNull(it) }
        assertNotNull(PixelArtAtlas.bossKragSprite)
        assertNotNull(PixelArtAtlas.bossMalakorSprite)
        assertNotNull(PixelArtAtlas.bossIgnisSprite)
        assertNotNull(PixelArtAtlas.potionHpSprite)
        PixelArtAtlas.goldCoinFrames.forEach { assertNotNull(it) }
        assertNotNull(PixelArtAtlas.frenzyShardSprite)
        PixelArtAtlas.torchFrames.forEach { assertNotNull(it) }

        val context = ApplicationProvider.getApplicationContext<Context>()
        val knightSprites = PixelArtAtlas.getKnightSprites(context)
        assertEquals(4, knightSprites.downFrames.size)
        assertEquals(4, knightSprites.upFrames.size)
        assertEquals(4, knightSprites.rightFrames.size)
        assertEquals(3, knightSprites.attackFrames.size)

        val mobSprites = PixelArtAtlas.getMobSprites(context)
        assertEquals(11, mobSprites.size)
        mobSprites.values.forEach { set ->
            assertEquals(3, set.downFrames.size)
            assertEquals(3, set.leftFrames.size)
            assertEquals(3, set.rightFrames.size)
            assertEquals(3, set.upFrames.size)
            assertEquals(5, set.attackFrames.size)
        }
    }

    @Test
    fun `main activity launches and starts adventure into gameplay`() {
        composeRule.onNodeWithTag("play_button").performScrollTo().assertExists()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("play_button").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("top_left_score_card").assertExists()
    }
}
