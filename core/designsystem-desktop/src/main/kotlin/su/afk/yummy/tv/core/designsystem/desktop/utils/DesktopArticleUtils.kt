package su.afk.yummy.tv.core.designsystem.desktop.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.net.URI

fun String.toDesktopArticle(): AnnotatedString {
    val root = Jsoup.parseBodyFragment(this).body()
    root.select("script, style, iframe, object, template, noscript").remove()
    return buildAnnotatedString {
        fun appendNode(node: Node) {
            when (node) {
                is TextNode -> append(node.text())
                is Element -> when (node.tagName()) {
                    "br" -> append('\n')
                    "img" -> append(node.attr("alt"))
                    "p", "div", "blockquote" -> {
                        if (length > 0) append('\n')
                        node.childNodes().forEach(::appendNode)
                        append('\n')
                    }
                    "b", "strong" -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        node.childNodes().forEach(::appendNode)
                    }

                    "i", "em" -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        node.childNodes().forEach(::appendNode)
                    }

                    "h1", "h2", "h3" -> withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                        ),
                    ) {
                        node.childNodes().forEach(::appendNode)
                        append('\n')
                    }

                    "a" -> {
                        val url = node.attr("href").takeIf { href ->
                            val uri = runCatching { URI(href) }.getOrNull()
                            uri?.scheme == "https" && uri.host != null && uri.userInfo == null
                        }
                        if (url != null) {
                            withLink(
                                LinkAnnotation.Url(
                                    url = url,
                                    styles = TextLinkStyles(
                                        style = SpanStyle(textDecoration = TextDecoration.Underline),
                                    ),
                                ),
                            ) {
                                node.childNodes().forEach(::appendNode)
                            }
                        } else {
                            node.childNodes().forEach(::appendNode)
                        }
                    }

                    "li" -> {
                        append("• ")
                        node.childNodes().forEach(::appendNode)
                        append('\n')
                    }

                    else -> node.childNodes().forEach(::appendNode)
                }
            }
        }
        root.childNodes().forEach(::appendNode)
    }
}
