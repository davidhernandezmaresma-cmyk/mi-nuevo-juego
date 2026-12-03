package com.example.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R

data class PixelUiSheetBundle(
    val barBg: ImageBitmap?,
    val barFrame: ImageBitmap?,
    val barWithIconFrame: ImageBitmap?,
    val barFillHp: ImageBitmap?,
    val barFillMp: ImageBitmap?,
    val barFillStamina: ImageBitmap?,
    val barFillToxic: ImageBitmap?,
    val barTrailDamage: ImageBitmap?,
    val orbSocketBg: ImageBitmap?,
    val orbFrameOverlay: ImageBitmap?,
    val orbHpEmpty: ImageBitmap?,
    val orbHpHalf: ImageBitmap?,
    val orbHpFull: ImageBitmap?,
    val orbMpEmpty: ImageBitmap?,
    val orbMpHalf: ImageBitmap?,
    val orbMpFull: ImageBitmap?,
    val orbToxicEmpty: ImageBitmap?,
    val orbToxicHalf: ImageBitmap?,
    val orbToxicFull: ImageBitmap?,
    val dialogBox: ImageBitmap?,
    val tooltipBg: ImageBitmap?,
    val panelBlightPurple: ImageBitmap?,
    val panelRustedBlood: ImageBitmap?,
    val panelVenomStone: ImageBitmap?,
    val panelTranslucentStone: ImageBitmap?,
    val tabActive: ImageBitmap?,
    val tabNormal: ImageBitmap?,
    val btnPurpleNormal: ImageBitmap?,
    val btnPurplePressed: ImageBitmap?,
    val btnPurpleSelected: ImageBitmap?,
    val btnPurpleDisabled: ImageBitmap?,
    val btnIronNormal: ImageBitmap?,
    val btnIronPressed: ImageBitmap?,
    val btnIronSelected: ImageBitmap?,
    val btnIronDisabled: ImageBitmap?,
    val btnBloodNormal: ImageBitmap?,
    val btnBloodPressed: ImageBitmap?,
    val btnBloodSelected: ImageBitmap?,
    val btnBloodDisabled: ImageBitmap?,
    val btnVenomNormal: ImageBitmap?,
    val btnVenomPressed: ImageBitmap?,
    val btnVenomSelected: ImageBitmap?,
    val btnVenomDisabled: ImageBitmap?,
    val btnCloseNormal: ImageBitmap?,
    val btnCloseHover: ImageBitmap?,
    val slotEmpty: ImageBitmap?,
    val slotEquipped: ImageBitmap?,
    val slotSelected: ImageBitmap?,
    val slotCommon: ImageBitmap?,
    val slotUncommon: ImageBitmap?,
    val slotRare: ImageBitmap?,
    val slotEpic: ImageBitmap?,
    val slotLegendary: ImageBitmap?,
    val checkboxChecked: ImageBitmap?,
    val checkboxUnchecked: ImageBitmap?,
    val sliderTrack: ImageBitmap?,
    val sliderFill: ImageBitmap?,
    val sliderGrabber: ImageBitmap?,
    val arrowDown: ImageBitmap?,
    val arrowLeft: ImageBitmap?,
    val arrowRight: ImageBitmap?,
    val arrowUp: ImageBitmap?,
    val icons: List<ImageBitmap>, // 72 16x16 icons (1-based index -> icons[index - 1])
    val dmgRows: List<List<ImageBitmap>>, // 4 rows (NORMAL, CRIT, TOXIC, HEAL) x 12 cols ('0'..'9','+','-')
) {
    fun icon(index1Based: Int): ImageBitmap? {
        val idx = index1Based - 1
        return if (idx in icons.indices) icons[idx] else null
    }

    fun raritySlot(rarity: ItemRarity): ImageBitmap? = when (rarity) {
        ItemRarity.COMMON -> slotCommon
        ItemRarity.UNCOMMON -> slotUncommon
        ItemRarity.RARE -> slotRare
        ItemRarity.EPIC -> slotEpic
        ItemRarity.LEGENDARY -> slotLegendary
    }

    fun damageGlyph(style: PopupStyle, ch: Char): ImageBitmap? {
        val rowIdx = when (style) {
            PopupStyle.NORMAL -> 0
            PopupStyle.CRIT -> 1
            PopupStyle.TOXIC -> 2
            PopupStyle.HEAL -> 3
        }
        val colIdx = when (ch) {
            in '0'..'9' -> ch - '0'
            '+' -> 10
            '-' -> 11
            else -> return null
        }
        val row = dmgRows.getOrNull(rowIdx) ?: return null
        return row.getOrNull(colIdx)
    }
}

