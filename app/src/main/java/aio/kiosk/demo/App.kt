@file:OptIn(ExperimentalFoundationApi::class)

package aio.kiosk.demo

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val RETAIL_SLIDES = listOf(
    listOf("Your size", "is here.", "In this store, a store nearby, or on its way to your door. Check in ten seconds."),
    listOf("Skip", "the queue.", "Pay on this screen with a tap. Collect at the counter in five minutes."),
    listOf("Members", "save 10%.", "Sign in with your phone to see your prices."),
)
private val RETAIL_IMG = listOf(R.drawable.hero_sneakers to 0.24f, R.drawable.hero_store to 0f, R.drawable.hero_rack to -0.2f)
private const val RETAIL_TICKER = "Free delivery over \$50   ◆   New in: Dune foam runner   ◆   Members save 10% on sneakers   ◆   " +
    "Collect at counter 3 in five minutes   ◆   Need a fitting? A team member is one tap away   ◆   "
/** Health details clear sooner than a shopping bag does. */
private fun idleAfterMs(m: Mode) = if (m == Mode.Health) 45_000 else 75_000

@Composable
fun KioskApp(k: Kiosk) {
    // Nobody has touched the screen for a while: ask, then clear the session.
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            val idle = System.currentTimeMillis() - k.lastTouch > idleAfterMs(k.mode)
            if (idle && k.scr != Scr.Attract && k.scr != Scr.Done && k.ov != Ov.Idle && k.ov != Ov.Presenter) k.ov = Ov.Idle
        }
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Ink).pointerInput(Unit) {
            awaitPointerEventScope { while (true) { awaitPointerEvent(PointerEventPass.Initial); k.touched() } }
        },
    ) {
        val w = maxWidth
        val h = maxHeight
        Column(Modifier.fillMaxSize()) {
            if (k.reach && k.scr != Scr.Attract) ReachBanner()
            val bg = when (k.scr) { Scr.Pay -> Ink; Scr.Done -> Hi; else -> Paper }
            Box(Modifier.weight(1f).fillMaxWidth().background(bg)) {
                AnimatedContent(
                    k.scr, label = "screen",
                    transitionSpec = {
                        (fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 40 }) togetherWith fadeOut(tween(120))
                    },
                ) { s ->
                    when (s) {
                        Scr.Attract -> when (k.mode) {
                            Mode.Retail -> Attract(k)
                            Mode.Airline -> Attract(k, AIR_SLIDES, AIR_IMG, AIR_TICKER, "Lisbon · Terminal 1")
                            Mode.Health -> Attract(k, CARE_SLIDES, CARE_IMG, CARE_TICKER, "Main entrance")
                        }
                        Scr.Home -> when (k.mode) { Mode.Retail -> Home(k); Mode.Airline -> AirHome(k); Mode.Health -> CareHome(k) }
                        Scr.Who -> CareWho(k)
                        Scr.Visit -> CareVisit(k)
                        Scr.Ask -> CareAsk(k)
                        Scr.Agree -> CareAgree(k)
                        Scr.WalkIn -> CareWalkIn(k)
                        Scr.Places -> CarePlaces(k)
                        Scr.Find -> AirFind(k)
                        Scr.Trip -> AirTrip(k)
                        Scr.Seats -> AirSeats(k)
                        Scr.Bags -> AirBags(k)
                        Scr.Extras -> AirExtras(k)
                        Scr.Review -> AirReview(k)
                        Scr.Flights -> AirFlights(k)
                        Scr.Browse -> Browse(k)
                        Scr.Product -> ProductScreen(k)
                        Scr.Price -> PriceCheck(k)
                        Scr.Offers -> Offers(k)
                        Scr.Member -> Member(k)
                        Scr.Bag -> Bag(k)
                        Scr.Fulfil -> Fulfil(k)
                        Scr.Contact -> Contact(k)
                        Scr.Pay -> Pay(k)
                        Scr.Done -> when (k.mode) { Mode.Retail -> Done(k); Mode.Airline -> AirDone(k); Mode.Health -> CareDone(k) }
                    }
                }
            }
            if (k.scr != Scr.Attract) UtilBar(k)
        }
        if (k.scr == Scr.Pay) TapZone(k, w, h)
        ToastBar(k, Modifier.align(Alignment.BottomCenter))
        when (k.ov) {
            Ov.Help -> Sheet(k) {
                Eyebrow(when (k.mode) { Mode.Retail -> "Kiosk 2 · by the entrance"; Mode.Airline -> "Kiosk 14 · check-in hall B"; Mode.Health -> "Kiosk 1 · main entrance" })
                Disp("Someone is on the way", 58, modifier = Modifier.padding(top = 8.dp))
                Tx(when (k.mode) { Mode.Retail -> "The floor team"; Mode.Airline -> "An agent"; Mode.Health -> "The front desk" } + " has been told you are here. It usually takes under 2 minutes.", 16, Mute,
                    modifier = Modifier.padding(top = 10.dp, bottom = 20.dp))
                BigBtn("OK", bg = Ink, fg = Color.White, center = true) { k.ov = null }
            }
            Ov.Urgent -> Sheet(k) {
                Eyebrow("Kiosk 1 · main entrance")
                Disp("Stay here.\nA nurse is coming", 58, modifier = Modifier.padding(top = 8.dp))
                Tx("Sit down if you can. If you are with someone, ask them to stay with you.", 16, Mute, modifier = Modifier.padding(top = 10.dp))
                Tx("Demo only: no alert is sent from this screen.", 13, Mute, B6, Modifier.padding(top = 8.dp, bottom = 20.dp))
                BigBtn("Close", bg = Ink, fg = Color.White, center = true) { k.ov = null }
            }
            Ov.Idle -> Sheet(k) {
                var n by remember { mutableIntStateOf(15) }
                LaunchedEffect(Unit) { while (n > 0) { delay(1000); n-- }; k.restart() }
                Eyebrow("This screen clears itself for your privacy")
                Disp("Still there?", 58, modifier = Modifier.padding(top = 8.dp))
                Tx("$n", 120, Ink, DISP, lh = 0.95f, modifier = Modifier.padding(bottom = 14.dp))
                BigBtn("I am still here", center = true) { k.ov = null }
                Spacer(Modifier.height(8.dp))
                BigBtn("Start over", bg = Paper, outline = true, center = true) { k.restart() }
            }
            Ov.Presenter -> Presenter(k)
            null -> {}
        }
    }
}

