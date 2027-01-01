package aio.kiosk.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// ---------------------------------------------------------------- sample data
private const val COPAY = 25
private val Alarm = Color(0xFFB3261E)

private class Dept(val name: String, val floor: String, val area: String, val wait: Int)

private val DEPTS = listOf(
    Dept("General medicine", "1", "Area B", 12), Dept("Blood tests", "1", "Area C", 5),
    Dept("X-ray and imaging", "G", "Area A", 20), Dept("Vaccination", "1", "Area D", 8),
    Dept("Children's clinic", "2", "Area E", 15), Dept("Heart clinic", "2", "Area F", 10),
    Dept("Physiotherapy", "3", "Area G", 5), Dept("Pharmacy", "G", "By the exit", 4),
)

private class Reason(val icon: String, val title: String, val wait: Int)

private val REASONS = listOf(
    Reason("heat", "Cold, flu or fever", 35), Reason("plaster", "Minor injury", 40),
    Reason("needle", "Vaccination", 8), Reason("drop", "Blood test", 5),
    Reason("pill", "Prescription", 15), Reason("chat", "Something else", 45),
)

private val QUESTIONS = listOf(
    "Fever, cough or a rash in the last 2 days?" to "If yes, we seat you in a separate area.",
    "Any new medicines since your last visit?" to "Include anything bought without a prescription.",
    "Any new allergies?" to "To medicines, food, latex or anything else.",
)

val CARE_SLIDES = listOf(
    listOf("Skip", "the front desk.", "Check in for your appointment here in about a minute."),
    listOf("Called by", "number.", "Your name and the reason for your visit are never shown in the waiting room."),
    listOf("Seen", "on time.", "We tell you where to sit and how long the wait is before you leave this screen."),
)
val CARE_IMG = listOf(R.drawable.hc_talk to 0.2f, R.drawable.hc_pink to 0.6f, R.drawable.hc_smile to -0.2f)
const val CARE_TICKER = "General medicine: 12 minute wait   ◆   Walk-in vaccination: floor 1, area D   ◆   " +
    "Pharmacy open until 20:00   ◆   Masks are at the entrance   ◆   Need help? The front desk is one tap away   ◆   "

/** One patient's check-in. Nothing here outlives the session. */
class Care {
    var dob by mutableStateOf("")
    var last4 by mutableStateOf("")
    var loaded by mutableStateOf(false)
    /** Index into the walk-in reasons, or null when there is an appointment. */
    var reason by mutableStateOf<Int?>(null)
    val answers = mutableStateListOf<Boolean?>(null, null, null)
    var agreed by mutableStateOf(false)
    var payNow by mutableStateOf(true)
    var ticket by mutableStateOf("C-047")

    val total get() = if (payNow) COPAY else 0
    val symptoms get() = answers[0] == true
    val dobOk: Boolean get() {
        if (dob.length < 8) return false
        val month = dob.take(2).toInt()
        val day = dob.substring(2, 4).toInt()
        val year = dob.takeLast(4).toInt()
        return runCatching { java.time.LocalDate.of(year, month, day) }.getOrNull()
            ?.let { year >= 1900 && !it.isAfter(java.time.LocalDate.now()) } ?: false
    }

    fun load() {
        dob = "04121988"; last4 = "0142"
        enter()
    }

    fun enter() {
        ticket = (if (reason == null) "C-" else "W-") + (30..98).random().toString().padStart(3, '0')
        loaded = true
    }

    fun key(k: String) {
        if (k == "del") { if (last4.isNotEmpty()) last4 = last4.dropLast(1) else dob = dob.dropLast(1) }
        else if (dob.length < 8) dob += k
        else if (dobOk && last4.length < 4) last4 += k
    }

    fun reset() {
        dob = ""; last4 = ""; loaded = false; reason = null; agreed = false; payNow = true
        for (i in answers.indices) answers[i] = null
    }
}

