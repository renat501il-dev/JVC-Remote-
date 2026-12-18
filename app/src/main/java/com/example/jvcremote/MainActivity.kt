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
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor(COLOR_BODY))
            isFillViewport = true
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 36)
        }
        root.addView(TextView(this).apply {
            text = "JVC"
            textSize = 20f
            letterSpacing = 0.25f
            setTextColor(Color.parseColor("#E0C068"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 28)
        })

        root.addView(createRow(
            createButton("POWER", ADDR_AUDIO, CMD_POWER, textColor = COLOR_ACCENT),
            createButton("MUTE", ADDR_AUDIO, CMD_MUTE),
            createButton("DISPLAY", ADDR_AUDIO, CMD_DISPLAY)
        ))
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
        root.addView(createSectionLabel("VOLUME / SOUND"))
        root.addView(createRow(
            createButton("VOL −", ADDR_AUDIO, CMD_VOL_DOWN, repeatable = true, height = 165),
            createButton("VOL +", ADDR_AUDIO, CMD_VOL_UP, repeatable = true, height = 165)
        ))
        root.addView(createRow(
            createButton("SEA / EQ", ADDR_AUDIO, CMD_EQ_MODE),
            createButton("BASS BOOST", ADDR_AUDIO, CMD_BASS_BOOST)
        ))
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
        text = label
        textSize = 10f
        letterSpacing = 0.12f
        setTextColor(Color.parseColor(COLOR_LABEL))
        typeface = Typeface.DEFAULT_BOLD
        setPadding(4, 24, 0, 8)
    }

    private fun createRow(vararg buttons: Button): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 10 }
        buttons.forEachIndexed { index, btn ->
            val h = (btn.tag as? Int) ?: 140
            val params = LinearLayout.LayoutParams(0, h, 1f).apply {
                if (index < buttons.size - 1) rightMargin = 10
            }
            addView(btn, params)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createButton(
        label: String,
        address: Int,
        command: Int,
        repeatable: Boolean = false,
        bgColor: String = COLOR_KEY,
        textColor: String = COLOR_TEXT,
        height: Int = 140
    ): Button {
        val normalBg = GradientDrawable().apply {
            setColor(Color.parseColor(bgColor))
            cornerRadius = 14f
            setStroke(2, Color.parseColor(COLOR_KEY_STROKE))
        }
        val pressedBg = GradientDrawable().apply {
            setColor(Color.parseColor("#1B1C20"))
            cornerRadius = 14f
            setStroke(2, Color.parseColor("#555860"))
        }
        return Button(this).apply {
            tag = height
            text = label
            textSize = 13f
            letterSpacing = 0.06f
            setTextColor(Color.parseColor(textColor))
            typeface = Typeface.DEFAULT_BOLD
            background = normalBg
            isAllCaps = false
            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.background = pressedBg
                        vibrateClick()
                        sendJvcFrame(address, command, false)
                        if (repeatable) startRepeating(address, command)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.background = normalBg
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
                sendJvcFrame(address, command, true)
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
        val manager = irManager ?: return
        if (!manager.hasIrEmitter()) return
        val pattern = ArrayList<Int>(40)
        if (!isRepeat) {
            pattern.add(HDR_MARK)
            pattern.add(HDR_SPACE)
        }
        for (i in 0 until 8) {
            pattern.add(BIT_MARK)
            pattern.add(if (((address shr i) and 1) == 1) ONE_SPACE else ZERO_SPACE)
        }
        for (i in 0 until 8) {
            pattern.add(BIT_MARK)
            pattern.add(if (((command shr i) and 1) == 1) ONE_SPACE else ZERO_SPACE)
        }
        pattern.add(STOP_BIT)
        pattern.add(FRAME_GAP)
        try {
            manager.transmit(CARRIER_FREQ, pattern.toIntArray())
        } catch (_: Exception) {
        }
    }

    private fun vibrateClick() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
