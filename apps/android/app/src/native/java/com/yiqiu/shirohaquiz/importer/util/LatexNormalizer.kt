package com.yiqiu.shirohaquiz.importer.util

import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * LaTeX 裸命令规范化工具：将未用 $...$ 包裹的 LaTeX 命令及其下标/上标整体包裹为 $...$。
 *
 * 处理规则：
 * 1. LaTeX 命令（以 \ 开头的字母序列）+ 紧跟的 {_^}... 作为整体包裹
 * 2. 单独的裸下标/上标（如 K_a、H_{1}）同样包裹
 * 3. 已经被 $...$、\(...\)、\[...\] 包裹的不重复处理
 * 4. 普通文本中的下划线（file_name、snake_case、A_、x^）不动
 *
 * 示例：
 * - \alpha_{2}受体 -> $\alpha_{2}$受体
 * - \mathbb{N}_{M} -> $\mathbb{N}_{M}$
 * - K_a -> $K_a$
 * - H_{1} -> $H_{1}$
 * - file_name -> file_name（不变）
 */
object LatexNormalizer {

    // 正则模式字符串常量（内部使用，添加 _STR 后缀避免与 companion object 冲突）
    private const val BARE_LATEX_MULTI_PATTERN_STR = """(?x)\\[A-Za-z]+(?:
        (?:\s*\{[^{}]*\})+(?:\s*[_^](?:\{[^{}]*\}|[A-Za-z0-9](?![A-Za-z0-9_])))*
      |
        (?:\s*\{[^{}]*\})*\s*[_^](?:\{[^{}]*\}|[A-Za-z0-9](?![A-Za-z0-9_]))+
    )"""
    private const val BARE_LATEX_CMD_ONLY_PATTERN_STR = """\\[A-Za-z]+(?:\s*\{[^{}]*\})*(?![_^])"""
    private const val BARE_SUBSCRIPT_PATTERN_STR = """[A-Za-z0-9]+(?:\s*[_^](?:\{[^}]*\}|[A-Za-z0-9](?![A-Za-z0-9_])))+"""
    private const val WRAPPED_CONTENT_PATTERN_STR = """\$[^$]*\$|\\\([^)]*\\\)|\\\[[^\]]*\\\]"""

    // 编译后的 Pattern 对象（内部使用，添加 _OBJ 后缀避免与 companion object 同名常量冲突）
    private val BARE_LATEX_MULTI_PATTERN_OBJ = Pattern.compile(BARE_LATEX_MULTI_PATTERN_STR, Pattern.COMMENTS)
    private val BARE_LATEX_CMD_ONLY_PATTERN_OBJ = Pattern.compile(BARE_LATEX_CMD_ONLY_PATTERN_STR)
    private val BARE_SUBSCRIPT_PATTERN_OBJ = Pattern.compile(BARE_SUBSCRIPT_PATTERN_STR)
    private val WRAPPED_CONTENT_PATTERN_OBJ = Pattern.compile(WRAPPED_CONTENT_PATTERN_STR)

    // 暴露给单测的字符串常量
    companion object {
        const val BARE_LATEX_MULTI_PATTERN = """(?x)\\[A-Za-z]+(?:
            (?:\s*\{[^{}]*\})+(?:\s*[_^](?:\{[^{}]*\}|[A-Za-z0-9](?![A-Za-z0-9_])))*
          |
            (?:\s*\{[^{}]*\})*\s*[_^](?:\{[^{}]*\}|[A-Za-z0-9](?![A-Za-z0-9_]))+
        )"""
        const val BARE_LATEX_CMD_ONLY_PATTERN = """\\[A-Za-z]+(?:\s*\{[^{}]*\})*(?![_^])"""
        const val BARE_SUBSCRIPT_PATTERN = """[A-Za-z0-9]+(?:\s*[_^](?:\{[^}]*\}|[A-Za-z0-9](?![A-Za-z0-9_])))+"""
        const val WRAPPED_CONTENT_PATTERN = """\$[^$]*\$|\\\([^)]*\\\)|\\\[[^\]]*\\\]"""
    }

    /**
     * 规范化文本中的 LaTeX 裸命令，将未包裹的 LaTeX 命令及其下标/上标整体包裹为 $...$
     *
     * @param text 输入文本
     * @return 规范化后的文本
     */
    fun normalizeLatexBare(text: String): String {
        if (text.isBlank()) return text

        // 1. 先提取并保护已包裹的内容
        val protectedSpans = mutableListOf<IntRange>()
        val wrappedMatcher = WRAPPED_CONTENT_PATTERN.matcher(text)
        while (wrappedMatcher.find()) {
            protectedSpans.add(wrappedMatcher.range())
        }

        // 2. 处理 BARE_LATEX_MULTI (命令 + 可选大括号组 + 可选下标/上标)
        val multiPattern = Pattern.compile(BARE_LATEX_MULTI_PATTERN_STR, Pattern.COMMENTS)
        val multiMatcher = multiPattern.matcher(text)
            // 检查是否在受保护区域内
            var protected = false
            for (span in protectedSpans) {
                if (multiMatcher.start() >= span.first && multiMatcher.end() <= span.last) {
                    protected = true
                    break
                }
            }
            if (protected) continue

            // 添加中间的普通文本
            if (multiMatcher.start() > lastEnd) {
                sb.append(text.substring(lastEnd, multiMatcher.start()))
            }
            // 包裹匹配的内容
            sb.append('\$').append(text, multiMatcher.start(), multiMatcher.end()).append('\$')
            lastEnd = multiMatcher.end()
        }
        // 添加剩余文本
        if (lastEnd < text.length) {
            sb.append(text.substring(lastEnd))
        }