// ---------------------------------------------------------------- shared bits
/** Always one touch away for anyone who should not be queueing at a kiosk. */
@Composable
private fun UrgentBar(k: Kiosk, modifier: Modifier = Modifier) =
    Row(modifier.fillMaxWidth().clip(R4).background(Alarm).tap { k.ov = Ov.Urgent }.padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Ico("alert", Color.White, 32.dp, 2f)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Tx("Chest pain, trouble breathing, heavy bleeding?", 17, Color.White, B7, lh = 1.2f)
            Tx("Do not check in. Touch here now.", 14, Color.White, B5, Modifier.padding(top = 2.dp))
        }
        Ico("right", Color.White, 26.dp, 2f)
    }

/** One box per digit, in groups. */
@Composable
private fun Digits(value: String, groups: List<Int>, hints: String, active: Boolean) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
        var n = 0
        groups.forEachIndexed { g, len ->
            if (g > 0) Spacer(Modifier.width(10.dp))
            repeat(len) {
                val i = n++
                val next = active && i == value.length
                Box(Modifier.size(54.dp, 66.dp).clip(R4).background(Color.White)
                    .border(if (next) 2.5.dp else 1.5.dp, if (next || i < value.length) Ink else Rule, R4), Alignment.Center) {
                    if (i < value.length) Tx("${value[i]}", 36, Ink, DISP7, lh = 1f)
                    else Tx("${hints[i]}", 22, Color(0xFFA9B1AD), DISP7, lh = 1f)
                }
            }
        }
    }

// ---------------------------------------------------------------- home
@Composable
fun CareHome(k: Kiosk) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    Box(Modifier.fillMaxWidth().height(410.dp)) {
        Box(Modifier.fillMaxWidth().height(374.dp)) {
            Photo(R.drawable.hc_lobby, Modifier.fillMaxSize(), h = 0.7f)
            // the lobby is almost white, so it needs more than the usual shade behind the headline
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color(0xD9060807), 0.55f to Color(0x80060807), 1f to Color(0x26060807))))
            Box(Modifier.fillMaxSize().background(PhotoShade))
            Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Logo(k, Color.White)
                Eyebrow("Main entrance", Color.White)
            }
            Column(Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 56.dp)) {
                Disp("Good to", 92, Color.White)
                Tx("see you.", 70, Hi, SERIF, lh = 0.98f)
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(horizontal = 22.dp).fillMaxWidth().height(72.dp)
            .shadow(14.dp, R4).background(Hi, R4).tap { k.care.reason = null; k.go(Scr.Who) }.padding(horizontal = 22.dp),
            Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Tx("I have an appointment", 29, Ink, DISP7, upper = true, lh = 1f)
            Ico("right", Ink, 28.dp, 2f)
        }
    }
    Row(Modifier.padding(start = 22.dp, end = 22.dp, top = 12.dp), Arrangement.spacedBy(10.dp)) {
        listOf(Triple("walk", "No appointment", "Join the walk-in queue") to Scr.WalkIn,
            Triple("map", "Find a clinic", "Floors and waiting areas") to Scr.Places).forEach { (t, to) ->
            Column(Modifier.weight(1f).height(118.dp).clip(R4).background(Color.White).tap { k.go(to) }.padding(14.dp), Arrangement.SpaceBetween) {
                Ico(t.first, Ink, 30.dp, 1.6f)
                Column {
                    Tx(t.second, 24, Ink, DISP7, upper = true, lh = 1f)
                    Tx(t.third, 13, Mute, B5, Modifier.padding(top = 4.dp), maxLines = 1)
                }
            }
        }
    }
    UrgentBar(k, Modifier.padding(start = 22.dp, end = 22.dp, top = 10.dp).fillMaxWidth())
    Disp("Waiting now", 34, modifier = Modifier.padding(start = 22.dp, top = 26.dp, bottom = 12.dp))
    Column(Modifier.padding(start = 22.dp, end = 22.dp, bottom = 26.dp).fillMaxWidth().clip(R4).background(Ink).padding(horizontal = 16.dp)) {
        DEPTS.take(4).forEachIndexed { i, d ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(DarkLine))
            Row(Modifier.fillMaxWidth().height(50.dp), verticalAlignment = Alignment.CenterVertically) {
                Tx(d.name, 16, Color.White, B6, Modifier.width(172.dp), maxLines = 1)
                Box(Modifier.weight(1f).height(6.dp).background(DarkLine)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(d.wait / 30f).background(Hi))
                }
                Tx("${d.wait} min", 22, Color.White, DISP7, Modifier.padding(start = 16.dp).width(64.dp), lh = 1f)
            }
        }
    }
}

