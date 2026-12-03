package com.example.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R

data class DarkKnightSpriteSet(
    val downFrames: List<ImageBitmap>,
    val upFrames: List<ImageBitmap>,
    val rightFrames: List<ImageBitmap>,
    val attackFrames: List<ImageBitmap>,
)

data class MobSpriteSet(
    val downFrames: List<ImageBitmap>,
    val leftFrames: List<ImageBitmap>,
    val rightFrames: List<ImageBitmap>,
    val upFrames: List<ImageBitmap>,
    val attackFrames: List<ImageBitmap>,
)

/**
 * High-detail 24x24 & 32x32 16-bit pixel art sprites & multi-tone shaded dungeon tilemap textures,
 * plus sliced Dark Knight directional/attack sprite frames.
 */
object PixelArtAtlas {

    private val palette: Map<Char, Int> = mapOf(
        '.' to 0x00000000,
        'K' to 0xFF0A0812.toInt(), // Deep ink outline
        'W' to 0xFFF8FAFC.toInt(), // Specular white
        'S' to 0xFFCBD5E1.toInt(), // Bright steel
        's' to 0xFF94A3B8.toInt(), // Mid steel
        'D' to 0xFF475569.toInt(), // Dark steel
        'd' to 0xFF334155.toInt(), // Deep slate
        'B' to 0xFF38BDF8.toInt(), // Cyan / Hero Azure
        'b' to 0xFF0284C7.toInt(), // Deep Azure
        'C' to 0xFF7DD3FC.toInt(), // Glowing cyan
        'R' to 0xFFE63946.toInt(), // Crimson cloak / HP
        'r' to 0xFF9B1C2E.toInt(), // Dark Crimson
        'G' to 0xFFFFC857.toInt(), // Bright Gold
        'g' to 0xFFD97706.toInt(), // Warm Amber Gold
        'h' to 0xFF92400E.toInt(), // Dark Bronze
        'F' to 0xFFF6D5B0.toInt(), // Skin light
        'f' to 0xFFD4A373.toInt(), // Skin shadow
        'L' to 0xFF8B5A2B.toInt(), // Leather light
        'l' to 0xFF5C3A21.toInt(), // Leather dark
        'E' to 0xFF4ADE80.toInt(), // Bright green
        'e' to 0xFF16A34A.toInt(), // Mid green
        'q' to 0xFF14532D.toInt(), // Deep forest green
        'I' to 0xFFF1F5F9.toInt(), // Bone ivory
        'i' to 0xFF94A3B8.toInt(), // Bone shadow
        'P' to 0xFFD946EF.toInt(), // Bright arcane magenta
        'p' to 0xFF7E22CE.toInt(), // Deep violet
        'v' to 0xFF4C1D95.toInt(), // Dark abyssal purple
        'O' to 0xFFFF7B00.toInt(), // Ember orange
        'Y' to 0xFFFFEA00.toInt(), // Flame yellow
        'M' to 0xFF2DD4BF.toInt(), // Emerald glow
        'm' to 0xFF0F766E.toInt(), // Deep emerald
        // Rich 24x24 Stone Tilemap Palette
        '0' to 0xFF11131E.toInt(), // Deep mortar shadow
        '1' to 0xFF1D2234.toInt(), // Flagstone base
        '2' to 0xFF262D44.toInt(), // Flagstone mid
        '3' to 0xFF333C57.toInt(), // Flagstone bevel highlight
        '4' to 0xFF171B2A.toInt(), // Weathered recess
        '5' to 0xFF14452F.toInt(), // Moss dark
        '6' to 0xFF2D6A4F.toInt(), // Moss bright
        '7' to 0xFF3E355C.toInt(), // Pillar / wall stone
        '8' to 0xFF564B7D.toInt(), // Pillar top highlight
        '9' to 0xFF1B172B.toInt(), // Wall deep front shadow
    )

    private fun buildSprite(rows: List<String>): ImageBitmap {
        val height = rows.size
        val width = rows.maxOf { it.length }
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val row = rows[y]
            for (x in 0 until width) {
                pixels[y * width + x] = if (x < row.length) palette[row[x]] ?: 0x00000000 else 0x00000000
            }
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap.asImageBitmap()
    }

