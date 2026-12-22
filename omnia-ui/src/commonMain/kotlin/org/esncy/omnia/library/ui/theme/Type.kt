package org.esncy.omnia.library.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.esncy.omnia.library.ui.resources.common.Res
import org.esncy.omnia.library.ui.resources.common.kelson_sans_bold
import org.esncy.omnia.library.ui.resources.common.kelson_sans_bold_bg
import org.esncy.omnia.library.ui.resources.common.kelson_sans_bold_ru
import org.esncy.omnia.library.ui.resources.common.kelson_sans_light
import org.esncy.omnia.library.ui.resources.common.kelson_sans_light_bg
import org.esncy.omnia.library.ui.resources.common.kelson_sans_light_ru
import org.esncy.omnia.library.ui.resources.common.kelson_sans_normal
import org.esncy.omnia.library.ui.resources.common.kelson_sans_normal_bg
import org.esncy.omnia.library.ui.resources.common.kelson_sans_normal_ru
import org.esncy.omnia.library.ui.resources.common.lato_black
import org.esncy.omnia.library.ui.resources.common.lato_black_italic
import org.esncy.omnia.library.ui.resources.common.lato_bold
import org.esncy.omnia.library.ui.resources.common.lato_bold_italic
import org.esncy.omnia.library.ui.resources.common.lato_light
import org.esncy.omnia.library.ui.resources.common.lato_light_italic
import org.esncy.omnia.library.ui.resources.common.lato_regular
import org.esncy.omnia.library.ui.resources.common.lato_regular_italic
import org.esncy.omnia.library.ui.resources.common.lato_thin
import org.esncy.omnia.library.ui.resources.common.lato_thin_italic
import org.jetbrains.compose.resources.Font

/**
 * Builds the Omnia Material 3 [Typography] using **Kelson Sans** for display/headline/title styles
 * and **Lato** for body/label styles.
 */
@Composable
fun type(): Typography {
    val lato = FontFamily(
        Font(Res.font.lato_thin, FontWeight.Thin, FontStyle.Normal),
        Font(Res.font.lato_thin_italic, FontWeight.Thin, FontStyle.Italic),
        Font(Res.font.lato_light, FontWeight.Light, FontStyle.Normal),
        Font(Res.font.lato_light_italic, FontWeight.Light, FontStyle.Italic),
        Font(Res.font.lato_regular, FontWeight.Normal, FontStyle.Normal),
        Font(Res.font.lato_regular_italic, FontWeight.Normal, FontStyle.Italic),
        Font(Res.font.lato_bold, FontWeight.Bold, FontStyle.Normal),
        Font(Res.font.lato_bold_italic, FontWeight.Bold, FontStyle.Italic),
        Font(Res.font.lato_black, FontWeight.Black, FontStyle.Normal),
        Font(Res.font.lato_black_italic, FontWeight.Black, FontStyle.Italic),
    )

    val kelsonSans = FontFamily(
        Font(Res.font.kelson_sans_light, FontWeight.Light, FontStyle.Normal),
        Font(Res.font.kelson_sans_light_bg, FontWeight.Light, FontStyle.Normal),
        Font(Res.font.kelson_sans_light_ru, FontWeight.Light, FontStyle.Normal),
        Font(Res.font.kelson_sans_normal, FontWeight.Normal, FontStyle.Normal),
        Font(Res.font.kelson_sans_normal_bg, FontWeight.Normal, FontStyle.Normal),
        Font(Res.font.kelson_sans_normal_ru, FontWeight.Normal, FontStyle.Normal),
        Font(Res.font.kelson_sans_bold, FontWeight.Bold, FontStyle.Normal),
        Font(Res.font.kelson_sans_bold_bg, FontWeight.Bold, FontStyle.Normal),
        Font(Res.font.kelson_sans_bold_ru, FontWeight.Bold, FontStyle.Normal),
    )

    val baseline = Typography()

    return Typography(
        displayLarge = baseline.displayLarge.copy(fontFamily = kelsonSans),
        displayMedium = baseline.displayMedium.copy(fontFamily = kelsonSans),
        displaySmall = baseline.displaySmall.copy(fontFamily = kelsonSans),
        headlineLarge = baseline.headlineLarge.copy(fontFamily = kelsonSans),
        headlineMedium = baseline.headlineMedium.copy(fontFamily = kelsonSans),
        headlineSmall = baseline.headlineSmall.copy(fontFamily = kelsonSans),
        titleLarge = baseline.titleLarge.copy(fontFamily = kelsonSans),
        titleMedium = baseline.titleMedium.copy(fontFamily = kelsonSans),
        titleSmall = baseline.titleSmall.copy(fontFamily = kelsonSans),
        bodyLarge = baseline.bodyLarge.copy(fontFamily = lato),
        bodyMedium = baseline.bodyMedium.copy(fontFamily = lato),
        bodySmall = baseline.bodySmall.copy(fontFamily = lato),
        labelLarge = baseline.labelLarge.copy(fontFamily = lato),
        labelMedium = baseline.labelMedium.copy(fontFamily = lato),
        labelSmall = baseline.labelSmall.copy(fontFamily = lato),
    )
}

