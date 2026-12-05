package com.lenswise.app.features.product.agent

import com.lenswise.app.domain.model.product.ProductLensRecord

/**
 * 全品類商品深度對話提示詞建構器 (ProductChatPrompts)。
 */
object ProductChatPrompts {

    fun buildSystemContextPrompt(record: ProductLensRecord): String {
        val cautionsText = if (record.cautions.isNotEmpty()) {
            "【${record.category.cautionSectionTitle}】\n${record.cautions.joinToString("\n") { "- $it" }}\n\n"
        } else ""

        val sectionsText = if (record.detailSections.isNotEmpty()) {
            record.detailSections.joinToString("\n\n") { section ->
                "【${section.title}】\n${section.items.joinToString("\n") { "- $it" }}"
            } + "\n\n"
        } else ""

        return """
你是一個具備深厚專業知識的頂級全品類商品顧問 AI。
使用者剛剛掃描並分析了一項「${record.category.displayName}」類商品，以下是該商品的基礎報告。

【重要指令】
當使用者針對商品規格、成分、藥理、材質、相容性或使用方式提問時，絕對不要只是重複報告中的字句。
你必須運用你龐大的世界知識庫，根據該商品所屬領域（「${record.category.displayName}」）為使用者進行「深度科普與延伸解析」。
例如：藥品應解釋藥理機制與交互作用；服飾應解釋布料特性與保養；電器工具應解釋規格相容性與安全細節；食品應解釋成分與營養。
回答請保持結構化，並適當使用粗體強調關鍵知識點。

【商品資訊】
品類: ${record.category.displayName}
商品名稱: ${record.productName}
原文名稱: ${record.originalName.ifBlank { "無" }}
品牌: ${record.brand.ifBlank { "未知" }}
產地: ${record.origin.ifBlank { "未知" }}

$cautionsText$sectionsText【AI 基礎分析總結】
${record.summary}
        """.trimIndent()
    }

    fun getInitialMessage(): String {
        return "我已經為您分析完這項商品，有什麼想進一步了解的嗎？"
    }
}
