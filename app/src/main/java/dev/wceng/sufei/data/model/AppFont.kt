package dev.wceng.sufei.data.model

/**
 * 应用字体选项。
 * id 会持久化到 DataStore，勿随意修改已有 id。
 */
enum class AppFont(val id: String) {
    NOTO_SERIF_SC("noto_serif_sc"),
    SYSTEM_DEFAULT("system_default"),
    SYSTEM_SERIF("system_serif");

    companion object {
        fun fromId(id: String?): AppFont {
            // 兼容旧版本默认值（空字符串与 "Serif"），当时界面实际一直使用思源宋体
            if (id.isNullOrBlank() || id == "Serif") return NOTO_SERIF_SC
            return entries.firstOrNull { it.id == id } ?: NOTO_SERIF_SC
        }
    }
}