@Composable
private fun ReachBanner() = Column(
    Modifier.fillMaxWidth().height(292.dp).background(Ink),
    Arrangement.Center, Alignment.CenterHorizontally,
) {
    Disp("Reach mode", 44, Hi)
    Tx("The whole screen has moved down for seated use", 14, DarkMute, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun UtilBar(k: Kiosk) = Row(Modifier.fillMaxWidth().height(60.dp).background(Ink)) {
    val items = listOf(
        Triple("home", "Start over") { k.restart() },
        Triple("help", "Call staff") { k.ov = Ov.Help },
        Triple("globe", "English") { k.say("Languages are set per store. English shown.") },
        Triple("a11y", "Reach") { k.reach = !k.reach },
    )
    items.forEachIndexed { i, (icon, label, action) ->
        if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(DarkLine))
        val c = if (icon == "a11y" && k.reach) Hi else Color(0xFFAEB6B2)
        Row(Modifier.weight(1f).fillMaxHeight().tap(onClick = action), Arrangement.Center, Alignment.CenterVertically) {
            Ico(icon, c, 19.dp)
            Spacer(Modifier.width(8.dp))
            Tx(label, 12, c, B6, lh = 1f)
        }
    }
}

@Composable
private fun ToastBar(k: Kiosk, modifier: Modifier) {
    LaunchedEffect(k.toastId) { if (k.toast != null) { delay(2400); k.toast = null } }
    AnimatedVisibility(
        k.toast != null, modifier.padding(start = 22.dp, end = 22.dp, bottom = 76.dp),
        enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut(),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(Ink)) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(Hi))
            Tx(k.toast ?: "", 15, Color.White, B6, Modifier.padding(horizontal = 16.dp, vertical = 15.dp))
        }
    }
}

