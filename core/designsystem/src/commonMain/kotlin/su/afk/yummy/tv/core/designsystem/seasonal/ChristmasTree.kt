package su.afk.yummy.tv.core.designsystem.seasonal

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

/** Статичная векторная ёлка; координаты соответствуют согласованному эскизу 320 × 420. */
@Composable
fun ChristmasTree(modifier: Modifier = Modifier) {
    // Пути создаются один раз, а не при каждой перерисовке или анимации снегопада.
    val tierPaths = remember { TIER_DATA.map(::parseTreePath) }
    val branchPaths = remember { BRANCH_DATA.map(::parseTreePath) }
    val needlePaths = remember { NEEDLE_DATA.map(::parseTreePath) }
    val ribbonPaths = remember { RIBBON_DATA.map(::parseTreePath) }
    val star = remember { parseTreePath(STAR_DATA) }
    val starLight = remember { parseTreePath(STAR_LIGHT_DATA) }
    val starShade = remember { parseTreePath(STAR_SHADE_DATA) }
    val stand = remember { parseTreePath(STAND_DATA) }
    Canvas(modifier) {
        // Рисунок сохраняет пропорции и не выходит за выделенную область.
        val factor = minOf(size.width / TREE_WIDTH, size.height / TREE_HEIGHT)
        val left = (size.width - TREE_WIDTH * factor) / 2f
        val top = (size.height - TREE_HEIGHT * factor) / 2f
        drawContext.transform.translate(left, top)
        scale(factor, factor, pivot = Offset.Zero) {
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF563B2B), Color(0xFF9D7049), Color(0xFF4C3327)),
                    startX = 147f,
                    endX = 173f,
                ),
                topLeft = Offset(147f, 324f),
                size = Size(26f, 54f),
            )
            listOf(150f, 159f, 166f).forEach { x ->
                drawLine(Color(0x40D2A471), Offset(x, 332f), Offset(x, 371f), strokeWidth = 1.3f)
            }
            drawPath(stand, goldBrush(126f, 373f, 194f, 394f))
            drawPath(stand, Color(0xFF916B32), style = Stroke(width = 2f))
            tierPaths.forEachIndexed { index, path ->
                drawPath(path, foliageBrush(index))
                drawPath(path, Color(0xFF092F28), style = Stroke(width = 2.4f))
                drawPath(branchPaths[index], Color(0x66062E28), style = Stroke(width = 1.4f))
                drawPath(needlePaths[index], Color(0x458CC58F), style = Stroke(width = 1.1f, cap = StrokeCap.Round))
            }
            ribbonPaths.forEach { path ->
                drawPath(path, Color(0xFF916022), style = Stroke(width = 6f, cap = StrokeCap.Round))
                drawPath(path, goldBrush(40f, 100f, 275f, 320f), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                drawPath(path, Color(0xB3FFF4C5), style = Stroke(width = 0.85f, cap = StrokeCap.Round))
            }
            LIGHTS.forEach { (x, y) ->
                drawCircle(Color(0x1FFFE5A0), 5.5f, Offset(x, y))
                drawCircle(Color(0xFFFFEDA5), 2.3f, Offset(x, y))
                drawCircle(Color.White, 0.8f, Offset(x - 0.5f, y - 0.5f))
            }
            ORNAMENTS.forEach { ornament -> drawOrnament(ornament) }
            drawPath(star, goldBrush(139f, 20f, 181f, 59f))
            drawPath(star, Color(0xFF9B702E), style = Stroke(width = 1.5f))
            drawPath(starLight, Color(0xADFFF4BC))
            drawPath(starShade, Color(0x66A96F26))
        }
        drawContext.transform.translate(-left, -top)
    }
}

private fun parseTreePath(data: String): Path = PathParser().parsePathString(data).toPath()

