package fr.motsfleches.app.ui

import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Petits sons de jeu générés par le téléphone (pas de fichier audio à embarquer).
 * Le volume suit celui des médias.
 */
class SoundPlayer {
    private val tones: ToneGenerator? = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 55) }.getOrNull()

    fun play(sound: GameSound) {
        val t = tones ?: return
        runCatching {
            when (sound) {
                GameSound.KEY -> t.startTone(ToneGenerator.TONE_PROP_BEEP, 25)
                GameSound.ERROR -> t.startTone(ToneGenerator.TONE_PROP_NACK, 220)
                GameSound.WORD -> t.startTone(ToneGenerator.TONE_PROP_ACK, 180)
                GameSound.WIN -> t.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 600)
            }
        }
    }

    fun release() {
        tones?.release()
    }
}
