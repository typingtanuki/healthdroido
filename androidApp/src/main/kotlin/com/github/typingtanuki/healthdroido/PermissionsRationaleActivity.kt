package com.github.typingtanuki.healthdroido

import android.os.Bundle
import android.widget.TextView
import androidx.activity.ComponentActivity

class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            TextView(this).apply {
                text =
                    "Health metrics and, if you choose to load them, medication records are read from " +
                    "Health Connect and shown in this app. They are not uploaded. " +
                    "Optional step-target alerts may read daily steps in the background when enabled. " +
                    "Medication record status does not confirm current use."
                textSize = 18f
                setPadding(32, 32, 32, 32)
            },
        )
    }
}
