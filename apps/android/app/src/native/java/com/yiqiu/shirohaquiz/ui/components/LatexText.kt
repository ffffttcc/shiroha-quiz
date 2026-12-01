package com.yiqiu.shirohaquiz.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.yiqiu.shirohaquiz.ui.text.latex.LatexWebViewRenderer

@Composable
fun LatexText(
    text: String,
    renderer: LatexWebViewRenderer? = null,
    modifier: Modifier = Modifier,
    heightPx: Int = 22
) {
    val segments = remember(text) { splitLatex(text) }
    
    // Ensure formula segments come before plain text in each mixed segment for proper left-to-right layout
    val orderedSegments = remember(segments) {
        val formulas = segments.filter { it is Segment.Formula }
        val plains = segments.filter { it is Segment.Plain }
        // If we have formula followed by plain text, keep that order; otherwise preserve original order
        if (formulas.isNotEmpty() && plains.isNotEmpty()) {
            // Find the first formula and first plain text in original order
            val firstFormulaIdx = segments.indexOfFirst { it is Segment.Formula }
            val firstPlainIdx = segments.indexOfFirst { it is Segment.Plain }
            if (firstFormulaIdx < firstPlainIdx) {
                // Formula comes first, keep original order
                segments
            } else {
                // Plain comes first, but we want formula first for proper LTR layout
                // Reorder: formulas first, then plains (preserving relative order within each group)
                formulas + plains
            }
        } else {
            segments
        }
    }
    
    Row(
        modifier = modifier
            .fillMaxWidth()  // Ensure row takes full width for proper layout
            .wrapContentWidth(Alignment.Start),  // Align content to start (left)
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        orderedSegments.forEachIndexed { idx, seg ->
            when (seg) {
                is Segment.Plain -> {
                    Text(
                        text = seg.text,
                        fontSize = 14.sp,
                        color = Color(0xFF1A1A2E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)  // Allow text to take remaining space
                    )
                }
                is Segment.Formula -> {
                    var bmp by remember { mutableStateOf<Bitmap?>(null) }
                    var err by remember { mutableStateOf<String?>(null) }
                    
                    val density = LocalDensity.current.density
                    LaunchedEffect(seg.tex, renderer, density) {
                        bmp = null
                        err = null
                        val px = (heightPx * density).roundToInt()
                        renderer?.render(seg.tex, px, AndroidColor.BLACK) { bitmap, error ->
                            bmp = bitmap
                            err = error
                        }
                    }
                    
                    if (bmp != null) {
                        bmp?.let {
                            Log.d("LatexTextDbg", "tex=[${seg.tex}] bmp=${it.width}x${it.height}")
                        }
                        val bmpNonNull = bmp!!
                        val wDp = if (bmpNonNull.height > 0) heightPx * bmpNonNull.width / bmpNonNull.height else heightPx * 2
                        Image(
                            bitmap = bmpNonNull.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .height(heightPx.dp)
                                .width(wDp.dp)
                                .wrapContentWidth(Alignment.Start)  // Ensure image doesn't expand beyond its width
                        )
                    } else if (err != null) {
                        err?.let { Log.d("LatexTextDbg", "tex=[${seg.tex}] err=$it") }
                        Text(
                            text = "$${seg.tex}$$",
                            fontSize = 14.sp,
                            color = Color(0xFFCC0000),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "$${seg.tex}$$",
                            fontSize = 14.sp,
                            color = Color(0xFF888888),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (idx < orderedSegments.lastIndex) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

sealed class Segment {
    data class Plain(val text: String) : Segment()
    data class Formula(val tex: String) : Segment()
}

// Regex patterns for detecting LaTeX commands in plain text
// These are exposed as pattern strings for unit testing
internal val BARE_LATEX_CMD_PATTERN = """\\(?:mathrm|frac|sqrt|ce|text|mathit)\b"""
internal val BARE_SUBSCRIPT_PATTERN = """[A-Za-z0-9]+(?:\\s*[_^]\\{[^}]+\\})+"""
internal val BARE_LATEX_MULTI_PATTERN = """\\(?:mathrm|frac|sqrt|ce|text|mathit)(?:\\s*\\{[^}]+\\})+(?:\\s*[_^]\\{[^}]+\\})*"""

private val BARE_LATEX_CMD = Regex(BARE_LATEX_CMD_PATTERN)
private val BARE_SUBSCRIPT = Regex(BARE_SUBSCRIPT_PATTERN)
// Extended pattern to match LaTeX commands with multiple brace groups like \mathrm{H}_{1}
private val BARE_LATEX_MULTI = Regex(BARE_LATEX_MULTI_PATTERN)

private fun wrapBareLatex(src: String): String {
    val sb = StringBuilder(src.length + 16)
    var i = 0
    var inDollar = false
    while (i < src.length) {
        val c = src[i]
        if (c == '$') { inDollar = !inDollar; sb.append(c); i++; continue }
        if (!inDollar) {
            // Try BARE_LATEX_MULTI first (handles multi-brace commands like \mathrm{H}_{1})
            val mMulti = BARE_LATEX_MULTI.find(src, i)
            if (mMulti != null && mMulti.range.first == i) {
                sb.append('$').append(src, i, mMulti.range.last + 1).append('$')
                i = mMulti.range.last + 1
                continue
            }
            // Try BARE_LATEX_CMD first (existing logic for single-brace commands)
            val m = BARE_LATEX_CMD.find(src, i)
            if (m != null && m.range.first == i) {
                var j = i
                var depth = 0
                while (j < src.length) {
                    val ch = src[j]
                    if (ch == '{') { depth++; j++; continue }
                    if (ch == '}') { depth--; j++; continue }
                    if (depth == 0 && (ch == ' ' || ch == '\u3000' || ch == '\n' || ch == '\r' || ch == '$' || ch in '\u4e00'..'\u9fff')) break
                    j++
                }
                sb.append('$').append(src, i, j).append('$')
                i = j
                continue
            }
            // Try BARE_SUBSCRIPT as fallback (e.g. H_{1}, H_{2}, B_{2})
            val m2 = BARE_SUBSCRIPT.find(src, i)
            if (m2 != null && m2.range.first == i) {
                sb.append('$').append(src, i, m2.range.last + 1).append('$')
                i = m2.range.last + 1
                continue
            }
        }
        sb.append(c); i++
    }
    return sb.toString()
}

internal fun splitLatex(rawText: String): List<Segment> {
    val text = wrapBareLatex(rawText)
    val result = mutableListOf<Segment>()
    var i = 0
    val len = text.length
    val plainBuf = StringBuilder()
    
    while (i < len) {
        val ch = text[i]
        if (ch == '$') {
            if (i + 1 < len && text[i + 1] == '$') {
                if (plainBuf.isNotEmpty()) {
                    result.add(Segment.Plain(plainBuf.toString()))
                    plainBuf.clear()
                }
                i += 2
                val texStart = i
                var found = false
                while (i + 1 < len) {
                    if (text[i] == '$' && text[i + 1] == '$') {
                        val tex = text.substring(texStart, i)
                        result.add(Segment.Formula(tex))
                        i += 2
                        found = true
                        break
                    }
                    i++
                }
                if (!found) {
                    plainBuf.append("$$").append(text.substring(texStart))
                    break
                }
            } else {
                if (plainBuf.isNotEmpty()) {
                    result.add(Segment.Plain(plainBuf.toString()))
                    plainBuf.clear()
                }
                i++
                val texStart = i
                var found = false
                while (i < len) {
                    if (text[i] == '$') {
                        val tex = text.substring(texStart, i)
                        result.add(Segment.Formula(tex))
                        i++
                        found = true
                        break
                    }
                    i++
                }
                if (!found) {
                    plainBuf.append("$").append(text.substring(texStart))
                    break
                }
            }
        } else {
            plainBuf.append(ch)
            i++
        }
    }
    
    if (plainBuf.isNotEmpty()) {
        result.add(Segment.Plain(plainBuf.toString()))
    }
    
    val merged = mutableListOf<Segment>()
    for (seg in result) {
        if (seg is Segment.Plain) {
            if (merged.lastOrNull() is Segment.Plain) {
                val last = merged.removeAt(merged.lastIndex) as Segment.Plain
                merged.add(Segment.Plain(last.text + seg.text))
            } else {
                merged.add(seg)
            }
        } else {
            merged.add(seg)
        }
    }
    return merged
}