    // --- HIGH-DETAIL 24x24 DUNGEON TILEMAP TEXTURES ---
    val tileStone: ImageBitmap by lazy {
        buildSprite(
            listOf(
                "000000000000000000000000",
                "033333333320333333333320",
                "032222222110322222222110",
                "032111111140321111121140",
                "021114111140211111411140",
                "021111111140211111111140",
                "011111141140111111111140",
                "000000000000000000000000",
                "033332033333333320333320",
                "032211032222222110322110",
                "032114032114111140321140",
                "021114021111111140211140",
                "011114011111111140111140",
                "011114011411111140111140",
                "044444044444444440444440",
                "000000000000000000000000",
                "033333333203333333333320",
                "032222221103222222222110",
                "032111111403211141111140",
                "021141111402111111111140",
                "011111111401111111411140",
                "011111111401111111111140",
                "044444444404444444444440",
                "000000000000000000000000",
            )
        )
    }

    val tileStoneAlt: ImageBitmap by lazy {
        buildSprite(
            listOf(
                "000000000000000000000000",
                "033333332033333333333320",
                "032222211032222222222110",
                "032110114032111111111140",
                "021104114021110011111140",
                "011011114011101111111140",
                "044444444044444444444440",
                "000000000000000000000000",
                "033333333332033333333320",
                "032222222211032222222110",
                "032111141114032111111140",
                "021111111114021114111140",
                "011111111114011111101140",
                "011111111114011111011140",
                "044444444444044444444440",
                "000000000000000000000000",
                "033333203333333320333320",
                "032221103222222110322110",
                "032111403211111140321140",
                "021111402110111140211140",
                "011111401101111140111140",
                "011111401111111140111140",
                "044444404444444440444440",
                "000000000000000000000000",
            )
        )
    }

    val tileMoss: ImageBitmap by lazy {
        buildSprite(
            listOf(
                "000000000000000000000000",
                "056633332033333333566320",
                "055622211032222221556110",
                "025111114032111111151140",
                "021114114021111561111140",
                "011111114011115651111140",
                "044444444044444544444440",
                "000000000000000000000000",
                "033356033333333203333320",
                "032565032222221103222110",
                "032151032115611403211140",
                "021114021156511402115640",
                "011114011115111401156540",
                "011654011111111401115140",
                "045544044444444404444440",
                "000000000000000000000000",
                "033333332033333333333320",
                "032222211032256222222110",
                "032111114032565111111140",
                "021156114021151111156140",
                "011565114011111111565140",
                "011151114011111111151140",
                "044444444044444444444440",
                "000000000000000000000000",
            )
        )
    }

    val tileRune: ImageBitmap by lazy {
        buildSprite(
            listOf(
                "000000000000000000000000",
                "033333333333333333333320",
                "032222211bCCCCb112222110",
                "0321111bCC2222CCb1111140",
                "02111bCC11111111CCb11140",
                "0211bC1111bCCb1111Cb1140",
                "011bC111bCC22CCb111Cb140",
                "011C111bC22WW22Cb111C140",
                "01bC11bC2WCCCCW2Cb11Cb40",
                "01C111C2WCBBBBWC2C111C40",
                "01C111C2WCBWWBCW2C111C40",
                "01C111C2WCBWWBCW2C111C40",
                "01C111C2WCBBBBWC2C111C40",
                "01bC11bC2WCCCCW2Cb11Cb40",
                "011C111bC22WW22Cb111C140",
                "011bC111bCC22CCb111Cb140",
                "0211bC1111bCCb1111Cb1140",
                "02111bCC11111111CCb11140",
                "0321111bCC2222CCb1111140",
                "032222211bCCCCb112222110",
                "011111111111111111111140",
                "044444444444444444444440",
                "000000000000000000000000",
                "000000000000000000000000",
            )
        )
    }

    val tileWall: ImageBitmap by lazy {
        buildSprite(
            listOf(
                "KKKKKKKKKKKKKKKKKKKKKKKK",
                "K88888888887K7888888888K",
                "K87777777777K7777777778K",
                "K87777777777K7777777778K",
                "K77777777777K7777777777K",
                "K77777777777K7777777777K",
                "K88888888887K7888888887K",
                "KGGGGGGGGGG7K7GGGGGGGGGK",
                "Khggggggggg7K7gggggggghK",
                "KKKKKKKKKKKKKKKKKKKKKKKK",
                "K9977999999K99999977999K",
                "K9999999999K99999999999K",
                "K0999999990K09999999990K",
                "K9999999999K99999999999K",
                "K9999999999K99999999999K",
                "K0000000000000000000000K",
                "K999977999999K999977999K",
                "K999999999999K999999999K",
                "K999999999999K999999999K",
                "K0000000000000000000000K",
                "K1111111111111111111111K",
                "K4444444444444444444444K",
                "KKKKKKKKKKKKKKKKKKKKKKKK",
                "KKKKKKKKKKKKKKKKKKKKKKKK",
            )
        )
    }

