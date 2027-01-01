package aio.kiosk.demo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The vertical being shown. Each has its own sample brand and accent colour. */
enum class Mode(val label: String, val brand: String, val accent: Long) {
    Retail("Retail", "KESTREL", 0xFFFFD60A), Airline("Airline", "TERN", 0xFFFF6A3D),
    Health("Healthcare", "LINDEN", 0xFF7BE0C3)
}

/** [mode] is null for screens every vertical has. */
enum class Scr(val label: String, val mode: Mode? = null) {
    Attract("Idle loop"), Home("Home"),
    Browse("Browse", Mode.Retail), Product("Product", Mode.Retail), Price("Price check", Mode.Retail),
    Offers("Offers", Mode.Retail), Member("Member sign-in", Mode.Retail), Bag("Bag", Mode.Retail),
    Fulfil("Collect / deliver", Mode.Retail), Contact("Receipt number", Mode.Retail),
    Find("Find booking", Mode.Airline), Trip("Trip", Mode.Airline), Seats("Seats", Mode.Airline),
    Bags("Bags", Mode.Airline), Extras("Extras", Mode.Airline), Review("Review", Mode.Airline),
    Flights("Departures", Mode.Airline),
    Who("Identify", Mode.Health), Visit("Appointment", Mode.Health), Ask("Questions", Mode.Health),
    Agree("Consent", Mode.Health), WalkIn("Walk in", Mode.Health), Places("Directory", Mode.Health),
    Pay("Pay"), Done("Done")
}

/** Where one size of a product can come from. */
enum class Src(val label: String) {
    Here("In this store"), Near("From Riverside store"), Online("From the online warehouse")
}

enum class Ov { Help, Urgent, Idle, Presenter }
enum class TapState { Idle, Busy, Ok }

const val NEAR = -1
const val ONLINE = -2
fun srcOf(stock: Int) = when {
    stock > 0 -> Src.Here
    stock == NEAR -> Src.Near
    else -> Src.Online
}

class Colour(val name: String, val img: Int)

/** [sizes] maps a size label to units on the shelf here, or [NEAR] / [ONLINE]. */
class Product(
    val id: Int, val name: String, val cat: String, val price: Int, val member: Int?,
    val imgs: List<Int>, val aisle: Int, val blurb: String,
    val sizes: List<Pair<String, Int>>, val colours: List<Colour> = emptyList(),
) {
    val hasHere get() = sizes.any { it.second > 0 }
    val best get() = when {
        hasHere -> Src.Here
        sizes.any { it.second == NEAR } -> Src.Near
        else -> Src.Online
    }
    val oneSize get() = sizes.size == 1
}

data class Line(val pid: Int, val img: Int, val opt: String, val src: Src, val qty: Int)

val CATS = listOf("All" to "All", "Sneakers" to "Sneakers", "Bags" to "Bags", "Extras" to "Accessories")
fun catName(key: String) = CATS.first { it.first == key }.second

