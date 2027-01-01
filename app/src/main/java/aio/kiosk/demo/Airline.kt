package aio.kiosk.demo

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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// ---------------------------------------------------------------- sample data
class Flight(
    val no: String, val from: String, val fromCode: String, val to: String, val toCode: String,
    val dep: String, val arr: String, val gate: String, val boards: String, val terminal: String,
)

val FLIGHT = Flight("TN 418", "Lisbon", "LIS", "Copenhagen", "CPH", "14:35", "19:05", "B22", "13:55", "Terminal 1")
val PAX = listOf("Sam Rivera", "Alex Rivera")
private val BOOKED_SEATS = listOf("21D", "21E")
private const val SAMPLE_REF = "K7TQ4M"
private const val BAG_PRICE = 35
private val SEAT_ROWS = 8..26
private const val SEAT_COLS = "ABCDEF"

class Departure(val time: String, val city: String, val no: String, val gate: String, val status: String, val late: Boolean = false)

private val BOARD = listOf(
    Departure("13:50", "Madrid", "TN 210", "A07", "Boarding"),
    Departure("14:05", "Paris", "TN 532", "B14", "Go to gate"),
    Departure("14:35", "Copenhagen", "TN 418", "B22", "On time"),
    Departure("14:50", "London", "TN 164", "A11", "On time"),
    Departure("15:10", "Rome", "TN 307", "B09", "Delayed 15:40", late = true),
    Departure("15:25", "Amsterdam", "TN 446", "B18", "On time"),
    Departure("15:45", "Berlin", "TN 392", "A03", "On time"),
    Departure("16:00", "Zurich", "TN 271", "B05", "On time"),
    Departure("16:20", "Vienna", "TN 385", "A09", "On time"),
)

/** Sold per passenger. */
class Extra(val key: String, val icon: String, val title: String, val sub: String, val price: Int)

private val EXTRAS = listOf(
    Extra("fast", "bolt", "Fast track security", "Use the priority lane. Wait now: 2 minutes.", 7),
    Extra("prio", "star", "Priority boarding", "Board in group 1 and keep your bag overhead.", 9),
    Extra("lounge", "cup", "Lounge access", "Food, drinks and showers next to gate B20.", 32),
)

val AIR_SLIDES = listOf(
    listOf("Check in", "in a minute.", "Find your booking, pick your seats and get your boarding pass on your phone."),
    listOf("Skip", "the desk.", "Add a bag or move to a better seat here and pay with a tap."),
    listOf("Straight", "to the gate.", "We show your gate, the walk and the security wait before you leave this screen."),
)
val AIR_IMG = listOf(R.drawable.air_wing to 0.5f, R.drawable.air_walk to 0.1f, R.drawable.air_night to 0.4f)
const val AIR_TICKER = "Bag drop at counters 12 to 14   ◆   Security wait now: 6 minutes   ◆   TN 418 Copenhagen: gate B22   ◆   " +
    "Boarding passes go to your phone   ◆   Need help? An agent is one tap away   ◆   "

/** Row number of a seat such as "21D". */
private fun rowOf(seat: String) = seat.dropLast(1).toInt()

/** What a seat costs to move to. The seats that came with the booking are free. */
fun seatFee(seat: String) = when {
    seat in BOOKED_SEATS -> 0
    rowOf(seat) in 12..13 -> 18
    rowOf(seat) in 8..9 -> 12
    else -> 0
}

/** Check-in session for one booking. */
class Air {
    var ref by mutableStateOf("")
    var loaded by mutableStateOf(false)
    val seats = mutableStateListOf<String>().apply { addAll(BOOKED_SEATS) }
    val extraBags = mutableStateListOf(0, 0)
    val extras = mutableStateListOf<String>()
    var paxSel by mutableIntStateOf(0)
    var declared by mutableStateOf(false)

    val seatFees get() = seats.sumOf(::seatFee)
    val bagFees get() = extraBags.sum() * BAG_PRICE
    val total get() = seatFees + bagFees + EXTRAS.filter { it.key in extras }.sumOf { it.price } * PAX.size

