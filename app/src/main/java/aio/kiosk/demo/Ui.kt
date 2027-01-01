@file:OptIn(ExperimentalTextApi::class, ExperimentalFoundationApi::class)

package aio.kiosk.demo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// ---------- palette: photography carries the screen, one signal yellow for every action ----------
val Ink = Color(0xFF0D1110)
val Paper = Color(0xFFECEEEA)
val Mute = Color(0xFF5F6965)
val Soft = Color(0xFF39423E)
val Rule = Color(0xFFCFD4CF)
/** Accent of the vertical on screen. Every action uses it. */
var accent by mutableStateOf(Color(0xFFFFD60A))
val Hi: Color get() = accent
val Ok = Color(0xFF0B8A52)
val NearC = Color(0xFFC77700)
val OffC = Color(0xFF6F7A86)
val DarkLine = Color(0xFF232927)
val DarkMute = Color(0xFF8B9590)
val R4 = RoundedCornerShape(4.dp)

fun Src.color() = when (this) { Src.Here -> Ok; Src.Near -> NearC; Src.Online -> OffC }

// ---------- type: one variable family, condensed caps for display ----------
class Face(val family: FontFamily, val weight: FontWeight, val style: FontStyle = FontStyle.Normal)

private fun archivo(weight: Int, width: Float) = Face(
    FontFamily(Font(R.font.archivo, FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width)))),
    FontWeight(weight),
)

val DISP = archivo(800, 66f)
val DISP7 = archivo(700, 72f)
val B4 = archivo(400, 100f)
val B5 = archivo(500, 100f)
val B6 = archivo(600, 100f)
val B7 = archivo(700, 100f)
val WIDE = archivo(700, 112f)
val LOGO = archivo(800, 125f)
val SERIF = Face(FontFamily(Font(R.font.instrument_serif_italic, FontWeight.Normal, FontStyle.Italic)),
    FontWeight.Normal, FontStyle.Italic)

@Composable
fun Tx(
    text: String, size: Int, color: Color = Ink, face: Face = B4, modifier: Modifier = Modifier,
    upper: Boolean = false, lh: Float = 1.3f, ls: Float = 0f, align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE, strike: Boolean = false,
) = Text(
    if (upper) text.uppercase() else text, modifier, color = color, fontSize = size.sp,
    fontFamily = face.family, fontWeight = face.weight, fontStyle = face.style,
    lineHeight = (size * lh).sp, letterSpacing = ls.em, textAlign = align, maxLines = maxLines,
    overflow = TextOverflow.Ellipsis, textDecoration = if (strike) TextDecoration.LineThrough else null,
    style = TextStyle(
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    ),
)

/** Big condensed caps headline. */
@Composable
fun Disp(text: String, size: Int, color: Color = Ink, modifier: Modifier = Modifier, align: TextAlign? = null) =
    Tx(text, size, color, DISP, modifier, upper = true, lh = 0.92f, align = align)

@Composable
fun Eyebrow(text: String, color: Color = Mute, modifier: Modifier = Modifier) =
    Tx(text, 11, color, WIDE, modifier, upper = true, ls = 0.16f, lh = 1.2f)

