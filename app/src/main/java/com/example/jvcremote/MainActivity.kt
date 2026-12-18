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
    private lateinit var statusText: TextView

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

        private const val CMD_PLAY = 0x00
        private const val CMD_PAUSE = 0x01
        private const val CMD_STOP = 0x02
        private const val CMD_NEXT = 0x03
        private const val CMD_PREV = 0x04
        private const val CMD_EJECT = 0x09
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        irManager = getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        @Suppress("DEPRECATION")
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

        buildUi()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#121417"))
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 44, 32, 44)
        }

        val title = TextView(this).apply {
            text = "JVC AUDIO REMOTE"
            textSize = 22f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        root.addView(title)

        val hasIr = irManager?.hasIrEmitter() == true
        statusText = TextView(this).apply {
            text = if (hasIr) "ИК-порт готов (38 кГц)" else "ОШИБКА: ИК-порт не найден на устройстве"
            textSize = 13f
            setTextColor(if (hasIr) Color.parseColor("#4CAF50") else Color.parseColor("#FF5252"))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 28)
        }
        root.addView(statusText)

        root.addView(createRow(
            createButton("POWER", "#D32F2F", ADDR_AUDIO, CMD_POWER),
            createButton("MUTE", "#E65100", ADDR_AUDIO, CMD_MUTE),
            createButton("DISPLAY", "#37474F", ADDR_AUDIO, CMD_DISPLAY)
        ))

        root.addView(createSectionLabel("ИСТОЧНИК (INPUT)"))
        root.addView(createRow(
            createButton("PHONO", "#6A1B9A", ADDR_AUDIO, CMD_INPUT_PHONO),
            createButton("CD", "#1E88E5", ADDR_AUDIO, CMD_INPUT_CD),
            createButton("TUNER", "#1E88E5", ADDR_AUDIO, CMD_INPUT_TUNER)
        ))
        root.addView(createRow(
            createButton("TAPE", "#1E88E5", ADDR_AUDIO, CMD_INPUT_TAPE),
            createButton("AUX", "#1E88E5", ADDR_AUDIO, CMD_INPUT_AUX)
        ))
        root.addView(createRow(
            createButton("PHONO ALT1 (0x30)", "#4A148C", ADDR_AUDIO, CMD_INPUT_PHONO_ALT1),
            createButton("PHONO ALT2 (0x31)", "#4A148C", ADDR_AUDIO, CMD_INPUT_PHONO_ALT2)
        ))

        root.addView(createSectionLabel("ГРОМКОСТЬ И ЗВУК"))
        root.addView(createRow(
            createButton("VOL −", "#2E7D32", ADDR_AUDIO, CMD_VOL_DOWN, repeatable = true),
            createButton("VOL +", "#2E7D32", ADDR_AUDIO, CMD_VOL_UP, repeatable = true)
        ))
        root.addView(createRow(
            createButton("EQ / SEA", "#455A64", ADDR_AUDIO, CMD_EQ_MODE),
            createButton("BASS BOOST", "#455A64", ADDR_AUDIO, CMD_BASS_BOOST)
        ))

        root.addView(createSectionLabel("УПРАВЛЕНИЕ CD / TAPE"))
        root.addView(createRow(
            createButton("◀◀ PREV", "#263238", ADDR_AUDIO, CMD_PREV),
            createButton("▶ PLAY", "#00897B", ADDR_AUDIO, CMD_PLAY),
            createButton("NEXT ▶▶", "#263238", ADDR_AUDIO, CMD_NEXT)
        ))
        root.addView(createRow(
            createButton("❚❚ PAUSE", "#37474F", ADDR_AUDIO, CMD_PAUSE),
            createButton("■ STOP", "#B71C1C", ADDR_AUDIO, CMD_STOP),
            createButton("⏏ OPEN", "#37474F", ADDR_AUDIO, CMD_EJECT)
        ))

        root.addView(createSectionLabel("ОТДЕЛЬНЫЙ CD-ПЛЕЕР JVC (0x17)"))
        root.addView(createRow(
            createButton("CD ◀◀", "#3E2723", ADDR_CD, CMD_PREV),
            createButton("CD ▶", "#4E342E", ADDR_CD, CMD_PLAY),
            createButton("CD ■", "#4E342E", ADDR_CD, CMD_STOP),
            createButton("CD ▶▶", "#3E2723", ADDR_CD, CMD_NEXT)
        ))

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun createSectionLabel(label: String): TextView {
        return TextView(this).apply {
            text = label
            textSize = 11f
            setTextColor(Color.parseColor("#90A4AE"))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(8, 22, 0, 8)
        }
    }

    private fun createRow(vararg buttons: Button): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 14
            }
            buttons.forEachIndexed { index, btn ->
                val params = LinearLayout.LayoutParams(0, 145, 1f).apply {
                    if (index < buttons.size - 1) rightMargin = 12
                }
                addView(btn, params)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createButton(
        label: String,
        hexColor: String,
        address: Int,
        command: Int,
        repeatable: Boolean = false
    ): Button {
        val bg = GradientDrawable().apply {
            setColor(Color.parseColor(hexColor))
            cornerRadius = 22f
        }

        return Button(this).apply {
            text = label
            textSize = 13f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = bg
            isAllCaps = false

            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.alpha = 0.7f
                        vibrateClick()
                        sendJvcFrame(address, command, isRepeat = false)
                        if (repeatable) {
                            startRepeating(address, command)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.alpha = 1.0f
                        stopRepeating()
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun startRepeating(address: Int, command: Int) {
        stopRepeating()
        repeatRunnable = object : Runnable {
            override fun run() {
                sendJvcFrame(address, command, isRepeat = true)
                repeatHandler.postDelayed(this, 60)
            }
        }
        repeatHandler.postDelayed(repeatRunnable!!, 250)
    }

    private fun stopRepeating() {
        repeatRunnable?.let { repeatHandler.removeCallbacks(it) }
        repeatRunnable = null
    }

    private fun sendJvcFrame(address: Int, command: Int, isRepeat: Boolean) {
        val manager = irManager
        if (manager == null || !manager.hasIrEmitter()) {
            statusText.text = "Нет ИК-передатчика!"
            return
        }

        val pattern = ArrayList<Int>(40)

        if (!isRepeat) {
            pattern.add(HDR_MARK)
            pattern.add(HDR_SPACE)
        }

        for (i in 0 until 8) {
            pattern.add(BIT_MARK)
            val bit = (address shr i) and 1
            pattern.add(if (bit == 1) ONE_SPACE else ZERO_SPACE)
        }

        for (i in 0 until 8) {
            pattern.add(BIT_MARK)
            val bit = (command shr i) and 1
            pattern.add(if (bit == 1) ONE_SPACE else ZERO_SPACE)
        }

        pattern.add(STOP_BIT)
        pattern.add(FRAME_GAP)

        try {
            manager.transmit(CARRIER_FREQ, pattern.toIntArray())
            statusText.text = String.format("Отправлено: Addr=0x%02X Cmd=0x%02X", address, command)
@Suppress("DEPRECATION")
vibrator?.vibrate(25)
}
} catch (_: Exception) {
}
}
override fun onDestroy() {
stopRepeating()
super.onDestroy()
}
}