    fun load() { ref = SAMPLE_REF; loaded = true }

    fun reset() {
        ref = ""; loaded = false; paxSel = 0; declared = false
        seats.clear(); seats.addAll(BOOKED_SEATS)
        extraBags[0] = 0; extraBags[1] = 0
        extras.clear()
    }

    /** Seats held by other bookings. Fixed pattern so the map looks the same every run. */
    fun taken(seat: String): Boolean {
        if (seat in BOOKED_SEATS || seat in seats) return false
        val r = rowOf(seat)
        val c = SEAT_COLS.indexOf(seat.last())
        return (r * 7 + c * 13 + r * c) % 5 < 2
    }
}

// ---------------------------------------------------------------- shared bits
@Composable
private fun BoardRow(d: Departure, mine: Boolean) =
    Row(Modifier.fillMaxWidth().height(54.dp).background(if (mine) Color(0xFF1C2321) else Color.Transparent).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Tx(d.time, 22, Color.White, DISP7, Modifier.width(62.dp), lh = 1f)
        Column(Modifier.weight(1f)) {
            Tx(d.city, 16, Color.White, B6, lh = 1.15f, maxLines = 1)
            Tx(d.no, 12, DarkMute, B4, lh = 1.2f)
        }
        Box(Modifier.width(52.dp).height(30.dp).border(1.dp, Color(0xFF39423E), RoundedCornerShape(2.dp)), Alignment.Center) {
            Tx(d.gate, 15, Color.White, B7, lh = 1f)
        }
        Spacer(Modifier.width(14.dp))
        Row(Modifier.width(128.dp), verticalAlignment = Alignment.CenterVertically) {
            val c = when { d.late -> Color(0xFFFFB020); d.status == "On time" -> Color(0xFF39D08A); else -> Hi }
            Dot(c, 7.dp)
            Spacer(Modifier.width(7.dp))
            Tx(d.status, 13, c, B6, lh = 1f, maxLines = 1)
        }
    }

@Composable
private fun Board(rows: List<Departure>, modifier: Modifier = Modifier) = Column(modifier.fillMaxWidth().clip(R4).background(Ink)) {
    Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp)) {
        Eyebrow("Time", DarkMute, Modifier.width(62.dp))
        Eyebrow("To", DarkMute, Modifier.weight(1f))
        Eyebrow("Gate", DarkMute, Modifier.width(66.dp))
        Eyebrow("Status", DarkMute, Modifier.width(128.dp))
    }
    rows.forEach { d ->
        Box(Modifier.fillMaxWidth().height(1.dp).background(DarkLine))
        BoardRow(d, d.no == FLIGHT.no)
    }
}

@Composable
private fun Stepper(value: Int, onChange: (Int) -> Unit, max: Int = 3) =
    Row(Modifier.height(48.dp).border(1.5.dp, Ink, R4), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).tap(value > 0) { onChange(value - 1) }, Alignment.Center) { Ico("minus", if (value > 0) Ink else Rule) }
        Tx("$value", 20, Ink, DISP7, Modifier.width(30.dp), align = TextAlign.Center, lh = 1f)
        Box(Modifier.size(48.dp).tap(value < max) { onChange(value + 1) }, Alignment.Center) { Ico("plus", if (value < max) Ink else Rule) }
    }

@Composable
private fun Initials(name: String, on: Boolean = false) =
    Box(Modifier.size(44.dp).background(if (on) Hi else Ink, CircleShape), Alignment.Center) {
        Tx(name.split(" ").joinToString("") { it.take(1) }, 15, if (on) Ink else Color.White, B7, lh = 1f)
    }

/** Progress through check-in: four equal bars under the top bar. */
@Composable
fun Steps(step: Int) = Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 14.dp), Arrangement.spacedBy(5.dp)) {
    repeat(4) { i -> Box(Modifier.weight(1f).height(4.dp).background(if (i <= step) Ink else Rule)) }
}

private fun fee(v: Int) = if (v == 0) "No charge" else "+" + money(v)

