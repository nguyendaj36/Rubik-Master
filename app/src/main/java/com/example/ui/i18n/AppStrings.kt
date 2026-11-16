package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val nativeLabel: String, val shortBadge: String) {
    VI("vi", "Tiếng Việt", "VI"),
    EN("en", "English", "EN");

    companion object {
        fun fromCode(code: String): AppLanguage = if (code == "en") EN else VI
    }
}

@Immutable
data class AppStrings(val lang: AppLanguage) {
    val isEn: Boolean get() = lang == AppLanguage.EN

    fun t(vi: String, en: String): String = if (isEn) en else vi

    // Common & Navigation
    val appName: String get() = "Rubik Master"
    val back: String get() = t("Quay lại", "Back")
    val save: String get() = t("Lưu", "Save")
    val cancel: String get() = t("Hủy", "Cancel")
    val delete: String get() = t("Xóa", "Delete")
    val rename: String get() = t("Đổi tên", "Rename")
    val settings: String get() = t("Cài đặt", "Settings")

    val navHome: String get() = t("Trang chủ", "Home")
    val navSolve: String get() = t("Giải Rubik", "Solve")
    val navChallenge: String get() = t("Thử thách", "Challenge")
    val navTimer: String get() = t("Đồng hồ", "Timer")
    val navAcademy: String get() = t("Học viện", "Academy")

    companion object {
        fun forLanguage(code: String): AppStrings = AppStrings(AppLanguage.fromCode(code))
    }
}

val LocalAppStrings = staticCompositionLocalOf { AppStrings(AppLanguage.VI) }
