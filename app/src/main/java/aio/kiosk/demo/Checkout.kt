package aio.kiosk.demo

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val PAD = Modifier.padding(horizontal = 22.dp)

@Composable
private fun Head(title: String, sub: String? = null, size: Int = 68) = Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 24.dp)) {
    Disp(title, size)
    if (sub != null) Tx(sub, 16, Mute, B4, Modifier.padding(top = 10.dp).width(460.dp), lh = 1.4f)
}

@Composable
private fun Scroll(content: @Composable () -> Unit) =
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { content(); Spacer(Modifier.height(22.dp)) }

@Composable
private fun SumRow(label: String, value: String, color: Color = Soft, face: Face = B4) =
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), Arrangement.SpaceBetween) {
        Tx(label, 15, color, face); Tx(value, 15, color, face)
    }

@Composable
private fun TotalRow(label: String, value: String) = Column(Modifier.padding(top = 10.dp)) {
    Box(Modifier.fillMaxWidth().height(1.5.dp).background(Ink))
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
        Tx(label, 13, Ink, B7, Modifier.padding(bottom = 6.dp), upper = true, ls = 0.14f, lh = 1f)
        Tx(value, 46, Ink, DISP, lh = 1f)
    }
}

// ---------------------------------------------------------------- price check
@Composable
fun PriceCheck(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    Scroll {
        Head("Check a price", "Hold the barcode under the scanner below the screen.")
        val sweep by rememberInfiniteTransition(label = "scan").animateFloat(
            0.2f, 0.8f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "sweep")
        Canvas(PAD.padding(top = 20.dp).fillMaxWidth().height(300.dp).clip(R4).background(Ink)) {
            // barcode
            val widths = listOf(3, 3, 7, 3, 1, 7, 5, 3, 7, 1, 3, 7, 3, 5, 1, 7, 3, 3, 7, 1, 5, 7, 3, 3, 1, 7, 3, 5, 7, 3, 1, 3, 7, 3)
            val gap = 4.dp.toPx()
            val total = widths.sumOf { it }.dp.toPx() + gap * (widths.size - 1)
            var x = (size.width - total) / 2
            widths.forEach { wdp ->
                val bw = wdp.dp.toPx()
                drawRect(Color.White.copy(alpha = 0.55f), Offset(x, size.height / 2 - 65.dp.toPx()), Size(bw, 130.dp.toPx()))
                x += bw + gap
            }
            // corner brackets
            val m = 18.dp.toPx(); val l = 30.dp.toPx(); val s = 3.dp.toPx()
            listOf(m to m, size.width - m to m, m to size.height - m, size.width - m to size.height - m).forEach { (cx, cy) ->
                val dx = if (cx < size.width / 2) l else -l
                val dy = if (cy < size.height / 2) l else -l
                drawLine(Hi, Offset(cx, cy), Offset(cx + dx, cy), s)
                drawLine(Hi, Offset(cx, cy), Offset(cx, cy + dy), s)
            }
            // scan line
            val y = size.height * sweep
            drawLine(Color(0x55FF4A3D), Offset(36.dp.toPx(), y), Offset(size.width - 36.dp.toPx(), y), 10.dp.toPx())
            drawLine(Color(0xFFFF4A3D), Offset(36.dp.toPx(), y), Offset(size.width - 36.dp.toPx(), y), 2.dp.toPx())
        }
        k.scan?.let(k::prod)?.let { p ->
            Row(PAD.padding(top = 14.dp).fillMaxWidth().clip(R4).background(Color.White).tap { k.open(p.id) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Pack(p.imgs[0], Modifier.size(84.dp, 104.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Tx(p.name, 17, Ink, B7, lh = 1.2f)
                    StockLine(p, Modifier.padding(top = 6.dp))
                    if (p.member != null) Tx("Members pay ${money(p.member)}", 12, Mute, B5, Modifier.padding(top = 4.dp))
                }
                Tx(money(k.price(p)), 44, Ink, DISP, lh = 1f)
            }
            BigBtn("Sizes and colours", PAD.padding(top = 12.dp), bg = Ink, fg = Color.White) { k.open(p.id) }
        }
        BigBtn("Demo · simulate a scan", PAD.padding(top = 12.dp), bg = Paper, outline = true, center = true, height = 54, size = 20) {
            k.scan = PRODUCTS.map { it.id }.filter { it != k.scan }.random()
        }
    }
}

// ---------------------------------------------------------------- offers
@Composable
fun Offers(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    Scroll {
        Head("Offers today", "At Harbour Quay until Sunday.")
        Spacer(Modifier.height(6.dp))
        Offer(R.drawable.hero_store, "Members", "10% off sneakers", "Sign in with your phone and the prices change on every screen.", "Sign in") { k.go(Scr.Member) }
        Offer(R.drawable.hero_rack, "Delivery", "Free over \$50", "On anything we send from another store or the warehouse.", "Browse the range") { k.cat = "All"; k.go(Scr.Browse) }
        Offer(R.drawable.dept_bags, "Bags", "Quilted Tote \$36", "Member price on the Quilted Tote this week.", "See bags") { k.cat = "Bags"; k.go(Scr.Browse) }
    }
}

@Composable
private fun Offer(img: Int, tag: String, title: String, text: String, link: String, onClick: () -> Unit) =
    Box(PAD.padding(top = 12.dp).fillMaxWidth().height(214.dp).clip(R4).tap(onClick = onClick)) {
        Photo(img, Modifier.fillMaxSize(), v = 0.2f)
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color(0xD6060807), 0.8f to Color(0x1A060807))))
        Column(Modifier.fillMaxHeight().fillMaxWidth(0.68f).padding(18.dp)) {
            Eyebrow(tag, Hi)
            Disp(title, 46, Color.White, Modifier.padding(top = 8.dp))
            Tx(text, 14, Color(0xE6FFFFFF), B4, Modifier.padding(top = 8.dp), lh = 1.35f)
            Spacer(Modifier.weight(1f))
            LinkTx(link, Color.White, onClick = onClick)
        }
    }