/** Bottom sheet over a dimmed screen. */
@Composable
fun Sheet(k: Kiosk, content: @Composable () -> Unit) =
    Box(Modifier.fillMaxSize().background(Color(0x9E060807)).tap {}, Alignment.BottomCenter) {
        Column(Modifier.fillMaxWidth().background(Paper)) {
            Box(Modifier.fillMaxWidth().height(6.dp).background(Hi))
            Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 22.dp)) { content() }
        }
    }

/** For whoever runs the demo. Opened by a long press on the logo. */
@Composable
private fun Presenter(k: Kiosk) = Sheet(k) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Disp("Presenter", 44)
        LinkTx("Close") { k.ov = null }
    }
    Tx("NFC reader: " + if (k.nfcOn) "on. A real card on the glass pays." else "off or missing. Use Simulate card tap.",
        13, Mute, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp))
    Eyebrow("Demo mode")
    Spacer(Modifier.height(8.dp))
    Row(Modifier.padding(bottom = 14.dp), Arrangement.spacedBy(6.dp)) {
        Mode.entries.forEach { m ->
            val on = k.mode == m
            Box(Modifier.weight(1f).height(46.dp).clip(R4).background(if (on) Ink else Color.White).tap { if (!on) k.switchTo(m) }, Alignment.Center) {
                Tx(m.label, 13, if (on) Color.White else Ink, B6, maxLines = 1)
            }
        }
    }
    Eyebrow("Jump to screen")
    Spacer(Modifier.height(8.dp))
    Scr.entries.filter { it.mode == null || it.mode == k.mode }.chunked(3).forEach { row ->
        Row(Modifier.padding(bottom = 6.dp), Arrangement.spacedBy(6.dp)) {
            row.forEach { s ->
                val on = k.scr == s
                Box(Modifier.weight(1f).height(46.dp).clip(R4).background(if (on) Ink else Color.White).tap { k.go(s) }, Alignment.Center) {
                    Tx(s.label, 13, if (on) Color.White else Ink, B6, maxLines = 1)
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Eyebrow("Controls")
    Spacer(Modifier.height(8.dp))
    val controls = listOf(
        if (k.mode == Mode.Airline) "Sample booking" to { k.air.load(); k.go(Scr.Trip) }
        else if (k.mode == Mode.Health) "Sample patient" to { k.care.load(); k.go(Scr.Visit) }
        else (if (k.member) "● Member signed in" else "Member signed in") to { k.member = !k.member },
        (if (k.reach) "● Reach mode" else "Reach mode") to { k.reach = !k.reach },
        "Simulate card tap" to { k.ov = null; k.cardTap() },
        "Idle prompt" to { if (k.scr == Scr.Attract) k.say("The idle loop is already showing") else k.ov = Ov.Idle },
        "Call staff" to { k.ov = Ov.Help },
        "Restart" to { k.restart() },
    )
    controls.chunked(3).forEach { row ->
        Row(Modifier.padding(bottom = 6.dp), Arrangement.spacedBy(6.dp)) {
            row.forEach { (label, action) ->
                Box(Modifier.weight(1f).height(46.dp).clip(R4).border(1.5.dp, Ink, R4).tap(onClick = action), Alignment.Center) {
                    Tx(label, 13, Ink, B6, maxLines = 1)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- idle loop
@Composable
private fun Attract(
    k: Kiosk, SLIDES: List<List<String>> = RETAIL_SLIDES, SLIDE_IMG: List<Pair<Int, Float>> = RETAIL_IMG,
    TICKER: String = RETAIL_TICKER, place: String = "Harbour Quay store",
) {
    var cur by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(5200); cur = (cur + 1) % SLIDES.size } }
    val drift by rememberInfiniteTransition(label = "drift").animateFloat(
        1f, 1.13f, infiniteRepeatable(tween(16000), RepeatMode.Reverse), label = "zoom")

    Box(Modifier.fillMaxSize().background(Ink).tap { k.go(Scr.Home) }) {
        SLIDE_IMG.forEachIndexed { i, (img, bias) ->
            val a by animateFloatAsState(if (i == cur) 1f else 0f, tween(1100), label = "fade")
            if (a > 0f) Photo(img, Modifier.fillMaxSize().scale(drift).alpha(a), v = bias)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color(0x9E060807), 0.22f to Color.Transparent, 0.44f to Color.Transparent, 0.78f to Color(0xE0060807))))

        // progress, one bar per slide
        Row(Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp), Arrangement.spacedBy(6.dp)) {
            SLIDES.indices.forEach { i ->
                Box(Modifier.weight(1f).height(3.dp).background(Color(0x47FFFFFF))) {
                    key(cur) {
                        val p = remember { Animatable(if (i < cur) 1f else 0f) }
                        if (i == cur) LaunchedEffect(Unit) { p.animateTo(1f, tween(5200, easing = LinearEasing)) }
                        Box(Modifier.fillMaxHeight().fillMaxWidth(p.value).background(Color.White))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 26.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Logo(k, Color.White)
            Eyebrow(place, Color(0xD9FFFFFF))
        }

        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
            AnimatedContent(cur, Modifier.padding(horizontal = 22.dp), label = "copy",
                transitionSpec = { (fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 12 }) togetherWith fadeOut(tween(300)) }) { i ->
                Column {
                    Disp(SLIDES[i][0], 128, Color.White)
                    Tx(SLIDES[i][1], 104, Hi, SERIF, lh = 0.95f)
                    Tx(SLIDES[i][2], 19, Color(0xFFE3E7E4), B4, Modifier.padding(top = 18.dp).width(430.dp), lh = 1.35f)
                }
            }
            Spacer(Modifier.height(26.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x38FFFFFF)))
            Box(Modifier.fillMaxWidth().height(38.dp), Alignment.CenterStart) {
                Tx(TICKER, 12, Color.White, WIDE, Modifier.basicMarquee(Int.MAX_VALUE, repeatDelayMillis = 0, initialDelayMillis = 0, velocity = 42.dp),
                    upper = true, ls = 0.18f, maxLines = 1)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x38FFFFFF)))
            Spacer(Modifier.height(8.dp))
            BigBtn("Touch to start", Modifier.padding(horizontal = 22.dp), height = 74) { k.go(Scr.Home) }
            Row(Modifier.padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 22.dp), Arrangement.spacedBy(10.dp)) {
                listOf(Triple("globe", "English") { k.say("Languages are set per store. English shown.") },
                    Triple("a11y", "Reach mode") { k.reach = true; k.go(Scr.Home) }).forEach { (icon, label, action) ->
                    Row(Modifier.weight(1f).height(50.dp).border(1.dp, Color(0x66FFFFFF), R4).tap(onClick = action),
                        Arrangement.Center, Alignment.CenterVertically) {
                        Ico(icon, Color.White, 20.dp)
                        Spacer(Modifier.width(9.dp))
                        Tx(label, 13, Color.White, B6, lh = 1f)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- home
@Composable
private fun Home(k: Kiosk) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    Box(Modifier.fillMaxWidth().height(438.dp)) {
        Box(Modifier.fillMaxWidth().height(404.dp)) {
            Photo(R.drawable.hero_sneakers, Modifier.fillMaxSize(), v = 0.16f)
            Box(Modifier.fillMaxSize().background(PhotoShade))
            Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Logo(k, Color.White)
                Spacer(Modifier.weight(1f))
                if (k.member) { MemberChip("Sam · 1,240 pts"); Spacer(Modifier.width(12.dp)) }
                BagButton(k, light = true)
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 56.dp)) {
                Disp(if (k.member) "Welcome back," else "Find it", 84, Color.White)
                Tx(if (k.member) "Sam." else "in your size.", 66, Hi, SERIF, lh = 0.98f)
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(horizontal = 22.dp).fillMaxWidth().height(68.dp)
            .shadow(14.dp, R4).background(Color.White, R4).tap { k.cat = "All"; k.go(Scr.Browse) }.padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Ico("search", Mute)
            Spacer(Modifier.width(14.dp))
            Tx("Sneakers, bags, sunglasses…", 17, Mute, B4, Modifier.weight(1f), maxLines = 1)
            Box(Modifier.height(52.dp).background(Ink, RoundedCornerShape(3.dp)).padding(horizontal = 18.dp), Alignment.Center) {
                Tx("Search", 12, Color.White, B7, upper = true, ls = 0.12f, lh = 1f)
            }
        }
    }

    Row(Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp), Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f).height(132.dp).clip(R4).background(Ink).tap { k.go(Scr.Price) }.padding(16.dp)) {
            Row(Modifier.align(Alignment.TopEnd).height(38.dp), Arrangement.spacedBy(3.dp)) {
                listOf(2, 2, 5, 1, 2, 5, 2, 1, 5, 2, 2, 5, 1, 2).forEach { Box(Modifier.width(it.dp).fillMaxHeight().background(Color.White)) }
            }
            Tx("Scan any barcode", 12, Color(0xCCFFFFFF), B5)
            Disp("Check\na price", 30, Color.White, Modifier.align(Alignment.BottomStart))
        }
        Box(Modifier.weight(1f).height(132.dp).clip(R4).background(Hi).tap { k.go(Scr.Member) }.padding(16.dp)) {
            Ico("phone", Ink, 40.dp, 1.6f, Modifier.align(Alignment.TopEnd))
            Tx(if (k.member) "Member prices are on" else "See your prices", 12, Soft, B5)
            Disp(if (k.member) "Sam\n1,240 points" else "Member?\nSign in", 30, Ink, Modifier.align(Alignment.BottomStart))
        }
    }

    SectionHead("Departments", "3 offers today") { k.go(Scr.Offers) }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 22.dp), Arrangement.spacedBy(10.dp)) {
        listOf(Triple("Sneakers", R.drawable.dept_sneakers, 0.2f), Triple("Bags", R.drawable.dept_bags, 0.2f),
            Triple("Extras", R.drawable.dept_extras, 0f)).forEach { (cat, img, bias) ->
            Box(Modifier.size(186.dp, 248.dp).clip(R4).tap { k.cat = cat; k.go(Scr.Browse) }) {
                Photo(img, Modifier.fillMaxSize(), h = bias, v = bias)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xC7060807))))
                Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                    Disp(catName(cat), 26, Color.White)
                    Tx("${PRODUCTS.count { it.cat == cat }} styles", 12, Color(0xD9FFFFFF), B4, Modifier.padding(top = 2.dp))
                }
            }
        }
    }

    SectionHead("New this week", "See all") { k.cat = "All"; k.go(Scr.Browse) }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, bottom = 26.dp), Arrangement.spacedBy(10.dp)) {
        listOf(1, 2, 4, 6, 8).map(k::prod).forEach { p ->
            Column(Modifier.width(156.dp).tap { k.open(p.id) }) {
                Pack(p.imgs[0], Modifier.size(156.dp).clip(R4), 12.dp)
                Tx(p.name, 14, Ink, B6, Modifier.padding(top = 9.dp).height(36.dp), lh = 1.2f, maxLines = 2)
                Tx(money(k.price(p)), 14, Mute, B4)
            }
        }
    }
}