private fun foliageBrush(index: Int): Brush {
    val top = listOf(213f, 170f, 128f, 90f, 55f)[index]
    val width = listOf(140f, 117f, 94f, 72f, 51f)[index]
    val height = listOf(133f, 123f, 113f, 103f, 94f)[index]
    val colors = if (index % 2 == 0) {
        listOf(Color(0xFF74AD7C), Color(0xFF307C58), Color(0xFF155D43), Color(0xFF0B4938), Color(0xFF072E2B))
    } else {
        listOf(Color(0xFF559A6C), Color(0xFF217451), Color(0xFF0B4A38), Color(0xFF07382E))
    }
    return Brush.linearGradient(colors, Offset(160f - width, top), Offset(160f + width, top + height))
}

private fun goldBrush(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
): Brush = Brush.linearGradient(
    listOf(Color(0xFFFFF8CD), Color(0xFFF5D87B), Color(0xFFC9953F), Color(0xFFFFE3A0), Color(0xFF98702B)),
    Offset(x1, y1),
    Offset(x2, y2),
)

private data class Ornament(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: List<Color>,
    val stripes: Boolean = false,
)

private fun DrawScope.drawOrnament(ornament: Ornament) {
    val (x, y, r, colors, stripes) = ornament
    drawCircle(Color(0x47001B17), r * 1.06f, Offset(x + 1.4f, y + 2.2f))
    drawCircle(Color(0xFFF1D48E), 2f, Offset(x, y - r - 4f), style = Stroke(width = 1.3f))
    drawRect(
        goldBrush(x - 3f, y - r - 3f, x + 3f, y - r + 1f),
        Offset(x - r * .28f, y - r - 3f),
        Size(r * .56f, r * .4f),
    )
    drawCircle(
        Brush.radialGradient(colors, center = Offset(x - r * .35f, y - r * .4f), radius = r * 1.65f),
        r,
        Offset(x, y),
    )
    drawCircle(Color(0x73F7E2B0), r, Offset(x, y), style = Stroke(width = .7f))
    val highlight = Offset(x - r * .32f, y - r * .4f)
    rotate(-35f, pivot = highlight) {
        drawOval(
            color = Color(0xB8FFFFFF),
            topLeft = Offset(highlight.x - r * .23f, highlight.y - r * .12f),
            size = Size(r * .46f, r * .24f),
        )
    }
    drawArc(
        color = Color(0x4DFFFFFF),
        startAngle = 18f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = Offset(x - r * .66f, y - r * .66f),
        size = Size(r * 1.32f, r * 1.32f),
        style = Stroke(width = .9f, cap = StrokeCap.Round),
    )
    if (stripes) {
        drawLine(Color(0xBFFFE3A1), Offset(x - r * .42f, y), Offset(x + r * .42f, y), strokeWidth = .8f)
        drawLine(
            Color(0xBFFFE3A1),
            Offset(x - r * .33f, y + r * .34f),
            Offset(x + r * .33f, y + r * .34f),
            strokeWidth = .8f,
        )
    }
}