        // 处理 BARE_LATEX_CMD_ONLY (仅命令，无下标/上标)
        var result = sb.toString()
        val cmdOnlyMatcher = BARE_LATEX_CMD_ONLY_PATTERN.matcher(result)
        val sb2 = StringBuilder()
        var lastEnd2 = 0
        while (cmdOnlyMatcher.find()) {
            // 检查是否在受保护区域内（已包裹的内容）
            var protected = false
            for (span in protectedSpans) {
                if (cmdOnlyMatcher.start() >= span.first && cmdOnlyMatcher.end() <= span.last) {
                    protected = true
                    break
                }
            }
            // 也要检查是否在新增的 $...$ 内部
            if (!protected) {
                val newWrappedMatcher = WRAPPED_CONTENT_PATTERN.matcher(sb.toString())
                while (wrappedMatcher.find()) {
                    if (cmdOnlyMatcher.start() >= wrappedMatcher.start() && cmdOnlyMatcher.end() <= wrappedMatcher.end()) {
                        protected = true
                        break
                    }
                }
            }
            if (protected) continue

            if (cmdOnlyMatcher.start() > lastEnd2) {
                sb2.append(result.substring(lastEnd2, cmdOnlyMatcher.start()))
            }
            sb2.append('\$').append(result, cmdOnlyMatcher.start(), cmdOnlyMatcher.end()).append('\$')
            lastEnd2 = cmdOnlyMatcher.end()
        }
        if (lastEnd2 < result.length) {
            sb2.append(result.substring(lastEnd2))
        }

        // 3. 处理裸下标/上标 (BARE_SUBSCRIPT)
        var result2 = sb2.toString()
        val subMatcher = BARE_SUBSCRIPT_PATTERN.matcher(sb2.toString())
        val sb3 = StringBuilder()
        var lastEnd3 = 0
        while (subMatcher.find()) {
            // 检查是否在受保护区域内
            var protected = false
            for (span in protectedSpans) {
                if (subMatcher.start() >= span.first && subMatcher.end() <= span.last) {
                    protected = true
                    break
                }
            }
            // 也要检查是否在新增的 $...$ 内部
            if (!protected) {
                val newWrappedMatcher = WRAPPED_CONTENT_PATTERN.matcher(sb2.toString())
                while (wrappedMatcher.find()) {
                    if (subMatcher.start() >= wrappedMatcher.start() && subMatcher.end() <= wrappedMatcher.end()) {
                        protected = true
                        break
                    }
                }
            }
            if (protected) continue

            if (subMatcher.start() > lastEnd3) {
                sb3.append(result2.substring(lastEnd3, subMatcher.start()))
            }
            sb3.append('\$').append(result2, subMatcher.start(), subMatcher.end()).append('\$')
            lastEnd3 = subMatcher.end()
        }
        if (lastEnd3 < result2.length) {
            sb3.append(result2.substring(lastEnd3))
        }

        return sb3.toString()
    }

    companion object {
        // 暴露模式用于单测
        const val BARE_LATEX_MULTI_PATTERN = """\\[A-Za-z]+(?:\s*\{[^{}]*\})*(?:\s*[_^](?:\{[^{}]*\}|[A-Za-z0-9](?![A-Za-z0-9_])))*"""
        const val BARE_LATEX_CMD_ONLY_PATTERN = """\\[A-Za-z]+(?:\s*\{[^{}]*\})*(?![_^])"""
        const val BARE_SUBSCRIPT_PATTERN = """[A-Za-z0-9]+(?:\s*[_^](?:\{[^}]*\}|[A-Za-z0-9](?![A-Za-z0-9_])))+"""
        const val WRAPPED_CONTENT_PATTERN = """\$[^$]*\$|\\\([^)]*\\\)|\\\[[^\]]*\\\]"""
    }

    private const val CMD_ONLY_PATTERN = Pattern.compile("""\\[A-Za-z]+(?:\s*\{[^{}]*\})*(?![_^])""")
    private const val SUBSCRIPT_PATTERN = Pattern.compile("""[A-Za-z0-9]+(?:\s*[_^](?:\{[^}]*\}|[A-Za-z0-9](?![A-Za-z0-9_])))+""")