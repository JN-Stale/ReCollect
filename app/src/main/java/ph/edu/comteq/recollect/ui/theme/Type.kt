package ph.edu.comteq.recollect.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import ph.edu.comteq.recollect.R

val Fredoka = FontFamily(
    Font(
        resId = R.font.fredoka_light,
        weight = FontWeight.Light
    ),
    Font(
        resId = R.font.fredoka_regular,
        weight = FontWeight.Normal
    ),
    Font(
        resId = R.font.fredoka_regular,
        weight = FontWeight.Medium
    )
)

private val base = Typography()

val AppTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Fredoka),
    displayMedium = base.displayMedium.copy(fontFamily = Fredoka),
    displaySmall = base.displaySmall.copy(fontFamily = Fredoka),
    headlineLarge = base.headlineLarge.copy(fontFamily = Fredoka),
    headlineMedium = base.headlineMedium.copy(fontFamily = Fredoka),
    headlineSmall = base.headlineSmall.copy(fontFamily = Fredoka),
    titleLarge = base.titleLarge.copy(fontFamily = Fredoka),
    titleMedium = base.titleMedium.copy(fontFamily = Fredoka),
    titleSmall = base.titleSmall.copy(fontFamily = Fredoka),
    bodyLarge = base.bodyLarge.copy(fontFamily = Fredoka),
    bodyMedium = base.bodyMedium.copy(fontFamily = Fredoka),
    bodySmall = base.bodySmall.copy(fontFamily = Fredoka),
    labelLarge = base.labelLarge.copy(fontFamily = Fredoka),
    labelMedium = base.labelMedium.copy(fontFamily = Fredoka),
    labelSmall = base.labelSmall.copy(fontFamily = Fredoka)
)
