package com.example.vibefinance.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownTextTest {

    @Test
    fun parsesHeadingsBulletsNumberedQuotesCodeBlocksAndDividers() {
        val md = """
            ## 更新日誌（v1.6.32 / 245）

            ### 檢查更新與版本診斷
            - 修正 `User-Agent` 標頭問題
              - 補上子項目說明
            1. 開啟 **設定 → 關於**
            2. 點擊 *檢查更新*

            > 免責聲明：行情僅供參考。

            ---

            ```kotlin
            val version = "1.6.32"
            ```
        """.trimIndent()

        val blocks = parseMarkdownBlocks(md)
        assertEquals(
            listOf(
                MarkdownBlock.Heading(2, "更新日誌（v1.6.32 / 245）"),
                MarkdownBlock.Heading(3, "檢查更新與版本診斷"),
                MarkdownBlock.BulletItem(0, "修正 `User-Agent` 標頭問題"),
                MarkdownBlock.BulletItem(1, "補上子項目說明"),
                MarkdownBlock.NumberedItem(0, "1", "開啟 **設定 → 關於**"),
                MarkdownBlock.NumberedItem(0, "2", "點擊 *檢查更新*"),
                MarkdownBlock.Quote("免責聲明：行情僅供參考。"),
                MarkdownBlock.Divider,
                MarkdownBlock.CodeBlock("kotlin", "val version = \"1.6.32\""),
            ),
            blocks,
        )
    }

    @Test
    fun rendersInlineBoldItalicCodeStrikeAndLinksWithoutRawDelimiters() {
        val annotated = parseMarkdownInline(
            text = "支援 **粗體**、*斜體*、`GITHUB_DISTRIBUTION`、~~刪除線~~ 與 [GitHub](https://github.com/ricky688/Finance_App)",
            boldColor = Color.Black,
            codeColor = Color.Blue,
            codeBackground = Color.LightGray,
            linkColor = Color.Blue,
        )

        val plain = annotated.text
        assertFalse("Should not contain raw **", plain.contains("**"))
        assertFalse("Should not contain raw `", plain.contains("`"))
        assertFalse("Should not contain raw ~~", plain.contains("~~"))
        assertTrue("Should preserve underscore identifier", plain.contains("GITHUB_DISTRIBUTION"))
        assertTrue("Should keep link label", plain.contains("GitHub"))
        assertFalse("Should hide raw link url", plain.contains("https://github.com"))

        assertTrue(annotated.spanStyles.any { it.item.fontWeight == FontWeight.SemiBold })
        assertTrue(annotated.spanStyles.any { it.item.fontStyle == FontStyle.Italic })
        assertTrue(annotated.spanStyles.any { it.item.fontFamily == FontFamily.Monospace })
        assertTrue(annotated.spanStyles.any { it.item.textDecoration == TextDecoration.LineThrough })
        assertEquals(1, annotated.getLinkAnnotations(0, annotated.length).size)
    }
}
