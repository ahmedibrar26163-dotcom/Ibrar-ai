package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberGray
import com.example.ui.theme.NeonGreen

/**
 * Parses and displays message text with simple markdown parsing:
 * - Code blocks: ```code``` (with language header and copy button)
 * - Bold text: **text**
 * - Inline code: `code`
 * - Bullet lists: Lines starting with "- " or "* "
 */
@Composable
fun MessageBody(
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val blocks = parseMarkdownBlocks(text)
    
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is Block.Code -> CodeBlockView(code = block.content, language = block.language)
                is Block.Text -> RegularTextBlock(annotatedText = block.annotatedText, textColor = textColor)
            }
        }
    }
}

sealed class Block {
    data class Text(val annotatedText: AnnotatedString) : Block()
    data class Code(val content: String, val language: String) : Block()
}

private fun parseMarkdownBlocks(text: String): List<Block> {
    val blocks = mutableListOf<Block>()
    val parts = text.split("```")
    
    parts.forEachIndexed { index, part ->
        if (index % 2 == 1) {
            // This is a code block
            val lines = part.trim().split("\n")
            val language = if (lines.isNotEmpty() && lines[0].trim().length < 15 && !lines[0].contains(" ")) {
                lines[0].trim()
            } else {
                "code"
            }
            val content = if (language != "code" && lines.size > 1) {
                lines.drop(1).joinToString("\n")
            } else {
                part
            }
            blocks.add(Block.Code(content = content.trim(), language = language))
        } else {
            // Standard text blocks - parse bold, inline code, list items
            if (part.isNotEmpty()) {
                blocks.add(Block.Text(parseInlineMarkdown(part)))
            }
        }
    }
    return blocks
}

private fun parseInlineMarkdown(text: String): AnnotatedString {
    return buildAnnotatedString {
        var current = 0
        while (current < text.length) {
            val nextBold = text.indexOf("**", current)
            val nextInlineCode = text.indexOf("`", current)
            
            // Check which comes first
            if (nextBold != -1 && (nextInlineCode == -1 || nextBold < nextInlineCode)) {
                // Add text before bold
                append(text.substring(current, nextBold))
                
                // Find closing bold
                val closeBold = text.indexOf("**", nextBold + 2)
                if (closeBold != -1) {
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(nextBold + 2, closeBold))
                    }
                    current = closeBold + 2
                } else {
                    append("**")
                    current = nextBold + 2
                }
            } else if (nextInlineCode != -1) {
                // Add text before inline code
                append(text.substring(current, nextInlineCode))
                
                // Find closing backtick
                val closeInlineCode = text.indexOf("`", nextInlineCode + 1)
                if (closeInlineCode != -1) {
                    withStyle(
                        style = SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = Color.Gray.copy(alpha = 0.2f),
                            color = NeonGreen
                        )
                    ) {
                        append(text.substring(nextInlineCode + 1, closeInlineCode))
                    }
                    current = closeInlineCode + 1
                } else {
                    append("`")
                    current = nextInlineCode + 1
                }
            } else {
                // No more markup
                append(text.substring(current))
                break
            }
        }
    }
}

@Composable
fun RegularTextBlock(annotatedText: AnnotatedString, textColor: Color) {
    Text(
        text = annotatedText,
        color = textColor,
        fontSize = 15.sp,
        lineHeight = 22.sp
    )
}

@Composable
fun CodeBlockView(code: String, language: String) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF0F1410),
            contentColor = Color.White
        )
    ) {
        Column {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A241C))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Default.Terminal,
                        contentDescription = "Code",
                        tint = NeonGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = language.uppercase(),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonGreen
                    )
                }
                
                IconButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(code))
                        Toast.makeText(context, "Copied code to clipboard!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Code",
                        tint = Color.LightGray,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            
            // Code
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0C100D))
                    .padding(12.dp)
                    .horizontalScroll(rememberScrollState())
            ) {
                Text(
                    text = code,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = Color(0xFFE2EFE5)
                )
            }
        }
    }
}
