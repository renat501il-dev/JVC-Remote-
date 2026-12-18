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

        private const val C_BODY = "#0A0A0C"
        private const val C_KEY = "#2A2C30"
        private const val C_DARK = "#222428"
        private const val C_STR = "#3D4046"
        private const val C_TXT = "#D4D6DA"
        private const val C_TUNER = "#69B87A"
        private const val C_CD = "#64B5F6"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        irManager = getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        @Suppress("DEPRECATION")
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(C_BODY))
            setPadding(16, 16, 16, 16)
        }

        // СЕКЦИЯ 1: Питание и дисплей (w = вес высоты ряда)
        root.addView(row(
            btn("POWER", ADDR_A, 0x17, txt = "#C63A32", sz = 13f),
            btn("MUTE", ADDR_A, 0x1C, sz = 13f),
            btn("DISPLAY", ADDR_A, 0x28, sz = 13f),
            gap = 24, w = 1.0f
        ))

        // СЕКЦИЯ 2: Селектор входов и тембр
        root.addView(row(
            btn("PHONO", ADDR_A, 0x32, sz = 11.5f),
            btn("CD", ADDR_A, 0x36, txt = C_CD, sz = 11.5f),
            btn("TUNER", ADDR_A, 0x35, txt = C_TUNER, sz = 11.5f),
            btn("TAPE", ADDR_A, 0x34, sz = 11.5f),
            btn("AUX", ADDR_A, 0x37, sz = 11.5f),
            gap = 6, w = 1.0f
        ))
        root.addView(row(
            btn("PHONO 2", ADDR_A, 0x30, bg = C_DARK, sz = 11.5f),
            btn("PHONO 3", ADDR_A, 0x31, bg = C_DARK, sz = 11.5f),
            btn("SEA / EQ", ADDR_A, 0x48, sz = 11.5f),
            btn("BASS", ADDR_A, 0x4A, sz = 11.5f),
            gap = 24, w = 0.95f
        ))

        // СЕКЦИЯ 3: Громкость (чуть крупнее остальных секций: w = 1.25f)
        root.addView(row(
            btn("VOL −", ADDR_A, 0x1F, true, sz = 15f),
            btn("VOL +", ADDR_A, 0x1E, true, sz = 15f),
            gap = 24, w = 1.25f
        ))

        // СЕКЦИЯ 4: Тюнер / Радио (зелёные подписи)
        root.addView(row(
            btn("PRESET −", ADDR_A, 0x11, txt = C_TUNER, sz = 12f),
            btn("FM / AM", ADDR_A, 0x3B, bg = C_DARK, txt = C_TUNER, sz = 12f),
            btn("PRESET +", ADDR_A, 0x10, txt = C_TUNER, sz = 12f),
            gap = 6, w = 1.0f
        ))
        root.addView(row(
            btn("TUNING −", ADDR_A, 0x13, true, txt = C_TUNER, sz = 12f),
            btn("TUNING +", ADDR_A, 0x12, true, txt = C_TUNER, sz = 12f),
            gap = 24, w = 1.0f
        ))

        // СЕКЦИЯ 5: Цифровая клавиатура 1-9 и 0
        root.addView(row(btn("1", ADDR_A, 0x21, sz = 14f), btn("2", ADDR_A, 0x22, sz = 14f), btn("3", ADDR_A, 0x23, sz = 14f), gap = 6, w = 0.95f))
        root.addView(row(btn("4", ADDR_A, 0x24, sz = 14f), btn("5", ADDR_A, 0x25, sz = 14f), btn("6", ADDR_A, 0x26, sz = 14f), gap = 6, w = 0.95f))
        root.addView(row(btn("7", ADDR_A, 0x27, sz = 14f), btn("8", ADDR_A, 0x28, sz = 14f), btn("9", ADDR_A, 0x29, sz = 14f), gap = 6, w = 0.95f))
        root.addView(row(
            btn("◀◀", ADDR_A, 0x04, txt = C_CD, sz = 14f),
            btn("0", ADDR_A, 0x20, sz = 14f),
            btn("▶▶", ADDR_A, 0x03, txt = C_CD, sz = 14f),
            gap = 24, w = 0.95f
        ))

        // СЕКЦИЯ 6: Транспорт CD / Tape (голубые подписи)
        root.addView(row(
            btn("▶", ADDR_A, 0x00, txt = C_CD, sz = 14f),
            btn("❚❚", ADDR_A, 0x01, txt = C_CD, sz = 14f),
            btn("■", ADDR_A, 0x02, txt = C_CD, sz = 14f),
            btn("⏏", ADDR_A, 0x09, txt = C_CD, sz = 14f),
            gap = 20, w = 1.05f
        ))

        // СЕКЦИЯ 7: Отдельный CD-плеер (0x17, голубые подписи)
        root.addView(row(
            btn("CD ◀◀", ADDR_C, 0x04, bg = C_DARK, txt = C_CD, sz = 11.5f),
            btn("CD ▶", ADDR_C, 0x00, bg = C_DARK, txt = C_CD, sz = 11.5f),
            btn("CD ■", ADDR_C, 0x02, bg = C_DARK, txt = C_CD, sz = 11.5f),
            btn("CD ▶▶", ADDR_C, 0x03, bg = C_DARK, txt = C_CD, sz = 11.5f),
            gap = 0, w = 0.95f
        ))

        setContentView(root)
    }

    private fun row(vararg bs: Button, gap: Int = 6, w: Float = 1f): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, w).apply { bottomMargin = gap }
        bs.forEachIndexed { i, b ->
            addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { if (i < bs.size - 1) rightMargin = 6 })
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun btn(t: String, addr: Int, cmd: Int, rep: Boolean = false, bg: String = C_KEY, txt: String = C_TXT, sz: Float = 13f): Button {
        val nBg = GradientDrawable().apply { setColor(Color.parseColor(bg)); cornerRadius = 12f; setStroke(2, Color.parseColor(C_STR)) }
        val pBg = GradientDrawable().apply { setColor(Color.parseColor("#1B1C20")); cornerRadius = 12f; setStroke(2, Color.parseColor("#555860")) }
        return Button(this).apply {
            text = t; textSize = sz; setPadding(0, 0, 0, 0); setTextColor(Color.parseColor(txt)); typeface = Typeface.DEFAULT_BOLD; background = nBg; isAllCaps = false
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