// ---------------------------------------------------------------- member sign-in
@Composable
fun Member(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    Scroll {
        if (k.member) {
            Box(PAD.padding(top = 34.dp).fillMaxWidth().height(250.dp).clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1B211F), Ink)))) {
                Box(Modifier.align(Alignment.TopEnd).offset(60.dp, (-60).dp).size(240.dp).background(Hi, CircleShape))
                Box(Modifier.padding(22.dp)) { Logo(k, Color.White) }
                Tx("GOLD", 12, Ink, B7, Modifier.align(Alignment.TopEnd).padding(22.dp), ls = 0.14f, lh = 1f)
                Column(Modifier.align(Alignment.BottomStart).padding(22.dp)) {
                    Disp("Sam Rivera", 54, Color.White)
                    Tx("1,240 points · member since 2023", 14, Color(0xFFC9CFCB), B4, Modifier.padding(top = 10.dp))
                }
            }
            Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 26.dp)) {
                Disp("Member prices", 58)
                Tx("are on.", 54, Ink, SERIF, lh = 1f)
                Tx("You will see them on every screen until you leave.", 16, Mute, B4, Modifier.padding(top = 10.dp))
            }
            BigBtn("Start shopping", PAD.padding(top = 24.dp)) { k.cat = "All"; k.go(Scr.Browse) }
            LinkTx("Sign out", modifier = Modifier.padding(top = 20.dp).align(Alignment.CenterHorizontally)) { k.member = false; k.say("Signed out") }
        } else {
            Head("Member sign-in")
            Row(PAD.padding(top = 18.dp).fillMaxWidth().clip(R4).background(Color.White).tap { k.signIn() }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                FakeQr(Modifier.size(112.dp))
                Spacer(Modifier.width(16.dp))
                Column {
                    Eyebrow("Fastest")
                    Tx("Scan with your phone camera", 19, Ink, B7, Modifier.padding(top = 6.dp, bottom = 4.dp), lh = 1.2f)
                    Tx("It opens your Kestrel account and signs you in on this screen.", 14, Mute, B4, lh = 1.4f)
                }
            }
            Eyebrow("Or enter your mobile number", modifier = PAD.padding(top = 20.dp))
            PhoneField(k.mphone, PAD, 48)
            Keypad(PAD.padding(top = 14.dp), 66.dp) { key -> k.mphone = edit(k.mphone, key) }
            BigBtn("Sign in", PAD.padding(top = 14.dp), enabled = k.mphone.length >= 7) { k.signIn() }
        }
    }
}

private fun edit(value: String, key: String) = when {
    key == "del" -> value.dropLast(1)
    value.length < 10 -> value + key
    else -> value
}

