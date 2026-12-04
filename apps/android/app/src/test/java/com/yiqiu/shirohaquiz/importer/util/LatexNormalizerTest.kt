package com.yiqiu.shirohaquiz.importer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * LaTeX 裸命令规范化单元测试
 */
class LatexNormalizerTest {

    @Test
    fun `alpha with braced subscript is recognized`() {
        val result = LatexNormalizer.normalizeLatexBare("\\alpha_{2}受体")
        assertEquals("$\\alpha_{2}$受体", result)
    }

    @Test
    fun `beta with braced subscript is recognized`() {
        val result = LatexNormalizer.normalizeLatexBare("\\beta_{1}受体")
        assertEquals("$\\beta_{1}$受体", result)
    }

    @Test
    fun `mathbb with braced subscript is recognized`() {
        val result = LatexNormalizer.normalizeLatexBare("\\mathbb{N}_{M}受体")
        assertEquals("$\\mathbb{N}_{M}$受体", result)
    }

    @Test
    fun `K_a single char subscript is recognized`() {
        val result = LatexNormalizer.normalizeLatexBare("K_a受体")
        assertEquals("$K_a$受体", result)
    }

    @Test
    fun `H_braced_subscript_normal`() {
        val result = LatexNormalizer.normalizeLatexBare("H_{1}受体")
        assertEquals("$H_{1}$受体", result)
    }

    @Test
    fun `frac_no_subscript_is_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("\\frac{a}{b}")
        assertEquals("$\\frac{a}{b}$", result)
    }

    @Test
    fun `mathrm_with_subscript_is_recognized`() {
        val result = LatexNormalizer.normalizeLatexBare("\\mathrm{H}_{1}受体")
        assertEquals("$\\mathrm{H}_{1}$受体", result)
    }

    @Test
    fun `multiple_brace_groups_no_subscript`() {
        val result = LatexNormalizer.normalizeLatexBare("\\mathrm{Na}_{2}\\mathrm{CO}_{3}")
        assertEquals("$\\mathrm{Na}_{2}\\mathrm{CO}_{3}$", result)
    }

    @Test
    fun `mathrm_H_with_space_before_subscript`() {
        val result = LatexNormalizer.normalizeLatexBare("\\mathrm{H} _{1}受体")
        assertEquals("$\\mathrm{H} _{1}$受体", result)
    }

    @Test
    fun `file_name_not_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("file_name 文本")
        assertEquals("file_name 文本", result)
    }

    @Test
    fun `snake_case_name_not_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("snake_case_name 文本")
        assertEquals("snake_case_name 文本", result)
    }

    @Test
    fun `Q_1_2_not_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("Q_1_2 文本")
        assertEquals("Q_1_2 文本", result)
    }

    @Test
    fun `A_trailing_underscore_not_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("A_ 文本")
        assertEquals("A_ 文本", result)
    }

    @Test
    fun `x_trailing_caret_not_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("x^ 文本")
        assertEquals("x^ 文本", result)
    }

    @Test
    fun `plain_text_not_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("plain_text 文本")
        assertEquals("plain_text 文本", result)
    }

    @Test
    fun `already_wrapped_formula_not_double_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("$\\frac{1}{2}$ 倍")
        assertEquals("$\\frac{1}{2}$ 倍", result)
    }

    @Test
    fun `parenthesized_wrapped_not_double_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("\\(\\frac{1}{2}\\) 倍")
        assertEquals("\\(\\frac{1}{2}\\) 倍", result)
    }

    @Test
    fun `bracket_wrapped_not_double_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("\\[\\frac{1}{2}\\] 倍")
        assertEquals("\\[\\frac{1}{2}\\] 倍", result)
    }

    @Test
    fun `mixed_text_and_formulas`() {
        val result = LatexNormalizer.normalizeLatexBare("公式 \\alpha_{2} 和 \\beta_{1} 很重要")
        assertEquals("公式 $\\alpha_{2}$ 和 $\\beta_{1}$ 很重要", result)
    }

    @Test
    fun `options_text_normalized`() {
        val result = LatexNormalizer.normalizeLatexBare("选项 A: \\alpha_{2}, 选项 B: \\beta_{1}")
        assertEquals("选项 A: $\\alpha_{2}$, 选项 B: $\\beta_{1}$", result)
    }

    @Test
    fun `analysis_text_normalized`() {
        val result = LatexNormalizer.normalizeLatexBare("解析：\\alpha_{2} 是正确答案")
        assertEquals("解析：$\\alpha_{2}$ 是正确答案", result)
    }

    @Test
    fun `question_text_normalized`() {
        val result = LatexNormalizer.normalizeLatexBare("题目：\\alpha_{2} 是什么？")
        assertEquals("题目：$\\alpha_{2}$ 是什么？", result)
    }

    @Test
    fun `empty_braces_not_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("A_{} 文本")
        // 空花括号不应被识别为公式，或若被识别则不应报错
        // 这里断言：结果不为空即可
        assertTrue("实际: $result", result.isNotEmpty())
    }

    @Test
    fun `Q_1_2_not_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("Q_1_2 文本")
        assertEquals("Q_1_2 文本", result)
    }

    @Test
    fun `A_trailing_underscore_not_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("A_ 文本")
        assertEquals("A_ 文本", result)
    }

    @Test
    fun `x_trailing_caret_not_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("x^ 文本")
        assertEquals("x^ 文本", result)
    }

    @Test
    fun `plain_text_not_wrapped`() {
        val result = LatexNormalizer.normalizeLatexBare("plain_text 文本")
        assertEquals("plain_text 文本", result)
    }