object PixelUiAssets {
    const val ICON_IRON_SWORD = 1
    const val ICON_TOXIC_SWORD = 2
    const val ICON_BLOOD_SWORD = 3
    const val ICON_CURSED_SWORD = 4
    const val ICON_HP_POTION = 23
    const val ICON_MP_POTION = 24
    const val ICON_TOXIC_POTION = 25
    const val ICON_ELIXIR_GOLD = 27
    const val ICON_SKILL_SLASH = 45
    const val ICON_SKILL_POISON_SLASH = 46
    const val ICON_SKILL_FIRE = 47
    const val ICON_SKILL_LIGHTNING = 48
    const val ICON_STATUS_CURSE = 50
    const val ICON_STATUS_BLEED = 51
    const val ICON_STATUS_POISON = 52
    const val ICON_STATUS_MANA_SURGE = 53
    const val ICON_SKILL_HEAL = 54
    const val ICON_SKILL_BLOOD_PACT = 55
    const val ICON_SKILL_WARD = 56
    const val ICON_GOLD_COIN = 57
    const val ICON_CHEST = 61
    const val ICON_BAG = 62
    const val ICON_HEART_FULL = 63
    const val ICON_HEART_POISON = 64
    const val ICON_HEART_EMPTY = 65
    const val ICON_STAR_GOLD = 66
    const val ICON_LOCK = 68
    const val ICON_SETTINGS = 69
    const val ICON_SOUND_ON = 70
    const val ICON_SOUND_OFF = 71

    @Volatile
    private var cachedBundle: PixelUiSheetBundle? = null

    fun get(context: Context): PixelUiSheetBundle {
        cachedBundle?.let { return it }
        synchronized(this) {
            cachedBundle?.let { return it }
            val loaded = loadBundle(context.applicationContext)
            cachedBundle = loaded
            return loaded
        }
    }

