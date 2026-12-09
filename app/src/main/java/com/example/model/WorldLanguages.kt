package com.example.model

import java.util.Locale

data class WorldLanguageOption(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val isPopular: Boolean = false
)

object WorldLanguages {

    private val popularOrder = listOf(
        "Spanish",
        "Japanese",
        "French",
        "German",
        "Korean",
        "Italian",
        "Portuguese",
        "Mandarin Chinese",
        "Hindi",
        "Arabic",
        "Russian",
        "Turkish",
        "Dutch",
        "Polish",
        "Swedish",
        "Indonesian",
        "Vietnamese",
        "Thai",
        "Greek",
        "Hebrew",
        "Bengali",
        "Urdu",
        "Tamil",
        "Swahili",
        "Ukrainian",
        "Persian",
        "Punjabi",
        "Marathi",
        "Telugu",
        "Cantonese"
    )

    private val supplementalVariants = listOf(
        WorldLanguageOption(code = "zh-CN", englishName = "Mandarin Chinese", nativeName = "普通话", isPopular = true),
        WorldLanguageOption(code = "yue", englishName = "Cantonese", nativeName = "廣東話", isPopular = true),
        WorldLanguageOption(code = "pt-BR", englishName = "Brazilian Portuguese", nativeName = "Português (Brasil)", isPopular = false),
        WorldLanguageOption(code = "es-419", englishName = "Latin American Spanish", nativeName = "Español (LatAm)", isPopular = false),
        WorldLanguageOption(code = "asl", englishName = "American Sign Language", nativeName = "ASL", isPopular = false),
        WorldLanguageOption(code = "fil", englishName = "Filipino", nativeName = "Filipino", isPopular = false)
    )

    val all: List<WorldLanguageOption> by lazy {
        val byName = linkedMapOf<String, WorldLanguageOption>()
        val popularRank = popularOrder.withIndex().associate { (index, name) -> name.lowercase(Locale.ROOT) to index }

        // Add all ISO 639-1 languages built into the Android runtime
        for (isoCode in Locale.getISOLanguages()) {
            val locale = Locale.Builder().setLanguage(isoCode).build()
            val rawEnglish = locale.getDisplayLanguage(Locale.ENGLISH).trim()
            if (rawEnglish.length < 2 || rawEnglish.equals(isoCode, ignoreCase = true)) continue

            val cleanEnglish = rawEnglish.take(40)
            val rawNative = locale.getDisplayLanguage(locale).trim()
            val nativeName = if (rawNative.isNotEmpty() && !rawNative.equals(cleanEnglish, ignoreCase = true)) {
                rawNative.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
                }
            } else {
                ""
            }

            val key = cleanEnglish.lowercase(Locale.ROOT)
            if (!byName.containsKey(key)) {
                byName[key] = WorldLanguageOption(
                    code = isoCode.uppercase(Locale.ROOT),
                    englishName = cleanEnglish,
                    nativeName = nativeName,
                    isPopular = popularRank.containsKey(key)
                )
            }
        }

        // Add widely learned spoken/regional varieties
        for (extra in supplementalVariants) {
            val key = extra.englishName.lowercase(Locale.ROOT)
            if (!byName.containsKey(key)) {
                byName[key] = extra.copy(
                    code = extra.code.uppercase(Locale.ROOT),
                    englishName = extra.englishName.take(40)
                )
            }
        }

        byName.values.sortedWith(
            compareBy<WorldLanguageOption>(
                { !(popularRank.containsKey(it.englishName.lowercase(Locale.ROOT))) },
                { popularRank[it.englishName.lowercase(Locale.ROOT)] ?: Int.MAX_VALUE },
                { it.englishName.lowercase(Locale.ROOT) }
            )
        )
    }

    fun search(query: String): List<WorldLanguageOption> {
        val clean = query.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return all
        return all.filter { option ->
            option.englishName.lowercase(Locale.ROOT).contains(clean) ||
                option.nativeName.lowercase(Locale.ROOT).contains(clean) ||
                option.code.lowercase(Locale.ROOT).contains(clean)
        }
    }
}
