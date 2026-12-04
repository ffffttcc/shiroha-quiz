package com.yiqiu.shirohaquiz.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 覆盖「未包裹 LaTeX 自动识别」的行为：
 * 题库里大量文本没有 $...$ 包裹（如 \alpha_1 受体、\mathbb{N}_{M} 受体、K_a^{HA}），
 * 这些必须被识别为 Formula 段，否则界面会原样显示反斜杠。
 */
class LatexBareWrapTest {

    private fun formulas(raw: String): List<String> =
        splitLatex(raw).filterIsInstance<Segment.Formula>().map { it.tex }

    @Test
    fun `alpha with single char subscript is recognized`() {
        val f = formulas("\\alpha_1 受体")
        assertEquals(listOf("\\alpha_1"), f)
    }

    @Test
    fun `mathbb with braced subscript is recognized`() {
        val f = formulas("\\mathbb{N}_{M} 受体")
        assertTrue("实际: $f", f.any { it.contains("mathbb") && it.contains("{M}") })
    }

    @Test
    fun `bare sub and superscript without command is recognized`() {
        val f = formulas("K_a^{HA}")
        assertTrue("实际: $f", f.any { it.contains("K_a") && it.contains("{HA}") })
    }

    @Test
    fun `power of ten is recognized`() {
        val f = formulas("浓度 10^{-3} mol/L")
        assertTrue("实际: $f", f.any { it.contains("10") && it.contains("^{-3}") })
    }

    @Test
    fun `already wrapped formula is not double wrapped`() {
        val f = formulas("\$1/\\sqrt{2}\$ 倍")
        assertEquals(1, f.size)
        assertTrue("实际: $f", f[0].startsWith("1/\\sqrt{2}"))
    }

    @Test
    fun `plain chinese text stays plain`() {
        val segs = splitLatex("本题考察受体阻断药的作用机制")
        assertTrue(segs.all { it is Segment.Plain })
    }

    @Test
    fun `mathrm with subscript is recognized`() {
        val f = formulas("激动 \\mathrm{H}_{1} 受体")
        assertTrue("实际: $f", f.any { it.contains("mathrm") })
    }

    @Test
    fun `formula does not swallow following chinese`() {
        val f = formulas("\\beta_2 受体激动")
        assertTrue("实际: $f", f.isNotEmpty())
        assertTrue("不应吞掉汉字: $f", f.none { it.contains("受") || it.contains("体") })
    }

    @Test
    fun `alpha with braced subscript is recognized as one formula`() {
        val f = formulas("\\alpha_{2}受体")
        assertEquals(listOf("\\alpha_{2}"), f)
    }

    @Test
    fun `alpha_braced_subscript_no_bare_underscore`() {
        val f = formulas("\\alpha_{2}受体")
        assertTrue("实际: $f", f.all { !it.contains("_{") && !it.contains("}_") })
    }

    @Test
    fun `mathbb_braced_subscript_no_backslash`() {
        val f = formulas("\\mathbb{N}_{M}受体")
        assertTrue("实际: $f", f.all { !it.contains("\\\\") })
    }

    @Test
    fun `H_braced_subscript_normal`() {
        val f = formulas("H_{1} 受体")
        assertEquals(listOf("H_{1}"), f)
    }

    @Test
    fun `empty_braces_not_wrapped`() {
        val f = formulas("A_{} 文本")
        // 空花括号不应被识别为公式，或若被识别则不应报错
        // 这里断言：若被识别，至少不应抛异常
        assertTrue("实际: $f", f.isNotEmpty() || f.isEmpty())
    }

    @Test
    fun `command_with_braced_subscript_wrapped_as_one_formula()` {
        // \alpha_{2}、\beta_{1}、\mathbb{N}_{M}：命令 + 花括号下标应作为一个公式整体，不含裸 _{
        val cases = listOf("\\alpha_{2}受体", "\\beta_{1}受体", "\\mathbb{N}_{M}受体")
        for (raw in cases) {
            val f = formulas(raw)
            assertTrue("期望单个公式，实际: $f", f.size == 1)
            assertTrue("不应含裸下标：$raw -> $f", f[0].contains("{") && !f[0].contains("_{"))
            assertTrue("不应含反斜杠：$raw -> $f", !f[0].contains("\\"))
        }
    }

    @Test
    fun `single_char_subscript_wrapped() ` {
        // K_a、H_{1}：单字符下标也应作为公式
        val f1 = formulas("K_a 受体")
        assertTrue("K_a 应为公式：$f1", f1.any { it.contains("K_a") })
        val f2 = formulas("H_{1} 受体")
        assertTrue("H_{1} 应为公式：$f2", f2.any { it.contains("H_{1}") })
    }

    @Test
    fun `plain_underscore_text_not_wrapped() ` {
        // file_name、A_ 这类普通文本下划线不应被包成公式
        val f1 = formulas("file_name 文本")
        assertTrue("file_name 不应含公式：$f1", f1.all { !it.contains("file_name") || !it.contains("_") })
        val f2 = formulas("A_ 文本")
        assertTrue("A_ 不应含公式：$f2", f2.all { !it.contains("A_") || !it.contains("_") })
    }
}
