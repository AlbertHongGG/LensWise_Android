package com.lenswise.app.features.product.agent

import com.lenswise.app.domain.model.product.ProductCategory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductLensPayloadParserTest {

    @Test
    fun parseStreamingSnapshot_medicineProduct_parsesCategoryCautionsAndSections() {
        val rawJson = """
        {
          "status": "success",
          "message": null,
          "data": {
            "category": "MEDICINE",
            "productName": "大正百保能黃金A微粒",
            "originalName": "パブロンゴールドA微粒",
            "brand": "大正製藥",
            "origin": "日本",
            "summary": "日本家庭常備綜合感冒藥，針對發燒、流鼻水、咳嗽與喉嚨痛。",
            "cautions": ["未滿12歲禁止服用", "含二氫可待因，服藥後請勿駕駛"],
            "detailSections": [
              {
                "title": "有效成分",
                "items": ["乙醯胺酚 300mg", "癒創木酚甘油醚 60mg"]
              },
              {
                "title": "用法與用量",
                "items": ["15歲以上每次1包，每日3次，飯後30分鐘內服用"]
              }
            ],
            "recommendedFor": ["成人初期感冒症狀緩解"],
            "notRecommendedFor": ["孕婦及哺乳期婦女", "需操作機械或開車者"]
          }
        }
        """.trimIndent()

        val jsonObject = Json.parseToJsonElement(rawJson).jsonObject
        val parsed = ProductLensPayloadParser.parseStreamingSnapshot(jsonObject)

        assertEquals(ProductCategory.MEDICINE, parsed.category)
        assertEquals("大正百保能黃金A微粒", parsed.productName)
        assertEquals("大正製藥", parsed.brand)
        assertEquals(2, parsed.cautions.size)
        assertEquals(2, parsed.detailSections.size)
        assertEquals("有效成分", parsed.detailSections[0].title)
        assertEquals(2, parsed.detailSections[0].items.size)
        assertEquals("用法與用量", parsed.detailSections[1].title)
        assertEquals(1, parsed.whenRecommended.size)
        assertEquals(2, parsed.whenNotRecommended.size)
    }

    @Test
    fun parseStreamingSnapshot_apparelAndElectronics_parsesCategoryProperly() {
        val apparelJson = """
        {
          "category": "APPAREL",
          "productName": "輕量防潑水連帽外套",
          "originalName": "Blocktech Parka",
          "brand": "UNIQLO",
          "origin": "越南",
          "summary": "具備防風防潑水機能的日常輕便外套。",
          "cautions": ["不可烘乾", "不可使用衣物柔軟精"],
          "detailSections": [
            { "title": "材質組成", "items": ["100% 聚酯纖維"] },
            { "title": "洗滌與保養", "items": ["冷水手洗", "陰涼處懸掛晾乾"] }
          ]
        }
        """.trimIndent()

        val parsed = ProductLensPayloadParser.parseStreamingSnapshot(Json.parseToJsonElement(apparelJson).jsonObject)
        assertEquals(ProductCategory.APPAREL, parsed.category)
        assertEquals("材質與洗滌保養", parsed.category.detailSheetTitle)
        assertEquals(2, parsed.detailSections.size)
    }

    @Test
    fun parseStreamingSnapshot_unknownCategoryAndIncompleteSections_safelyFallsBackAndFilters() {
        val streamingJson = """
        {
          "data": {
            "category": "UNKNOWN_TYPE",
            "productName": "電動起子機",
            "brand": "Makita",
            "detailSections": [
              { "title": "核心規格", "items": ["18V 無刷馬達", "最大扭力 180Nm"] },
              { "title": "適用範圍", "items": [] },
              { "title": "", "items": ["缺標題項目"] }
            ]
          }
        }
        """.trimIndent()

        val parsed = ProductLensPayloadParser.parseStreamingSnapshot(Json.parseToJsonElement(streamingJson).jsonObject)
        assertEquals(ProductCategory.GENERAL, parsed.category)
        assertEquals(1, parsed.detailSections.size)
        assertEquals("核心規格", parsed.detailSections[0].title)
        assertTrue(parsed.cautions.isEmpty())
    }

    @Test
    fun parseStreamingSnapshot_duplicateItemsBetweenCautionsAndSections_deduplicatesSectionItems() {
        val rawJson = """
        {
          "category": "APPAREL",
          "productName": "防風外套",
          "cautions": ["不可烘乾", "不可漂白"],
          "detailSections": [
            {
              "title": "洗滌與保養",
              "items": ["不可烘乾", "40°C 以下溫和手洗"]
            },
            {
              "title": "額外禁忌",
              "items": ["不可漂白"]
            }
          ]
        }
        """.trimIndent()

        val parsed = ProductLensPayloadParser.parseStreamingSnapshot(Json.parseToJsonElement(rawJson).jsonObject)
        assertEquals(1, parsed.detailSections.size)
        assertEquals("洗滌與保養", parsed.detailSections[0].title)
        assertEquals(listOf("40°C 以下溫和手洗"), parsed.detailSections[0].items)
    }
}