    private fun decode(context: Context, resId: Int): ImageBitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    private fun sliceGrid(
        context: Context,
        resId: Int,
        cols: Int,
        rows: Int,
    ): List<List<ImageBitmap>> {
        return try {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            val bmp = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return emptyList()
            val cw = bmp.width / cols
            val ch = bmp.height / rows
            if (cw <= 0 || ch <= 0) return emptyList()
            List(rows) { r ->
                List(cols) { c ->
                    Bitmap.createBitmap(bmp, c * cw, r * ch, cw, ch).asImageBitmap()
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun loadBundle(ctx: Context): PixelUiSheetBundle {
        val iconsGrid = sliceGrid(ctx, R.drawable.ui_icons_sheet, cols = 12, rows = 6)
        val flatIcons = iconsGrid.flatten()
        val dmgRows = sliceGrid(ctx, R.drawable.ui_damage_numbers_sheet, cols = 12, rows = 4)

        return PixelUiSheetBundle(
            barBg = decode(ctx, R.drawable.ui_bar_bg),
            barFrame = decode(ctx, R.drawable.ui_bar_frame),
            barWithIconFrame = decode(ctx, R.drawable.ui_bar_with_icon_frame),
            barFillHp = decode(ctx, R.drawable.ui_bar_fill_hp),
            barFillMp = decode(ctx, R.drawable.ui_bar_fill_mp),
            barFillStamina = decode(ctx, R.drawable.ui_bar_fill_stamina),
            barFillToxic = decode(ctx, R.drawable.ui_bar_fill_toxic),
            barTrailDamage = decode(ctx, R.drawable.ui_bar_trail_damage),
            orbSocketBg = decode(ctx, R.drawable.ui_orb_socket_bg),
            orbFrameOverlay = decode(ctx, R.drawable.ui_orb_frame_overlay),
            orbHpEmpty = decode(ctx, R.drawable.ui_orb_hp_empty),
            orbHpHalf = decode(ctx, R.drawable.ui_orb_hp_half),
            orbHpFull = decode(ctx, R.drawable.ui_orb_hp_full),
            orbMpEmpty = decode(ctx, R.drawable.ui_orb_mp_empty),
            orbMpHalf = decode(ctx, R.drawable.ui_orb_mp_half),
            orbMpFull = decode(ctx, R.drawable.ui_orb_mp_full),
            orbToxicEmpty = decode(ctx, R.drawable.ui_orb_toxic_empty),
            orbToxicHalf = decode(ctx, R.drawable.ui_orb_toxic_half),
            orbToxicFull = decode(ctx, R.drawable.ui_orb_toxic_full),
            dialogBox = decode(ctx, R.drawable.ui_dialog_box),
            tooltipBg = decode(ctx, R.drawable.ui_tooltip_bg),
            panelBlightPurple = decode(ctx, R.drawable.ui_panel_blight_purple),
            panelRustedBlood = decode(ctx, R.drawable.ui_panel_rusted_blood),
            panelVenomStone = decode(ctx, R.drawable.ui_panel_venom_stone),
            panelTranslucentStone = decode(ctx, R.drawable.ui_panel_translucent_stone),
            tabActive = decode(ctx, R.drawable.ui_tab_active),
            tabNormal = decode(ctx, R.drawable.ui_tab_normal),
            btnPurpleNormal = decode(ctx, R.drawable.ui_btn_purple_normal),
            btnPurplePressed = decode(ctx, R.drawable.ui_btn_purple_pressed),
            btnPurpleSelected = decode(ctx, R.drawable.ui_btn_purple_selected),
            btnPurpleDisabled = decode(ctx, R.drawable.ui_btn_purple_disabled),
            btnIronNormal = decode(ctx, R.drawable.ui_btn_iron_normal),
            btnIronPressed = decode(ctx, R.drawable.ui_btn_iron_pressed),
            btnIronSelected = decode(ctx, R.drawable.ui_btn_iron_selected),
            btnIronDisabled = decode(ctx, R.drawable.ui_btn_iron_disabled),
            btnBloodNormal = decode(ctx, R.drawable.ui_btn_blood_normal),
            btnBloodPressed = decode(ctx, R.drawable.ui_btn_blood_pressed),
            btnBloodSelected = decode(ctx, R.drawable.ui_btn_blood_selected),
            btnBloodDisabled = decode(ctx, R.drawable.ui_btn_blood_disabled),
            btnVenomNormal = decode(ctx, R.drawable.ui_btn_venom_normal),
            btnVenomPressed = decode(ctx, R.drawable.ui_btn_venom_pressed),
            btnVenomSelected = decode(ctx, R.drawable.ui_btn_venom_selected),
            btnVenomDisabled = decode(ctx, R.drawable.ui_btn_venom_disabled),
            btnCloseNormal = decode(ctx, R.drawable.ui_btn_close_normal),
            btnCloseHover = decode(ctx, R.drawable.ui_btn_close_hover),
            slotEmpty = decode(ctx, R.drawable.ui_slot_empty),
            slotEquipped = decode(ctx, R.drawable.ui_slot_equipped),
            slotSelected = decode(ctx, R.drawable.ui_slot_selected),
            slotCommon = decode(ctx, R.drawable.ui_slot_common),
            slotUncommon = decode(ctx, R.drawable.ui_slot_uncommon),
            slotRare = decode(ctx, R.drawable.ui_slot_rare),
            slotEpic = decode(ctx, R.drawable.ui_slot_epic),
            slotLegendary = decode(ctx, R.drawable.ui_slot_legendary),
            checkboxChecked = decode(ctx, R.drawable.ui_checkbox_checked),
            checkboxUnchecked = decode(ctx, R.drawable.ui_checkbox_unchecked),
            sliderTrack = decode(ctx, R.drawable.ui_slider_track),
            sliderFill = decode(ctx, R.drawable.ui_slider_fill),
            sliderGrabber = decode(ctx, R.drawable.ui_slider_grabber),
            arrowDown = decode(ctx, R.drawable.ui_arrow_down),
            arrowLeft = decode(ctx, R.drawable.ui_arrow_left),
            arrowRight = decode(ctx, R.drawable.ui_arrow_right),
            arrowUp = decode(ctx, R.drawable.ui_arrow_up),
            icons = flatIcons,
            dmgRows = dmgRows,
        )
    }
}