// ---------- icons: stroked 24 px paths, square caps ----------
private val ICONS = mapOf(
    "search" to listOf("M4 10.5 a6.5 6.5 0 1 0 13 0 a6.5 6.5 0 1 0 -13 0", "M20 20 L15.2 15.2"),
    "back" to listOf("M14.5 5 L7.5 12 L14.5 19"),
    "right" to listOf("M4 12 H19", "M13 6 L19 12 L13 18"),
    "down" to listOf("M12 4 V19", "M6 13 L12 19 L18 13"),
    "bag" to listOf("M5 8 H19 L20 21 H4 Z", "M9 8 V6 a3 3 0 0 1 6 0 V8"),
    "home" to listOf("M4 11 L12 4 L20 11 V20 H4 Z"),
    "help" to listOf("M3 12 a9 9 0 1 0 18 0 a9 9 0 1 0 -18 0",
        "M9.5 9.5 a2.5 2.5 0 1 1 3.5 2.3 c-0.7 0.4 -1 1 -1 1.7", "M12 17 h0.01"),
    "globe" to listOf("M3 12 a9 9 0 1 0 18 0 a9 9 0 1 0 -18 0", "M3 12 H21",
        "M12 3 c3 3.5 3 14.5 0 18", "M12 3 c-3 3.5 -3 14.5 0 18"),
    "a11y" to listOf("M10.4 4.5 a1.6 1.6 0 1 0 3.2 0 a1.6 1.6 0 1 0 -3.2 0", "M5 8.5 H19",
        "M12 8.5 V14", "M12 14 L9 20", "M12 14 L15 20"),
    "check" to listOf("M5 12.5 L9.5 17 L19 7.5"),
    "plus" to listOf("M12 5 V19", "M5 12 H19"),
    "minus" to listOf("M5 12 H19"),
    "nfc" to listOf("M2.5 6 H15.5 V16 H2.5 Z", "M2.5 10 H15.5", "M18.5 8 a5 5 0 0 1 0 6", "M21 6 a8.5 8.5 0 0 1 0 10"),
    "store" to listOf("M3 9 L4.5 4 H19.5 L21 9", "M4 9 V20 H20 V9", "M3 9 H21", "M9 20 V14 H15 V20"),
    "truck" to listOf("M2 6 H13 V16 H2 Z", "M13 10 H18 L21 13 V16 H13 Z",
        "M4.7 17.5 a1.8 1.8 0 1 0 3.6 0 a1.8 1.8 0 1 0 -3.6 0", "M15.2 17.5 a1.8 1.8 0 1 0 3.6 0 a1.8 1.8 0 1 0 -3.6 0"),
    "phone" to listOf("M7 2.5 H17 V21.5 H7 Z", "M11 18 H13"),
    "plane" to listOf("M12 2 L13.5 9 L22 14 V16 L13.5 13.5 L13 19 L16 21 V22 L12 21 L8 22 V21 L11 19 L10.5 13.5 L2 16 V14 L10.5 9 Z"),
    "case" to listOf("M5 7 H19 V20 H5 Z", "M9 7 V4 H15 V7", "M9 11 V16", "M15 11 V16"),
    "clock" to listOf("M3 12 a9 9 0 1 0 18 0 a9 9 0 1 0 -18 0", "M12 7 V12 L15.5 14"),
    "walk" to listOf("M11 4 a1.5 1.5 0 1 0 3 0 a1.5 1.5 0 1 0 -3 0", "M12.5 8 L10 14 L13 17 V21", "M10 14 L7 21", "M12.5 8 L16 11 H18.5"),
    "star" to listOf("M12 3 L14.6 9 L21 9.6 L16.2 13.8 L17.7 20 L12 16.6 L6.3 20 L7.8 13.8 L3 9.6 L9.4 9 Z"),
    "cup" to listOf("M5 8 H17 V14 a4 4 0 0 1 -4 4 H9 a4 4 0 0 1 -4 -4 Z", "M17 10 H19.5 V13 H17", "M5 21 H17"),
    "heat" to listOf("M9.5 4 a2.5 2.5 0 0 1 5 0 V13.5 a4.5 4.5 0 1 1 -5 0 Z", "M12 9 V16"),
    "needle" to listOf("M14 4 L20 10", "M17 7 L8 16 L5.5 18.5", "M12.5 5.5 L18.5 11.5", "M14.5 7.5 L7 15 L9 17 L16.5 9.5", "M5.5 18.5 L3.5 20.5"),
    "drop" to listOf("M12 3 C15 7.5 18 11 18 14.5 a6 6 0 0 1 -12 0 C6 11 9 7.5 12 3 Z"),
    "plaster" to listOf("M3 8.5 H21 V15.5 H3 Z", "M8.5 8.5 V15.5", "M15.5 8.5 V15.5", "M12 11 h0.01", "M12 13.5 h0.01"),
    "pill" to listOf("M7.5 7 H16.5 a5 5 0 0 1 0 10 H7.5 a5 5 0 0 1 0 -10 Z", "M12 7 V17"),
    "chat" to listOf("M4 5 H20 V16 H11 L7 20 V16 H4 Z", "M8 9 H16", "M8 12 H13"),
    "map" to listOf("M12 21 C8 16 6 13 6 9.5 a6 6 0 0 1 12 0 C18 13 16 16 12 21 Z", "M10 9.5 a2 2 0 1 0 4 0 a2 2 0 1 0 -4 0"),
    "alert" to listOf("M12 3.5 L21.5 20 H2.5 Z", "M12 10 V14.5", "M12 17 h0.01"),
    "bolt" to listOf("M13 2 L5 13 H11 L10 22 L19 10 H13 Z"),
)

@Composable
fun Ico(name: String, tint: Color = Ink, size: Dp = 22.dp, stroke: Float = 1.8f, modifier: Modifier = Modifier) {
    val paths = remember(name) { ICONS.getValue(name).map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            paths.forEach { drawPath(it, tint, style = Stroke(stroke, cap = StrokeCap.Square, join = StrokeJoin.Miter)) }
        }
    }
}