private val RUBY = listOf(Color(0xFFFFE4DF), Color(0xFFF07478), Color(0xFFC72242), Color(0xFF8D132D), Color(0xFF430E21))
private val GOLD = listOf(Color(0xFFFFFFF0), Color(0xFFFFE8A3), Color(0xFFDCB35F), Color(0xFFA67832), Color(0xFF5A3E24))
private val ICE = listOf(Color.White, Color(0xFFDEF9F6), Color(0xFF93C9C7), Color(0xFF4A8B89), Color(0xFF1E5258))
private val ORNAMENTS = listOf(
    Ornament(157f, 105f, 10f, RUBY), Ornament(138f, 156f, 9f, GOLD), Ornament(182f, 164f, 10f, ICE),
    Ornament(108f, 205f, 10f, RUBY, true), Ornament(155f, 216f, 12f, GOLD), Ornament(207f, 215f, 10f, RUBY),
    Ornament(83f, 258f, 10f, ICE), Ornament(126f, 270f, 11f, RUBY, true), Ornament(180f, 276f, 11f, ICE),
    Ornament(230f, 267f, 10f, GOLD), Ornament(63f, 313f, 9f, GOLD), Ornament(105f, 324f, 11f, ICE),
    Ornament(160f, 331f, 12f, RUBY, true), Ornament(213f, 325f, 11f, GOLD), Ornament(254f, 311f, 9f, RUBY),
)
private val LIGHTS = listOf(
    127f to 126f, 150f to 138f, 176f to 142f, 105f to 176f, 139f to 194f, 181f to 201f, 207f to 193f,
    78f to 228f, 117f to 246f, 161f to 257f, 205f to 256f, 237f to 248f, 53f to 285f, 102f to 306f,
    157f to 317f, 216f to 315f, 265f to 303f,
)
private const val TREE_WIDTH = 320f
private const val TREE_HEIGHT = 420f
private const val STAR_DATA = "M160 20l6.2 13.3 14.5 1.6-10.8 9.8 3 14.1-12.9-7.1-12.9 7.1 3-14.1-10.8-9.8 14.5-1.6z"
private const val STAR_LIGHT_DATA = "M160 20v24l-12.9 14.8 3-14.1-10.8-9.8 14.5-1.6z"
private const val STAR_SHADE_DATA = "M160 44l12.9 14.8-12.9-7.1-12.9 7.1z"
private const val STAND_DATA = "M135 373h50l9 17c-17 6-51 6-68 0z"
private val RIBBON_DATA = listOf(
    "M128 123 C145 138 168 143 188 139",
    "M102 172 C132 195 173 201 211 192",
    "M76 224 C120 252 180 260 239 247",
    "M51 281 C107 314 191 321 268 301",
)

private val TIER_DATA = listOf(
    "M160 213 C 137.6 248.9 98.4 287.5 20.0 333.0 Q 36.8 336.0 53.6 330.0 Q 60.6 351.0 85.8 339.0 Q 97.0 354.0 122.2 341.0 Q 141.8 353.0 160 342.0 Q 178.2 353.0 197.8 341.0 Q 223.0 354.0 234.2 339.0 Q 259.4 351.0 266.4 330.0 Q 283.2 336.0 300.0 333.0 C 221.6 287.5 182.4 248.9 160 213 Z",
    "M160 170 C 141.3 203.2 108.5 238.9 43.0 280.0 Q 57.0 283.0 71.1 277.0 Q 76.9 298.0 98.0 286.0 Q 107.3 301.0 128.4 288.0 Q 144.8 300.0 160 289.0 Q 175.2 300.0 191.6 288.0 Q 212.7 301.0 222.0 286.0 Q 243.1 298.0 248.9 277.0 Q 263.0 283.0 277.0 280.0 C 211.5 238.9 178.7 203.2 160 170 Z",
    "M160 128 C 145.0 158.5 118.6 191.3 66.0 228.0 Q 77.3 231.0 88.6 225.0 Q 93.3 246.0 110.2 234.0 Q 117.7 249.0 134.6 236.0 Q 147.8 248.0 160 237.0 Q 172.2 248.0 185.4 236.0 Q 202.3 249.0 209.8 234.0 Q 226.7 246.0 231.4 225.0 Q 242.7 231.0 254.0 228.0 C 201.4 191.3 175.0 158.5 160 128 Z",
    "M160 90 C 148.5 117.8 128.3 147.7 88.0 180.0 Q 96.6 183.0 105.3 177.0 Q 108.9 198.0 121.8 186.0 Q 127.6 201.0 140.6 188.0 Q 150.6 200.0 160 189.0 Q 169.4 200.0 179.4 188.0 Q 192.4 201.0 198.2 186.0 Q 211.1 198.0 214.7 177.0 Q 223.4 183.0 232.0 180.0 C 191.7 147.7 171.5 117.8 160 90 Z",
    "M160 55 C 151.8 80.4 137.6 107.6 109.0 136.0 Q 115.1 139.0 121.2 133.0 Q 123.8 154.0 133.0 142.0 Q 137.1 157.0 146.2 144.0 Q 153.4 156.0 160 145.0 Q 166.6 156.0 173.8 144.0 Q 182.9 157.0 187.0 142.0 Q 196.2 154.0 198.8 133.0 Q 204.9 139.0 211.0 136.0 C 182.4 107.6 168.2 80.4 160 55 Z",
)