// ---------------------------------------------------------------- home
@Composable
fun AirHome(k: Kiosk) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    Box(Modifier.fillMaxWidth().height(430.dp)) {
        Box(Modifier.fillMaxWidth().height(394.dp)) {
            Photo(R.drawable.air_sunset, Modifier.fillMaxSize(), h = 0.5f)
            Box(Modifier.fillMaxSize().background(PhotoShade))
            Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Logo(k, Color.White)
                Eyebrow("Lisbon · Terminal 1", Color(0xD9FFFFFF))
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 58.dp)) {
                Disp("Check in", 96, Color.White)
                Tx("and go.", 72, Hi, SERIF, lh = 0.98f)
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(horizontal = 22.dp).fillMaxWidth().height(72.dp)
            .shadow(14.dp, R4).background(Hi, R4).tap { k.go(Scr.Find) }.padding(horizontal = 22.dp),
            Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Tx("Find my booking", 29, Ink, DISP7, upper = true, lh = 1f)
            Ico("right", Ink, 28.dp, 2f)
        }
    }

    Row(Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp), Arrangement.spacedBy(10.dp)) {
        listOf(Triple("case", "Add a bag", "From \$35") to Scr.Find, Triple("plane", "Change seat", "Extra legroom \$18") to Scr.Find,
            Triple("clock", "Security", "6 minute wait") to Scr.Flights).forEach { (t, to) ->
            Column(Modifier.weight(1f).height(118.dp).clip(R4).background(Color.White).tap { k.go(to) }.padding(14.dp), Arrangement.SpaceBetween) {
                Ico(t.first, Ink, 28.dp, 1.6f)
                Column {
                    Tx(t.second, 21, Ink, DISP7, upper = true, lh = 1f)
                    Tx(t.third, 12, Mute, B5, Modifier.padding(top = 3.dp), maxLines = 1)
                }
            }
        }
    }

    Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 12.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
        Disp("Departures", 34)
        LinkTx("All flights") { k.go(Scr.Flights) }
    }
    Board(BOARD.take(5), Modifier.padding(start = 22.dp, end = 22.dp, bottom = 26.dp))
}

// ---------------------------------------------------------------- departures
@Composable
fun AirFlights(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    Scroll {
        Head("Departures", "Terminal 1. Updated a minute ago.")
        Row(PAD.padding(top = 16.dp).fillMaxWidth().height(IntrinsicSize.Min).background(Color.White)) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(Ok))
            Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico("clock", Ink, 26.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Tx("Security wait now: 6 minutes", 16, Ink, B7)
                    Tx("Gates A are 4 minutes past security, gates B are 9.", 14, Mute, B4)
                }
            }
        }
        Board(BOARD, PAD.padding(top = 12.dp))
        BigBtn("Check in for a flight", PAD.padding(top = 16.dp)) { k.go(Scr.Find) }
    }
}

// ---------------------------------------------------------------- find booking
@Composable
fun AirFind(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val a = k.air
    Scroll {
        Head("Find your\nbooking", "Type the 6-character booking reference from your confirmation email.")
        Row(PAD.padding(top = 22.dp), Arrangement.spacedBy(8.dp)) {
            repeat(6) { i ->
                val ch = a.ref.getOrNull(i)
                val next = i == a.ref.length
                Box(Modifier.weight(1f).height(86.dp).clip(R4).background(Color.White)
                    .border(if (next) 2.5.dp else 1.5.dp, if (next || ch != null) Ink else Rule, R4), Alignment.Center) {
                    if (ch != null) Tx("$ch", 50, Ink, DISP7, lh = 1f)
                    else if (next) Box(Modifier.width(3.dp).height(40.dp).background(Hi))
                }
            }
        }
        Column(PAD.padding(top = 22.dp), Arrangement.spacedBy(6.dp)) {
            listOf("1234567890", "QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM<").forEach { row ->
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
                    row.forEach { c ->
                        val del = c == '<'
                        Box(Modifier.width(if (del) 102.dp else 48.7.dp).height(62.dp).clip(R4).background(if (del) Ink else Color.White)
                            .tap { a.ref = if (del) a.ref.dropLast(1) else if (a.ref.length < 6) a.ref + c else a.ref }, Alignment.Center) {
                            if (del) Ico("back", Color.White, 24.dp, 2f) else Tx("$c", 24, Ink, DISP7, lh = 1f)
                        }
                    }
                }
            }
        }
        BigBtn("Find booking", PAD.padding(top = 18.dp), enabled = a.ref.length == 6) { a.loaded = true; k.go(Scr.Trip) }
        Column(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LinkTx("Demo · use a sample booking") { a.load(); k.go(Scr.Trip) }
        }
    }
}

