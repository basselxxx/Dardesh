package com.example.data.model

data class WorldCity(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val activeBaseline: Int,
)

data class WorldCountry(
    val code: String,
    val nameEn: String,
    val nameAr: String,
    val flag: String,
    val onlineBaseline: Int,
    val cities: List<WorldCity>,
) {
    fun displayName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
    fun roomIdForMain(): String = "country_${code.lowercase()}_main"
}

data class WorldRegion(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val emoji: String,
    val countries: List<WorldCountry>,
) {
    fun displayName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

object WorldDirectory {
    val regions: List<WorldRegion> = listOf(
        WorldRegion(
            id = "arab_world",
            nameEn = "Arab World",
            nameAr = "الوطن العربي",
            emoji = "🌍",
            countries = listOf(
                WorldCountry("sa", "Saudi Arabia", "السعودية", "🇸🇦", 847, listOf(
                    WorldCity("sa_riyadh", "Riyadh", "الرياض", 240),
                    WorldCity("sa_jeddah", "Jeddah", "جدة", 195),
                    WorldCity("sa_dammam", "Dammam", "الدمام", 112),
                    WorldCity("sa_makkah", "Mecca", "مكة المكرمة", 96),
                )),
                WorldCountry("eg", "Egypt", "مصر", "🇪🇬", 1203, listOf(
                    WorldCity("eg_cairo", "Cairo", "القاهرة", 420),
                    WorldCity("eg_alex", "Alexandria", "الإسكندرية", 215),
                    WorldCity("eg_giza", "Giza", "الجيزة", 148),
                    WorldCity("eg_sharm", "Sharm El-Sheikh", "شرم الشيخ", 64),
                )),
                WorldCountry("ae", "UAE", "الإمارات", "🇦🇪", 654, listOf(
                    WorldCity("ae_dubai", "Dubai", "دبي", 310),
                    WorldCity("ae_abudhabi", "Abu Dhabi", "أبوظبي", 180),
                    WorldCity("ae_sharjah", "Sharjah", "الشارقة", 95),
                )),
                WorldCountry("jo", "Jordan", "الأردن", "🇯🇴", 345, listOf(
                    WorldCity("jo_amman", "Amman", "عمّان", 190),
                    WorldCity("jo_irbid", "Irbid", "إربد", 72),
                    WorldCity("jo_aqaba", "Aqaba", "العقبة", 48),
                )),
                WorldCountry("lb", "Lebanon", "لبنان", "🇱🇧", 489, listOf(
                    WorldCity("lb_beirut", "Beirut", "بيروت", 250),
                    WorldCity("lb_tripoli", "Tripoli", "طرابلس", 94),
                )),
                WorldCountry("ma", "Morocco", "المغرب", "🇲🇦", 634, listOf(
                    WorldCity("ma_casa", "Casablanca", "الدار البيضاء", 210),
                    WorldCity("ma_rabat", "Rabat", "الرباط", 140),
                    WorldCity("ma_marrakech", "Marrakech", "مراكش", 118),
                )),
                WorldCountry("kw", "Kuwait", "الكويت", "🇰🇼", 421, listOf(
                    WorldCity("kw_city", "Kuwait City", "الكويت العاصمة", 210),
                    WorldCity("kw_salmiya", "Salmiya", "السالمية", 115),
                )),
                WorldCountry("qa", "Qatar", "قطر", "🇶🇦", 312, listOf(
                    WorldCity("qa_doha", "Doha", "الدوحة", 240),
                )),
                WorldCountry("iq", "Iraq", "العراق", "🇮🇶", 612, listOf(
                    WorldCity("iq_baghdad", "Baghdad", "بغداد", 280),
                    WorldCity("iq_erbil", "Erbil", "أربيل", 130),
                )),
                WorldCountry("tn", "Tunisia", "تونس", "🇹🇳", 423, listOf(
                    WorldCity("tn_tunis", "Tunis", "تونس العاصمة", 215),
                    WorldCity("tn_sfax", "Sfax", "صفاقس", 88),
                )),
            ),
        ),
        WorldRegion(
            id = "europe",
            nameEn = "Europe",
            nameAr = "أوروبا",
            emoji = "🇪🇺",
            countries = listOf(
                WorldCountry("gb", "United Kingdom", "المملكة المتحدة", "🇬🇧", 892, listOf(
                    WorldCity("gb_london", "London", "لندن", 430),
                    WorldCity("gb_manchester", "Manchester", "مانشستر", 185),
                )),
                WorldCountry("fr", "France", "فرنسا", "🇫🇷", 756, listOf(
                    WorldCity("fr_paris", "Paris", "باريس", 390),
                    WorldCity("fr_lyon", "Lyon", "ليون", 140),
                )),
                WorldCountry("de", "Germany", "ألمانيا", "🇩🇪", 834, listOf(
                    WorldCity("de_berlin", "Berlin", "برلين", 320),
                    WorldCity("de_munich", "Munich", "ميونخ", 190),
                )),
                WorldCountry("tr", "Turkey", "تركيا", "🇹🇷", 876, listOf(
                    WorldCity("tr_istanbul", "Istanbul", "إسطنبول", 490),
                    WorldCity("tr_ankara", "Ankara", "أنقرة", 170),
                )),
                WorldCountry("es", "Spain", "إسبانيا", "🇪🇸", 543, listOf(
                    WorldCity("es_madrid", "Madrid", "مدريد", 230),
                    WorldCity("es_barcelona", "Barcelona", "برشلونة", 205),
                )),
            ),
        ),
        WorldRegion(
            id = "north_america",
            nameEn = "North America",
            nameAr = "أمريكا الشمالية",
            emoji = "🌎",
            countries = listOf(
                WorldCountry("us", "United States", "الولايات المتحدة", "🇺🇸", 2345, listOf(
                    WorldCity("us_nyc", "New York", "نيويورك", 640),
                    WorldCity("us_la", "Los Angeles", "لوس أنجلوس", 480),
                    WorldCity("us_chicago", "Chicago", "شيكاغو", 290),
                )),
                WorldCountry("ca", "Canada", "كندا", "🇨🇦", 876, listOf(
                    WorldCity("ca_toronto", "Toronto", "تورنتو", 340),
                    WorldCity("ca_montreal", "Montreal", "مونتريال", 220),
                )),
            ),
        ),
        WorldRegion(
            id = "asia",
            nameEn = "Asia",
            nameAr = "آسيا",
            emoji = "🌏",
            countries = listOf(
                WorldCountry("jp", "Japan", "اليابان", "🇯🇵", 1234, listOf(
                    WorldCity("jp_tokyo", "Tokyo", "طوكيو", 610),
                    WorldCity("jp_osaka", "Osaka", "أوساكا", 240),
                )),
                WorldCountry("in", "India", "الهند", "🇮🇳", 3456, listOf(
                    WorldCity("in_mumbai", "Mumbai", "مومباي", 780),
                    WorldCity("in_delhi", "Delhi", "دلهي", 690),
                )),
                WorldCountry("my", "Malaysia", "ماليزيا", "🇲🇾", 456, listOf(
                    WorldCity("my_kl", "Kuala Lumpur", "كوالالمبور", 240),
                )),
            ),
        ),
    )

    val allCountries: List<WorldCountry> = regions.flatMap { it.countries }
    val popularCountries: List<WorldCountry> = allCountries.sortedByDescending { it.onlineBaseline }.take(8)
}
