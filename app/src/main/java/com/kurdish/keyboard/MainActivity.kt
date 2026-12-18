package com.kurdish.keyboard

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val l = LinearLayout(this)
        l.orientation = LinearLayout.VERTICAL
        l.setPadding(48, 80, 48, 48)
        l.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val t = TextView(this)
        t.text = "کیبۆردی کوردی و ئینگلیزی\n\nبەم ڕیزبەندییە چالاکی بکە:"
        t.textSize = 20f
        l.addView(t)
        val b1 = Button(this)
        b1.text = "١. چالاککردنی کیبۆرد"
        b1.setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        l.addView(b1)
        val b2 = Button(this)
        b2.text = "٢. ڕێگەپێدان بە مایک"
        b2.setOnClickListener { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1) }
        l.addView(b2)
        val b3 = Button(this)
        b3.text = "٣. هەڵبژاردنی کیبۆرد"
        b3.setOnClickListener {
            val m = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            m.showInputMethodPicker()
        }
        l.addView(b3)
        val sv = ScrollView(this)
        sv.addView(l)
        setContentView(sv)
    }
}
