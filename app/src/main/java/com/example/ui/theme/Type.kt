package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val DevanagariFontFamily = FontFamily(
    Font(R.font.noto_sans_devanagari, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari, FontWeight.Bold)
)

val UrduArabicFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold)
)

val UrduNastaliqFontFamily = FontFamily(
    Font(R.font.noto_nastaliq_urdu, FontWeight.Normal),
    Font(R.font.noto_nastaliq_urdu, FontWeight.Bold)
)

val UrduRuqaaFontFamily = FontFamily(
    Font(R.font.aref_ruqaa, FontWeight.Normal),
    Font(R.font.aref_ruqaa, FontWeight.Bold)
)

val UrduAmiriFontFamily = FontFamily(
    Font(R.font.amiri, FontWeight.Normal),
    Font(R.font.amiri, FontWeight.Bold)
)

val HindiKalamFontFamily = FontFamily(
    Font(R.font.kalam, FontWeight.Normal),
    Font(R.font.kalam, FontWeight.Bold)
)

val HindiRozhaFontFamily = FontFamily(
    Font(R.font.rozha_one, FontWeight.Normal),
    Font(R.font.rozha_one, FontWeight.Bold)
)

val HindiTekoFontFamily = FontFamily(
    Font(R.font.teko, FontWeight.Normal),
    Font(R.font.teko, FontWeight.Bold)
)

val HindiYatraFontFamily = FontFamily(
    Font(R.font.yatra_one, FontWeight.Normal),
    Font(R.font.yatra_one, FontWeight.Bold)
)

val MontserratFontFamily = FontFamily(
    Font(R.font.montserrat, FontWeight.Normal),
    Font(R.font.montserrat, FontWeight.Bold)
)

val PacificoFontFamily = FontFamily(
    Font(R.font.pacifico, FontWeight.Normal),
    Font(R.font.pacifico, FontWeight.Bold)
)

data class StudioFontOption(
    val key: String,
    val title: String,
    val category: String, // Urdu, Hindi, Hinglish, Normal
    val styleTag: String, // Nastaleeq, Calligraphy, Bold, Normal
    val sampleText: String,
    val resId: Int,
    val fontFamily: FontFamily
)

