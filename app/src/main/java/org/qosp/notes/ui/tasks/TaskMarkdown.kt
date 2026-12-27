package org.qosp.notes.ui.tasks

import org.commonmark.node.Code
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Node
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.Text
import org.commonmark.parser.Parser

/** Formatting operations on the Markdown source of a checklist item. */
object TaskMarkdown {
    fun toggle(text: String, marker: String): String {
        if (text.isBlank()) return text
        if (marker == "_" && text.length >= 2 && text.startsWith("*") && text.endsWith("*") &&
            !text.startsWith("**") && !text.endsWith("**")
        ) return text.removeSurrounding("*")
        val alreadyWrapped = text.length >= marker.length * 2 &&
            text.startsWith(marker) && text.endsWith(marker) &&
            (marker != "*" || !text.startsWith("**") && !text.endsWith("**"))
        return if (alreadyWrapped) text.removeSurrounding(marker) else marker + text + marker
    }

    /** Removes Markdown syntax while retaining the visible text of links and code. */
    fun clearFormatting(text: String): String {
        val source = Regex("""(~~|==)(.+?)\1""").replace(text) { it.groupValues[2] }
        val root = Parser.builder().build().parse(source)
        val output = StringBuilder()
        fun visit(node: Node) {
            when (node) {
                is Text -> output.append(node.literal)
                is Code -> output.append(node.literal)
                is FencedCodeBlock -> output.append(node.literal)
                is IndentedCodeBlock -> output.append(node.literal)
                is SoftLineBreak, is HardLineBreak -> output.append('\n')
                else -> {
                    var child = node.firstChild
                    while (child != null) {
                        visit(child)
                        child = child.next
                    }
                    if ((node is Paragraph || node is Heading) && output.isNotEmpty() && output.last() != '\n') {
                        output.append('\n')
                    }
                }
            }
        }
        visit(root)
        return output.toString().trimEnd('\n')
    }
}
