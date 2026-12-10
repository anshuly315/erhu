package io.github.anshuly315.gunjan.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import gunjan.composeapp.generated.resources.Res
import gunjan.composeapp.generated.resources.inter_display_bold
import gunjan.composeapp.generated.resources.inter_display_medium
import gunjan.composeapp.generated.resources.inter_display_regular
import gunjan.composeapp.generated.resources.inter_display_semibold
import gunjan.composeapp.generated.resources.poppins_medium

@Composable
fun fontFamily(
    look: AppLook = LocalAppLook.current,
    font: AppFont = LocalAppFont.current,
): FontFamily = appFontFamily(font) ?: lookFontFamily(look)

@Composable
private fun lookFontFamily(look: AppLook): FontFamily =
    when (look) {
        AppLook.GUNJAN ->
            FontFamily(
                Font(Res.font.poppins_medium, FontWeight.Normal, FontStyle.Normal),
            )
        // erhu sets its text in the platform's own font.
        AppLook.ERHU -> FontFamily.Default
        // Zenith's SF Pro Display cannot be shipped (Apple's licence), so Inter Display (OFL) stands
        // in, drawn one weight lighter than asked as Zenith draws SF: Bold draws SemiBold, SemiBold
        // draws Medium, Medium and Normal draw Regular. A FontWeight names the step in the scale.
        AppLook.ZENITH ->
            FontFamily(
                Font(Res.font.inter_display_regular, FontWeight.W400),
                Font(Res.font.inter_display_regular, FontWeight.W500),
                Font(Res.font.inter_display_medium, FontWeight.W600),
                Font(Res.font.inter_display_semibold, FontWeight.W700),
                Font(Res.font.inter_display_bold, FontWeight.W800),
                Font(Res.font.inter_display_bold, FontWeight.W900),
            )
    }

/**
 * When true, [typo] keeps the original always-light text colors (pure white titles, #A8A8A8 body)
 * regardless of theme. Immersive screens drawn over dark artwork provide `true` so their text stays
 * readable at light theme. Everything else leaves it false and gets theme-aware colors.
 */
val LocalForceDarkText = staticCompositionLocalOf { false }

@Composable
fun typo(
    colorScheme: ColorScheme = MaterialTheme.colorScheme,
    forceDark: Boolean = LocalForceDarkText.current,
    look: AppLook = LocalAppLook.current,
    font: AppFont = LocalAppFont.current,
): Typography {
    val fontFamily = fontFamily(look, font)

    // Titles were pure white, everything else muted gray (#A8A8A8) in the old dark-only palette.
    // forceDark keeps that; otherwise both come from the scheme (theme-aware light/dark).
    val titleColor = if (forceDark) Color.White else colorScheme.onBackground
    val bodyColor = if (forceDark) Color(0xFFA8A8A8) else colorScheme.onSurfaceVariant

    // Right-to-left layouts only. Compose gives every paragraph the layout's direction unless told
    // otherwise (TextStyle.resolveTextDirection), so a Latin title or URL was laid out right-to-left:
    // its closing punctuation jumped to the front, and titles mixing Latin with Hebrew came out
    // scrambled. Content lets each paragraph take its direction from its own text. Content alone
    // would also move Latin text to the left edge, so Right keeps it on the layout's start edge,
    // where a TextView keeps it with gravity START.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val textDirection = if (rtl) TextDirection.Content else TextDirection.Unspecified
    val textAlign = if (rtl) TextAlign.Right else TextAlign.Unspecified

    val typo =
        Typography(
            /***
             * This typo().is use for the title of the Playlist, Artist, Song, Album, etc. in Home, Mood, Genre, Playlist, etc.
             */
            titleSmall =
                TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                    color = titleColor,
                    textDirection = textDirection,
                    textAlign = textAlign,
                ),
            titleMedium =
                TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                    color = titleColor,
                    textDirection = textDirection,
                    textAlign = textAlign,
                ),
            titleLarge =
                TextStyle(
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    color = titleColor,
                    textDirection = textDirection,
                    textAlign = textAlign,
                ),
            bodySmall =
                TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily,
                    color = bodyColor,
                    textDirection = textDirection,
                    textAlign = textAlign,
                ),
            bodyMedium =
                TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily,
                    color = bodyColor,
                    textDirection = textDirection,
                    textAlign = textAlign,
                ),
            bodyLarge =
                TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily,
                    color = bodyColor,
                    textDirection = textDirection,
                    textAlign = textAlign,
                ),
            displayLarge =
                TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily,
                    color = bodyColor,
                    textDirection = textDirection,
                    textAlign = textAlign,
                ),
            headlineMedium =
                TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    color = bodyColor,
                    textDirection = textDirection,
                    textAlign = textAlign,
                ),
            headlineLarge =
                TextStyle(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    color = bodyColor,
                    textDirection = textDirection,
                    textAlign = textAlign,
                ),
            labelMedium =
                TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    color = bodyColor,
                    textDirection = textDirection,
                    textAlign = textAlign,
                ),
            labelSmall =
                TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                    color = bodyColor,
                    textDirection = textDirection,
                    textAlign = textAlign,
                ),
            // ...
        )
    return if (look == AppLook.GUNJAN) typo else typo.withTracking(look)
}

/** Each style's letter spacing as [look] sets text of its size (see [AppLook.letterSpacing]). */
private fun Typography.withTracking(look: AppLook): Typography {
    fun TextStyle.tracked(title: Boolean) = copy(letterSpacing = look.letterSpacing(fontSize.value, title))
    return copy(
        titleSmall = titleSmall.tracked(true),
        titleMedium = titleMedium.tracked(true),
        titleLarge = titleLarge.tracked(true),
        bodySmall = bodySmall.tracked(false),
        bodyMedium = bodyMedium.tracked(false),
        bodyLarge = bodyLarge.tracked(false),
        displayLarge = displayLarge.tracked(false),
        headlineMedium = headlineMedium.tracked(true),
        headlineLarge = headlineLarge.tracked(true),
        labelMedium = labelMedium.tracked(true),
        labelSmall = labelSmall.tracked(true),
    )
}
