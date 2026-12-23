package com.example.data.model

enum class BackupSection(val ar: String, val en: String) {
    CLIPBOARD("النصوص المثبتة", "Pinned text"),
    PASSWORDS("كلمات المرور وأيقوناتها", "Passwords and icons"),
    DICTIONARY("القاموس والكلمات المتعلّمة", "Learned dictionary"),
    THEMES("الثيمات والمظهر", "Themes and appearance"),
    SETTINGS("الإعدادات ومزوّدو الخدمة", "Settings and providers"),
    NOTES("الملاحظات والمجلدات", "Notes and folders")
}
