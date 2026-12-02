package com.example.localization

enum class AppLanguage(val code: String, val displayName: String, val shortLabel: String) {
    SWAHILI("sw", "Kiswahili", "SW"),
    ENGLISH("en", "English", "EN");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SWAHILI
        }
    }
}
