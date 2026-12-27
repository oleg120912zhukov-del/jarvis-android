package com.jarvis.assistant

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.jarvis.assistant.ui.JarvisTheme
import com.jarvis.assistant.ui.MainScaffold
import com.jarvis.assistant.ui.OnboardingScreen

class MainActivity : ComponentActivity() {

    companion object {
        const val ACTION_ASSISTANT_LAUNCH = "com.jarvis.assistant.ACTION_ASSISTANT_LAUNCH"
        const val EXTRA_START_VOICE_INPUT = "extra_start_voice_input"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Handle assistant launch from system voice interaction
        handleAssistantIntent(intent)

        setContent {
            val context = LocalContext.current
            val prefs = remember {
                context.getSharedPreferences("jarvis_prefs", MODE_PRIVATE)
            }
            var showOnboarding by remember {
                mutableStateOf(!prefs.getBoolean("onboarding_done", false))
            }

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = JarvisTheme.BgDeep
            ) {
                if (showOnboarding) {
                    OnboardingScreen(
                        onFinished = {
                            prefs.edit().putBoolean("onboarding_done", true).apply()
                            showOnboarding = false
                        }
                    )
                } else {
                    MainScaffold()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAssistantIntent(intent)
    }

    private fun handleAssistantIntent(intent: Intent?) {
        if (intent?.action == ACTION_ASSISTANT_LAUNCH) {
            // UI shell: voice pipeline hooks in later stages
            intent.getBooleanExtra(EXTRA_START_VOICE_INPUT, false)
        }
    }
}
