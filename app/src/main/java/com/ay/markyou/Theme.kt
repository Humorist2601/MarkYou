@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.ui.text.ExperimentalTextApi::class)

package com.ay.markyou

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background

val Sans = FontFamily(
    listOf(400, 500, 600, 700, 800).map { w ->
        Font(R.font.google_sans_flex, weight = FontWeight(w),
            variationSettings = FontVariation.Settings(FontVariation.Setting("ROND", 100f), FontVariation.weight(w)))
    },
)

/** The wide cut used for page titles, as in Brief You. */
val SansWide = FontFamily(
    Font(R.font.google_sans_flex, weight = FontWeight(800),
        variationSettings = FontVariation.Settings(
            FontVariation.Setting("wdth", 151f), FontVariation.Setting("ROND", 50f), FontVariation.weight(800))),
)

@Composable
fun MarkYouTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    val base = Typography()
    MaterialExpressiveTheme(
        colorScheme = colors,
        typography = base.copy(
            headlineSmall = base.headlineSmall.copy(fontFamily = Sans),
            titleLarge = base.titleLarge.copy(fontFamily = Sans),
            titleMedium = base.titleMedium.copy(fontFamily = Sans),
            bodyLarge = base.bodyLarge.copy(fontFamily = Sans),
            bodyMedium = base.bodyMedium.copy(fontFamily = Sans),
            bodySmall = base.bodySmall.copy(fontFamily = Sans),
            labelLarge = base.labelLarge.copy(fontFamily = Sans),
            labelMedium = base.labelMedium.copy(fontFamily = Sans),
        ),
        content = content,
    )
}

/** Brief You's soft container: primaryContainer in dark, primaryFixed in light. */
@Composable
fun softContainer(): Color = MaterialTheme.colorScheme.run { if (surface.luminance() < 0.5f) primaryContainer else primaryFixed }

@Composable
fun onSoftContainer(): Color = MaterialTheme.colorScheme.run { if (surface.luminance() < 0.5f) onPrimaryContainer else onPrimaryFixed }

private fun line(path: String): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(PathParser().parsePathString(path).toNodes(), stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        .build()

object Icons {
    val Note = line("M7 3h7l4 4v14H7z M10 12h5 M10 16h5")
    val Folder = line("M3 7a2 2 0 012-2h4l2 2h8a2 2 0 012 2v8a2 2 0 01-2 2H5a2 2 0 01-2-2z")
    val NewFolder = line("M3 7a2 2 0 012-2h4l2 2h8a2 2 0 012 2v8a2 2 0 01-2 2H5a2 2 0 01-2-2z M12 10v6 M9 13h6")
    val Sync = line("M7 18a4 4 0 010-8 5 5 0 019.6-1A4.5 4.5 0 0117 18z M9.5 13.5l2 2 3.5-3.5")
    val Settings = line("M4 7h9 M17 7h3 M4 17h3 M11 17h9 M15 5v4 M9 15v4")
    val Grid = line("M4 4h6v6H4z M14 4h6v6h-6z M4 14h6v6H4z M14 14h6v6h-6z")
    val List = line("M4 6h16 M4 12h16 M4 18h16")
    val Sort = line("M4 7h10 M4 12h7 M4 17h4 M17 6v12 M14 15l3 3 3-3")
    val Pencil = line("M4 20l4-1 11-11-3-3L5 16z")
    val Plus = line("M12 5v14 M5 12h14")
    val Search = line("M11 4.5a6.5 6.5 0 100 13 6.5 6.5 0 000-13z M16 16l4.5 4.5")
    val Up = line("M12 19V5 M5 12l7-7 7 7")
    val Forward = line("M9 5l7 7-7 7")
}

/** An icon on a nine-bump cookie, as on every banner and row. */
@Composable
fun CookieIcon(
    icon: ImageVector,
    container: Color = softContainer(),
    tint: Color = onSoftContainer(),
    size: Dp = 40.dp,
    turn: Float = 0f,
) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(Modifier.size(size).graphicsLayer { rotationZ = turn }.clip(MaterialShapes.Cookie9Sided.toShape()).background(container))
        Icon(icon, null, Modifier.size(size / 2), tint)
    }
}