object StudioFontCatalog {
    val fonts: List<StudioFontOption> = listOf(
        // Urdu Fonts (Jameel-Noori Nastaleeq style, Ruqaa Calligraphy, Amiri Calligraphy, Naskh Normal)
        StudioFontOption(
            key = "urdu_nastaliq",
            title = "Nastaliq Urdu (جمیل نوری اسٹائل)",
            category = "Urdu",
            styleTag = "Nastaleeq",
            sampleText = "خوبصورت اردو خطاطی • HK اسٹوڈیو",
            resId = R.font.noto_nastaliq_urdu,
            fontFamily = UrduNastaliqFontFamily
        ),
        StudioFontOption(
            key = "urdu_ruqaa",
            title = "Ruqaa Calligraphy (رقعہ خطاطی)",
            category = "Urdu",
            styleTag = "Calligraphy",
            sampleText = "دلکش اردو و عربی خطاطی",
            resId = R.font.aref_ruqaa,
            fontFamily = UrduRuqaaFontFamily
        ),
        StudioFontOption(
            key = "urdu_amiri",
            title = "Amiri Royal (امیری کلاسک)",
            category = "Urdu",
            styleTag = "Calligraphy",
            sampleText = "شاہی شاعری اور مووی ٹائٹلز",
            resId = R.font.amiri,
            fontFamily = UrduAmiriFontFamily
        ),
        StudioFontOption(
            key = "urdu",
            title = "Naskh Clean Bold (نسخ نارمل)",
            category = "Urdu",
            styleTag = "Normal",
            sampleText = "صاف اور واضح اردو ٹیکسٹ",
            resId = R.font.noto_naskh_arabic,
            fontFamily = UrduArabicFontFamily
        ),
        // Hindi & Hinglish Fonts (Calligraphy, Bold Poster, Brush, Clean Sans)
        StudioFontOption(
            key = "hindi_kalam",
            title = "Kalam Calligraphy (हिन्दी कैलीग्राफ़ी)",
            category = "Hindi",
            styleTag = "Calligraphy",
            sampleText = "दिलकश हिन्दी & Hinglish लिखावट",
            resId = R.font.kalam,
            fontFamily = HindiKalamFontFamily
        ),
        StudioFontOption(
            key = "hindi_yatra",
            title = "Yatra Brush Art (ब्रश कैलीग्राफ़ी)",
            category = "Hindi",
            styleTag = "Calligraphy",
            sampleText = "कहानी और देसी सिनेमा स्टाइल",
            resId = R.font.yatra_one,
            fontFamily = HindiYatraFontFamily
        ),
        StudioFontOption(
            key = "hindi_rozha",
            title = "Rozha Royal Bold (बोल्ड पोस्टर)",
            category = "Hindi",
            styleTag = "Bold",
            sampleText = "दमदार हिन्दी मूवी टाइटल",
            resId = R.font.rozha_one,
            fontFamily = HindiRozhaFontFamily
        ),
        StudioFontOption(
            key = "hindi_teko",
            title = "Teko Reels Bold (रील्स बोल्ड)",
            category = "Hinglish",
            styleTag = "Bold",
            sampleText = "VIRAL रील्स & SHORTS 2026",
            resId = R.font.teko,
            fontFamily = HindiTekoFontFamily
        ),
        StudioFontOption(
            key = "hindi",
            title = "Devanagari Clean (हिन्दी नॉर्मल)",
            category = "Hindi",
            styleTag = "Normal",
            sampleText = "सटीक और साफ़ हिन्दी व Hinglish",
            resId = R.font.noto_sans_devanagari,
            fontFamily = DevanagariFontFamily
        ),
        // English & Hinglish Fonts (Calligraphy, Bold, Normal, Display, Mono)
        StudioFontOption(
            key = "en_pacifico",
            title = "Pacifico Brush Script",
            category = "Hinglish",
            styleTag = "Calligraphy",
            sampleText = "Royal Story & Vlog Signature",
            resId = R.font.pacifico,
            fontFamily = PacificoFontFamily
        ),
        StudioFontOption(
            key = "en_montserrat",
            title = "Montserrat Pro Bold",
            category = "Hinglish",
            styleTag = "Bold",
            sampleText = "BOLT HINGLISH & ENGLISH",
            resId = R.font.montserrat,
            fontFamily = MontserratFontFamily
        ),
        StudioFontOption(
            key = "display",
            title = "Space Grotesk Cinema",
            category = "Hinglish",
            styleTag = "Bold",
            sampleText = "HK MOTION STUDIO 4K",
            resId = R.font.space_grotesk,
            fontFamily = SpaceGroteskFontFamily
        ),
        StudioFontOption(
            key = "sans",
            title = "Jakarta Normal Clean",
            category = "Normal",
            styleTag = "Normal",
            sampleText = "Clean Subtitles • Sabhi Bhasha",
            resId = R.font.plus_jakarta_sans,
            fontFamily = PlusJakartaSansFontFamily
        ),
        StudioFontOption(
            key = "mono",
            title = "JetBrains Tech Mono",
            category = "Normal",
            styleTag = "Normal",
            sampleText = "REC 00:12 • 60FPS HUD",
            resId = R.font.jetbrains_mono,
            fontFamily = JetBrainsMonoFontFamily
        )
    )

    fun findByKey(fontKey: String): StudioFontOption =
        fonts.firstOrNull { it.key == fontKey } ?: fonts.firstOrNull { it.key == "display" } ?: fonts.first()
}

fun bodyFontForLanguage(languageCode: String): FontFamily = when (languageCode) {
    "hi" -> DevanagariFontFamily
    "ur" -> UrduNastaliqFontFamily
    else -> PlusJakartaSansFontFamily
}

fun displayFontForLanguage(languageCode: String): FontFamily = when (languageCode) {
    "hi" -> DevanagariFontFamily
    "ur" -> UrduNastaliqFontFamily
    else -> SpaceGroteskFontFamily
}

fun studioTypography(languageCode: String = "en"): Typography {
    val display = displayFontForLanguage(languageCode)
    val body = bodyFontForLanguage(languageCode)
    return Typography(
        displaySmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.5).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.25).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 26.sp
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.2.sp
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.3.sp
        ),
        labelSmall = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontFeatureSettings = "tnum"
        )
    )
}