// ---------- building blocks ----------
/** Click with no ripple: kiosk glass, pressed states are shown by the content itself. */
@Composable
fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit) =
    clickable(remember { MutableInteractionSource() }, null, enabled = enabled, onClick = onClick)

/** Lifestyle photo, cropped to fill. [h] and [v] are -1..1 focus biases. */
@Composable
fun Photo(id: Int, modifier: Modifier = Modifier, h: Float = 0f, v: Float = 0f) =
    Image(painterResource(id), null, modifier, alignment = BiasAlignment(h, v), contentScale = ContentScale.Crop)

/** Product shot on white, shown whole. */
@Composable
fun Pack(id: Int, modifier: Modifier = Modifier, pad: Dp = 0.dp) =
    Box(modifier.background(Color.White)) {
        Image(painterResource(id), null, Modifier.fillMaxSize().padding(pad), contentScale = ContentScale.Fit)
    }

@Composable
fun Dot(color: Color, size: Dp = 8.dp) = Box(Modifier.size(size).background(color, CircleShape))

@Composable
fun StockLine(p: Product, modifier: Modifier = Modifier) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    Dot(p.best.color())
    Spacer(Modifier.width(7.dp))
    Tx(when (p.best) {
        Src.Here -> "In store · Aisle ${p.aisle}"
        Src.Near -> "At Riverside store"
        Src.Online -> "Online only"
    }, 12, Mute, B5, maxLines = 1)
}

@Composable
fun SrcLine(src: Src, modifier: Modifier = Modifier) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    Dot(src.color())
    Spacer(Modifier.width(7.dp))
    Tx(src.label, 12, Mute, B5, maxLines = 1)
}

@Composable
fun Logo(k: Kiosk, color: Color = Ink, size: Int = 16) = Row(
    // Long press opens the presenter panel.
    Modifier.combinedClickable(remember { MutableInteractionSource() }, null, onLongClick = { k.ov = Ov.Presenter }) {
        if (k.scr == Scr.Attract) k.go(Scr.Home)
    }.padding(top = 14.dp, bottom = 14.dp, end = 28.dp), // the padding is there to make a finger-sized target
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.size(9.dp).background(Hi))
    Spacer(Modifier.width(9.dp))
    Tx(k.mode.brand, size, color, LOGO, ls = 0.16f, lh = 1f)
}

@Composable
fun BagButton(k: Kiosk, light: Boolean = false) {
    val bg = if (light) Color.White else Ink
    val fg = if (light) Ink else Color.White
    Row(Modifier.height(44.dp).clip(R4).background(bg).tap { k.go(Scr.Bag) }.padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Ico("bag", fg)
        Spacer(Modifier.width(9.dp))
        Tx("Bag", 13, fg, B7, upper = true, ls = 0.1f, lh = 1f)
        if (k.count > 0) {
            Spacer(Modifier.width(9.dp))
            Box(Modifier.size(22.dp).background(Hi, RoundedCornerShape(2.dp)), Alignment.Center) {
                Tx("${k.count}", 13, Ink, B7, lh = 1f)
            }
        }
    }
}

@Composable
fun MemberChip(text: String) = Box(Modifier.height(30.dp).background(Hi, RoundedCornerShape(2.dp)).padding(horizontal = 10.dp), Alignment.Center) {
    Tx(text, 11, Ink, archivoChip, upper = true, ls = 0.12f, lh = 1f)
}
private val archivoChip = B7

@Composable
fun TopBar(k: Kiosk, dark: Boolean = false) {
    val fg = if (dark) Color.White else Ink
    Column {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).border(1.5.dp, fg, R4).tap { k.back() }, Alignment.Center) { Ico("back", fg) }
            Spacer(Modifier.width(14.dp))
            Logo(k, fg)
            Spacer(Modifier.weight(1f))
            if (k.member && !dark) { MemberChip("Sam"); Spacer(Modifier.width(12.dp)) }
            if (!dark && k.mode == Mode.Retail) BagButton(k)
            if (!dark && k.mode == Mode.Airline && k.air.loaded) MemberChip("${FLIGHT.no} · ${FLIGHT.dep}")
            if (!dark && k.mode == Mode.Health && k.care.loaded) MemberChip("Number ${k.care.ticket}")
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(if (dark) DarkLine else Rule))
    }
}