// ---------------------------------------------------------------- trip
@Composable
fun AirTrip(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val a = k.air
    Scroll {
        Box(PAD.padding(top = 22.dp).fillMaxWidth().height(250.dp).clip(R4)) {
            Photo(R.drawable.air_cph, Modifier.fillMaxSize(), v = 0.1f)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x8C060807), 0.4f to Color(0x33060807), 1f to Color(0xE0060807))))
            Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.SpaceBetween) {
                Eyebrow("${FLIGHT.no} · today", Color.White)
                Eyebrow("Booking ${a.ref}", Color.White)
            }
            Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Bottom) {
                Column {
                    Tx(FLIGHT.from, 13, Color(0xE6FFFFFF), B5)
                    Tx(FLIGHT.fromCode, 76, Color.White, DISP, lh = 0.9f)
                }
                Row(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 26.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).height(1.5.dp).background(Color(0x99FFFFFF)))
                    Ico("right", Hi, 28.dp, 2.2f, Modifier.padding(horizontal = 8.dp))
                    Box(Modifier.weight(1f).height(1.5.dp).background(Color(0x99FFFFFF)))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Tx(FLIGHT.to, 13, Color(0xE6FFFFFF), B5)
                    Tx(FLIGHT.toCode, 76, Hi, DISP, lh = 0.9f)
                }
            }
        }
        Box(PAD.padding(top = 10.dp).clip(R4).background(Color.White)) {
            Row(Modifier.fillMaxWidth().height(78.dp)) {
                listOf("Departs" to FLIGHT.dep, "Boards" to FLIGHT.boards, "Gate" to FLIGHT.gate, "Arrives" to FLIGHT.arr).forEachIndexed { i, (l, v) ->
                    if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(Paper))
                    Column(Modifier.weight(1f).fillMaxHeight().padding(start = 14.dp), Arrangement.Center) {
                        Eyebrow(l)
                        Tx(v, 30, Ink, DISP7, lh = 1f, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }

        Disp("Travelling today", 34, modifier = PAD.padding(top = 26.dp, bottom = 12.dp))
        Column(PAD, Arrangement.spacedBy(8.dp)) {
            PAX.forEachIndexed { i, name ->
                Row(Modifier.fillMaxWidth().clip(R4).background(Color.White).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Initials(name)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Tx(name, 17, Ink, B7)
                        Tx("Seat ${a.seats[i]} · Economy · 1 checked bag included", 13, Mute, B4)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Ico("check", Ok, 18.dp, 2.4f)
                        Spacer(Modifier.width(6.dp))
                        Tx("Passport on file", 12, Ok, B6)
                    }
                }
            }
        }
        BigBtn("Check in 2 passengers", PAD.padding(top = 20.dp)) { k.go(Scr.Seats) }
    }
}

