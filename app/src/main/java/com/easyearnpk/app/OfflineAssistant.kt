package com.easyearnpk.app

/**
 * A lightweight offline helper: no API key, network request, paid service or AI quota.
 * This is intent-based assistance, not a generative language model.
 */
object OfflineAssistant {
    fun answer(input: String): String {
        val q = input.trim().lowercase()
        return when {
            q.isBlank() -> "اپنا سوال لکھیں، میں آپ کے کام اور روزانہ کی منصوبہ بندی میں مدد کروں گا۔"
            listOf("task", "کام", "todo").any { q.contains(it) } ->
                "اپنے کام کو چھوٹے مراحل میں تقسیم کریں، پہلے ضروری کام مکمل کریں اور ہر کام کے لیے وقت مقرر کریں۔"
            listOf("study", "school", "college", "پڑھائی", "اسکول", "کالج").any { q.contains(it) } ->
                "پڑھائی کے لیے 25 منٹ توجہ سے پڑھیں، پھر مختصر وقفہ لیں۔ آج کے مضامین اور ہوم ورک Tasks میں درج کریں۔"
            listOf("birthday", "سالگرہ").any { q.contains(it) } ->
                "سالگرہ کو Calendar میں Birthday کے طور پر محفوظ کریں تاکہ مقررہ دن یاددہانی مل سکے۔"
            listOf("plan", "schedule", "منصوبہ").any { q.contains(it) } ->
                "آج کے تین اہم کام منتخب کریں، ان کے لیے وقت مقرر کریں اور باقی کام بعد میں رکھیں۔"
            else -> "میں آف لائن بنیادی مدد فراہم کر سکتا ہوں۔ Tasks، پڑھائی، سالگرہ اور روزانہ کے شیڈول کے بارے میں سوال کریں۔"
        }
    }
}
