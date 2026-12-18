package com.kurdish.keyboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class KeyboardService : InputMethodService() {
    private var lang = "ku"
    private var layer = "ku"
    private var shift = false
    private var extra: List<String>? = null
    private var emoji = false
    private var tab = 0
    private var listening = false
    private var li = 0
    private var sr: SpeechRecognizer? = null
    private var statusText = ""
    private var stView: TextView? = null
    private var root: LinearLayout? = null
    private val h = Handler(Looper.getMainLooper())
    private val KL = listOf("ckb-IQ", "ckb-IR", "ckb", "ku-TR")
    private val DIG = "١٢٣٤٥٦٧٨٩٠"
    private val ROW1 = listOf("ق", "ڤ", "ف", "غ", "ع", "ھ", "ە", "ت", "ح", "خ")
    private val ROW2 = listOf("ش", "س", "ی", "ێ", "ل", "ڵ", "ا", "ن", "ج", "چ")
    private val ROW3 = listOf("ب", "ز", "ر", "ڕ", "د", "وو", "و", "ۆ", "ک", "گ")
    private val ROW4 = listOf("ئ", "پ", "ژ", "م", "؟", "،", ".")
    private val SYM = listOf(
        listOf("©", "£", "€", "^", "×", "÷", "-", "+", "[", "]"),
        listOf("/", "<", ">", "°", "|", "\\", "_", "=", "(", ")"),
        listOf("@", "#", "\$", "%", "&", "*", "`", "´", "{", "}"),
        listOf("!", "\"", "'", ":", ";", "?", ",", ".")
    )
    private val FR = listOf("½", "¼", "¾", "٪", "%", "٫", "٬", "ـ")
    private val PU = listOf("!", "؟", "\u0651", "\u064B", "\u064C", "\u064D", "\u064E", "\u064F", "\u0650", "\u0652", "؛", ":", "«", "»", "(", ")", "-")
    private val TABS = listOf("😀", "♡", "🐾", "⚑", "Σ", "A")
    private val EMO = listOf(
        "😲 🙂 😂 🤣 😋 😌 😍 😘 🥰 😎 😏 😠 😛 🤩 😯 😝 😞 😟 😪 😫 😬 😭 🤤 🤐 🤥 ☹️ 😔 🥺 😮 😮‍💨 😀 😃 😜 😕 😐 😴 😗 😙 😡 🤔 😅 😇 🙃 😉 😢 😤 🤗 🥳 😱 🙄 😒 🤭",
        "🩵 🩶 🩷 ❣️ 💘 💞 🖤 💖 💜 💔 💓 💛 ❤️ 🤍 💙 💚 💗 💝 ❤️‍🩹 💕 🧿 🎈 🎉 🎁 👄 💋 🌵 🌲 🌴 🌾 🌿 🍀 🪵 🍁 🍂 🍃 🪴 🌹 🌸",
        "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐔 🐧 🐦 🦆 🦉 🦋 🐝 🐢 🐍 🐎 🐑 🐐 🐪 🦅 🐟 🐬 🐘",
        "🏳️ 🏴 🚩 🏁 🇮🇶 🇮🇷 🇹🇷 🇸🇾 🇬🇧 🇺🇸 🇩🇪 🇫🇷 🇸🇪 🇳🇱 🇸🇦 🇦🇪 🇪🇬 🇯🇴 🇰🇼 🇶🇦 🇮🇹 🇪🇸 🇨🇦 🇷🇺",
        "± × ÷ √ ∞ ≠ ≈ ≤ ≥ π Σ ° % ‰ ∫ ½ ¼ ¾ ² ³ ← → ↑ ↓ ✓ ★ ☆ ♪ © ® ™",
        "« » “ ” ‹ › … — – ؛ ؟ ، ٪ ـ ٫ ٬ ¡ ¿"
    )

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun bg(c: String): GradientDrawable {
        val g = GradientDrawable()
        g.cornerRadius = dp(8).toFloat()
        g.setColor(Color.parseColor(c))
        return g
    }

    override fun onCreateInputView(): View {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.VERTICAL
        r.layoutDirection = View.LAYOUT_DIRECTION_LTR
        r.setBackgroundColor(Color.parseColor("#1F2022"))
        r.setPadding(dp(3), dp(4), dp(3), dp(6))
        root = r
        render()
        return r
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        layer = lang
        shift = false
        extra = null
        emoji = false
        render()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        if (listening) stopMic()
    }

    private fun key(
        label: String, w: Float = 1f, hint: String? = null, ghost: Boolean = false,
        small: Boolean = false, onLong: (() -> Unit)? = null, onClick: () -> Unit
    ): View {
        val f = FrameLayout(this)
        val lp = LinearLayout.LayoutParams(0, dp(52), w)
        lp.setMargins(dp(2), dp(3), dp(2), dp(3))
        f.layoutParams = lp
        if (!ghost) f.background = bg("#454545")
        val t = TextView(this)
        t.text = label
        t.setTextColor(Color.WHITE)
        t.textSize = if (small) 13f else 22f
        t.gravity = Gravity.CENTER
        f.addView(t, FrameLayout.LayoutParams(-1, -1))
        if (hint != null) {
            val ht = TextView(this)
            ht.text = hint
            ht.setTextColor(Color.parseColor("#E8DCA8"))
            ht.textSize = 11f
            val hp = FrameLayout.LayoutParams(-2, -2)
            hp.gravity = Gravity.TOP or Gravity.START
            hp.setMargins(dp(6), dp(2), 0, 0)
            f.addView(ht, hp)
        }
        f.setOnClickListener { onClick() }
        if (onLong != null) f.setOnLongClickListener { onLong(); true }
        return f
    }

    private fun repeatKey(label: String, w: Float, act: () -> Unit): View {
        val v = key(label, w, ghost = true) { }
        val rep = object : Runnable {
            override fun run() {
                act()
                h.postDelayed(this, 60)
            }
        }
        v.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_DOWN) {
                act()
                h.postDelayed(rep, 420)
            } else if (e.action == MotionEvent.ACTION_UP || e.action == MotionEvent.ACTION_CANCEL) {
                h.removeCallbacks(rep)
            }
            true
        }
        return v
    }

    private fun row(vararg v: View): LinearLayout {
        val l = LinearLayout(this)
        l.orientation = LinearLayout.HORIZONTAL
        l.layoutDirection = View.LAYOUT_DIRECTION_LTR
        for (x in v) l.addView(x)
        return l
    }

    private fun sp(w: Float): View {
        val v = View(this)
        v.layoutParams = LinearLayout.LayoutParams(0, dp(52), w)
        return v
    }

    private fun type(s: String) {
        currentInputConnection?.commitText(s, 1)
        if (shift) {
            shift = false
            render()
        }
    }

    private fun back() { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }
    private fun fwd() { sendDownUpKeyEvents(KeyEvent.KEYCODE_FORWARD_DEL) }

    private fun enter() {
        val ei = currentInputEditorInfo
        val a = if (ei != null) (ei.imeOptions and EditorInfo.IME_MASK_ACTION) else 0
        if (ei != null && (ei.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0 &&
            a != EditorInfo.IME_ACTION_NONE && a != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            currentInputConnection?.performEditorAction(a)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }

    private fun toggleLang() {
        if (listening) stopMic()
        lang = if (lang == "ku") "en" else "ku"
        layer = lang
        shift = false
        extra = null
        render()
    }

    private fun showExtra(l: List<String>) {
        extra = if (extra == l) null else l
        render()
    }

    private fun lt(c: Char): String = if (shift) c.uppercaseChar().toString() else c.toString()

    private fun render() {
        val r = root ?: return
        r.removeAllViews()
        val st = TextView(this)
        st.text = statusText
        st.setTextColor(Color.parseColor("#9AA0A6"))
        st.textSize = 13f
        st.gravity = Gravity.CENTER_VERTICAL
        st.setPadding(dp(8), 0, dp(8), 0)
        stView = st
        val mic = TextView(this)
        mic.text = "🎤"
        mic.textSize = 20f
        mic.gravity = Gravity.CENTER
        mic.background = bg(if (listening) "#FF453A" else "#3A3B3F")
        mic.setOnClickListener { if (listening) stopMic() else startMic() }
        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.layoutDirection = View.LAYOUT_DIRECTION_LTR
        top.addView(st, LinearLayout.LayoutParams(0, dp(40), 1f))
        val mp = LinearLayout.LayoutParams(dp(52), dp(40))
        mp.setMargins(0, 0, dp(4), dp(2))
        top.addView(mic, mp)
        r.addView(top)
        if (emoji) {
            r.addView(emojiPanel())
            return
        }
        val ex = extra
        if (ex != null) {
            r.addView(row(*ex.map { c -> key(c, small = false) { type(c); extra = null; render() } }.toTypedArray()))
        }
        if (layer == "ku") {
            r.addView(row(*ROW1.mapIndexed { i, c ->
                key(c, hint = DIG[i].toString(), onLong = { type(DIG[i].toString()) }) { type(c) }
            }.toTypedArray()))
            r.addView(row(*ROW2.map { c -> key(c) { type(c) } }.toTypedArray()))
            r.addView(row(*ROW3.map { c -> key(c) { type(c) } }.toTypedArray()))
            r.addView(row(
                key("↔", ghost = true) { type("\u200c") },
                *ROW4.map { c -> key(c) { type(c) } }.toTypedArray(),
                repeatKey("⌦", 2f) { fwd() }
            ))
            r.addView(row(
                key("🌐", ghost = true) { toggleLang() },
                key("½", ghost = true) { showExtra(FR) },
                key("کیبۆردی کوردی", 4f, ghost = true, small = true) { type(" ") },
                key("!؟\u0651", ghost = true) { showExtra(PU) },
                key("↵", ghost = true) { enter() }
            ))
        } else if (layer == "en") {
            r.addView(row(*"1234567890".map { c -> key(c.toString(), ghost = true) { type(c.toString()) } }.toTypedArray()))
            r.addView(row(*"qwertyuiop".map { c -> key(lt(c)) { type(lt(c)) } }.toTypedArray()))
            r.addView(row(sp(0.5f), *"asdfghjkl".map { c -> key(lt(c)) { type(lt(c)) } }.toTypedArray(), sp(0.5f)))
            r.addView(row(
                key("⇧", 1.5f, ghost = true) { shift = !shift; render() },
                *"zxcvbnm".map { c -> key(lt(c)) { type(lt(c)) } }.toTypedArray(),
                repeatKey("⌫", 1.5f) { back() }
            ))
            r.addView(row(
                key("🌐", ghost = true) { toggleLang() },
                key("😄", ghost = true) { emoji = true; render() },
                key("English", 4f, ghost = true, small = true) { type(" ") },
                key("@\n#&", ghost = true, small = true) { layer = "sym"; render() },
                key("↵", ghost = true) { enter() }
            ))
        } else {
            for (i in 0..2) r.addView(row(*SYM[i].map { c -> key(c) { type(c) } }.toTypedArray()))
            r.addView(row(*SYM[3].map { c -> key(c) { type(c) } }.toTypedArray(), repeatKey("⌫", 2f) { back() }))
            r.addView(row(
                key("🌐", ghost = true) { toggleLang() },
                key("😄", ghost = true) { emoji = true; render() },
                key(" ", 4f, ghost = true, small = true) { type(" ") },
                key("ABC", ghost = true, small = true) { layer = lang; render() },
                key("↵", ghost = true) { enter() }
            ))
        }
    }

    private fun emojiPanel(): View {
        val p = LinearLayout(this)
        p.orientation = LinearLayout.VERTICAL
        p.setBackgroundColor(Color.WHITE)
        val tabs = LinearLayout(this)
        tabs.orientation = LinearLayout.HORIZONTAL
        tabs.setBackgroundColor(Color.parseColor("#ECEFF3"))
        TABS.forEachIndexed { i, t ->
            val v = TextView(this)
            v.text = t
            v.textSize = 20f
            v.gravity = Gravity.CENTER
            v.setTextColor(Color.parseColor("#0A6CF0"))
            if (i == tab) v.setBackgroundColor(Color.parseColor("#D9E6FB"))
            v.setOnClickListener { tab = i; render() }
            tabs.addView(v, LinearLayout.LayoutParams(0, dp(44), 1f))
        }
        p.addView(tabs)
        val list = EMO[tab].split(" ").filter { it.isNotEmpty() }
        val grid = LinearLayout(this)
        grid.orientation = LinearLayout.VERTICAL
        list.chunked(8).forEach { chunk ->
            val rw = LinearLayout(this)
            rw.orientation = LinearLayout.HORIZONTAL
            for (k in 0 until 8) {
                val c = TextView(this)
                c.gravity = Gravity.CENTER
                c.textSize = 26f
                c.setPadding(0, dp(8), 0, dp(8))
                if (k < chunk.size) {
                    val e = chunk[k]
                    c.text = e
                    c.setTextColor(Color.BLACK)
                    c.setOnClickListener { type(e) }
                }
                rw.addView(c, LinearLayout.LayoutParams(0, -2, 1f))
            }
            grid.addView(rw)
        }
        val sv = ScrollView(this)
        sv.addView(grid)
        p.addView(sv, LinearLayout.LayoutParams(-1, dp(230)))
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.layoutDirection = View.LAYOUT_DIRECTION_LTR
        bar.setBackgroundColor(Color.parseColor("#2A2B2E"))
        bar.addView(key("🌐", ghost = true) { emoji = false; render() })
        val spk = key("کیبۆردی کوردی", 4f, small = true) { type(" ") }
        spk.background = bg("#0A84FF")
        bar.addView(spk)
        val bk = repeatKey("⌫", 1f) { back() }
        bk.background = bg("#0A84FF")
        bar.addView(bk)
        val en = key("↵", 1f) { enter() }
        en.background = bg("#0A84FF")
        bar.addView(en)
        p.addView(bar)
        return p
    }

    private fun say(t: String) {
        statusText = t
        stView?.text = t
    }

    private fun startMic() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            say("ڕێگەپێدان بە مایک پێویستە")
            val i = Intent(this, MainActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(i)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            say("ناسینەوەی دەنگ لەم مۆبایلەدا نییە")
            return
        }
        li = 0
        listening = true
        render()
        listen()
    }

    private fun stopMic(msg: String = "") {
        listening = false
        sr?.destroy()
        sr = null
        statusText = msg
        render()
    }

    private fun again() {
        h.postDelayed({ if (listening) listen() }, 250)
    }

    private fun listen() {
        sr?.destroy()
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        sr = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { say("گوێم لێیە…") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(t: Int, p: Bundle?) {}
            override fun onPartialResults(b: Bundle?) {
                val t = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!t.isNullOrEmpty()) say("… " + t)
            }
            override fun onResults(b: Bundle?) {
                val t = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!t.isNullOrEmpty()) currentInputConnection?.commitText(t + " ", 1)
                again()
            }
            override fun onError(e: Int) {
                if ((e == 12 || e == 13) && lang == "ku" && li < KL.size - 1) {
                    li++
                    again()
                    return
                }
                if (e == 12 || e == 13) {
                    stopMic("زمانی کوردی پشتگیری نەکراوە")
                    return
                }
                if (e == 9) {
                    stopMic("ڕێگەپێدان بە مایک نییە")
                    return
                }
                if (e == 6 || e == 7) {
                    again()
                    return
                }
                stopMic("هەڵەی مایک " + e)
            }
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (lang == "ku") KL[li] else "en-US")
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        r.startListening(i)
    }
}
