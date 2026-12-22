package com.masahati.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Full design tokens for one Masahati theme — mirrors the reference app's CSS
 * variables so every theme keeps its own identity (colors, surfaces, borders,
 * corner radii, glows and background pattern).
 */
data class MasahatiColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val line: Color,
    val line2: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
    val primary: Color,
    val primary2: Color,
    val onPrimary: Color,
    val accent: Color,
    val ok: Color,
    val warn: Color,
    val danger: Color,
    val info: Color,
    val hold: Color,
    val corner: Float,
    val cornerSm: Float,
    val isDark: Boolean,
    val pattern: BgPattern = BgPattern.GLOW,
    val glassy: Boolean = false
)

enum class BgPattern { GLOW, GRID, DOTS, SCANLINES, MINIMAL }

data class ThemeMeta(
    val id: String,
    val name: String,
    val desc: String,
    val info: String,
    val isNew: Boolean,
    val colors: MasahatiColors
)

private fun c(hex: Long) = Color(hex)

object MasahatiThemes {
    val ALL: List<ThemeMeta> = listOf(
        ThemeMeta(
            "original", "المساحتي الأصلي", "داكن هادئ · أزرق بتركيز تركوازي",
            "النمط الأصلي لمساحتي. أزرق ليلي هادئ تلتقطه لمسات تركوازية؛ مريح للجلسات الطويلة ويُبقي التركيز على النص.",
            false,
            MasahatiColors(
                c(0xFF0B1420), c(0xFF101D2C), c(0xFF152638), c(0xFF1B3049),
                c(0xFF1F3347), c(0xFF2C4560), c(0xFFE8F1F7), c(0xFF8FA6B8), c(0xFF5D7488),
                c(0xFF2DD4BF), c(0xFF0EA5E9), c(0xFF04211C), c(0xFF38BDF8),
                c(0xFF34D399), c(0xFFFBBF24), c(0xFFF87171), c(0xFF60A5FA), c(0xFFA78BFA),
                14f, 9f, true
            )
        ),
        ThemeMeta(
            "editorial", "التحرير", "فاتح · عاجي وأخضر غابي",
            "ورق عاجي دافئ وأخضر غابي وقّاعة؛ روح المجلات التحريرية بعناوين وقّاعة وحواف رفيعة تشبه القصّ الورقي.",
            false,
            MasahatiColors(
                c(0xFFF7F3E8), c(0xFFFFFDF6), c(0xFFF3EDDD), c(0xFFEDE5D0),
                c(0xFFE4DCC8), c(0xFFCFC5A9), c(0xFF26332B), c(0xFF6B7A6E), c(0xFF9AA694),
                c(0xFF2F5D46), c(0xFF1E4634), c(0xFFF2F7EF), c(0xFFB45309),
                c(0xFF2E7D5B), c(0xFFB7791F), c(0xFFB3402E), c(0xFF3E6FA8), c(0xFF7C6BAF),
                7f, 5f, false, BgPattern.MINIMAL
            )
        ),
        ThemeMeta(
            "noir", "نيون نوير", "داكن · بنفسجي مضيء ولمسات تركوازية",
            "ليل بنفسجي مشبع تتوهج فيه الأزرار والحواف؛ حضور سينمائي جريء بلمسات تركوازية كهربائية.",
            false,
            MasahatiColors(
                c(0xFF0D0716), c(0xFF170F26), c(0xFF1E1433), c(0xFF271A42),
                c(0xFF2C1B47), c(0xFF41296B), c(0xFFF1E8FF), c(0xFF9D8BC0), c(0xFF6E5C93),
                c(0xFFA855F7), c(0xFF7C3AED), c(0xFF14042B), c(0xFF22D3EE),
                c(0xFF4ADE80), c(0xFFFBBF24), c(0xFFFB7185), c(0xFF818CF8), c(0xFFC084FC),
                11f, 8f, true
            )
        ),
        ThemeMeta(
            "modular", "الإشارة المعيارية", "فاتح · أزرق كوبالت وبرتقالي",
            "شبكة معيارية واضحة بأزرق كوبالت وبرتقالي إشاري، وظلال مُزاحة كبطاقات مخطط هندسي؛ عملي وحاسم.",
            false,
            MasahatiColors(
                c(0xFFF2F5F9), c(0xFFFFFFFF), c(0xFFEDF1F7), c(0xFFE3E9F2),
                c(0xFFD7DEE8), c(0xFFB9C4D4), c(0xFF101826), c(0xFF5B6B80), c(0xFF93A1B4),
                c(0xFF1D4ED8), c(0xFF1E40AF), c(0xFFFFFFFF), c(0xFFF97316),
                c(0xFF15803D), c(0xFFB45309), c(0xFFDC2626), c(0xFF0369A1), c(0xFF7C3AED),
                8f, 6f, false, BgPattern.GRID
            )
        ),
        ThemeMeta(
            "gold", "الذهب الملكي", "داكن · أسود دافئ وذهب شمبانيا",
            "فخامة هادئة: فحم دافئ تتخلله خيوط ذهب شمبانيا رفيعة، وتوهج خافت كضوء مكتبة ليلية. مصمم ليمنح ملاحظاتك حضور الوثائق الثمينة.",
            true,
            MasahatiColors(
                c(0xFF0E0C08), c(0xFF171309), c(0xFF1E1810), c(0xFF262013),
                c(0xFF3A2F1B), c(0xFF6B5626), c(0xFFF3EAD8), c(0xFFA79878), c(0xFF77683F),
                c(0xFFD4AF5E), c(0xFFB8860B), c(0xFF201705), c(0xFFC9A227),
                c(0xFF7FB069), c(0xFFE0B458), c(0xFFE06C5A), c(0xFF8FB6E8), c(0xFFB79CD8),
                14f, 9f, true
            )
        ),
        ThemeMeta(
            "aurora", "الشفق", "داكن · زجاجي بشفق زمردي ووردي",
            "واجهة زجاجية ضبابية تطفو فوق سديم ليلي؛ شفق زمردي ووردي يتنفس ببطء خلف الألواح، وحواف مضيئة بلمسة مستقبلية تناسب روح التطور والتقدم.",
            true,
            MasahatiColors(
                c(0xFF070B14), c(0xFF0F1728), c(0xFF182238), c(0xFF212D48),
                c(0xFF25395C), c(0xFF4A6B8A), c(0xFFEAF2FF), c(0xFF93A4C3), c(0xFF5F7095),
                c(0xFF34D399), c(0xFF22D3EE), c(0xFF052E1F), c(0xFFF0ABFC),
                c(0xFF4ADE80), c(0xFFFBBF24), c(0xFFFB7185), c(0xFF38BDF8), c(0xFFA5B4FC),
                20f, 12f, true, BgPattern.GLOW, glassy = true
            )
        ),
        ThemeMeta(
            "ruby", "الياقوت", "فاتح · خزف بارد وياقوت عميق",
            "خزف بارد ناصع تتوسطه ياقوتة عميقة ولمسات ذهب عتيق؛ عناوين هندسية وحواف دقيقة كصياغة مجوهرات — أناقة معاصرة بحرفية عربية.",
            true,
            MasahatiColors(
                c(0xFFFAF7F8), c(0xFFFFFFFF), c(0xFFF6EFF2), c(0xFFF0E4E9),
                c(0xFFEADCE1), c(0xFFD9BFC8), c(0xFF2B1B22), c(0xFF8A6E78), c(0xFFB49AA4),
                c(0xFFA31D3F), c(0xFF7E1230), c(0xFFFFF5F7), c(0xFFB98A2F),
                c(0xFF2E7D5B), c(0xFFB7791F), c(0xFFC0392B), c(0xFF3E6FA8), c(0xFF7C5CA8),
                12f, 8f, false
            )
        ),
        ThemeMeta(
            "dunes", "الكثبان", "فاتح · رملي دافئ ونحاسي صحراوي",
            "لوح رسم صحراوي: رمل دافئ بنقاط شبكة هندسية خفيفة، حبر بنّي عميق ونحاس محروق مع أخضر الواحات؛ علامات قصّ معمارية تحتفي بروح المكان والتقدم الهادئ.",
            true,
            MasahatiColors(
                c(0xFFF4EDE2), c(0xFFFBF7EF), c(0xFFEFE5D4), c(0xFFE7DAC3),
                c(0xFFDECDB2), c(0xFFC4A87E), c(0xFF33261A), c(0xFF7E6A50), c(0xFFAB9778),
                c(0xFFA84B2A), c(0xFF8A3B1E), c(0xFFFFF7ED), c(0xFF2F6D5F),
                c(0xFF3E7C4F), c(0xFFC07C1D), c(0xFFB3402E), c(0xFF33658A), c(0xFF8A6BA8),
                10f, 7f, false, BgPattern.DOTS
            )
        ),
        ThemeMeta(
            "obsidian", "أوبسيديان الذهبي", "داكن · فحم أسود وخطوط ذهبية هندسية",
            "هوية فاخرة حادة الزوايا: خلفية فحمية، شبكة ذهبية دقيقة، حواف مربعة ولمسات ذهب معدني دون توهج مزعج.",
            true,
            MasahatiColors(
                c(0xFF09090B), c(0xFF111114), c(0xFF18181D), c(0xFF211F20),
                c(0xFF262420), c(0xFF4A3F22), c(0xFFF4F1EA), c(0xFF8F8A80), c(0xFF655F55),
                c(0xFFD4AF37), c(0xFFB88B24), c(0xFF171207), c(0xFFE6C667),
                c(0xFF79B98A), c(0xFFE5B85C), c(0xFFE27668), c(0xFF8DAED0), c(0xFFAA91C9),
                3f, 2f, true, BgPattern.GRID
            )
        ),
        ThemeMeta(
            "frost", "الزجاج الكريستالي", "فاتح · زجاج شفاف وأزرق جليدي",
            "واجهة زجاجية شفافة بطبقات ضبابية وحواف دائرية كبيرة، مع تدرجات سماوية وبنفسجية باردة وشريط علوي عائم.",
            true,
            MasahatiColors(
                c(0xFFEAF1FA), c(0xFFF4F8FD), c(0xFFE8F0FA), c(0xFFDCE9F7),
                c(0xFFD4E2F2), c(0xFFB6C9DF), c(0xFF0F172A), c(0xFF5B6B82), c(0xFF8797AA),
                c(0xFF0284C7), c(0xFF6366F1), c(0xFFFFFFFF), c(0xFF6366F1),
                c(0xFF0F9F75), c(0xFFB7791F), c(0xFFDC5B63), c(0xFF0284C7), c(0xFF7C6BD1),
                22f, 15f, false, BgPattern.GLOW, glassy = true
            )
        ),
        ThemeMeta(
            "emerald", "الزمرد السيبراني", "داكن · أخضر زمردي وهندسة تقنية",
            "طابع تقني مستوحى من واجهات التحكم: زوايا مشطوفة، خطوط دقيقة، إشارات خضراء زمردية وخطوط أحادية المسافة للعناوين.",
            true,
            MasahatiColors(
                c(0xFF040B09), c(0xFF091612), c(0xFF0F231D), c(0xFF143027),
                c(0xFF16382D), c(0xFF1A5742), c(0xFFE6FFF6), c(0xFF6DA392), c(0xFF4C7969),
                c(0xFF10B981), c(0xFF059669), c(0xFF031B13), c(0xFF34D399),
                c(0xFF4ADE80), c(0xFFEABF58), c(0xFFFB7185), c(0xFF38BDF8), c(0xFFA78BFA),
                5f, 4f, true, BgPattern.SCANLINES
            )
        ),
        ThemeMeta(
            "sand", "الرمل الاسكندنافي", "فاتح · ورقي دافئ وتحريري بسيط",
            "تصميم تحريري مطبوع وهادئ: خلفية رملية فاتحة، مساحات بيضاء، خطوط فاصلة واضحة، ظلال شبه معدومة ولمسات نحاسية.",
            true,
            MasahatiColors(
                c(0xFFF8F5F0), c(0xFFFFFFFF), c(0xFFEFE9E1), c(0xFFE8DFD4),
                c(0xFFDFD6CA), c(0xFFC9B9A7), c(0xFF1F1A17), c(0xFF756960), c(0xFF9B8D81),
                c(0xFFC2410C), c(0xFF9A3412), c(0xFFFFF8F1), c(0xFF8B5E3C),
                c(0xFF477A58), c(0xFFB7791F), c(0xFFB3402E), c(0xFF496D91), c(0xFF806B91),
                2f, 2f, false, BgPattern.MINIMAL
            )
        ),
        ThemeMeta(
            "gold-classic", "الذهبي بلمعة خفيفة", "داكن · ذهب شمبانيا ولمعة ناعمة",
            "النسخة الذهبية الكلاسيكية: تدرجات ذهبية شامبانيا، وهج دافئ خفيف ولمعة ساتان على الأسطح.",
            true,
            MasahatiColors(
                c(0xFF0C0B08), c(0xFF16140F), c(0xFF201C15), c(0xFF292319),
                c(0xFF332C1E), c(0xFF584928), c(0xFFF9F4E6), c(0xFFA69B82), c(0xFF766C58),
                c(0xFFDFB95A), c(0xFFC69832), c(0xFF191407), c(0xFFF2D78C),
                c(0xFF83B77B), c(0xFFE5BB61), c(0xFFDF7968), c(0xFF8FB6E8), c(0xFFB79CD8),
                14f, 10f, true
            )
        ),
        ThemeMeta(
            "aurora-classic", "الشفق القطبي", "داكن · فيروزي وبنفسجي ووردي",
            "هوية كونية متعددة التدرجات: خلفية ليلية عميقة، أضواء فيروزية وبنفسجية ووردية، وبطاقات زجاجية ضبابية.",
            true,
            MasahatiColors(
                c(0xFF070A16), c(0xFF0F1425), c(0xFF171E36), c(0xFF202944),
                c(0xFF252B45), c(0xFF3A456B), c(0xFFEEF1FF), c(0xFF8F94BB), c(0xFF656B91),
                c(0xFF5EEAD4), c(0xFF8B5CF6), c(0xFF06121A), c(0xFFF472B6),
                c(0xFF4ADE80), c(0xFFFBBF24), c(0xFFFB7185), c(0xFF60A5FA), c(0xFFA78BFA),
                22f, 14f, true, BgPattern.GLOW, glassy = true
            )
        ),
        ThemeMeta(
            "royal", "الأزرق الملكي", "فاتح · أزرق ملكي وفضي جليدي",
            "هوية راقية مستوحاة من الأزرق الملكي: خلفية جليدية فاتحة، أسطح فضية هادئة، أزرق كوبالت عميق ولمسات سماوية. تدرجات هادئة وخطوط انسيابية.",
            true,
            MasahatiColors(
                c(0xFFEEF4FC), c(0xFFFFFFFF), c(0xFFE7EFF9), c(0xFFDCE7F5),
                c(0xFFD4E0EF), c(0xFFB8CBE2), c(0xFF172A46), c(0xFF61748E), c(0xFF91A2B8),
                c(0xFF234A91), c(0xFF18396F), c(0xFFFFFFFF), c(0xFF6B9ED6),
                c(0xFF28785B), c(0xFFA86B24), c(0xFFB94D5A), c(0xFF347BB8), c(0xFF7864A8),
                16f, 10f, false
            )
        ),
        ThemeMeta(
            "lavender", "الخزامى", "فاتح · لافندر لؤلؤي وبنفسجي هادئ",
            "مساحة هادئة وناعمة بأرضية لؤلؤية مائلة إلى البنفسجي، أسطح بيضاء، ولمسات لافندر وبرقوقي. زخارفه أقواس ناعمة وهالات لونية خفيفة، مع تباين واضح للنصوص.",
            true,
            MasahatiColors(
                c(0xFFF4F0FA), c(0xFFFFFDFF), c(0xFFEEE8F5), c(0xFFE6DDED),
                c(0xFFE1D8EA), c(0xFFCDBEDB), c(0xFF30263C), c(0xFF766B87), c(0xFFA095AE),
                c(0xFF7652A6), c(0xFF5D3C89), c(0xFFFFFFFF), c(0xFFB28BCB),
                c(0xFF4F806B), c(0xFFA87936), c(0xFFB85F79), c(0xFF668BB8), c(0xFF9478B8),
                20f, 13f, false
            )
        ),
        ThemeMeta(
            "observatory", "مرصد الأطلس", "داكن · حبر منتصف الليل وفضة نجمية",
            "هوية مرصد فلكي هادئة: حبر أزرق ليلي، فضة سماوية وأزرق شفق، خرائط مدارية دقيقة ونقاط نجوم متناثرة. طبقات عميقة بوهج محسوب ومساحة كتابة تشبه لوحة رصد حديثة.",
            true,
            MasahatiColors(
                c(0xFF080D1B), c(0xFF10192B), c(0xFF15223A), c(0xFF1D2D49),
                c(0xFF22324D), c(0xFF3A4D73), c(0xFFEDF3FF), c(0xFFA1AEC8), c(0xFF6E7E9D),
                c(0xFF9FB4FF), c(0xFF6683F2), c(0xFF101932), c(0xFF77DBE8),
                c(0xFF75D6B2), c(0xFFF1C977), c(0xFFF18A93), c(0xFF7FBEED), c(0xFFC7A9FF),
                15f, 9f, true
            )
        ),
        ThemeMeta(
            "foundry", "المسبك النحاسي", "داكن · معدن مؤكسد ونحاس دافئ",
            "ملمس معدن مصقول خرج للتو من المسبك: فحم أخضر عميق، نحاس معتّق ولمحات زنجار فيروزي. نقش تفريش معدني، حواف مصبوبة ولمعان ساتان بدل التوهج الصارخ.",
            true,
            MasahatiColors(
                c(0xFF0B1112), c(0xFF121B19), c(0xFF192421), c(0xFF23312C),
                c(0xFF263A35), c(0xFF43584F), c(0xFFEDF2EB), c(0xFFA1B0A6), c(0xFF72877B),
                c(0xFFE1A174), c(0xFFB96F43), c(0xFF25150C), c(0xFF65C0AA),
                c(0xFF79C8A5), c(0xFFE8C06E), c(0xFFE78778), c(0xFF83B2BF), c(0xFFB5A186),
                12f, 7f, true
            )
        ),
        ThemeMeta(
            "washi", "ورق الواشي", "فاتح · ورق أرزّ وختم قرمزي",
            "هدوء ورق الواشي الياباني مع حبر داكن وختم قرمزي وأخضر صنوبر. سطح مطفي بحبيبات ألياف رقيقة، تموجات طباعية ومساحة كتابة مسطّرة كدفتر مصنوع يدويًا.",
            true,
            MasahatiColors(
                c(0xFFF5F0E6), c(0xFFFFFCF5), c(0xFFF8F3E9), c(0xFFEFE7D9),
                c(0xFFE1D8C8), c(0xFFC8BAA4), c(0xFF292A25), c(0xFF68695F), c(0xFF6E6C60),
                c(0xFFB74332), c(0xFF89372D), c(0xFFFFF9F1), c(0xFF496D68),
                c(0xFF42745C), c(0xFFA66A2F), c(0xFFB74332), c(0xFF4E7690), c(0xFF77658C),
                8f, 5f, false, BgPattern.DOTS
            )
        ),
        ThemeMeta(
            "reef", "مرجان المتوسط", "فاتح · لؤلؤ بحري ومرجان وماء زجاجي",
            "مشهد ساحلي مضيء يجمع لؤلؤ الصدف ومرجانًا عميقًا وزجاج البحر. هالات عضوية وخطوط مدّ دقيقة، بطاقات زجاجية ناعمة ومحرر لؤلؤي يحافظ على وضوح النص.",
            true,
            MasahatiColors(
                c(0xFFEFF7F5), c(0xFFF7FBFA), c(0xFFEAF4F1), c(0xFFE2F0ED),
                c(0xFFD6E8E4), c(0xFFB9D6D1), c(0xFF17383B), c(0xFF526D6F), c(0xFF5A7274),
                c(0xFFB84746), c(0xFF9E3E49), c(0xFFFFFDFC), c(0xFF0D7277),
                c(0xFF27836B), c(0xFF9A641E), c(0xFFB6404D), c(0xFF287A9F), c(0xFF725A9B),
                21f, 13f, false, BgPattern.GLOW, glassy = true
            )
        )
    )

    val ORDER: List<String> = ALL.map { it.id }
    val BY_ID: Map<String, ThemeMeta> = ALL.associateBy { it.id }

    fun byId(id: String): ThemeMeta = BY_ID[id] ?: ALL.first()

    /** Resolve the effective theme id from prefs + system dark mode (manual/auto/power). */
    fun effectiveId(
        themeId: String, mode: String, powerSave: Boolean,
        lastDark: String, lastLight: String, systemDark: Boolean
    ): String {
        val id = when (mode) {
            "auto" -> if (systemDark) lastDark else lastLight
            "power" -> if (powerSave) lastDark else lastLight
            else -> themeId
        }
        return if (BY_ID.containsKey(id)) id else "original"
    }
}
