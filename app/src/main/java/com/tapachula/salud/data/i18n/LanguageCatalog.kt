package com.tapachula.salud.data.i18n

import java.text.Normalizer

data class WorldLanguage(
    val code: String,
    val nativeName: String,
    val spanishName: String,
    val englishName: String,
    val flag: String,
    val isRtl: Boolean = false,
    val isFeatured: Boolean = false,
    val hasCuratedPack: Boolean = false
)

object LanguageCatalog {

    val allLanguages: List<WorldLanguage> = listOf(
        // =========================================================
        // IDIOMAS DESTACADOS (español incluido + paquetes rápidos)
        // =========================================================
        WorldLanguage("es", "Español", "Español (México)", "Spanish", "🇲🇽", isFeatured = true, hasCuratedPack = true),
        WorldLanguage("en", "English", "Inglés", "English", "🇺🇸", isFeatured = true, hasCuratedPack = true),
        WorldLanguage("fr", "Français", "Francés", "French", "🇫🇷", isFeatured = true, hasCuratedPack = true),
        WorldLanguage("ht", "Kreyòl Ayisyen", "Criollo Haitiano", "Haitian Creole", "🇭🇹", isFeatured = true, hasCuratedPack = true),
        WorldLanguage("pt", "Português", "Portugués", "Portuguese", "🇧🇷", isFeatured = true, hasCuratedPack = true),
        WorldLanguage("de", "Deutsch", "Alemán", "German", "🇩🇪", isFeatured = true, hasCuratedPack = true),
        WorldLanguage("it", "Italiano", "Italiano", "Italian", "🇮🇹", isFeatured = true, hasCuratedPack = true),
        WorldLanguage("zh-CN", "中文 (简体)", "Chino Simplificado", "Chinese (Simplified)", "🇨🇳", isFeatured = true, hasCuratedPack = true),
        WorldLanguage("ja", "日本語", "Japonés", "Japanese", "🇯🇵", isFeatured = true, hasCuratedPack = true),
        WorldLanguage("ko", "한국어", "Coreano", "Korean", "🇰🇷", isFeatured = true, hasCuratedPack = true),
        WorldLanguage("ru", "Русский", "Ruso", "Russian", "🇷🇺", isFeatured = true, hasCuratedPack = true),
        WorldLanguage("ar", "العربية", "Árabe", "Arabic", "🇸🇦", isRtl = true, isFeatured = true, hasCuratedPack = true),

        // =========================================================
        // TODOS LOS IDIOMAS DEL MUNDO (descarga ligera bajo demanda)
        // =========================================================
        WorldLanguage("af", "Afrikaans", "Afrikáans", "Afrikaans", "🇿🇦"),
        WorldLanguage("sq", "Shqip", "Albanés", "Albanian", "🇦🇱"),
        WorldLanguage("am", "አማርኛ", "Amhárico", "Amharic", "🇪🇹"),
        WorldLanguage("hy", "Հայերեն", "Armenio", "Armenian", "🇦🇲"),
        WorldLanguage("as", "অসমীয়া", "Asamés", "Assamese", "🇮🇳"),
        WorldLanguage("ay", "Aymar aru", "Aimara", "Aymara", "🇧🇴"),
        WorldLanguage("az", "Azərbaycan", "Azerbaiyano", "Azerbaijani", "🇦🇿"),
        WorldLanguage("bm", "Bamanankan", "Bambara", "Bambara", "🇲🇱"),
        WorldLanguage("eu", "Euskara", "Vasco / Euskera", "Basque", "🇪🇸"),
        WorldLanguage("be", "Беларуская", "Bielorruso", "Belarusian", "🇧🇾"),
        WorldLanguage("bn", "বাংলা", "Bengalí", "Bengali", "🇧🇩"),
        WorldLanguage("bho", "भोजपुरी", "Bhojpuri", "Bhojpuri", "🇮🇳"),
        WorldLanguage("bs", "Bosanski", "Bosnio", "Bosnian", "🇧🇦"),
        WorldLanguage("bg", "Български", "Búlgaro", "Bulgarian", "🇧🇬"),
        WorldLanguage("my", "မြန်မာစာ", "Birmano", "Burmese", "🇲🇲"),
        WorldLanguage("ca", "Català", "Catalán", "Catalan", "🇪🇸"),
        WorldLanguage("ceb", "Cebuano", "Cebuano", "Cebuano", "🇵🇭"),
        WorldLanguage("ny", "Chichewa", "Chichewa", "Chichewa", "🇲🇼"),
        WorldLanguage("zh-TW", "中文 (繁體)", "Chino Tradicional", "Chinese (Traditional)", "🇹🇼"),
        WorldLanguage("co", "Corsu", "Corso", "Corsican", "🇫🇷"),
        WorldLanguage("hr", "Hrvatski", "Croata", "Croatian", "🇭🇷"),
        WorldLanguage("cs", "Čeština", "Checo", "Czech", "🇨🇿"),
        WorldLanguage("da", "Dansk", "Danés", "Danish", "🇩🇰"),
        WorldLanguage("dv", "ދިވެހި", "Maldivo (Dhivehi)", "Dhivehi", "🇲🇻", isRtl = true),
        WorldLanguage("doi", "डोगरी", "Dogri", "Dogri", "🇮🇳"),
        WorldLanguage("nl", "Nederlands", "Neerlandés / Holandés", "Dutch", "🇳🇱"),
        WorldLanguage("eo", "Esperanto", "Esperanto", "Esperanto", "🌐"),
        WorldLanguage("et", "Eesti", "Estonio", "Estonian", "🇪🇪"),
        WorldLanguage("ee", "Eʋegbe", "Ewé", "Ewe", "🇬🇭"),
        WorldLanguage("tl", "Filipino (Tagalog)", "Filipino / Tagalo", "Filipino / Tagalog", "🇵🇭"),
        WorldLanguage("fi", "Suomi", "Finlandés", "Finnish", "🇫🇮"),
        WorldLanguage("fy", "Frysk", "Frisón", "Frisian", "🇳🇱"),
        WorldLanguage("gl", "Galego", "Gallego", "Galician", "🇪🇸"),
        WorldLanguage("ka", "ქართული", "Georgiano", "Georgian", "🇬🇪"),
        WorldLanguage("el", "Ελληνικά", "Griego", "Greek", "🇬🇷"),
        WorldLanguage("gn", "Avañe'ẽ", "Guaraní", "Guarani", "🇵🇾"),
        WorldLanguage("gu", "ગુજરાતી", "Guyaratí", "Gujarati", "🇮🇳"),
        WorldLanguage("ha", "Hausa", "Hausa", "Hausa", "🇳🇬"),
        WorldLanguage("haw", "ʻŌlelo Hawaiʻi", "Hawaiano", "Hawaiian", "🇺🇸"),
        WorldLanguage("he", "עברית", "Hebreo", "Hebrew", "🇮🇱", isRtl = true),
        WorldLanguage("hi", "हिन्दी", "Hindi", "Hindi", "🇮🇳"),
        WorldLanguage("hmn", "Hmoob", "Hmong", "Hmong", "🇱🇦"),
        WorldLanguage("hu", "Magyar", "Húngaro", "Hungarian", "🇭🇺"),
        WorldLanguage("is", "Íslenska", "Islandés", "Icelandic", "🇮🇸"),
        WorldLanguage("ig", "Igbo", "Igbo", "Igbo", "🇳🇬"),
        WorldLanguage("ilo", "Ilokano", "Ilocano", "Ilocano", "🇵🇭"),
        WorldLanguage("id", "Bahasa Indonesia", "Indonesio", "Indonesian", "🇮🇩"),
        WorldLanguage("ga", "Gaeilge", "Irlandés", "Irish", "🇮🇪"),
        WorldLanguage("jw", "Basa Jawa", "Javanés", "Javanese", "🇮🇩"),
        WorldLanguage("kn", "ಕನ್ನಡ", "Canarés", "Kannada", "🇮🇳"),
        WorldLanguage("kk", "Қазақ тілі", "Kazajo", "Kazakh", "🇰🇿"),
        WorldLanguage("km", "ភាសាខ្មែរ", "Jemer (Camboyano)", "Khmer", "🇰🇭"),
        WorldLanguage("rw", "Kinyarwanda", "Kinyarwanda", "Kinyarwanda", "🇷🇼"),
        WorldLanguage("gom", "कोंकणी", "Konkani", "Konkani", "🇮🇳"),
        WorldLanguage("kri", "Krio", "Krio", "Krio", "🇸🇱"),
        WorldLanguage("ku", "Kurdî (Kurmanji)", "Kurdo", "Kurdish (Kurmanji)", "🇹🇷"),
        WorldLanguage("ckb", "کوردیی ناوەندی", "Kurdo (Sorani)", "Kurdish (Sorani)", "🇮🇶", isRtl = true),
        WorldLanguage("ky", "Кыргызча", "Kirguís", "Kyrgyz", "🇰🇬"),
        WorldLanguage("lo", "ລາວ", "Lao", "Lao", "🇱🇦"),
        WorldLanguage("la", "Latina", "Latín", "Latin", "🇻🇦"),
        WorldLanguage("lv", "Latviešu", "Letón", "Latvian", "🇱🇻"),
        WorldLanguage("ln", "Lingála", "Lingala", "Lingala", "🇨🇩"),
        WorldLanguage("lt", "Lietuvių", "Lituano", "Lithuanian", "🇱🇹"),
        WorldLanguage("lg", "Luganda", "Luganda", "Luganda", "🇺🇬"),
        WorldLanguage("lb", "Lëtzebuergesch", "Luxemburgués", "Luxembourgish", "🇱🇺"),
        WorldLanguage("mk", "Македонски", "Macedonio", "Macedonian", "🇲🇰"),
        WorldLanguage("mai", "मैथिली", "Maithili", "Maithili", "🇮🇳"),
        WorldLanguage("mg", "Malagasy", "Malgache", "Malagasy", "🇲🇬"),
        WorldLanguage("ms", "Bahasa Melayu", "Malayo", "Malay", "🇲🇾"),
        WorldLanguage("ml", "മലയാളം", "Malayalam", "Malayalam", "🇮🇳"),
        WorldLanguage("mt", "Malti", "Maltés", "Maltese", "🇲🇹"),
        WorldLanguage("mi", "Te Reo Māori", "Maorí", "Maori", "🇳🇿"),
        WorldLanguage("mr", "मराठी", "Maratí", "Marathi", "🇮🇳"),
        WorldLanguage("mni-Mtei", "ꯃꯩꯇꯩꯂꯣꯟ", "Meiteilon (Manipuri)", "Meiteilon", "🇮🇳"),
        WorldLanguage("lus", "Mizo ṭawng", "Mizo", "Mizo", "🇮🇳"),
        WorldLanguage("mn", "Монгол", "Mongol", "Mongolian", "🇲🇳"),
        WorldLanguage("ne", "नेपाली", "Nepalí", "Nepali", "🇳🇵"),
        WorldLanguage("no", "Norsk", "Noruego", "Norwegian", "🇳🇴"),
        WorldLanguage("or", "ଓଡ଼ିଆ", "Odia (Oriya)", "Odia", "🇮🇳"),
        WorldLanguage("om", "Afaan Oromoo", "Oromo", "Oromo", "🇪🇹"),
        WorldLanguage("ps", "پښتو", "Pastún", "Pashto", "🇦🇫", isRtl = true),
        WorldLanguage("fa", "فارسی", "Persa (Farsi)", "Persian", "🇮🇷", isRtl = true),
        WorldLanguage("pl", "Polski", "Polaco", "Polish", "🇵🇱"),
        WorldLanguage("pa", "ਪੰਜਾਬੀ", "Panyabí", "Punjabi", "🇮🇳"),
        WorldLanguage("qu", "Runa Simi", "Quechua", "Quechua", "🇵🇪"),
        WorldLanguage("ro", "Română", "Rumano", "Romanian", "🇷🇴"),
        WorldLanguage("sm", "Gagana Samoa", "Samoano", "Samoan", "🇼🇸"),
        WorldLanguage("sa", "संस्कृतम्", "Sánscrito", "Sanskrit", "🇮🇳"),
        WorldLanguage("gd", "Gàidhlig", "Gaélico Escocés", "Scottish Gaelic", "🏴󠁧󠁢󠁳󠁣󠁴󠁿"),
        WorldLanguage("nso", "Sepedi", "Sepedi", "Sepedi", "🇿🇦"),
        WorldLanguage("sr", "Српски", "Serbio", "Serbian", "🇷🇸"),
        WorldLanguage("st", "Sesotho", "Sesoto", "Sesotho", "🇱🇸"),
        WorldLanguage("sn", "ChiShona", "Shona", "Shona", "🇿🇼"),
        WorldLanguage("sd", "سنڌي", "Sindhi", "Sindhi", "🇵🇰", isRtl = true),
        WorldLanguage("si", "සිංහල", "Cingalés", "Sinhala", "🇱🇰"),
        WorldLanguage("sk", "Slovenčina", "Eslovaco", "Slovak", "🇸🇰"),
        WorldLanguage("sl", "Slovenščina", "Esloveno", "Slovenian", "🇸🇮"),
        WorldLanguage("so", "Soomaali", "Somalí", "Somali", "🇸🇴"),
        WorldLanguage("su", "Basa Sunda", "Sundanés", "Sundanese", "🇮🇩"),
        WorldLanguage("sw", "Kiswahili", "Suajili", "Swahili", "🇰🇪"),
        WorldLanguage("sv", "Svenska", "Sueco", "Swedish", "🇸🇪"),
        WorldLanguage("tg", "Тоҷикӣ", "Tayiko", "Tajik", "🇹🇯"),
        WorldLanguage("ta", "தமிழ்", "Tamil", "Tamil", "🇮🇳"),
        WorldLanguage("tt", "Татарча", "Tártaro", "Tatar", "🇷🇺"),
        WorldLanguage("te", "తెలుగు", "Telugu", "Telugu", "🇮🇳"),
        WorldLanguage("th", "ไทย", "Tailandés", "Thai", "🇹🇭"),
        WorldLanguage("ti", "ትግርኛ", "Tigriña", "Tigrinya", "🇪🇷"),
        WorldLanguage("ts", "Xitsonga", "Tsonga", "Tsonga", "🇿🇦"),
        WorldLanguage("tr", "Türkçe", "Turco", "Turkish", "🇹🇷"),
        WorldLanguage("tk", "Türkmençe", "Turcomano", "Turkmen", "🇹🇲"),
        WorldLanguage("ak", "Twi", "Twi (Akan)", "Twi", "🇬🇭"),
        WorldLanguage("uk", "Українська", "Ucraniano", "Ukrainian", "🇺🇦"),
        WorldLanguage("ur", "اردو", "Urdu", "Urdu", "🇵🇰", isRtl = true),
        WorldLanguage("ug", "ئۇيغۇرچە", "Uigur", "Uyghur", "🇨🇳", isRtl = true),
        WorldLanguage("uz", "Oʻzbekcha", "Uzbeko", "Uzbek", "🇺🇿"),
        WorldLanguage("vi", "Tiếng Việt", "Vietnamita", "Vietnamese", "🇻🇳"),
        WorldLanguage("cy", "Cymraeg", "Galés", "Welsh", "🏴󠁧󠁢󠁷󠁬󠁳󠁿"),
        WorldLanguage("xh", "isiXhosa", "Xhosa", "Xhosa", "🇿🇦"),
        WorldLanguage("yi", "ייִדיש", "Yidis", "Yiddish", "🌐", isRtl = true),
        WorldLanguage("yo", "Yorùbá", "Yoruba", "Yoruba", "🇳🇬"),
        WorldLanguage("zu", "isiZulu", "Zulú", "Zulu", "🇿🇦")
    )

    val featuredLanguages: List<WorldLanguage> = allLanguages.filter { it.isFeatured }

    fun findByCode(code: String): WorldLanguage {
        return allLanguages.find { it.code.equals(code, ignoreCase = true) }
            ?: allLanguages.first()
    }

    private fun normalize(text: String): String {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase()
    }

    fun search(query: String): List<WorldLanguage> {
        val q = normalize(query.trim())
        if (q.isBlank()) return allLanguages
        return allLanguages.filter { lang ->
            normalize(lang.nativeName).contains(q) ||
                normalize(lang.spanishName).contains(q) ||
                normalize(lang.englishName).contains(q) ||
                normalize(lang.code).contains(q)
        }
    }
}