    // --- HIGH-DETAIL 24x24 HERO KNIGHT SPRITES (3 WALK FRAMES) ---
    val heroPaladinFrames: List<ImageBitmap> by lazy {
        listOf(
            // Frame 0
            buildSprite(
                listOf(
                    ".........KKKKKK.........",
                    "........KRRRRRRK........",
                    ".......KRRRRRRRRK.......",
                    "......KrrRRRRRRrrK......",
                    ".......KSSSSSSSSK.......",
                    "......KSSWWWWWWSSK......",
                    ".....KSSsDDDDDDsSSK.....",
                    ".....KSDKKFFFFKKDSK.....",
                    ".....KSDKFBFFBFKDSK.....",
                    "......KDDFFFFFFDDK......",
                    ".....KKGGGGGGGGGGKK.....",
                    "....KrKSSSSBBSSSSKrK....",
                    "...KrrKSSBBBBBBSSKrrK...",
                    "...Kr.KSSBBWWBBSSK.rK...",
                    "...K..KGGGGGGGGGGK..K...",
                    "......KSSSSSSSSSSK......",
                    "......KDDDKKKKDDDK......",
                    "......KsDsK..KsDsK......",
                    "......KLLLK..KLLLK......",
                    ".....KlllK....KlllK.....",
                    ".....KKKK......KKKK.....",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
            // Frame 1 (stride right)
            buildSprite(
                listOf(
                    "........................",
                    ".........KKKKKK.........",
                    "........KRRRRRRK........",
                    ".......KRRRRRRRRK.......",
                    "......KrrRRRRRRrrK......",
                    ".......KSSSSSSSSK.......",
                    "......KSSWWWWWWSSK......",
                    ".....KSSsDDDDDDsSSK.....",
                    ".....KSDKKFFFFKKDSK.....",
                    ".....KSDKFBFFBFKDSK.....",
                    "......KDDFFFFFFDDK......",
                    ".....KKGGGGGGGGGGKK.....",
                    "....KrKSSSSBBSSSSKrK....",
                    "...KrrKSSBBBBBBSSKrrK...",
                    "......KSSBBWWBBSSK......",
                    "......KGGGGGGGGGGK......",
                    ".....KSSSSSSSSSSSSK.....",
                    "....KDDDK......KDDDK....",
                    "...KLLLK........KLLLK...",
                    "...KlllK........KlllK...",
                    "...KKKK..........KKKK...",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
        )
    }

    val heroBlademasterFrames: List<ImageBitmap> by lazy {
        listOf(
            buildSprite(
                listOf(
                    "........KKKKKKKK........",
                    ".......KBBBBBBBBK.......",
                    "......KBBCCCCCCBBK......",
                    ".....KbbBBBBBBBBbbK.....",
                    "......KSSSSSSSSSSK......",
                    ".....KSDKKFFFFKKDSK.....",
                    ".....KSDKFBFFBFKDSK.....",
                    "......KDDFFFFFFDDK......",
                    ".....KKCCGGGGGGCCKK.....",
                    "....KbbKSSBBBBSSKbbK....",
                    "...Kbb.KSSBCCBSSK.bbK...",
                    ".......KGGGGGGGGK.......",
                    "......KbbbbbbbbbbK......",
                    "......KDDDDKKDDDDK......",
                    "......KLLLK..KLLLK......",
                    ".....KlllK....KlllK.....",
                    ".....KKKK......KKKK.....",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
            buildSprite(
                listOf(
                    "........................",
                    "........KKKKKKKK........",
                    ".......KBBBBBBBBK.......",
                    "......KBBCCCCCCBBK......",
                    ".....KbbBBBBBBBBbbK.....",
                    "......KSSSSSSSSSSK......",
                    ".....KSDKKFFFFKKDSK.....",
                    ".....KSDKFBFFBFKDSK.....",
                    "......KDDFFFFFFDDK......",
                    ".....KKCCGGGGGGCCKK.....",
                    "....KbbKSSBBBBSSKbbK....",
                    ".......KSSBCCBSSK.......",
                    ".......KGGGGGGGGK.......",
                    "......KbbbbbbbbbbK......",
                    ".....KDDDK....KDDDK.....",
                    "....KLLLK......KLLLK....",
                    "....KlllK......KlllK....",
                    "....KKKK........KKKK....",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
        )
    }

    // --- 4 TIERED SHOP SWORD SPRITES (16x24) ---
    val swordIronSprite: ImageBitmap by lazy { buildSwordSprite(edge = 'S', core = 'W', hilt = 'G') }
    val swordElvenSprite: ImageBitmap by lazy { buildSwordSprite(edge = 'M', core = 'W', hilt = 'G') }
    val swordRunicSprite: ImageBitmap by lazy { buildSwordSprite(edge = 'C', core = 'B', hilt = 'G') }
    val swordDragonSprite: ImageBitmap by lazy { buildSwordSprite(edge = 'O', core = 'Y', hilt = 'R') }

    private fun buildSwordSprite(edge: Char, core: Char, hilt: Char): ImageBitmap {
        return buildSprite(
            listOf(
                ".......KK.......",
                "......K${core}WK......",
                "......K${edge}${core}K......",
                ".....KS${core}${edge}SK.....",
                ".....KS${core}${edge}SK.....",
                ".....KS${edge}${core}SK.....",
                ".....KS${edge}${core}SK.....",
                ".....KS${edge}${core}SK.....",
                ".....KS${edge}${core}SK.....",
                ".....KS${edge}${core}${edge}SK....",
                ".....KD${edge}${edge}DK.....",
                "..KKK${hilt}${hilt}${hilt}${hilt}${hilt}${hilt}KKK..",
                ".K${hilt}${hilt}CCCCCCCC${hilt}${hilt}K.",
                "......KllK......",
                "......KllK......",
                "......K${hilt}${hilt}K......",
                ".......KK.......",
            )
        )
    }

    // --- DETAILED 24x24 ENEMY SPRITES ---
    val goblinFrames: List<ImageBitmap> by lazy {
        listOf(
            buildSprite(
                listOf(
                    "........................",
                    "..KKK..............KKK..",
                    ".KEEEK...KKKKKK...KEEEK.",
                    "..KEEEKKKEEEEEEKKKEEEK..",
                    "...KEEEEEEEEEEEEEEEEK...",
                    "....KEEKRRKKKKRRKEEK....",
                    "....KEEEKKWWWWKKEEEK....",
                    ".....KEeeKKKKKKeeEK.....",
                    "....KLLLLGGGGGGLLLLK....",
                    "...KeKLLGGLLLLGGLLKeK...",
                    "..KseKLLLLLLLLLLLLKesK..",
                    "..Ks.KeeeeeeeeeeeeK.sK..",
                    ".....KqqqqKKKKqqqqK.....",
                    ".....KLLLK....KLLLK.....",
                    "....KlllK......KlllK....",
                    "....KKKK........KKKK....",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
            buildSprite(
                listOf(
                    "........................",
                    "........................",
                    "..KKK..............KKK..",
                    ".KEEEK...KKKKKK...KEEEK.",
                    "..KEEEKKKEEEEEEKKKEEEK..",
                    "...KEEEEEEEEEEEEEEEEK...",
                    "....KEEKRRKKKKRRKEEK....",
                    "....KEEEKKWWWWKKEEEK....",
                    ".....KEeeKKKKKKeeEK.....",
                    "....KLLLLGGGGGGLLLLK....",
                    "...KeKLLGGLLLLGGLLKeK...",
                    ".....KLLLLLLLLLLLLK.....",
                    ".....KeeeeeeeeeeeeK.....",
                    "....KqqqK......KqqqK....",
                    "...KLLLK........KLLLK...",
                    "...KlllK........KlllK...",
                    "...KKKK..........KKKK...",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
        )
    }

    val skeletonFrames: List<ImageBitmap> by lazy {
        listOf(
            buildSprite(
                listOf(
                    ".......KKKKKKKKKK.......",
                    "......KIIIIIIIIIIK......",
                    ".....KIIIIIIIIIIIIK.....",
                    ".....KIIKKRKKRKKIIK.....",
                    ".....KIIKKRKKRKKIIK.....",
                    ".....KIIIIIIIIIIIIK.....",
                    "......KIiKKKKKKiIK......",
                    ".......KIIIIIIIIK.......",
                    "....KKKiIIIIIIIIiKKK....",
                    "...KiIKIIIIIIIIIIKIiK...",
                    "..KiK.KiIIKKKKIIiK.KiK..",
                    "..K...KIIIKKKKIIIK...K..",
                    "......KIIIIIIIIIIK......",
                    "......KiIIKKKKIIiK......",
                    "......KIIIK..KIIIK......",
                    ".....KiiiK....KiiiK.....",
                    ".....KKKK......KKKK.....",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
            buildSprite(
                listOf(
                    "........................",
                    ".......KKKKKKKKKK.......",
                    "......KIIIIIIIIIIK......",
                    ".....KIIIIIIIIIIIIK.....",
                    ".....KIIKKRKKRKKIIK.....",
                    ".....KIIKKRKKRKKIIK.....",
                    ".....KIIIIIIIIIIIIK.....",
                    "......KIiKKKKKKiIK......",
                    ".......KIIIIIIIIK.......",
                    "....KKKiIIIIIIIIiKKK....",
                    "...KiIKIIIIIIIIIIKIiK...",
                    "......KiIIKKKKIIiK......",
                    "......KIIIKKKKIIIK......",
                    ".....KiiIK....KiiIK.....",
                    "....KIIIK......KIIIK....",
                    "....KiiiK......KiiiK....",
                    "....KKKK........KKKK....",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
        )
    }

    val specterFrames: List<ImageBitmap> by lazy {
        listOf(
            buildSprite(
                listOf(
                    ".......KKKKKKKKKK.......",
                    "......KvvvvvvvvvvK......",
                    ".....KvvPPPPPPPPvvK.....",
                    "....KvpPPKYYKKYYKPPvK...",
                    "....KvpPPKKKKKKKKPPvK...",
                    "...KvvPPPPPPPPPPPPvvK...",
                    "...KvPPPPPPPPPPPPPPvK...",
                    "..KvvPPppPPPPPPppPPvvK..",
                    "..KvPKpPPPPPPPPPPpKPvK..",
                    "...K.KppppPPPPppppK.K...",
                    "....KvPPPPPPPPPPPPvK....",
                    "...KvpPvPPpPPpPPvPpPK...",
                    "...KvK.KvK.KK.KvK.KvK...",
                    ".......K........K.......",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
            buildSprite(
                listOf(
                    "........................",
                    ".......KKKKKKKKKK.......",
                    "......KvvvvvvvvvvK......",
                    ".....KvvPPPPPPPPvvK.....",
                    "....KvpPPKRRKKRRKPPvK...",
                    "....KvpPPKKKKKKKKPPvK...",
                    "...KvvPPPPPPPPPPPPvvK...",
                    "...KvPPPPPPPPPPPPPPvK...",
                    "..KvvPPppPPPPPPppPPvvK..",
                    ".....KppppPPPPppppK.....",
                    "....KvPPPPPPPPPPPPvK....",
                    "...KvpPvPPpPPpPPvPpPK...",
                    "....KvK.KvK..KvK.KvK....",
                    "........K......K........",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
        )
    }

    val golemFrames: List<ImageBitmap> by lazy {
        listOf(
            buildSprite(
                listOf(
                    ".....KKKKKKKKKKKKKK.....",
                    "....K88888888888888K....",
                    "...K8777777777777778K...",
                    "...K777KOOOOOOOOOK77K...",
                    "...K777KOOYYYYYOOK77K...",
                    "..KK7777777777777777KK..",
                    ".K8777KOOOOOOOOOOK7778K.",
                    ".K7777KOOYYYYYYOOK7777K.",
                    ".K7777KOOOOOOOOOOK7777K.",
                    ".K97777777777777777779K.",
                    "..KK9977777777777799KK..",
                    "....K9999KKKKKK9999K....",
                    "....K9999K....K9999K....",
                    "...K0000K......K0000K...",
                    "...KKKKK........KKKKK...",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
            buildSprite(
                listOf(
                    "........................",
                    ".....KKKKKKKKKKKKKK.....",
                    "....K88888888888888K....",
                    "...K8777777777777778K...",
                    "...K777KOOOOOOOOOK77K...",
                    "...K777KOOYYYYYOOK77K...",
                    "..KK7777777777777777KK..",
                    ".K8777KOOOOOOOOOOK7778K.",
                    ".K7777KOOYYYYYYOOK7777K.",
                    ".K7777KOOOOOOOOOOK7777K.",
                    ".K97777777777777777779K.",
                    "..KK9977777777777799KK..",
                    "...K9999K......K9999K...",
                    "..K0000K........K0000K..",
                    "..KKKKK..........KKKKK..",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                    "........................",
                )
            ),
        )
    }

    // --- 24x24 BOSS SPRITES ---
    val bossKragSprite: ImageBitmap by lazy {
        buildSprite(
            listOf(
                "..KK................KK..",
                ".KIIK..............KIIK.",
                ".KIIIK...KKKKKK...KIIIK.",
                "..KIIKKKKGGGGGGKKKKIIK..",
                "...KIIKqeeeeeeeeeqKIIK..",
                "....KqEEEEEEEEEEEEqK....",
                "...KqEEKRKKGGKKRKEEqK...",
                "...KqEEEEEEEEEEEEEEqK...",
                "....KqEKIWWWWWWIKeEK....",
                "...KKDDDDDDDDDDDDDDKK...",
                "..KRRKDDGGGGGGGGDDKRRK..",
                ".KRRKDDDGRRRRRRGDDDKRRK.",
                ".KRK.KDDGGGGGGGGDDK.KRK.",
                "KKSSSKDDDDDDDDDDDDKSSSKK",
                "KSSSSKLLLLLLLLLLLLKSSSSK",
                "KSDDDKLLGGGGGGGGLLKDDDSK",
                ".KKKK.KLLLLKKLLLLK.KKKK.",
                "......KDDDKKKDDDK.......",
                ".....KDDDDK.KDDDDK......",
                ".....KLLLLK.KLLLLK......",
                "....KlllllK.KlllllK.....",
                "....KKKKKK...KKKKKK.....",
                "........................",
                "........................",
            )
        )
    }

    val bossMalakorSprite: ImageBitmap by lazy {
        buildSprite(
            listOf(
                ".....KK..........KK.....",
                "....KIIK........KIIK....",
                "....KIIIKKKKKKKKIIIK....",
                ".....KIIKGGGGGGKIIK.....",
                "......KIIPPPPPPIIK......",
                ".....KvvKKKKKKKKvvK.....",
                "....KvPKKKKKKKKKKPvK....",
                "....KvPKKCKKKKCKKPvK....",
                ".....KvKKKKKKKKKKvK.....",
                "....KKvPPPGGGGPPPvKK....",
                "...KvvKPPPGGGGPPPKvvK...",
                "..KvPPKPPPPPPPPPPKPPvK..",
                "..KvK.KvvPPPPPPvvK.KvK..",
                ".KCK..KvPPPPPPPPvK..KCK.",
                ".KCCK.KvPvPPPPvPvK.KCCK.",
                "..KK..KvPvPPPPvPvK..KK..",
                ".....KvPPPPPPPPPPvK.....",
                "....KvPvPPvPPvPPvPvK....",
                "....KvKvPKvPPvKvPKvK....",
                ".....K..K.K..K.K..K.....",
                "........................",
                "........................",
                "........................",
                "........................",
            )
        )
    }

    val bossIgnisSprite: ImageBitmap by lazy {
        buildSprite(
            listOf(
                ".KK..................KK.",
                "KrrK......KKKK......KrrK",
                "KrRRK...KKRRRRKK...KRRrK",
                "KrRRRK.KRROOOORRK.KRRRrK",
                ".KrRRRKRRROYYOORRKRRRrK.",
                ".KrRRRRRROYYYYOORRRRRrK.",
                "..KrRRRRRKYKKYKRRRRRrK..",
                "...KrRRRRRRRRRRRRRRrK...",
                "....KKRRGGGGGGGGRRKK....",
                "...KrrRRGOOOOOOGRRrrK...",
                "..KrrRRKGOYYYYOGKRRrrK..",
                ".KrrRRK.KGOOOOGK.KRRrrK.",
                ".KrrK...KRRRRRRK...KrrK.",
                "..KK....KRRRRRRK....KK..",
                ".......KrrRRRRrrK.......",
                "......KrrKRRRRKrrK......",
                ".....KrrK.KrrK.KrrK.....",
                "....KWWK..KrrK..KWWK....",
                "....KKK...KrrK...KKK....",
                "..........KrrK..........",
                "...........KK...........",
                "........................",
                "........................",
                "........................",
            )
        )
    }

    // --- LOOT & TORCH ---
    val potionHpSprite: ImageBitmap by lazy {
        buildSprite(
            listOf(
                ".....KKKK.....",
                "....KLLLLK....",
                ".....KWWK.....",
                "....KWWWWK....",
                "...KWRRRRWK...",
                "..KWRRRRRRWK..",
                "..KWRWWRRRWK..",
                "..KWRRRRRRWK..",
                "..KWRrrrrRWK..",
                "...KWRrrRWK...",
                "....KKKKKK....",
                "..............",
            )
        )
    }

    val goldCoinFrames: List<ImageBitmap> by lazy {
        listOf(
            buildSprite(
                listOf(
                    "...KKKK...",
                    "..KGGGGK..",
                    ".KGYYYYGK.",
                    ".KGYWWYGK.",
                    ".KGYWWYGK.",
                    ".KGYYYYGK.",
                    ".KGGggGGK.",
                    "..KggggK..",
                    "...KKKK...",
                    "..........",
                )
            ),
            buildSprite(
                listOf(
                    "....KK....",
                    "...KGGK...",
                    "..KGYWGK..",
                    "..KGYWGK..",
                    "..KGYWGK..",
                    "..KGYWGK..",
                    "..KGggGK..",
                    "...KggK...",
                    "....KK....",
                    "..........",
                )
            ),
        )
    }

    val frenzyShardSprite: ImageBitmap by lazy {
        buildSprite(
            listOf(
                ".....KK.....",
                "....KCCK....",
                "...KCWWCK...",
                "..KCWCCWCK..",
                "..KCBBBBcK..",
                "...KBBBBK...",
                "....KbbK....",
                ".....KK.....",
            )
        )
    }

    val torchFrames: List<ImageBitmap> by lazy {
        listOf(
            buildSprite(
                listOf(
                    "....KK....",
                    "...KYYK...",
                    "..KYYYYK..",
                    "..KOOYYK..",
                    "..KOOOOK..",
                    "...KKKK...",
                    "...KLLK...",
                    "...KllK...",
                    "...KllK...",
                    "....KK....",
                )
            ),
            buildSprite(
                listOf(
                    "...KK.....",
                    "..KYYK....",
                    "..KYYOK...",
                    "..KOOYYK..",
                    "..KOOOOK..",
                    "...KKKK...",
                    "...KLLK...",
                    "...KllK...",
                    "...KllK...",
                    "....KK....",
                )
            ),
        )
    }

    fun swordForTier(tier: SwordTier): ImageBitmap = when (tier) {
        SwordTier.IRON -> swordIronSprite
        SwordTier.ELVEN -> swordElvenSprite
        SwordTier.RUNIC -> swordRunicSprite
        SwordTier.DRAGONSLAYER -> swordDragonSprite
    }

    @Volatile
    private var cachedKnightSprites: DarkKnightSpriteSet? = null

    fun getKnightSprites(context: Context): DarkKnightSpriteSet {
        cachedKnightSprites?.let { return it }
        synchronized(this) {
            cachedKnightSprites?.let { return it }
            val loaded = loadKnightSpritesFromResource(context)
            cachedKnightSprites = loaded
            return loaded
        }
    }

    private fun loadKnightSpritesFromResource(context: Context): DarkKnightSpriteSet {
        return try {
            val opts = BitmapFactory.Options().apply {
                inScaled = false
            }
            val sheet = BitmapFactory.decodeResource(context.resources, R.drawable.knight_sprites_clean, opts)
            if (sheet != null && sheet.width >= 672 && sheet.height >= 672) {
                val cell = sheet.width / 4
                val down = List(4) { c -> Bitmap.createBitmap(sheet, c * cell, 0 * cell, cell, cell).asImageBitmap() }
                val up = List(4) { c -> Bitmap.createBitmap(sheet, c * cell, 1 * cell, cell, cell).asImageBitmap() }
                val right = List(4) { c -> Bitmap.createBitmap(sheet, c * cell, 2 * cell, cell, cell).asImageBitmap() }
                val attack = List(3) { c -> Bitmap.createBitmap(sheet, c * cell, 3 * cell, cell, cell).asImageBitmap() }
                DarkKnightSpriteSet(
                    downFrames = down,
                    upFrames = up,
                    rightFrames = right,
                    attackFrames = attack,
                )
            } else {
                fallbackKnightSprites()
            }
        } catch (_: Throwable) {
            fallbackKnightSprites()
        }
    }

    private fun fallbackKnightSprites(): DarkKnightSpriteSet = DarkKnightSpriteSet(
        downFrames = heroPaladinFrames,
        upFrames = heroPaladinFrames,
        rightFrames = heroPaladinFrames,
        attackFrames = heroPaladinFrames,
    )

    @Volatile
    private var cachedMobSprites: Map<EnemyKind, MobSpriteSet>? = null

    fun getMobSprites(context: Context): Map<EnemyKind, MobSpriteSet> {
        cachedMobSprites?.let { return it }
        synchronized(this) {
            cachedMobSprites?.let { return it }
            val loaded = loadMobSpritesFromResource(context)
            cachedMobSprites = loaded
            return loaded
        }
    }

    private fun loadMobSpritesFromResource(context: Context): Map<EnemyKind, MobSpriteSet> {
        val mobKinds = listOf(
            EnemyKind.CULTIST,
            EnemyKind.SKELETON,
            EnemyKind.ZOMBIE,
            EnemyKind.WEREWOLF,
            EnemyKind.SPIDER,
            EnemyKind.SLIME,
            EnemyKind.BAT,
            EnemyKind.FIRE_IMP,
            EnemyKind.IRON_KNIGHT,
            EnemyKind.VOID_MAGE,
            EnemyKind.BRUTE,
        )
        return try {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            val moveSheet = BitmapFactory.decodeResource(context.resources, R.drawable.mobs_move_clean, opts)
            val atkSheet = BitmapFactory.decodeResource(context.resources, R.drawable.mobs_attack_clean, opts)
            if (moveSheet != null && atkSheet != null &&
                moveSheet.width >= 1152 && moveSheet.height >= 1056 &&
                atkSheet.width >= 640 && atkSheet.height >= 1408
            ) {
                val mCell = moveSheet.width / 12
                val aCell = atkSheet.width / 5
                mobKinds.mapIndexed { r, kind ->
                    val down = List(3) { c -> Bitmap.createBitmap(moveSheet, c * mCell, r * mCell, mCell, mCell).asImageBitmap() }
                    val left = List(3) { c -> Bitmap.createBitmap(moveSheet, (3 + c) * mCell, r * mCell, mCell, mCell).asImageBitmap() }
                    val right = List(3) { c -> Bitmap.createBitmap(moveSheet, (6 + c) * mCell, r * mCell, mCell, mCell).asImageBitmap() }
                    val up = List(3) { c -> Bitmap.createBitmap(moveSheet, (9 + c) * mCell, r * mCell, mCell, mCell).asImageBitmap() }
                    val atk = List(5) { c -> Bitmap.createBitmap(atkSheet, c * aCell, r * aCell, aCell, aCell).asImageBitmap() }
                    kind to MobSpriteSet(
                        downFrames = down,
                        leftFrames = left,
                        rightFrames = right,
                        upFrames = up,
                        attackFrames = atk,
                    )
                }.toMap()
            } else {
                fallbackMobSprites(mobKinds)
            }
        } catch (_: Throwable) {
            fallbackMobSprites(mobKinds)
        }
    }

    @Volatile
    private var cachedParticles: List<List<ImageBitmap>>? = null

    fun getParticles(context: Context): List<List<ImageBitmap>> {
        cachedParticles?.let { return it }
        synchronized(this) {
            cachedParticles?.let { return it }
            val loaded = loadParticlesFromResource(context)
            cachedParticles = loaded
            return loaded
        }
    }

    private fun loadParticlesFromResource(context: Context): List<List<ImageBitmap>> {
        return try {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            val sheet = BitmapFactory.decodeResource(context.resources, R.drawable.particles_atlas_clean, opts)
            if (sheet != null && sheet.width >= 864 && sheet.height >= 864) {
                val cell = 96
                List(9) { r ->
                    List(9) { c ->
                        Bitmap.createBitmap(sheet, c * cell, r * cell, cell, cell).asImageBitmap()
                    }
                }
            } else {
                emptyList()
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun fallbackMobSprites(mobKinds: List<EnemyKind>): Map<EnemyKind, MobSpriteSet> =
        mobKinds.associateWith { kind ->
            val frames = when (kind) {
                EnemyKind.SKELETON, EnemyKind.FIRE_IMP -> skeletonFrames
                EnemyKind.VOID_MAGE, EnemyKind.BAT -> specterFrames
                EnemyKind.IRON_KNIGHT, EnemyKind.BRUTE -> golemFrames
                else -> goblinFrames
            }
            MobSpriteSet(
                downFrames = frames,
                leftFrames = frames,
                rightFrames = frames,
                upFrames = frames,
                attackFrames = frames,
            )
        }
}
