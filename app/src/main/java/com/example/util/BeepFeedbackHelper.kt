package com.example.util

import android.media.AudioManager
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object BeepFeedbackHelper {
  fun playScanBeep() {
    CoroutineScope(Dispatchers.Default).launch {
      var toneGenerator: ToneGenerator? = null
      try {
        toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 95)
        toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 160)
        delay(220)
      } catch (_: Throwable) {
        // Ignore on devices/emulators without audio output
      } finally {
        try {
          toneGenerator?.release()
        } catch (_: Throwable) {
        }
      }
    }
  }
}
