package com.lenswise.app.features.product.agent

import com.lenswise.app.domain.model.product.ProductCategory
import com.lenswise.app.domain.model.product.ProductDetailSection
import com.lenswise.app.domain.model.product.ProductLensRecord
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 契約驅動且具原子完整性守護的全品類商品分析串流解析器 (ProductLensPayloadParser)。
 */
object ProductLensPayloadParser {

    private fun resolveDataNode(json: JsonObject): JsonObject {
        val data = json["data"]
        return if (data is JsonObject) data else json
    }

    private fun parseStringList(element: JsonElement?): List<String> {
        if (element == null) return emptyList()
        val list = when (element) {
            is JsonArray -> element
            is JsonObject -> return emptyList()
            else -> return listOf(element.jsonPrimitive.contentOrNull?.trim().orEmpty()).filter { it.isNotEmpty() }
        }
        val result = mutableListOf<String>()
        for (item in list) {
            val str = item.jsonPrimitive.contentOrNull?.trim().orEmpty()
            if (str.isNotEmpty()) {
                result.add(str)
            }
        }
        return result
    }

    private fun parseDetailSections(element: JsonElement?): List<ProductDetailSection> {
        if (element !is JsonArray) return emptyList()
        val sections = mutableListOf<ProductDetailSection>()
        for (item in element) {
            val obj = item as? JsonObject ?: continue
            val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val items = parseStringList(obj["items"])
            // 原子完整性守護：僅放行標題非空且條目已產出的區塊
            if (title.isNotEmpty() && items.isNotEmpty()) {
                sections.add(ProductDetailSection(title = title, items = items))
            }
        }
        return sections
    }

    fun parseStreamingSnapshot(json: JsonObject): ProductLensRecord {
        return try {
            val dataNode = resolveDataNode(json)

            val category = ProductCategory.fromWireValue(
                dataNode["category"]?.jsonPrimitive?.contentOrNull
            )
            val productName = dataNode["productName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val originalName = dataNode["originalName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val brand = dataNode["brand"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val origin = dataNode["origin"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val summary = dataNode["summary"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

            val cautions = parseStringList(dataNode["cautions"])
            val detailSections = parseDetailSections(dataNode["detailSections"])
            val whenRecommended = parseStringList(dataNode["recommendedFor"])
            val whenNotRecommended = parseStringList(dataNode["notRecommendedFor"])

            ProductLensRecord(
                category = category,
                productName = productName,
                originalName = originalName,
                brand = brand,
                origin = origin,
                summary = summary,
                cautions = cautions,
                detailSections = detailSections,
                whenRecommended = whenRecommended,
                whenNotRecommended = whenNotRecommended
            )
        } catch (_: Exception) {
            ProductLensRecord.empty()
        }
    }
}
