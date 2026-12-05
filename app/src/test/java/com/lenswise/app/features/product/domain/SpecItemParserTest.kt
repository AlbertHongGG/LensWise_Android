package com.lenswise.app.features.product.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpecItemParserTest {

    @Test
    fun parse_percentageWithColon_extractsLabelMaterialAndPercentage() {
        val parsed = SpecItemParser.parse("表地：100% 尼龍")
        assertEquals(
            ParsedSpecItem.PercentageSpec(label = "表地", material = "尼龍", percentage = 100),
            parsed
        )
    }

    @Test
    fun parse_percentageWithoutColon_extractsMaterialAndPercentage() {
        val parsed = SpecItemParser.parse("棉 65%")
        assertEquals(
            ParsedSpecItem.PercentageSpec(label = null, material = "棉", percentage = 65),
            parsed
        )
    }

    @Test
    fun parse_keyValue_extractsKeyAndValue() {
        val parsed = SpecItemParser.parse("款式：女裝立領防風外套")
        assertEquals(
            ParsedSpecItem.KeyValueSpec(key = "款式", value = "女裝立領防風外套"),
            parsed
        )
    }

    @Test
    fun parse_timeOrLongSentence_fallsBackToTextSpec() {
        val timeSpec = SpecItemParser.parse("10:30 前服用")
        assertEquals(ParsedSpecItem.TextSpec("10:30 前服用"), timeSpec)

        val plain = SpecItemParser.parse("小麥粉")
        assertEquals(ParsedSpecItem.TextSpec("小麥粉"), plain)
    }

    @Test
    fun parse_percentageWithColonMaterialBeforeNumber_extractsCorrectly() {
        val parsed = SpecItemParser.parse("裏地: 聚酯纖維 100%")
        val spec = parsed as ParsedSpecItem.PercentageSpec
        assertEquals("裏地", spec.label)
        assertEquals("聚酯纖維", spec.material)
        assertEquals(100, spec.percentage)
    }
}