private val BRANCH_DATA = listOf(
    "M157.0 272.9 Q 115.2 276.9 105.4 294.1 M157.0 291.5 Q 115.2 295.5 83.0 312.8 M157.0 310.1 Q 115.2 314.1 60.6 331.4 M163.0 272.9 Q 204.8 276.9 214.6 294.1 M163.0 291.5 Q 204.8 295.5 237.0 312.8 M163.0 310.1 Q 204.8 314.1 259.4 331.4",
    "M157.0 225.3 Q 122.6 229.3 114.4 245.0 M157.0 242.6 Q 122.6 246.6 95.6 262.2 M157.0 259.8 Q 122.6 263.8 76.9 279.5 M163.0 225.3 Q 197.4 229.3 205.6 245.0 M163.0 242.6 Q 197.4 246.6 224.4 262.2 M163.0 259.8 Q 197.4 263.8 243.1 279.5",
    "M157.0 178.8 Q 129.9 182.8 123.3 196.9 M157.0 194.7 Q 129.9 198.7 108.3 212.8 M157.0 210.5 Q 129.9 214.5 93.3 228.6 M163.0 178.8 Q 190.1 182.8 196.7 196.9 M163.0 194.7 Q 190.1 198.7 211.7 212.8 M163.0 210.5 Q 190.1 214.5 226.7 228.6",
    "M157.0 136.3 Q 137.0 140.3 131.9 152.8 M157.0 150.8 Q 137.0 154.8 120.4 167.2 M157.0 165.2 Q 137.0 169.2 108.9 181.7 M163.0 136.3 Q 183.0 140.3 188.1 152.8 M163.0 150.8 Q 183.0 154.8 199.6 167.2 M163.0 165.2 Q 183.0 169.2 211.1 181.7",
    "M157.0 97.3 Q 143.7 101.3 140.1 112.3 M157.0 110.5 Q 143.7 114.5 131.9 125.5 M157.0 123.6 Q 143.7 127.6 123.8 138.7 M163.0 97.3 Q 176.3 101.3 179.9 112.3 M163.0 110.5 Q 176.3 114.5 188.1 125.5 M163.0 123.6 Q 176.3 127.6 196.2 138.7",
)

