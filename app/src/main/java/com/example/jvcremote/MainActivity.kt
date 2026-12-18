package com.example.jvcremote

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.ConsumerIrManager
import android.os.*
import android.view.*
import android.widget.*

class MainActivity : Activity() {
    private var irManager: ConsumerIrManager? = null
    private var vibrator: Vibrator? = null
    private val repeatHandler = Handler(Looper.getMainLooper())
    private var repeatRunnable: Runnable? = null

    companion object {
        private const val FREQ = 38000
        private const val HDR_M = 8400; private const val HDR_S = 4200
        private const val BIT_M = 526; private const val ONE_S = 1574; private const val ZERO_S = 526
        private const val STOP_B = 526; private const val GAP = 25000
        private const val ADDR_A = 0x0F; private const val ADDR_C = 0x17
        private const val C_BODY = "#0A0A0C"; private const val C_KEY = "#2A2C30"
        private const val C_DARK = "#222428"; private const val C_STR = "#3D4046"
        private const val C_TXT = "#D4D6DA"; private const val C_LBL = "#7A7E85"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        irManager = getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        @Suppress("DEPRECATION")
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        buildUi()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.parseColor(C_BODY)); isFillViewport = true }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 36, 28, 36) }
        root.addView(TextView(this).apply {
            text = "JVC"; textSize = 20f; letterSpacing = 0.25f; setTextColor(Color.parseColor("#E0C068"))
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(0, 4, 0, 24)
        })
        root.addView(row(btn("POWER", ADDR_A, 0x17, txt = "#C63A32"), btn("MUTE", ADDR_A, 0x1C), btn("DISPLAY", ADDR_A, 0x28)))
        root.addView(lbl("INPUT SELECTOR"))
        root.addView(row(btn("PHONO", ADDR_A, 0x32), btn("CD", ADDR_A, 0x36), btn("TUNER", ADDR_A, 0x35)))
        root.addView(row(btn("TAPE", ADDR_A, 0x34), btn("AUX", ADDR_A, 0x37)))
        root.addView(row(btn("PHONO 2", ADDR_A, 0x30, bg = C_DARK), btn("PHONO 3", ADDR_A, 0x31, bg = C_DARK)))
        root.addView(lbl("VOLUME / SOUND"))
        root.addView(row(btn("VOL −", ADDR_A, 0x1F, true, h = 160), btn("VOL +", ADDR_A, 0x1E, true, h = 160)))
        root.addView(row(btn("SEA / EQ", ADDR_A, 0x48), btn("BASS BOOST", ADDR_A, 0x4A)))
        root.addView(lbl("TUNER / RADIO"))
        root.addView(row(btn("PRESET −", ADDR_A, 0x11), btn("FM / AM", ADDR_A, 0x3B, bg = C_DARK), btn("PRESET +", ADDR_A, 0x10)))
        root.addView(row(btn("TUNING −", ADDR_A, 0x13, true), btn("TUNING +", ADDR_A, 0x12, true)))
        root.addView(lbl("NUMERIC KEYPAD"))
        root.addView(row(btn("1", ADDR_A, 0x21, h = 125), btn("2", ADDR_A, 0x22, h = 125), btn("3", ADDR_A, 0x23, h = 125)))
        root.addView(row(btn("4", ADDR_A, 0x24, h = 125), btn("5", ADDR_A, 0x25, h = 125), btn("6", ADDR_A, 0x26, h = 125)))
        root.addView(row(btn("7", ADDR_A, 0x27, h = 125), btn("8", ADDR_A, 0x28, h = 125), btn("9", ADDR_A, 0x29, h = 125)))
        root.addView(row(btn("0", ADDR_A, 0x20, h = 125)))
        root.addView(lbl("CD / TAPE CONTROL"))
        root.addView(row(btn("◀◀", ADDR_A, 0x04), btn("▶", ADDR_A, 0x00), btn("▶▶", ADDR_A, 0x03)))
        root.addView(row(btn("❚❚", ADDR_A, 0x01), btn("■", ADDR_A, 0x02), btn("⏏", ADDR_A, 0x09)))
        root.addView(lbl("CD PLAYER (0x17)"))
        root.addView(row(btn("◀◀", ADDR_C, 0x04, bg = C_DARK), btn("▶", ADDR_C, 0x00, bg = C_DARK), btn("■", ADDR_C, 0x02, bg = C_DARK), btn("▶▶", ADDR_C, 0x03, bg = C_DARK)))
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun lbl(t: String): TextView = TextView(this).apply {
        text = t; textSize = 10f; letterSpacing = 0.12f; setTextColor(Color.parseColor(C_LBL)); typeface = Typeface.DEFAULT_BOLD; setPadding(4, 22, 0, 8)
    }

    private fun row(vararg bs: Button): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 10 }
        bs.forEachIndexed { i, b -> addView(b, LinearLayout.LayoutParams(0, (b.tag as? Int) ?: 135, 1f).apply { if (i < bs.size - 1) rightMargin = 10 }) }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun btn(t: String, addr: Int, cmd: Int, rep: Boolean = false, bg: String = C_KEY, txt: String = C_TXT, h: Int = 135): Button {
        val nBg = GradientDrawable().apply { setColor(Color.parseColor(bg)); cornerRadius = 14f; setStroke(2, Color.parseColor(C_STR)) }
        val pBg = GradientDrawable().apply { setColor(Color.parseColor("#1B1C20")); cornerRadius = 14f; setStroke(2, Color.parseColor("#555860")) }
        return Button(this).apply {
            tag = h; text = t; textSize = 13f; letterSpacing = 0.06f; setTextColor(Color.parseColor(txt)); typeface = Typeface.DEFAULT_BOLD; background = nBg; isAllCaps = false
            setOnTouchListener { v, e ->
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { v.background = pBg; vib(); sendIr(addr, cmd, false); if (rep) startRep(addr, cmd); true }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { v.background = nBg; stopRep(); true }
                    else -> false
                }
            }
        }
    }

    private fun startRep(addr: Int, cmd: Int) {
        stopRep()
        repeatRunnable = object : Runnable { override fun run() { sendIr(addr, cmd, true); repeatHandler.postDelayed(this, 60) } }
        repeatHandler.postDelayed(repeatRunnable!!, 250)
    }

    private fun stopRep() { repeatRunnable?.let { repeatHandler.removeCallbacks(it) }; repeatRunnable = null }

    private fun sendIr(addr: Int, cmd: Int, rep: Boolean) {
        val m = irManager ?: return
        if (!m.hasIrEmitter()) return
        val p = ArrayList<Int>(40)
        if (!rep) { p.add(HDR_M); p.add(HDR_S) }
        for (i in 0..7) { p.add(BIT_M); p.add(if (((addr shr i) and 1) == 1) ONE_S else ZERO_S) }
        for (i in 0..7) { p.add(BIT_M); p.add(if (((cmd shr i) and 1) == 1) ONE_S else ZERO_S) }
        p.add(STOP_B); p.add(GAP)
        try { m.transmit(FREQ, p.toIntArray()) } catch (_: Exception) {}
    }

    private fun vib() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) vibrator?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
            else @Suppress("DEPRECATION") vibrator?.vibrate(25)
        } catch (_: Exception) {}
    }

    override fun onDestroy() { stopRep(); super.onDestroy() }
}