// ---------------------------------------------------------------- bag
@Composable
fun Bag(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    if (k.bag.isEmpty()) {
        Head("Your bag\nis empty", "Add something and it shows up here.")
        BigBtn("Find a product", PAD.padding(top = 24.dp)) { k.cat = "All"; k.go(Scr.Browse) }
        return@Column
    }
    Scroll {
        Head("Your bag")
        Column(PAD.padding(top = 18.dp)) {
            Box(Modifier.fillMaxWidth().height(1.5.dp).background(Ink))
            k.bag.forEachIndexed { i, l ->
                val p = k.prod(l.pid)
                Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pack(l.img, Modifier.size(78.dp, 96.dp).clip(RoundedCornerShape(3.dp)), 4.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Tx(p.name, 16, Ink, B6, lh = 1.2f)
                        Tx("${l.opt} · ${money(k.price(p))}", 13, Mute, B4, Modifier.padding(top = 3.dp))
                        SrcLine(l.src, Modifier.padding(top = 6.dp))
                    }
                    Row(Modifier.height(44.dp).border(1.5.dp, Ink, R4), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp, 44.dp).tap { k.qty(i, -1) }, Alignment.Center) { Ico("minus") }
                        Tx("${l.qty}", 16, Ink, B7, Modifier.width(26.dp), align = TextAlign.Center, lh = 1f)
                        Box(Modifier.size(42.dp, 44.dp).tap { k.qty(i, 1) }, Alignment.Center) { Ico("plus") }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Rule))
            }
        }
        if (!k.member) Row(PAD.padding(top = 16.dp).fillMaxWidth().clip(R4).background(Ink).tap { k.go(Scr.Member) }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Ico("phone", Hi, 30.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Tx("Member? Sign in", 15, Color.White, B7)
                Tx(if (k.bag.any { k.prod(it.pid).member != null }) "There are member prices on items in this bag" else "Collect points on this order",
                    13, Color(0xFFAAB2AE), B4)
            }
        }
        Column(PAD.padding(top = 18.dp)) {
            SumRow("Items", money(k.full))
            if (k.full > k.sub) SumRow("Member saving", "−" + money(k.full - k.sub), Ok, B6)
            TotalRow("Total incl. tax", money(k.sub))
        }
        BigBtn("Checkout", PAD.padding(top = 22.dp)) { k.go(Scr.Fulfil) }
    }
}

// ---------------------------------------------------------------- collect or deliver
@Composable
fun Fulfil(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val here = k.bag.filter { it.src == Src.Here }
    val away = k.bag.filter { it.src != Src.Here }
    fun names(l: List<Line>) = l.joinToString(", ") { k.prod(it.pid).name }
    Scroll {
        Head("How do you\nwant it?")
        if (here.isNotEmpty()) Column(PAD.padding(top = 22.dp)) {
            Eyebrow("On the shelf here · ${names(here)}")
            Option("Collect at counter 3", "Ready in about 5 minutes", "Free", !k.deliver) { k.deliver = false }
            Option("Send it to my home", "Arrives tomorrow", if (k.sub >= 50) "Free" else "\$4.90", k.deliver) { k.deliver = true }
        }
        if (away.isNotEmpty()) Column(PAD.padding(top = 22.dp)) {
            Eyebrow("Coming from elsewhere · ${names(away)}")
            Row(Modifier.padding(top = 8.dp).fillMaxWidth().height(IntrinsicSize.Min).background(Color.White)) {
                Box(Modifier.width(5.dp).fillMaxHeight().background(NearC))
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Tx("Delivered to your home " + if (away.any { it.src == Src.Online }) "in 2 to 3 days" else "tomorrow", 16, Ink, B7)
                    Tx("You add the address from a link on your phone, so nothing is typed in public.", 14, Soft, B4, Modifier.padding(top = 2.dp), lh = 1.45f)
                }
            }
        }
        Column(PAD.padding(top = 18.dp)) {
            SumRow("Items", money(k.sub))
            SumRow("Delivery", if (!k.ships) "None" else if (k.delivery > 0) money(k.delivery) else "Free")
            TotalRow("To pay", money(k.total))
        }
        BigBtn("Continue", PAD.padding(top = 22.dp)) { k.go(Scr.Contact) }
    }
}

@Composable
private fun Option(title: String, sub: String, price: String, on: Boolean, onClick: () -> Unit) =
    Row(Modifier.padding(top = 8.dp).fillMaxWidth().clip(R4).background(Color.White)
        .border(if (on) 2.5.dp else 1.5.dp, if (on) Ink else Rule, R4).tap(onClick = onClick).padding(horizontal = 16.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp).background(if (on) Ink else Color.White, CircleShape).border(2.dp, if (on) Ink else Color(0xFF9AA39F), CircleShape), Alignment.Center) {
            if (on) Box(Modifier.size(9.dp).background(Hi, CircleShape))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) { Tx(title, 17, Ink, B7); Tx(sub, 14, Mute, B4) }
        Tx(price, 15, Ink, B7)
    }