val PRODUCTS = listOf(
    Product(1, "Dune Foam Runner", "Sneakers", 148, 128,
        listOf(R.drawable.p_14174469, R.drawable.p_14174472, R.drawable.p_14212624), 4,
        "Moulded foam sole, breathable mesh upper, reflective details. Runs true to size.",
        listOf("6" to 2, "7" to NEAR, "8" to 3, "9" to 1, "10" to ONLINE, "11" to ONLINE)),
    Product(2, "Court High", "Sneakers", 135, 119, listOf(R.drawable.p_5413294), 4,
        "Leather high-top with a padded collar and cupsole.",
        listOf("6" to 1, "7" to 2, "8" to NEAR, "9" to 3, "10" to NEAR, "11" to ONLINE),
        listOf(Colour("Pine", R.drawable.p_5413294), Colour("Royal", R.drawable.p_5710077))),
    Product(3, "Cloud Knit Runner", "Sneakers", 95, 85, listOf(R.drawable.p_5526492), 5,
        "One-piece knit upper and a cushioned midsole for all-day wear.",
        listOf("6" to 1, "7" to 4, "8" to NEAR, "9" to 2, "10" to ONLINE, "11" to ONLINE)),
    Product(4, "Day Pack 18 L", "Bags", 79, null, listOf(R.drawable.p_41101589), 10,
        "Water-repellent shell, padded laptop sleeve, two outer pockets.",
        listOf("One size" to 5)),
    Product(5, "Retro Track", "Sneakers", 89, null, listOf(R.drawable.p_6748330), 5,
        "Seventies running shape with a gum sole and suede overlays.",
        listOf("5" to 2, "6" to 3, "7" to NEAR, "8" to 1, "9" to ONLINE)),
    Product(6, "Rosa Cat-Eye Sunglasses", "Extras", 64, null, listOf(R.drawable.p_40474280), 12,
        "Polarised lenses, acetate frame, hard case included.",
        listOf("One size" to 3)),
    Product(7, "Court Low", "Sneakers", 110, null, listOf(R.drawable.p_5710082), 4,
        "Low-cut leather court shoe in cherry and white.",
        listOf("7" to 1, "8" to 2, "9" to NEAR, "10" to NEAR)),
    Product(8, "Steel Field Watch", "Extras", 120, null, listOf(R.drawable.p_20197657), 12,
        "Quartz movement, mineral glass, brushed steel bracelet.",
        listOf("One size" to ONLINE)),
    Product(9, "Quilted Tote", "Bags", 42, 36, listOf(R.drawable.p_22432987), 10,
        "Quilted body with long handles. Fits a 13-inch laptop.",
        listOf("One size" to NEAR)),
    Product(10, "Canvas High", "Sneakers", 65, null, listOf(R.drawable.p_30128844), 5,
        "Classic canvas high-top with a vulcanised sole.",
        listOf("6" to 3, "7" to 2, "8" to 4, "9" to 1, "10" to 2, "11" to NEAR)),
    Product(11, "Bamboo Wayfarer", "Extras", 48, null, listOf(R.drawable.p_25389283), 12,
        "Mirrored blue lenses with bamboo arms.",
        listOf("One size" to 6)),
)

fun money(v: Int) = "$$v"
fun money(v: Double) = if (v % 1.0 == 0.0) "$${v.toInt()}" else "$%.2f".format(v)
fun phoneFmt(p: String) = listOf(p.take(3), p.drop(3).take(3), p.drop(6)).filter { it.isNotEmpty() }.joinToString(" ")

/** Everything the screens read and change. One instance for the life of the activity. */
class Kiosk(private val scope: CoroutineScope) {
    var scr by mutableStateOf(Scr.Attract)
        private set
    var mode by mutableStateOf(Mode.Retail)
        private set
    val air = Air()
    val care = Care()
    var onMode: (Mode) -> Unit = {}
    private val hist = ArrayDeque<Scr>()

    var cat by mutableStateOf("All")
    var pid by mutableIntStateOf(1)
    var gi by mutableIntStateOf(0)
    var colour by mutableIntStateOf(0)
    var size by mutableStateOf<String?>(null)
    val bag = mutableStateListOf<Line>()
    var member by mutableStateOf(false)
    var deliver by mutableStateOf(false)
    var phone by mutableStateOf("")
    var mphone by mutableStateOf("")
    var reach by mutableStateOf(false)
    var hereOnly by mutableStateOf(false)
    var ov by mutableStateOf<Ov?>(null)
    var tap by mutableStateOf(TapState.Idle)
    var scan by mutableStateOf<Int?>(null)
    var order by mutableStateOf("A-2731")
    var toast by mutableStateOf<String?>(null)
    var toastId by mutableIntStateOf(0)

    /** True when the device has an NFC reader and it is switched on. */
    var nfcOn by mutableStateOf(false)
    var lastTouch = System.currentTimeMillis()
    var onApproved: () -> Unit = {}