// ---------------------------------------------------------------- seats
@Composable
fun AirSeats(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val a = k.air
    Steps(0)
    Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 16.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
        Disp("Your seats", 52)
        Row(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            listOf(Color.White to "Free", Color(0xFFDFE2DF) to "Taken").forEach { (c, l) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).background(c, RoundedCornerShape(3.dp)).border(1.dp, Color(0xFF9AA39F), RoundedCornerShape(3.dp)))
                    Spacer(Modifier.width(6.dp)); Tx(l, 12, Mute, B5)
                }
            }
        }
    }
    // who the next seat you touch is for
    Box(Modifier.padding(start = 22.dp, end = 22.dp, top = 12.dp).clip(R4).border(1.5.dp, Ink, R4)) {
        CellRow(height = 62.dp, count = PAX.size) { i ->
            val on = a.paxSel == i
            Row(Modifier.weight(1f).fillMaxHeight().background(if (on) Ink else Paper).tap { a.paxSel = i }.padding(horizontal = 14.dp),
                Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column {
                    Tx(PAX[i], 15, if (on) Color.White else Ink, B7, maxLines = 1)
                    Tx(fee(seatFee(a.seats[i])), 12, if (on) Color(0xFFC9CFCB) else Mute, B4)
                }
                Tx(a.seats[i], 30, if (on) Hi else Ink, DISP7, lh = 1f)
            }
        }
    }

    Column(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.width(420.dp).clip(RoundedCornerShape(topStart = 80.dp, topEnd = 80.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
            .background(Color.White).padding(top = 34.dp, bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Eyebrow("Front of aircraft")
            Row(Modifier.padding(top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                SEAT_COLS.forEachIndexed { c, ch ->
                    if (c == 3) Spacer(Modifier.width(44.dp))
                    Tx("$ch", 12, Mute, B7, Modifier.width(56.dp), align = TextAlign.Center)
                }
            }
            SEAT_ROWS.forEach { r ->
                if (r == 8 || r == 10 || r == 12 || r == 14) Row(Modifier.width(380.dp).padding(top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val label = when (r) { 8 -> "Up front · \$12"; 12 -> "Exit row · extra legroom · \$18"; else -> "Standard · no charge" }
                    if (r == 12) Tx("EXIT", 10, Ok, B7, ls = 0.1f)
                    Box(Modifier.weight(1f).padding(horizontal = 8.dp).height(1.dp).background(Rule))
                    Tx(label, 11, Mute, WIDE, upper = true, ls = 0.1f)
                    Box(Modifier.weight(1f).padding(horizontal = 8.dp).height(1.dp).background(Rule))
                    if (r == 12) Tx("EXIT", 10, Ok, B7, ls = 0.1f)
                }
                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    SEAT_COLS.forEachIndexed { c, ch ->
                        if (c == 3) Tx("$r", 13, Mute, B6, Modifier.width(44.dp), align = TextAlign.Center)
                        Seat(a, "$r$ch") { seat ->
                            a.seats[a.paxSel] = seat
                            // move on to the next traveller once, so two touches seat two people
                            if (a.paxSel < PAX.size - 1 && a.seats[a.paxSel + 1] in BOOKED_SEATS) a.paxSel++
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }

    Box(Modifier.fillMaxWidth().background(Paper).padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 18.dp)) {
        BigBtn("Continue", trailing = fee(a.seatFees)) { k.go(Scr.Bags) }
    }
}

@Composable
private fun Seat(a: Air, seat: String, onPick: (String) -> Unit) {
    val who = a.seats.indexOf(seat)
    val taken = a.taken(seat)
    val price = seatFee(seat)
    val shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    Box(Modifier.padding(horizontal = 3.dp).size(50.dp, 44.dp).clip(shape)
        .background(when { who == a.paxSel -> Hi; who >= 0 -> Ink; taken -> Color(0xFFDFE2DF); else -> Color.White })
        .then(when {
            who == a.paxSel -> Modifier.border(2.dp, Ink, shape)
            who < 0 && !taken -> Modifier.border(1.5.dp, if (price > 0) Ink else Color(0xFF9AA39F), shape)
            else -> Modifier
        })
        .tap(who < 0 && !taken) { onPick(seat) }, Alignment.Center) {
        when {
            who >= 0 -> Tx(PAX[who].take(1), 17, if (who == a.paxSel) Ink else Color.White, B7, lh = 1f)
            !taken && price > 0 -> Tx("\$$price", 12, Ink, B7, lh = 1f)
            taken -> Ico("plus", Color(0xFFAEB5B0), 16.dp, 1.6f, Modifier.rotate(45f))
        }
    }
}

// ---------------------------------------------------------------- bags
@Composable
fun AirBags(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val a = k.air
    Steps(1)
    Scroll {
        Head("Bags", "Every ticket includes one cabin bag and one checked bag up to 23 kg.")
        Column(PAD.padding(top = 20.dp), Arrangement.spacedBy(8.dp)) {
            PAX.forEachIndexed { i, name ->
                Column(Modifier.fillMaxWidth().clip(R4).background(Color.White).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Initials(name)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Tx(name, 17, Ink, B7)
                            Tx("${1 + a.extraBags[i]} checked ${if (a.extraBags[i] == 0) "bag" else "bags"} · 1 cabin bag", 13, Mute, B4)
                        }
                        // one outline per bag going in the hold
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { repeat(1 + a.extraBags[i]) { n -> Ico("case", if (n == 0) Mute else Ink, 24.dp) } }
                    }
                    Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().height(1.dp).background(Paper))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Tx("Extra checked bags", 15, Ink, B6)
                            Tx("\$$BAG_PRICE each, up to 23 kg", 13, Mute, B4)
                        }
                        Stepper(a.extraBags[i], { a.extraBags[i] = it })
                    }
                }
            }
        }
        Row(PAD.padding(top = 12.dp).fillMaxWidth().height(IntrinsicSize.Min).background(Color.White)) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(Ink))
            Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Ico("case", Ink, 26.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Tx("Drop checked bags at counters 12 to 14", 16, Ink, B7)
                    Tx("Show your boarding pass there. The tag is printed and fitted for you.", 14, Mute, B4, lh = 1.4f)
                }
            }
        }
        BigBtn("Continue", PAD.padding(top = 20.dp), trailing = fee(a.bagFees)) { k.go(Scr.Extras) }
    }
}

