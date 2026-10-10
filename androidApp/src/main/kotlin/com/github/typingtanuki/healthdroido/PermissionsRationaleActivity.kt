package com.github.typingtanuki.healthdroido

import android.os.Bundle
import android.widget.TextView
import androidx.activity.ComponentActivity

class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            TextView(this).apply {
                text = "Health data is read from Health Connect and displayed in this app. It is not uploaded."
                textSize = 18f
                setPadding(32, 32, 32, 32)
            },
        )
    }
}
