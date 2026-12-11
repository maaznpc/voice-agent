package com.example.heykali

import android.app.Activity
import android.os.Bundle

class TriggerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        ChatGptLauncher.launch(this)
        finish()
    }
}
