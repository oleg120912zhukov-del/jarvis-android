package com.jarvis.assistant

import android.service.voice.VoiceInteractionService

/**
 * Android binds this service when JARVIS is selected as the system assistant.
 * Hotword detection remains controlled by Android and the device manufacturer.
 */
class JarvisVoiceInteractionService : VoiceInteractionService()