// ---------------------------------------------------------------- walk in
@Composable
fun CareWalkIn(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    Scroll {
        Head("What do you\nneed today?", "Pick the closest one. You can explain the rest in private.")
        UrgentBar(k, PAD.padding(top = 18.dp))
        Column(PAD.padding(top = 10.dp), Arrangement.spacedBy(10.dp)) {
            REASONS.indices.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { i ->
                        val r = REASONS[i]
                        Column(Modifier.weight(1f).height(150.dp).clip(R4).background(Color.White)
                            .tap { k.care.reason = i; k.go(Scr.Who) }.padding(16.dp), Arrangement.SpaceBetween) {
                            Ico(r.icon, Ink, 38.dp, 1.5f)
                            Column {
                                Tx(r.title, 25, Ink, DISP7, upper = true, lh = 1f)
                                Tx("About ${r.wait} minutes", 14, Mute, B5, Modifier.padding(top = 5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- identify
@Composable
fun CareWho(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val c = k.care
    val badDate = c.dob.length == 8 && !c.dobOk
    Scroll {
        Head("Find your\nrecord", "Two details only you know. We do not show your name until they match.", size = 60)
        Row(PAD.padding(top = 18.dp, bottom = 8.dp).fillMaxWidth(), Arrangement.SpaceBetween) {
            Eyebrow("Date of birth · month, day, year")
            if (badDate) Tx("Check this date", 13, Alarm, B7, lh = 1f)
        }
        Box(PAD) { Digits(c.dob, listOf(2, 2, 4), "MMDDYYYY", c.dob.length < 8 || badDate) }
        Eyebrow("Last 4 digits of your mobile number", modifier = PAD.padding(top = 16.dp, bottom = 8.dp))
        Box(PAD) { Digits(c.last4, listOf(4), "0000", c.dobOk) }
        Keypad(PAD.padding(top = 18.dp), 62.dp) { c.key(it) }
        BigBtn("Continue", PAD.padding(top = 14.dp), enabled = c.dobOk && c.last4.length == 4) { c.enter(); next(k) }
        Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LinkTx("Demo · use a sample patient") { c.load(); next(k) }
        }
    }
}

/** Walk-ins have no appointment to confirm. */
private fun next(k: Kiosk) = k.go(if (k.care.reason == null) Scr.Visit else Scr.Ask)

// ---------------------------------------------------------------- appointment
@Composable
fun CareVisit(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val c = k.care
    Steps(0)
    Scroll {
        Head("Hello, Sam")
        Row(PAD.padding(top = 18.dp).fillMaxWidth().height(272.dp).clip(R4).background(Color.White)) {
            Photo(R.drawable.hc_doctor, Modifier.width(206.dp).fillMaxHeight(), v = -0.5f)
            Column(Modifier.weight(1f).fillMaxHeight().padding(18.dp)) {
                Eyebrow("Today at")
                Tx("10:40", 84, Ink, DISP, lh = 0.95f, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.weight(1f))
                Tx("Dr. Maya Lindqvist", 20, Ink, B7, lh = 1.2f)
                Tx("General medicine", 15, Mute, B4)
                Tx("Floor 1 · Area B", 15, Mute, B4)
            }
        }
        Disp("Still correct?", 34, modifier = PAD.padding(top = 26.dp, bottom = 12.dp))
        Column(PAD.fillMaxWidth().clip(R4).background(Color.White)) {
            TicketRow("phone", "Mobile ending ${c.last4}", "We text this number if the wait changes.")
            TicketRow("home", "Address on Harbour Street", "House number hidden on this screen.")
            TicketRow("star", "Insurance: Northway, ending 881", "Valid today.")
        }
        BigBtn("Yes, all correct", PAD.padding(top = 18.dp)) { k.go(Scr.Ask) }
        BigBtn("Something has changed", PAD.padding(top = 8.dp), bg = Paper, outline = true, center = true, height = 56, size = 21) { k.ov = Ov.Help }
    }
}

// ---------------------------------------------------------------- questions
@Composable
fun CareAsk(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val c = k.care
    Steps(1)
    Scroll {
        Head("Three quick\nquestions", "Only your care team sees the answers.")
        Column(PAD.padding(top = 20.dp), Arrangement.spacedBy(10.dp)) {
            QUESTIONS.forEachIndexed { i, (q, why) ->
                Column(Modifier.fillMaxWidth().clip(R4).background(Color.White).padding(16.dp)) {
                    Tx(q, 20, Ink, B7, lh = 1.25f)
                    Tx(why, 14, Mute, B4, Modifier.padding(top = 2.dp, bottom = 14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("No" to false, "Yes" to true).forEach { (label, v) ->
                            val on = c.answers[i] == v
                            Box(Modifier.weight(1f).height(58.dp).clip(R4).background(if (on) Ink else Color.White)
                                .border(1.5.dp, Ink, R4).tap { c.answers[i] = v }, Alignment.Center) {
                                Tx(label, 25, if (on) Hi else Ink, DISP7, upper = true, lh = 1f)
                            }
                        }
                    }
                }
            }
        }
        BigBtn("Continue", PAD.padding(top = 18.dp), enabled = c.answers.all { it != null }) { k.go(Scr.Agree) }
    }
}

// ---------------------------------------------------------------- consent and co-pay
@Composable
fun CareAgree(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    val c = k.care
    Steps(2)
    Scroll {
        Head("Almost\ndone")
        Row(PAD.padding(top = 20.dp).fillMaxWidth().clip(R4).background(Color.White).border(if (c.agreed) 2.5.dp else 1.5.dp, if (c.agreed) Ink else Rule, R4)
            .tap { c.agreed = !c.agreed }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).background(if (c.agreed) Ink else Color.White, R4).border(2.dp, if (c.agreed) Ink else Color(0xFF9AA39F), R4), Alignment.Center) {
                if (c.agreed) Ico("check", Hi, 22.dp, 2.6f)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Tx("I agree to be treated today", 18, Ink, B7)
                Tx("And to my records being shared with the people treating me. You can change your mind at any time.", 14, Mute, B4, lh = 1.4f)
            }
        }
        Row(PAD.padding(top = 28.dp).fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
            Column {
                Disp("Co-pay", 34)
                Tx("Your share of today's visit", 14, Mute, B4, Modifier.padding(top = 4.dp))
            }
            Tx(money(COPAY), 58, Ink, DISP, lh = 1f)
        }
        Row(PAD.padding(top = 14.dp), Arrangement.spacedBy(10.dp)) {
            listOf(Triple(true, "Pay now", "Card or phone, here"), Triple(false, "Pay later", "At the desk on your way out")).forEach { (now, title, sub) ->
                val on = c.payNow == now
                Column(Modifier.weight(1f).height(104.dp).clip(R4).background(if (on) Ink else Color.White).border(1.5.dp, Ink, R4)
                    .tap { c.payNow = now }.padding(16.dp), Arrangement.SpaceBetween) {
                    Tx(title, 28, if (on) Hi else Ink, DISP7, upper = true, lh = 1f)
                    Tx(sub, 14, if (on) Color(0xFFC9CFCB) else Mute, B5)
                }
            }
        }
        BigBtn(if (c.payNow) "Pay and check in" else "Check in", PAD.padding(top = 22.dp),
            trailing = if (c.payNow) money(COPAY) else null, enabled = c.agreed) { k.go(if (c.payNow) Scr.Pay else Scr.Done) }
    }
}

// ---------------------------------------------------------------- directory
@Composable
fun CarePlaces(k: Kiosk) = Column(Modifier.fillMaxSize()) {
    TopBar(k)
    Scroll {
        Head("Find a clinic", "You are on the ground floor. Lifts are behind this screen.")
        Spacer(Modifier.height(10.dp))
        listOf("3", "2", "1", "G").forEach { f ->
            Row(PAD.padding(top = 10.dp).fillMaxWidth().clip(R4).background(Color.White), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(96.dp).height((DEPTS.count { it.floor == f } * 60).coerceAtLeast(84).dp).background(if (f == "G") Hi else Ink), Alignment.Center) {
                    Tx(f, 62, if (f == "G") Ink else Color.White, DISP, lh = 1f)
                }
                Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                    DEPTS.filter { it.floor == f }.forEachIndexed { i, d ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Paper))
                        Row(Modifier.fillMaxWidth().height(59.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column {
                                Tx(d.name, 17, Ink, B7)
                                Tx(d.area, 13, Mute, B4)
                            }
                            Tx("${d.wait} min wait", 14, Mute, B5)
                        }
                    }
                }
            }
        }
        BigBtn("Check in", PAD.padding(top = 18.dp)) { k.care.reason = null; k.go(Scr.Who) }
    }
}

// ---------------------------------------------------------------- done
@Composable
fun CareDone(k: Kiosk) {
    var n by remember { mutableIntStateOf(20) }
    LaunchedEffect(Unit) { while (n > 0) { delay(1000); n-- }; k.restart() }
    val c = k.care
    val walkIn = c.reason?.let(REASONS::get)
    val (area, floor) = when {
        c.symptoms -> "Area H" to "Ground floor, left of the entrance"
        walkIn?.icon == "needle" -> "Area D" to "Floor 1, right of the lifts"
        walkIn?.icon == "drop" -> "Area C" to "Floor 1, left of the lifts"
        else -> "Area B" to "Floor 1, straight ahead from the lifts"
    }
    Column(Modifier.fillMaxSize().background(Hi).verticalScroll(rememberScrollState())) {
        Column(PAD.padding(top = 36.dp)) {
            Eyebrow(if (c.payNow) "Paid ${money(COPAY)}" else "Co-pay ${money(COPAY)} due at the desk", Ink)
            Disp("You are\nchecked in", 86, modifier = Modifier.padding(top = 8.dp))
        }
        Column(PAD.padding(top = 22.dp).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color.White)) {
            Row(Modifier.fillMaxWidth().padding(22.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                Column {
                    Eyebrow("We call this number")
                    Tx(c.ticket, 112, Ink, DISP, lh = 0.9f, modifier = Modifier.padding(top = 8.dp))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Eyebrow("About")
                    Tx("${walkIn?.wait ?: 12} min", 48, Ink, DISP7, lh = 1f, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Rule))
            if (c.symptoms) TicketRow("alert", "Please put on a mask", "They are on the stand next to this screen.")
            TicketRow("map", "Wait in $area", "$floor.")
            TicketRow("phone", "Your number is on its way by text", "Sent to the mobile ending ${c.last4}. We text again when you are next.")
        }
        BigBtn("Done", PAD.padding(top = 16.dp, bottom = 22.dp), trailing = "$n", bg = Ink, fg = Color.White) { k.restart() }
    }
}