// ---------------------------------------------------------------- receipt number
@Composable
fun Contact(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    Scroll {
        Head("Your mobile\nnumber", "For your receipt${if (k.ships) " and the delivery link" else ""}. We do not use it for marketing.")
        PhoneField(k.phone, PAD.padding(top = 14.dp))
        Keypad(PAD.padding(top = 20.dp)) { key -> k.phone = edit(k.phone, key) }
        BigBtn("Continue to pay", PAD.padding(top = 16.dp), trailing = money(k.total), enabled = k.phone.length >= 7) { k.go(Scr.Pay) }
        if (!k.ships) Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LinkTx("Skip, I will scan the receipt code") { k.phone = ""; k.go(Scr.Pay) }
        }
    }
}

// ---------------------------------------------------------------- pay
/** Amount only. The tap target itself is drawn by [TapZone] at the reader's physical position. */
@Composable
fun Pay(k: Kiosk) = Column(Modifier.fillMaxSize().background(Ink)) {
    TopBar(k, dark = true)
    Column(Modifier.fillMaxWidth().padding(top = 50.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Eyebrow("To pay", DarkMute)
        Tx(money(k.total), 150, Color.White, DISP, lh = 0.95f, modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.padding(top = 18.dp), Arrangement.spacedBy(8.dp)) {
            listOf("Card", "Phone", "Watch").forEach {
                Box(Modifier.border(1.dp, Color(0xFF39423E), RoundedCornerShape(2.dp)).padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Tx(it, 11, Color(0xFFC9CFCB), B7, upper = true, ls = 0.12f, lh = 1f)
                }
            }
        }
        if (!k.nfcOn) Tx("NFC is off on this device. Touch the mark to continue.", 13, DarkMute, B4, Modifier.padding(top = 16.dp))
    }
}

// ---------------------------------------------------------------- done
@Composable
fun Done(k: Kiosk) {
    var n by remember { mutableIntStateOf(20) }
    LaunchedEffect(Unit) { while (n > 0) { delay(1000); n-- }; k.restart() }
    val collect = !k.deliver && k.bag.any { it.src == Src.Here }
    Column(Modifier.fillMaxSize().background(Hi).verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Eyebrow("Paid ${money(k.total)}", Ink)
            Disp("Thank you", 104, modifier = Modifier.padding(top = 6.dp))
        }
        Column(PAD.padding(top = 24.dp).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color.White)) {
            Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 18.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                Column {
                    Eyebrow("Order number")
                    Tx(k.order, 108, Ink, DISP, lh = 0.9f, modifier = Modifier.padding(top = 8.dp))
                }
                FakeQr(Modifier.size(104.dp))
            }
            // tear line with a notch on each side, like a ticket stub
            Box(Modifier.fillMaxWidth().height(22.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawLine(Color(0xFFB9C0BB), Offset(16.dp.toPx(), size.height / 2), Offset(size.width - 16.dp.toPx(), size.height / 2),
                        2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())))
                    drawCircle(Hi, 11.dp.toPx(), Offset(0f, size.height / 2))
                    drawCircle(Hi, 11.dp.toPx(), Offset(size.width, size.height / 2))
                }
            }
            if (collect) TicketRow("store", "Collect at counter 3", "Ready in about 5 minutes. We call your number.")
            if (k.ships) TicketRow("truck", "Delivery link sent", "Open the text on your phone to add your address.")
            TicketRow("phone", "Receipt", "Scan the code" + if (k.phone.isNotEmpty()) ", or open the text sent to the number ending ${k.phone.takeLast(3)}." else ".")
        }
        BigBtn("Done", PAD.padding(top = 20.dp, bottom = 22.dp), trailing = "$n", bg = Ink, fg = Color.White) { k.restart() }
    }
}

@Composable
private fun TicketRow(icon: String, title: String, sub: String) = Column {
    Row(Modifier.padding(horizontal = 22.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Ico(icon, Ink, 26.dp)
        Spacer(Modifier.width(14.dp))
        Column { Tx(title, 16, Ink, B7); Tx(sub, 13, Mute, B4) }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Paper))
}