// ---------------------------------------------------------------- extras
@Composable
fun AirExtras(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val a = k.air
    Steps(2)
    Scroll {
        Head("Anything\nelse?", "Prices are per person and apply to both travellers.")
        Column(PAD.padding(top = 20.dp), Arrangement.spacedBy(8.dp)) {
            EXTRAS.forEach { e ->
                val on = e.key in a.extras
                Row(Modifier.fillMaxWidth().clip(R4).background(Color.White).border(if (on) 2.5.dp else 1.5.dp, if (on) Ink else Rule, R4)
                    .tap { if (on) a.extras.remove(e.key) else a.extras.add(e.key) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).background(if (on) Hi else Paper, R4), Alignment.Center) { Ico(e.icon, Ink, 28.dp, 1.6f) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Tx(e.title, 18, Ink, B7)
                        Tx(e.sub, 14, Mute, B4, lh = 1.35f)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Tx(money(e.price), 28, Ink, DISP7, lh = 1f)
                        Box(Modifier.padding(top = 8.dp).size(26.dp).background(if (on) Ink else Color.White, R4).border(2.dp, if (on) Ink else Color(0xFF9AA39F), R4), Alignment.Center) {
                            if (on) Ico("check", Hi, 18.dp, 2.6f)
                        }
                    }
                }
            }
        }
        BigBtn(if (a.extras.isEmpty()) "No thanks, continue" else "Continue", PAD.padding(top = 20.dp)) { k.go(Scr.Review) }
    }
}

