package com.example.jvcremote

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.ConsumerIrManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private var irManager: ConsumerIrManager? = null
    private var vibrator: Vibrator? = null
    private val repeatHandler = Handler(Looper.getMainLooper())
    private var repeatRunnable: Runnable? = null

    companion object {
        private const val CARRIER_FREQ = 38000
        private const val HDR_MARK = 8400
        private const val HDR_SPACE = 4200
        private const val BIT_MARK = 526
        private const val ONE_SPACE = 1574
        private const val ZERO_SPACE = 526
        private const val STOP_BIT = 526
        private const val FRAME_GAP = 25000

        private const val ADDR_AUDIO = 0x0F
        private const val ADDR_CD = 0x17

        private const val CMD_POWER = 0x17
        private const val CMD_VOL_UP = 0x1E
        private const val CMD_VOL_DOWN = 0x1F
        private const val CMD_MUTE = 0x1C

        private const val CMD_INPUT_PHONO = 0x32
        private const val CMD_INPUT_PHONO_ALT1 = 0x30
        private const val CMD_INPUT_PHONO_ALT2 = 0x31
        private const val CMD_INPUT_CD = 0x36
        private const val CMD_INPUT_TUNER = 0x35
        private const val CMD_INPUT_TAPE = 0x34
        private const val CMD_INPUT_AUX = 0x37

        private const val CMD_EQ_MODE = 0x48
        private const val CMD_BASS_BOOST = 0x4A
        private const val CMD_DISPLAY = 0x28

        // Команды тюнера (радио)
        private const val CMD_PRESET_UP = 0x10
        private const val CMD_PRESET_DOWN = 0x11
        private const val CMD_TUNING_UP = 0x12
        private const val CMD_TUNING_DOWN = 0x13
        private const val CMD_BAND = 0x3B

        // Цифровые кнопки 0..9
        private const val CMD_NUM_0 = 0x20
        private const val CMD_NUM_1 = 0x21
        private const val CMD_NUM_2 = 0x22
        private const val CMD_NUM_3 = 0x23
        private const val CMD_NUM_4 = 0x24
        private const val CMD_NUM_5 = 0x25
        private const val CMD_NUM_6 = 0x26
        private const val CMD_NUM_7 = 0x27
        private const val CMD_NUM_8 = 0x28
        private const val CMD_NUM_9 = 0x29

        private const val CMD_PLAY = 0x00
        private const val CMD_PAUSE = 0x01
        private const val CMD_STOP = 0x02
        private const val CMD_NEXT = 0x03
        private const val CMD_PREV = 0x04
        private const val CMD_EJECT = 0x09

        private const val COLOR_BODY = "#0A0A0C"
        private const val COLOR_KEY = "#2A2C30"
        private const val COLOR_KEY_DARK = "#222428"
        private const val COLOR_KEY_STROKE = "#3D4046"
        private const val COLOR_TEXT = "#D4D6DA"
        private const val COLOR_LABEL = "#7A7E85"
        private const val COLOR_ACCENT = "#C63A32"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        irManager = getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        @Suppress("DEPRECATION")
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        buildUi()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.parseColor(COLOR_BODY)); isFillViewport = true }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 36, 28, 36) }
        root.addView(TextView(this).apply {
            text = "JVC"; textSize = 20f; letterSpacing = 0.25f; setTextColor(Color.parseColor("#E0C068"))
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(0, 4, 0, 24)
        })

        // Верхний ряд
        root.addView(createRow(
            createButton("POWER", ADDR_AUDIO, CMD_POWER, textColor = COLOR_ACCENT),
            createButton("MUTE", ADDR_AUDIO, CMD_MUTE),
            createButton("DISPLAY", ADDR_AUDIO, CMD_DISPLAY)
        ))

        // Селектор входов
        root.addView(createSectionLabel("INPUT SELECTOR"))
        root.addView(createRow(
            createButton("PHONO", ADDR_AUDIO, CMD_INPUT_PHONO),
            createButton("CD", ADDR_AUDIO, CMD_INPUT_CD),
            createButton("TUNER", ADDR_AUDIO, CMD_INPUT_TUNER)
        ))
        root.addView(createRow(
            createButton("TAPE", ADDR_AUDIO, CMD_INPUT_TAPE),
            createButton("AUX", ADDR_AUDIO, CMD_INPUT_AUX)
        ))
        root.addView(createRow(
            createButton("PHONO 2", ADDR_AUDIO, CMD_INPUT_PHONO_ALT1, bgColor = COLOR_KEY_DARK),
            createButton("PHONO 3", ADDR_AUDIO, CMD_INPUT_PHONO_ALT2, bgColor = COLOR_KEY_DARK)
        ))

        // Громкость и звук
        root.addView(createSectionLabel("VOLUME / SOUND"))
        root.addView(createRow(
            createButton("VOL −", ADDR_AUDIO, CMD_VOL_DOWN, true, height = 160),
            createButton("VOL +", ADDR_AUDIO, CMD_VOL_UP, true, height = 160)
        ))
        root.addView(createRow(
            createButton("SEA / EQ", ADDR_AUDIO, CMD_EQ_MODE),
            createButton("BASS BOOST", ADDR_AUDIO, CMD_BASS_BOOST)
        ))

        // Управление радио (Тюнер)
        root.addView(createSectionLabel("TUNER / RADIO"))
        root.addView(createRow(
            createButton("PRESET −", ADDR_AUDIO, CMD_PRESET_DOWN),
            createButton("FM / AM", ADDR_AUDIO, CMD_BAND, bgColor = COLOR_KEY_DARK),
            createButton("PRESET +", ADDR_AUDIO, CMD_PRESET_UP)
        ))
        root.addView(createRow(
            createButton("TUNING −", ADDR_AUDIO, CMD_TUNING_DOWN, true),
            createButton("TUNING +", ADDR_AUDIO, CMD_TUNING_UP, true)
        ))

        // Цифровой блок кнопок
        root.addView(createSectionLabel("NUMERIC KEYPAD"))
        root.addView(createRow(
            createButton("1", ADDR_AUDIO, CMD_NUM_1, height = 125),
            createButton("2", ADDR_AUDIO, CMD_NUM_2, height = 125),
            createButton("3", ADDR_AUDIO, CMD_NUM_3, height = 125)
        ))
        root.addView(createRow(
            createButton("4", ADDR_AUDIO, CMD_NUM_4, height = 125),
            createButton("5", ADDR_AUDIO, CMD_NUM_5, height = 125),
            createButton("6", ADDR_AUDIO, CMD_NUM_6, height = 125)
        ))
        root.addView(createRow(
            createButton("7", ADDR_AUDIO, CMD_NUM_7, height = 125),
            createButton("8", ADDR_AUDIO, CMD_NUM_8, height = 125),
            createButton("9", ADDR_AUDIO, CMD_NUM_9, height = 125)
        ))
        root.addView(createRow(
            createButton("0", ADDR_AUDIO, CMD_NUM_0, height = 125)
        ))

        // Управление CD / Декой
        root.addView(createSectionLabel("CD / TAPE CONTROL"))
        root.addView(createRow(
            createButton("◀◀", ADDR_AUDIO, CMD_PREV),
            createButton("▶", ADDR_AUDIO, CMD_PLAY),
            createButton("▶▶", ADDR_AUDIO, CMD_NEXT)
        ))
        root.addView(createRow(
            createButton("❚❚", ADDR_AUDIO, CMD_PAUSE),
            createButton("■", ADDR_AUDIO, CMD_STOP),
            createButton("⏏", ADDR_AUDIO, CMD_EJECT)
        ))

        // Отдельный CD-плеер
        root.addView(createSectionLabel("CD PLAYER (0x17)"))
        root.addView(createRow(
            createButton("◀◀", ADDR_CD, CMD_PREV, bgColor = COLOR_KEY_DARK),
            createButton("▶", ADDR_CD, CMD_PLAY, bgColor = COLOR_KEY_DARK),
            createButton("■", ADDR_CD, CMD_STOP, bgColor = COLOR_KEY_DARK),
            createButton("▶▶", ADDR_CD, CMD_NEXT, bgColor = COLOR_KEY_DARK)
        ))

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun createSectionLabel(label: String): TextView = TextView(this).apply {
        text = label; textSize = 10f; letterSpacing = 0.12f; setTextColor(Color.parseColor(COLOR_LABEL)); typeface = Typeface.DEFAULT_BOLD; setPadding(4, 22, 0, 8)
    }

    private fun createRow(vararg buttons: Button): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 10 }
        buttons.forEachIndexed { i, btn ->
            addView(btn, LinearLayout.LayoutParams(0, (btn.tag as? Int) ?: 135, 1f).apply { if (i < buttons.size - 1) rightMargin = 10 })
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createButton(label: String, address: Int, command: Int, repeatable: Boolean = false, bgColor: String = COLOR_KEY, textColor: String = COLOR_TEXT, height: Int = 135): Button {
        val normalBg = GradientDrawable().apply { setColor(Color.parseColor(bgColor)); cornerRadius = 14f; setStroke(2, Color.parseColor(COLOR_KEY_STROKE)) }
        val pressedBg = GradientDrawable().apply { setColor(Color.parseColor("#1B1C20")); cornerRadius = 14f; setStroke(2, Color.parseColor("#555860")) }
        return Button(this).apply {
            tag = height; text = label; textSize = 13f; letterSpacing = 0.06f; setTextColor(Color.parseColor(textColor)); typeface = Typeface.DEFAULT_BOLD; background = normalBg; isAllCaps = false
            setOnTouchListener { v, e ->
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { v.background = pressedBg; vibrateClick(); sendJvcFrame(address, command, false); if (repeatable) startRepeating(address, command); true }

  MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { v.background = normalBg; stopRepeating(); true }
else -> false
}
}
}
}
private fun startRepeating(address: Int, command: Int) {
stopRepeating()
repeatRunnable = object : Runnable { override fun run() { sendJvcFrame(address, command, true); repeatHandler.postDelayed(this, 60) } }
repeatHandler.postDelayed(repeatRunnable!!, 250)
}
private fun stopRepeating() { repeatRunnable?.let { repeatHandler.removeCallbacks(it) }; repeatRunnable = null }
private fun sendJvcFrame(address: Int, command: Int, isRepeat: Boolean) {
val manager = irManager ?: return
if (!manager.hasIrEmitter()) return
val p = ArrayList(40)
if (!isRepeat) { p.add(HDR_MARK); p.add(HDR_SPACE) }
for (i in 0 until 8) { p.add(BIT_MARK); p.add(if (((address shr i) and 1) == 1) ONE_SPACE else ZERO_SPACE) }
for (i in 0 until 8) { p.add(BIT_MARK); p.add(if (((command shr i) and 1) == 1) ONE_SPACE else ZERO_SPACE) }
p.add(STOP_BIT); p.add(FRAME_GAP)
try { manager.transmit(CARRIER_FREQ, p.toIntArray()) } catch (_: Exception) {}
}
private fun vibrateClick() {
try {
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) vibrator?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
else @Suppress("DEPRECATION") vibrator?.vibrate(25)
} catch (_: Exception) {}
}
override fun onDestroy() { stopRepeating(); super.onDestroy() }
}                  