@Composable
private fun SectionHead(title: String, link: String, onLink: () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 30.dp, bottom = 12.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
        Disp(title, 34)
        LinkTx(link, onClick = onLink)
    }

// ---------------------------------------------------------------- browse
@Composable
private fun Browse(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val list = PRODUCTS.filter { (k.cat == "All" || it.cat == k.cat) && (!k.hereOnly || it.hasHere) }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 22.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
            Column {
                Tx("${list.size} styles", 13, Mute, B4, Modifier.padding(bottom = 6.dp))
                Disp(if (k.cat == "All") "Everything" else catName(k.cat), 68)
            }
            Row(Modifier.padding(bottom = 10.dp).tap { k.hereOnly = !k.hereOnly }, verticalAlignment = Alignment.CenterVertically) {
                val x by animateFloatAsState(if (k.hereOnly) 18f else 0f, label = "switch")
                Box(Modifier.size(42.dp, 24.dp).background(if (k.hereOnly) Ok else Color(0xFFB9C0BB), CircleShape).padding(3.dp)) {
                    Box(Modifier.offset(x = x.dp).size(18.dp).background(Color.White, CircleShape))
                }
                Spacer(Modifier.width(9.dp))
                Tx("In store now", 12, Ink, B7, upper = true, ls = 0.08f, lh = 1f)
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 18.dp), Arrangement.spacedBy(6.dp)) {
            CATS.forEach { (key, name) ->
                val on = key == k.cat
                Box(Modifier.height(42.dp).clip(R4).background(if (on) Ink else Paper).border(1.5.dp, Ink, R4).tap { k.cat = key }.padding(horizontal = 16.dp), Alignment.Center) {
                    Tx(name, 13, if (on) Color.White else Ink, B7, upper = true, ls = 0.08f, lh = 1f)
                }
            }
        }
        Column(Modifier.padding(start = 22.dp, end = 22.dp, bottom = 26.dp), Arrangement.spacedBy(12.dp)) {
            list.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { p -> ProductCard(k, p, Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** Every card is the same size: white tile, product shot at the same scale, three lines of text. */
@Composable
private fun ProductCard(k: Kiosk, p: Product, modifier: Modifier) =
    Column(modifier.height(336.dp).clip(R4).background(Color.White).tap { k.open(p.id) }) {
        Box(Modifier.fillMaxWidth().height(240.dp)) {
            Pack(p.imgs[0], Modifier.fillMaxSize(), 14.dp)
            if (p.member != null) Box(Modifier.align(Alignment.BottomStart).padding(bottom = 12.dp).background(Hi).padding(horizontal = 9.dp, vertical = 5.dp)) {
                Tx("Member ${money(p.member)}", 10, Ink, B7, upper = true, ls = 0.12f, lh = 1f)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Paper))
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp)) {
            Tx(p.name, 16, Ink, B6, lh = 1.2f, maxLines = 1)
            Spacer(Modifier.height(3.dp))
            Price(k, p)
            StockLine(p, Modifier.padding(top = 6.dp))
        }
    }

// ---------------------------------------------------------------- product
@Composable
private fun ProductScreen(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val p = k.product
    val imgs = if (p.colours.isNotEmpty()) listOf(p.colours[k.colour].img) + p.imgs.drop(1) else p.imgs
    val sel = if (p.oneSize) p.sizes[0].first else k.size
    val stock = p.sizes.firstOrNull { it.first == sel }?.second
    val src = stock?.let(::srcOf)

    Box(Modifier.weight(1f)) {
        Column(Modifier.fillMaxSize().verticalScroll(key(p.id) { rememberScrollState() }).padding(bottom = 104.dp)) {
            Box(Modifier.fillMaxWidth().height(430.dp).background(Color.White)) {
                Pack(imgs.getOrElse(k.gi) { imgs[0] }, Modifier.fillMaxSize(), 36.dp)
                if (imgs.size > 1) {
                    Row(Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 16.dp), Arrangement.spacedBy(8.dp)) {
                        imgs.forEachIndexed { i, img ->
                            Pack(img, Modifier.size(58.dp).clip(RoundedCornerShape(3.dp))
                                .border(2.dp, if (i == k.gi) Ink else Rule, RoundedCornerShape(3.dp)).tap { k.gi = i }, 5.dp)
                        }
                    }
                    Box(Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 18.dp).background(Color(0xB30D1110), RoundedCornerShape(2.dp)).padding(horizontal = 9.dp, vertical = 5.dp)) {
                        Tx("${k.gi + 1} / ${imgs.size}", 12, Color.White, B6, lh = 1f)
                    }
                }
            }
            Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 22.dp)) {
                Eyebrow("${catName(p.cat)} · Aisle ${p.aisle}")
                Disp(p.name, 60, modifier = Modifier.padding(top = 10.dp))
                Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tx(money(k.price(p)), 40, Ink, DISP7, lh = 1f)
                    if (p.member != null) {
                        Spacer(Modifier.width(12.dp))
                        if (k.member) { Tx(money(p.price), 18, Mute, B4, strike = true); Spacer(Modifier.width(12.dp)) }
                        Box(Modifier.background(Hi).padding(horizontal = 9.dp, vertical = 6.dp)) {
                            Tx(if (k.member) "Member price" else "Members ${money(p.member)}", 11, Ink, B7, upper = true, ls = 0.1f, lh = 1f)
                        }
                    }
                }
                Tx(p.blurb, 15, Soft, B4, Modifier.padding(top = 12.dp), lh = 1.45f)

                if (p.colours.isNotEmpty()) {
                    Eyebrow("Colour · ${p.colours[k.colour].name}", modifier = Modifier.padding(top = 24.dp, bottom = 10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        p.colours.forEachIndexed { i, c ->
                            val on = i == k.colour
                            Row(Modifier.height(60.dp).clip(R4).background(Color.White).border(if (on) 2.5.dp else 1.5.dp, if (on) Ink else Rule, R4)
                                .tap { k.colour = i; k.gi = 0 }.padding(start = 6.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Pack(c.img, Modifier.size(46.dp))
                                Spacer(Modifier.width(10.dp))
                                Tx(c.name, 14, Ink, B6)
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Eyebrow(if (p.oneSize) "Availability" else "Size")
                    if (!p.oneSize) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(Src.Here to "Here", Src.Near to "Nearby store", Src.Online to "Online").forEach { (s, label) ->
                            Row(verticalAlignment = Alignment.CenterVertically) { Dot(s.color()); Spacer(Modifier.width(5.dp)); Tx(label, 12, Mute, B5) }
                        }
                    }
                }
                if (!p.oneSize) Box(Modifier.clip(R4).border(1.5.dp, Ink, R4)) {
                    CellRow(height = 74.dp, count = p.sizes.size) { i ->
                        val (label, st) = p.sizes[i]
                        val on = label == sel
                        Column(Modifier.weight(1f).fillMaxHeight().background(if (on) Ink else Paper).tap { k.size = label },
                            Arrangement.Center, Alignment.CenterHorizontally) {
                            Tx(label, 27, if (on) Color.White else Ink, DISP7, lh = 1f)
                            Spacer(Modifier.height(7.dp))
                            Dot(srcOf(st).color())
                        }
                    }
                }

                if (src == null) Tx("Pick a size to see where we have it.", 14, Mute, B4, Modifier.padding(top = 12.dp))
                else Row(Modifier.padding(top = if (p.oneSize) 0.dp else 14.dp).fillMaxWidth().height(IntrinsicSize.Min).background(Color.White)) {
                    Box(Modifier.width(5.dp).fillMaxHeight().background(src.color()))
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
                        Tx(when (src) {
                            Src.Here -> "In this store · $stock left"
                            Src.Near -> "At our Riverside store, 4 km away"
                            Src.Online -> "In the online warehouse"
                        }, 17, Ink, B7)
                        Tx(when (src) {
                            Src.Here -> "Aisle ${p.aisle}. Take it today or collect at the counter."
                            Src.Near -> "We bring it to your door tomorrow. Delivery is free over \$50."
                            Src.Online -> "Delivered to your door in 2 to 3 days."
                        }, 14, Mute, B4, Modifier.padding(top = 2.dp))
                        if (src == Src.Here) AisleMap(p.aisle)
                    }
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .background(Brush.verticalGradient(0f to Color.Transparent, 0.3f to Paper))
            .padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 18.dp)) {
            BigBtn(when (src) { null -> "Choose a size"; Src.Here -> "Add to bag"; else -> "Add · we deliver it" },
                trailing = money(k.price(p)), enabled = src != null) { k.addToBag() }
        }
    }
}