private val NEEDLE_DATA = listOf(
    "M147.9 277.6 l-4.6 -5.9 M147.9 277.6 l-5.9 3.6 M141.8 279.9 l-4.3 -5.6 M141.8 279.9 l-5.6 3.4 M135.7 282.3 l-4.1 -5.3 M135.7 282.3 l-5.3 3.2 M129.7 284.7 l-3.9 -5.0 M129.7 284.7 l-5.0 3.0 M123.6 287.0 l-3.6 -4.7 M123.6 287.0 l-4.7 2.9 M117.5 289.4 l-3.4 -4.4 M117.5 289.4 l-4.4 2.7 M142.9 296.2 l-4.6 -5.9 M142.9 296.2 l-5.9 3.6 M134.3 298.6 l-4.3 -5.6 M134.3 298.6 l-5.6 3.4 M125.8 300.9 l-4.1 -5.3 M125.8 300.9 l-5.3 3.2 M117.2 303.3 l-3.9 -5.0 M117.2 303.3 l-5.0 3.0 M108.7 305.7 l-3.6 -4.7 M108.7 305.7 l-4.7 2.9 M100.1 308.0 l-3.4 -4.4 M100.1 308.0 l-4.4 2.7 M137.9 314.8 l-4.6 -5.9 M137.9 314.8 l-5.9 3.6 M126.9 317.2 l-4.3 -5.6 M126.9 317.2 l-5.6 3.4 M115.8 319.5 l-4.1 -5.3 M115.8 319.5 l-5.3 3.2 M104.8 321.9 l-3.9 -5.0 M104.8 321.9 l-5.0 3.0 M93.7 324.3 l-3.6 -4.7 M93.7 324.3 l-4.7 2.9 M82.7 326.6 l-3.4 -4.4 M82.7 326.6 l-4.4 2.7 M172.1 277.6 l4.6 -5.9 M172.1 277.6 l5.9 3.6 M178.2 279.9 l4.3 -5.6 M178.2 279.9 l5.6 3.4 M184.3 282.3 l4.1 -5.3 M184.3 282.3 l5.3 3.2 M190.3 284.7 l3.9 -5.0 M190.3 284.7 l5.0 3.0 M196.4 287.0 l3.6 -4.7 M196.4 287.0 l4.7 2.9 M202.5 289.4 l3.4 -4.4 M202.5 289.4 l4.4 2.7 M177.1 296.2 l4.6 -5.9 M177.1 296.2 l5.9 3.6 M185.7 298.6 l4.3 -5.6 M185.7 298.6 l5.6 3.4 M194.2 300.9 l4.1 -5.3 M194.2 300.9 l5.3 3.2 M202.8 303.3 l3.9 -5.0 M202.8 303.3 l5.0 3.0 M211.3 305.7 l3.6 -4.7 M211.3 305.7 l4.7 2.9 M219.9 308.0 l3.4 -4.4 M219.9 308.0 l4.4 2.7 M182.1 314.8 l4.6 -5.9 M182.1 314.8 l5.9 3.6 M193.1 317.2 l4.3 -5.6 M193.1 317.2 l5.6 3.4 M204.2 319.5 l4.1 -5.3 M204.2 319.5 l5.3 3.2 M215.2 321.9 l3.9 -5.0 M215.2 321.9 l5.0 3.0 M226.3 324.3 l3.6 -4.7 M226.3 324.3 l4.7 2.9 M237.3 326.6 l3.4 -4.4 M237.3 326.6 l4.4 2.7",
    "M149.9 229.7 l-4.6 -5.9 M149.9 229.7 l-5.9 3.6 M144.8 231.9 l-4.3 -5.6 M144.8 231.9 l-5.6 3.4 M139.7 234.1 l-4.1 -5.3 M139.7 234.1 l-5.3 3.2 M134.7 236.3 l-3.9 -5.0 M134.7 236.3 l-5.0 3.0 M129.6 238.5 l-3.6 -4.7 M129.6 238.5 l-4.7 2.9 M124.5 240.7 l-3.4 -4.4 M124.5 240.7 l-4.4 2.7 M145.7 246.9 l-4.6 -5.9 M145.7 246.9 l-5.9 3.6 M138.6 249.1 l-4.3 -5.6 M138.6 249.1 l-5.6 3.4 M131.4 251.3 l-4.1 -5.3 M131.4 251.3 l-5.3 3.2 M124.2 253.5 l-3.9 -5.0 M124.2 253.5 l-5.0 3.0 M117.1 255.7 l-3.6 -4.7 M117.1 255.7 l-4.7 2.9 M109.9 257.9 l-3.4 -4.4 M109.9 257.9 l-4.4 2.7 M141.5 264.2 l-4.6 -5.9 M141.5 264.2 l-5.9 3.6 M132.3 266.3 l-4.3 -5.6 M132.3 266.3 l-5.6 3.4 M123.1 268.5 l-4.1 -5.3 M123.1 268.5 l-5.3 3.2 M113.8 270.7 l-3.9 -5.0 M113.8 270.7 l-5.0 3.0 M104.6 272.9 l-3.6 -4.7 M104.6 272.9 l-4.7 2.9 M95.4 275.1 l-3.4 -4.4 M95.4 275.1 l-4.4 2.7 M170.1 229.7 l4.6 -5.9 M170.1 229.7 l5.9 3.6 M175.2 231.9 l4.3 -5.6 M175.2 231.9 l5.6 3.4 M180.3 234.1 l4.1 -5.3 M180.3 234.1 l5.3 3.2 M185.3 236.3 l3.9 -5.0 M185.3 236.3 l5.0 3.0 M190.4 238.5 l3.6 -4.7 M190.4 238.5 l4.7 2.9 M195.5 240.7 l3.4 -4.4 M195.5 240.7 l4.4 2.7 M174.3 246.9 l4.6 -5.9 M174.3 246.9 l5.9 3.6 M181.5 249.1 l4.3 -5.6 M181.5 249.1 l5.6 3.4 M188.6 251.3 l4.1 -5.3 M188.6 251.3 l5.3 3.2 M195.8 253.5 l3.9 -5.0 M195.8 253.5 l5.0 3.0 M202.9 255.7 l3.6 -4.7 M202.9 255.7 l4.7 2.9 M210.1 257.9 l3.4 -4.4 M210.1 257.9 l4.4 2.7 M178.5 264.2 l4.6 -5.9 M178.5 264.2 l5.9 3.6 M187.7 266.3 l4.3 -5.6 M187.7 266.3 l5.6 3.4 M196.9 268.5 l4.1 -5.3 M196.9 268.5 l5.3 3.2 M206.2 270.7 l3.9 -5.0 M206.2 270.7 l5.0 3.0 M215.4 272.9 l3.6 -4.7 M215.4 272.9 l4.7 2.9 M224.6 275.1 l3.4 -4.4 M224.6 275.1 l4.4 2.7",
    "M151.9 182.9 l-4.6 -5.9 M151.9 182.9 l-5.9 3.6 M147.8 184.9 l-4.3 -5.6 M147.8 184.9 l-5.6 3.4 M143.7 186.9 l-4.1 -5.3 M143.7 186.9 l-5.3 3.2 M139.6 188.9 l-3.9 -5.0 M139.6 188.9 l-5.0 3.0 M135.6 190.9 l-3.6 -4.7 M135.6 190.9 l-4.7 2.9 M131.5 192.9 l-3.4 -4.4 M131.5 192.9 l-4.4 2.7 M148.5 198.7 l-4.6 -5.9 M148.5 198.7 l-5.9 3.6 M142.8 200.7 l-4.3 -5.6 M142.8 200.7 l-5.6 3.4 M137.0 202.7 l-4.1 -5.3 M137.0 202.7 l-5.3 3.2 M131.3 204.7 l-3.9 -5.0 M131.3 204.7 l-5.0 3.0 M125.5 206.7 l-3.6 -4.7 M125.5 206.7 l-4.7 2.9 M119.8 208.7 l-3.4 -4.4 M119.8 208.7 l-4.4 2.7 M145.2 214.5 l-4.6 -5.9 M145.2 214.5 l-5.9 3.6 M137.8 216.5 l-4.3 -5.6 M137.8 216.5 l-5.6 3.4 M130.3 218.5 l-4.1 -5.3 M130.3 218.5 l-5.3 3.2 M122.9 220.5 l-3.9 -5.0 M122.9 220.5 l-5.0 3.0 M115.5 222.5 l-3.6 -4.7 M115.5 222.5 l-4.7 2.9 M108.1 224.6 l-3.4 -4.4 M108.1 224.6 l-4.4 2.7 M168.1 182.9 l4.6 -5.9 M168.1 182.9 l5.9 3.6 M172.2 184.9 l4.3 -5.6 M172.2 184.9 l5.6 3.4 M176.3 186.9 l4.1 -5.3 M176.3 186.9 l5.3 3.2 M180.4 188.9 l3.9 -5.0 M180.4 188.9 l5.0 3.0 M184.4 190.9 l3.6 -4.7 M184.4 190.9 l4.7 2.9 M188.5 192.9 l3.4 -4.4 M188.5 192.9 l4.4 2.7 M171.5 198.7 l4.6 -5.9 M171.5 198.7 l5.9 3.6 M177.2 200.7 l4.3 -5.6 M177.2 200.7 l5.6 3.4 M183.0 202.7 l4.1 -5.3 M183.0 202.7 l5.3 3.2 M188.7 204.7 l3.9 -5.0 M188.7 204.7 l5.0 3.0 M194.5 206.7 l3.6 -4.7 M194.5 206.7 l4.7 2.9 M200.2 208.7 l3.4 -4.4 M200.2 208.7 l4.4 2.7 M174.8 214.5 l4.6 -5.9 M174.8 214.5 l5.9 3.6 M182.2 216.5 l4.3 -5.6 M182.2 216.5 l5.6 3.4 M189.7 218.5 l4.1 -5.3 M189.7 218.5 l5.3 3.2 M197.1 220.5 l3.9 -5.0 M197.1 220.5 l5.0 3.0 M204.5 222.5 l3.6 -4.7 M204.5 222.5 l4.7 2.9 M211.9 224.6 l3.4 -4.4 M211.9 224.6 l4.4 2.7",
    "M153.8 140.0 l-4.6 -5.9 M153.8 140.0 l-5.9 3.6 M150.6 141.8 l-4.3 -5.6 M150.6 141.8 l-5.6 3.4 M147.5 143.7 l-4.1 -5.3 M147.5 143.7 l-5.3 3.2 M144.4 145.5 l-3.9 -5.0 M144.4 145.5 l-5.0 3.0 M141.3 147.3 l-3.6 -4.7 M141.3 147.3 l-4.7 2.9 M138.2 149.2 l-3.4 -4.4 M138.2 149.2 l-4.4 2.7 M151.2 154.4 l-4.6 -5.9 M151.2 154.4 l-5.9 3.6 M146.8 156.3 l-4.3 -5.6 M146.8 156.3 l-5.6 3.4 M142.4 158.1 l-4.1 -5.3 M142.4 158.1 l-5.3 3.2 M138.0 159.9 l-3.9 -5.0 M138.0 159.9 l-5.0 3.0 M133.6 161.8 l-3.6 -4.7 M133.6 161.8 l-4.7 2.9 M129.2 163.6 l-3.4 -4.4 M129.2 163.6 l-4.4 2.7 M148.6 168.9 l-4.6 -5.9 M148.6 168.9 l-5.9 3.6 M143.0 170.7 l-4.3 -5.6 M143.0 170.7 l-5.6 3.4 M137.3 172.5 l-4.1 -5.3 M137.3 172.5 l-5.3 3.2 M131.6 174.3 l-3.9 -5.0 M131.6 174.3 l-5.0 3.0 M125.9 176.2 l-3.6 -4.7 M125.9 176.2 l-4.7 2.9 M120.2 178.0 l-3.4 -4.4 M120.2 178.0 l-4.4 2.7 M166.2 140.0 l4.6 -5.9 M166.2 140.0 l5.9 3.6 M169.4 141.8 l4.3 -5.6 M169.4 141.8 l5.6 3.4 M172.5 143.7 l4.1 -5.3 M172.5 143.7 l5.3 3.2 M175.6 145.5 l3.9 -5.0 M175.6 145.5 l5.0 3.0 M178.7 147.3 l3.6 -4.7 M178.7 147.3 l4.7 2.9 M181.8 149.2 l3.4 -4.4 M181.8 149.2 l4.4 2.7 M168.8 154.4 l4.6 -5.9 M168.8 154.4 l5.9 3.6 M173.2 156.3 l4.3 -5.6 M173.2 156.3 l5.6 3.4 M177.6 158.1 l4.1 -5.3 M177.6 158.1 l5.3 3.2 M182.0 159.9 l3.9 -5.0 M182.0 159.9 l5.0 3.0 M186.4 161.8 l3.6 -4.7 M186.4 161.8 l4.7 2.9 M190.8 163.6 l3.4 -4.4 M190.8 163.6 l4.4 2.7 M171.4 168.9 l4.6 -5.9 M171.4 168.9 l5.9 3.6 M177.0 170.7 l4.3 -5.6 M177.0 170.7 l5.6 3.4 M182.7 172.5 l4.1 -5.3 M182.7 172.5 l5.3 3.2 M188.4 174.3 l3.9 -5.0 M188.4 174.3 l5.0 3.0 M194.1 176.2 l3.6 -4.7 M194.1 176.2 l4.7 2.9 M199.8 178.0 l3.4 -4.4 M199.8 178.0 l4.4 2.7",
    "M155.6 100.6 l-4.6 -5.9 M155.6 100.6 l-5.9 3.6 M153.4 102.3 l-4.3 -5.6 M153.4 102.3 l-5.6 3.4 M151.2 104.0 l-4.1 -5.3 M151.2 104.0 l-5.3 3.2 M149.0 105.7 l-3.9 -5.0 M149.0 105.7 l-5.0 3.0 M146.7 107.3 l-3.6 -4.7 M146.7 107.3 l-4.7 2.9 M144.5 109.0 l-3.4 -4.4 M144.5 109.0 l-4.4 2.7 M153.8 113.8 l-4.6 -5.9 M153.8 113.8 l-5.9 3.6 M150.7 115.5 l-4.3 -5.6 M150.7 115.5 l-5.6 3.4 M147.5 117.1 l-4.1 -5.3 M147.5 117.1 l-5.3 3.2 M144.4 118.8 l-3.9 -5.0 M144.4 118.8 l-5.0 3.0 M141.3 120.5 l-3.6 -4.7 M141.3 120.5 l-4.7 2.9 M138.2 122.2 l-3.4 -4.4 M138.2 122.2 l-4.4 2.7 M152.0 127.0 l-4.6 -5.9 M152.0 127.0 l-5.9 3.6 M147.9 128.6 l-4.3 -5.6 M147.9 128.6 l-5.6 3.4 M143.9 130.3 l-4.1 -5.3 M143.9 130.3 l-5.3 3.2 M139.9 132.0 l-3.9 -5.0 M139.9 132.0 l-5.0 3.0 M135.9 133.6 l-3.6 -4.7 M135.9 133.6 l-4.7 2.9 M131.8 135.3 l-3.4 -4.4 M131.8 135.3 l-4.4 2.7 M164.4 100.6 l4.6 -5.9 M164.4 100.6 l5.9 3.6 M166.6 102.3 l4.3 -5.6 M166.6 102.3 l5.6 3.4 M168.8 104.0 l4.1 -5.3 M168.8 104.0 l5.3 3.2 M171.0 105.7 l3.9 -5.0 M171.0 105.7 l5.0 3.0 M173.3 107.3 l3.6 -4.7 M173.3 107.3 l4.7 2.9 M175.5 109.0 l3.4 -4.4 M175.5 109.0 l4.4 2.7 M166.2 113.8 l4.6 -5.9 M166.2 113.8 l5.9 3.6 M169.3 115.5 l4.3 -5.6 M169.3 115.5 l5.6 3.4 M172.5 117.1 l4.1 -5.3 M172.5 117.1 l5.3 3.2 M175.6 118.8 l3.9 -5.0 M175.6 118.8 l5.0 3.0 M178.7 120.5 l3.6 -4.7 M178.7 120.5 l4.7 2.9 M181.8 122.2 l3.4 -4.4 M181.8 122.2 l4.4 2.7 M168.0 127.0 l4.6 -5.9 M168.0 127.0 l5.9 3.6 M172.1 128.6 l4.3 -5.6 M172.1 128.6 l5.6 3.4 M176.1 130.3 l4.1 -5.3 M176.1 130.3 l5.3 3.2 M180.1 132.0 l3.9 -5.0 M180.1 132.0 l5.0 3.0 M184.1 133.6 l3.6 -4.7 M184.1 133.6 l4.7 2.9 M188.2 135.3 l3.4 -4.4 M188.2 135.3 l4.4 2.7",
)