// ---------------------------------------------------------------- review
@Composable
fun AirReview(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val a = k.air
    Steps(3)
    Scroll {
        Head("Check and\nconfirm")
        Column(PAD.padding(top = 18.dp).fillMaxWidth().clip(R4).background(Color.White).padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Tx("${FLIGHT.from} to ${FLIGHT.to}", 17, Ink, B7)
                Tx("${FLIGHT.no} · ${FLIGHT.dep}", 14, Mute, B5)
            }
            PAX.forEachIndexed { i, name ->
                Box(Modifier.padding(vertical = 12.dp).fillMaxWidth().height(1.dp).background(Paper))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Tx(name, 15, Ink, B6)
                        Tx("${1 + a.extraBags[i]} checked ${if (a.extraBags[i] == 0) "bag" else "bags"}", 13, Mute, B4)
                    }
                    Eyebrow("Seat")
                    Spacer(Modifier.width(8.dp))
                    Tx(a.seats[i], 30, Ink, DISP7, lh = 1f)
                }
            }
        }
        Column(PAD.padding(top = 14.dp)) {
            if (a.seatFees > 0) SumRow("Seats", money(a.seatFees))
            if (a.bagFees > 0) SumRow("Extra bags × ${a.extraBags.sum()}", money(a.bagFees))
            EXTRAS.filter { it.key in a.extras }.forEach { SumRow("${it.title} × ${PAX.size}", money(it.price * PAX.size)) }
            if (a.total == 0) SumRow("Check-in", "No charge")
            TotalRow("To pay", money(a.total))
        }
        Row(PAD.padding(top = 18.dp).fillMaxWidth().clip(R4).background(Color.White).border(if (a.declared) 2.5.dp else 1.5.dp, if (a.declared) Ink else Rule, R4)
            .tap { a.declared = !a.declared }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).background(if (a.declared) Ink else Color.White, R4).border(2.dp, if (a.declared) Ink else Color(0xFF9AA39F), R4), Alignment.Center) {
                if (a.declared) Ico("check", Hi, 20.dp, 2.6f)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Tx("Our bags are safe to fly", 16, Ink, B7)
                Tx("No power banks or spare batteries in checked bags, nothing flammable, no gas canisters.", 13, Mute, B4, lh = 1.4f)
            }
        }
        if (a.total > 0) BigBtn("Pay and check in", PAD.padding(top = 18.dp), trailing = money(a.total), enabled = a.declared) { k.go(Scr.Pay) }
        else BigBtn("Check in", PAD.padding(top = 18.dp), enabled = a.declared) { k.go(Scr.Done, push = false) }
    }
}

// ---------------------------------------------------------------- done
@Composable
fun AirDone(k: Kiosk) {
    var n by remember { mutableIntStateOf(30) }
    LaunchedEffect(Unit) { while (n > 0) { delay(1000); n-- }; k.restart() }
    val a = k.air
    Column(Modifier.fillMaxSize().background(Hi).verticalScroll(rememberScrollState())) {
        Column(PAD.padding(top = 34.dp)) {
            Eyebrow(if (a.total > 0) "Paid ${money(a.total)} · ${FLIGHT.no}" else FLIGHT.no, Ink)
            Disp("You are\nchecked in", 86, modifier = Modifier.padding(top = 8.dp))
        }
        PAX.forEachIndexed { i, name ->
            Row(PAD.padding(top = if (i == 0) 22.dp else 8.dp).fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(6.dp)).background(Color.White)) {
                Column(Modifier.weight(1f).padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Eyebrow("Boarding pass")
                        Eyebrow("${FLIGHT.fromCode} → ${FLIGHT.toCode}", Ink)
                    }
                    Disp(name, 36, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        listOf("Seat" to a.seats[i], "Gate" to FLIGHT.gate, "Boards" to FLIGHT.boards,
                            "Group" to if ("prio" in a.extras) "1" else "3").forEach { (l, v) ->
                            Column { Eyebrow(l); Tx(v, 27, Ink, DISP7, lh = 1f, modifier = Modifier.padding(top = 5.dp)) }
                        }
                    }
                }
                Box(Modifier.width(1.5.dp).fillMaxHeight().padding(vertical = 10.dp).background(Rule))
                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    FakeQr(Modifier.size(92.dp))
                    Tx("Scan to keep\non your phone", 11, Mute, B5, Modifier.padding(top = 6.dp), align = TextAlign.Center, lh = 1.25f)
                }
            }
        }
        Column(PAD.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color.White)) {
            TicketRow("case", "Bag drop at counters 12 to 14", "${PAX.size + a.extraBags.sum()} bags to drop. Closes at 13:50.")
            TicketRow("walk", "Gate ${FLIGHT.gate} is a 9 minute walk", "After security turn left. Security wait now: " + if ("fast" in a.extras) "2 minutes, fast track." else "6 minutes.")
            if ("lounge" in a.extras) TicketRow("cup", "Lounge next to gate B20", "Show your boarding pass at the door.")
        }
        BigBtn("Done", PAD.padding(top = 14.dp, bottom = 22.dp), trailing = "$n", bg = Ink, fg = Color.White) { k.restart() }
    }
}