    val product get() = PRODUCTS.first { it.id == pid }
    fun price(p: Product) = if (member && p.member != null) p.member else p.price
    val count get() = bag.sumOf { it.qty }
    val sub get() = bag.sumOf { price(prod(it.pid)) * it.qty }
    val full get() = bag.sumOf { prod(it.pid).price * it.qty }
    val ships get() = deliver || bag.any { it.src != Src.Here }
    val delivery get() = if (ships && sub < 50) 4.9 else 0.0
    val total get() = sub + delivery
    val payTotal get() = when (mode) {
        Mode.Retail -> total
        Mode.Airline -> air.total.toDouble()
        Mode.Health -> care.total.toDouble()
    }

    fun switchTo(m: Mode) {
        mode = m
        accent = androidx.compose.ui.graphics.Color(m.accent)
        onMode(m)
        restart()
    }

    fun prod(id: Int) = PRODUCTS.first { it.id == id }
    fun touched() { lastTouch = System.currentTimeMillis() }

    fun say(msg: String) { toast = msg; toastId++ }

    fun go(to: Scr, push: Boolean = true) {
        if (to == Scr.Attract) return restart()
        if (push && scr != to && scr != Scr.Attract) hist.addLast(scr)
        // Jumping straight to checkout from the presenter panel needs something in the bag.
        if (to.mode != null && to.mode != mode) return
        if (mode == Mode.Retail && to in listOf(Scr.Fulfil, Scr.Contact, Scr.Pay, Scr.Done) && bag.isEmpty()) demoBag()
        if (mode == Mode.Airline && to !in listOf(Scr.Home, Scr.Find, Scr.Flights) && !air.loaded) air.load()
        if (mode == Mode.Health) {
            if (to !in listOf(Scr.Home, Scr.Who, Scr.WalkIn, Scr.Places) && !care.loaded) care.load()
            if (to == Scr.Pay) care.payNow = true
        }
        ov = null
        tap = TapState.Idle
        scr = to
    }

    fun back() = go(hist.removeLastOrNull() ?: Scr.Home, push = false)

    fun restart() {
        hist.clear(); bag.clear()
        cat = "All"; pid = 1; gi = 0; colour = 0; size = null
        member = false; deliver = false; phone = ""; mphone = ""; hereOnly = false
        ov = null; tap = TapState.Idle; scan = null
        air.reset()
        care.reset()
        scr = Scr.Attract
    }

    fun open(id: Int) { pid = id; gi = 0; colour = 0; size = null; go(Scr.Product) }

    fun addToBag() {
        val p = product
        val key = if (p.oneSize) p.sizes[0].first else size ?: return
        val src = srcOf(p.sizes.first { it.first == key }.second)
        val opt = listOfNotNull(
            p.colours.getOrNull(colour)?.name,
            if (p.oneSize) null else "Size $key",
        ).joinToString(" · ").ifEmpty { "One size" }
        val img = p.colours.getOrNull(colour)?.img ?: p.imgs[0]
        val i = bag.indexOfFirst { it.pid == p.id && it.opt == opt }
        if (i >= 0) bag[i] = bag[i].copy(qty = bag[i].qty + 1) else bag.add(Line(p.id, img, opt, src, 1))
        say("Added to your bag")
    }

    fun qty(i: Int, d: Int) {
        val l = bag[i]
        if (l.qty + d <= 0) bag.removeAt(i) else bag[i] = l.copy(qty = l.qty + d)
    }

    fun signIn() {
        member = true
        if (mphone.isNotEmpty() && phone.isEmpty()) phone = mphone
    }

    private fun demoBag() {
        bag.add(Line(1, R.drawable.p_14174469, "Size 8", Src.Here, 1))
        bag.add(Line(2, R.drawable.p_5413294, "Pine · Size 8", Src.Near, 1))
    }

    /** A card or phone touched the reader, or the presenter touched the mark on screen. */
    fun cardTap() {
        touched()
        if (scr != Scr.Pay) {
            if (ov == null) say(if (mode == Mode.Retail) "Card tap is for payment. Go to checkout to pay." else "Card tap is for payment. You can pay at the last step.")
            return
        }
        if (tap != TapState.Idle) return
        tap = TapState.Busy
        scope.launch {
            delay(900)
            tap = TapState.Ok
            onApproved()
            delay(1000)
            order = "A-" + (2000..2899).random()
            go(Scr.Done, push = false)
        }
    }
}