/** Twelve aisles in two rows, the product's aisle picked out. */
@Composable
private fun AisleMap(aisle: Int) = Column(Modifier.padding(top = 14.dp), Arrangement.spacedBy(6.dp)) {
    listOf(1..6, 7..12).forEach { range ->
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            range.forEach { n ->
                val on = n == aisle
                Box(Modifier.weight(1f).height(40.dp).background(if (on) Ink else Paper), Alignment.Center) {
                    Tx("$n", 15, if (on) Hi else Color(0xFF8D9692), B7, lh = 1f)
                }
            }
        }
    }
    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).background(Hi).border(1.5.dp, Ink))
        Spacer(Modifier.width(8.dp))
        Tx("You are here · about 30 steps to aisle $aisle", 12, Ink, B7, upper = true, ls = 0.06f, lh = 1f)
    }
}

// ---------------------------------------------------------------- pay target
/**
 * Marks where the NFC reader sits behind the glass. The numbers are the reader's
 * tap area on a 1080x1920 Kiosk 22 panel (x 415..670, y 1300..1490).
 */
@Composable
fun TapZone(k: Kiosk, w: Dp, h: Dp) {
    val left = w * (415f / 1080f)
    val top = h * (1300f / 1920f)
    val zw = w * (255f / 1080f)
    val zh = h * (190f / 1920f)
    val t = rememberInfiniteTransition(label = "tap")
    val pulse by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "pulse")
    val bob by t.animateFloat(0f, 8f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "bob")

    Column(Modifier.offset(y = top - 104.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Disp(when (k.tap) { TapState.Idle -> "Tap to pay"; TapState.Busy -> "Reading…"; TapState.Ok -> "Approved" }, 44, Color.White, align = TextAlign.Center)
        Ico("down", Hi, 30.dp, 2.4f, Modifier.padding(top = 8.dp).offset(y = bob.dp))
    }
    Box(
        Modifier.offset(left, top).size(zw, zh)
            .drawBehind {
                if (k.tap != TapState.Ok) listOf(pulse, (pulse + 0.5f) % 1f).forEach { p ->
                    val grow = p * size.minDimension * 0.45f
                    drawRoundRect(Hi.copy(alpha = (1f - p) * 0.75f), Offset(-grow, -grow),
                        Size(size.width + grow * 2, size.height + grow * 2), CornerRadius(8.dp.toPx() + grow), style = Stroke(2.dp.toPx()))
                }
            }
            .background(when (k.tap) { TapState.Idle -> Ink; TapState.Busy -> Color(0xFF3A3410); TapState.Ok -> Ok }, RoundedCornerShape(6.dp))
            .border(2.5.dp, if (k.tap == TapState.Ok) Ok else Hi, RoundedCornerShape(6.dp))
            .tap { k.cardTap() },
        Alignment.Center,
    ) {
        if (k.tap == TapState.Ok) Ico("check", Color.White, 58.dp, 2.4f) else Ico("nfc", Hi, 58.dp, 1.5f)
    }
    Tx("The reader is behind the glass at this mark", 13, DarkMute, B4,
        Modifier.offset(y = top + zh + 44.dp).fillMaxWidth(), align = TextAlign.Center)
}
