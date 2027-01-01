package aio.kiosk.demo

import android.media.AudioManager
import android.media.ToneGenerator
import android.nfc.NfcAdapter
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel

/** Screen design size in dp. A Kiosk 22 (1080x1920, density 300) is exactly this. */
const val DESIGN_W = 576f
const val DESIGN_H = 1024f

class MainActivity : ComponentActivity() {
    private val scope = MainScope()
    private val kiosk = Kiosk(scope)
    private var nfc: NfcAdapter? = null
    private var tone: ToneGenerator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        nfc = NfcAdapter.getDefaultAdapter(this)
        tone = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90) }.getOrNull()
        // The kiosk comes back in the vertical it was last showing.
        val prefs = getSharedPreferences("demo", MODE_PRIVATE)
        Mode.entries.firstOrNull { it.name == prefs.getString("mode", null) }?.let(kiosk::switchTo)
        kiosk.onMode = { prefs.edit().putString("mode", it.name).apply() }
        kiosk.onApproved = { runCatching { tone?.startTone(ToneGenerator.TONE_PROP_ACK, 180) } }

        setContent {
            BackHandler { if (kiosk.ov != null) kiosk.ov = null else if (kiosk.scr != Scr.Attract) kiosk.back() }
            MaterialTheme {
                // Lay the UI out on a fixed 576 dp wide canvas so it looks the same on any panel.
                BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
                    val scale = minOf(constraints.maxWidth / DESIGN_W, constraints.maxHeight / DESIGN_H)
                    CompositionLocalProvider(LocalDensity provides Density(scale, 1f)) {
                        Box(Modifier.width(DESIGN_W.dp).fillMaxHeight().align(Alignment.Center)) {
                            KioskApp(kiosk)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        kiosk.nfcOn = nfc?.isEnabled == true
        // Reader mode while the demo is in front: every tap comes to us and Android does not
        // open another app or play its own sound. Nothing is read from the card.
        runCatching {
            nfc?.enableReaderMode(
                this, { runOnUiThread { kiosk.cardTap() } },
                NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V or
                    NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK or NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS,
                Bundle().apply { putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 500) },
            )
        }
    }

    override fun onPause() {
        super.onPause()
        runCatching { nfc?.disableReaderMode(this) }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tone?.release()
        scope.cancel()
    }
}