@Composable
fun BigBtn(
    label: String, modifier: Modifier = Modifier, trailing: String? = null, icon: String? = "right",
    bg: Color = Hi, fg: Color = Ink, enabled: Boolean = true, outline: Boolean = false,
    center: Boolean = false, height: Int = 66, size: Int = 27, onClick: () -> Unit,
) {
    val b = if (!enabled) Color(0xFFD9DDD9) else bg
    val f = if (!enabled) Color(0xFF8D9692) else fg
    Row(
        modifier.fillMaxWidth().height(height.dp).clip(R4).background(b)
            .then(if (outline) Modifier.border(1.5.dp, f, R4) else Modifier)
            .tap(enabled, onClick).padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (center) Arrangement.Center else Arrangement.SpaceBetween,
    ) {
        Tx(label, size, f, DISP7, upper = true, lh = 1f, ls = 0.01f)
        if (!center) {
            if (trailing != null) Tx(trailing, size, f, DISP7, lh = 1f)
            else if (icon != null) Ico(icon, f, 26.dp, 2f)
        }
    }
}

/** Underlined text link. */
@Composable
fun LinkTx(text: String, color: Color = Ink, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Column(modifier.width(androidx.compose.foundation.layout.IntrinsicSize.Max).tap(onClick = onClick)) {
        Tx(text, 12, color, B7, upper = true, ls = 0.12f, lh = 1.2f)
        Box(Modifier.fillMaxWidth().padding(top = 2.dp).height(1.5.dp).background(color))
    }

@Composable
fun Price(k: Kiosk, p: Product, size: Int = 16) = Row(verticalAlignment = Alignment.CenterVertically) {
    Tx(money(k.price(p)), size, Ink, B4, lh = 1.1f)
    if (k.member && p.member != null) {
        Spacer(Modifier.width(6.dp))
        Tx(money(p.price), size - 2, Mute, B4, strike = true, lh = 1.1f)
    }
}

/** Top-to-bottom dark fade used over photos so white type stays readable. */
val PhotoShade = Brush.verticalGradient(
    0f to Color(0x99060807), 0.3f to Color.Transparent, 0.45f to Color.Transparent, 1f to Color(0xD1060807))

/** A row of equal cells with hairlines between them, inside one outlined box. */
@Composable
fun CellRow(modifier: Modifier = Modifier, height: Dp, count: Int, cell: @Composable RowScope.(Int) -> Unit) =
    Row(modifier.fillMaxWidth().height(height)) {
        repeat(count) { i ->
            if (i > 0) Box(Modifier.width(1.5.dp).fillMaxHeight().background(Ink))
            cell(i)
        }
    }

/** Phone-style number pad. [onKey] gets "0".."9" or "del". */
@Composable
fun Keypad(modifier: Modifier = Modifier, keyHeight: Dp = 76.dp, onKey: (String) -> Unit) =
    Column(modifier.fillMaxWidth().clip(R4).border(1.5.dp, Ink, R4)) {
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "del")).forEachIndexed { r, row ->
            if (r > 0) Box(Modifier.fillMaxWidth().height(1.5.dp).background(Ink))
            CellRow(height = keyHeight, count = 3) { i ->
                val key = row[i]
                Box(Modifier.weight(1f).fillMaxHeight().tap(key.isNotEmpty()) { onKey(key) }, Alignment.Center) {
                    if (key == "del") Ico("back", Ink, 26.dp, 2f) else Tx(key, 34, Ink, DISP7, lh = 1f)
                }
            }
        }
    }

/** The number being typed, with a caret. */
@Composable
fun PhoneField(value: String, modifier: Modifier = Modifier, size: Int = 56) = Column(modifier.fillMaxWidth()) {
    Row(Modifier.height((size * 1.4f).dp), verticalAlignment = Alignment.CenterVertically) {
        Tx(if (value.isEmpty()) "000 000 0000" else phoneFmt(value), size,
            if (value.isEmpty()) Color(0xFFA9B1AD) else Ink, DISP7, lh = 1f, ls = 0.03f)
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Box(Modifier.width(3.dp).height((size * 0.9f).dp).background(Hi).border(0.5.dp, Ink))
        }
    }
    Box(Modifier.fillMaxWidth().height(3.dp).background(Ink))
}

/** Stand-in receipt / sign-in code. Not a real QR code. */
@Composable
fun FakeQr(modifier: Modifier = Modifier) = Canvas(modifier) {
    val n = 21
    val u = size.width / n
    var r = 7
    for (y in 0 until n) for (x in 0 until n) {
        val finder = (x < 7 && y < 7) || (x > 13 && y < 7) || (x < 7 && y > 13)
        val on = if (finder) {
            val a = if (x > 13) x - 14 else x
            val b = if (y > 13) y - 14 else y
            a == 0 || a == 6 || b == 0 || b == 6 || (a in 2..4 && b in 2..4)
        } else {
            r = (r * 73 + 41) % 997
            r % 5 < 2
        }
        if (on) drawRect(Ink, Offset(x * u, y * u), androidx.compose.ui.geometry.Size(u + 0.5f, u + 0.5f))
    }
}
