package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RpgDarkColorScheme = darkColorScheme(
    primary = HeroGold,
    onPrimary = DungeonObsidian,
    primaryContainer = DungeonStoneRaised,
    onPrimaryContainer = HeroGold,
    secondary = BladeCyan,
    onSecondary = DungeonObsidian,
    secondaryContainer = DungeonStonePanel,
    onSecondaryContainer = BladeCyan,
    tertiary = PotionEmerald,
    onTertiary = DungeonObsidian,
    background = DungeonObsidian,
    onBackground = TextIvory,
    surface = DungeonStoneDark,
    onSurface = TextIvory,
    surfaceVariant = DungeonStonePanel,
    onSurfaceVariant = TextMutedSlate,
    outline = DungeonBorderGold,
    error = HealthCrimson,
    onError = TextIvory,
)

private val RpgShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp),
)

@Composable
fun EspadaYBucleTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = RpgDarkColorScheme,
        typography = AppTypography,
        shapes = RpgShapes,
        content = content,
    )
}
