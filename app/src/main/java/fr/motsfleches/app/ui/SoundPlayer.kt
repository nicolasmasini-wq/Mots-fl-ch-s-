package fr.motsfleches.app.ui

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator

/**
 * Retours du jeu : petits sons générés par le téléphone (pas de fichier audio) et vibrations.
 * Chacun s'active ou se coupe dans les réglages.
 */
class SoundPlayer(context: Context) {
    private val tones: ToneGenerator? = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 55) }.getOrNull()

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

    fun play(sound: GameSound, withSound: Boolean, withVibration: Boolean) {
        if (withSound) tones?.let { t ->
            runCatching {
                when (sound) {
                    GameSound.KEY -> t.startTone(ToneGenerator.TONE_PROP_BEEP, 25)
                    GameSound.ERROR -> t.startTone(ToneGenerator.TONE_PROP_NACK, 220)
                    GameSound.WORD -> t.startTone(ToneGenerator.TONE_PROP_ACK, 180)
                    GameSound.WIN -> t.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 600)
                }
            }
        }
        if (withVibration) vibrator?.takeIf { it.hasVibrator() }?.let { v ->
            runCatching {
                val effect = when (sound) {
                    GameSound.KEY -> VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE)
                    GameSound.ERROR -> VibrationEffect.createWaveform(longArrayOf(0, 90, 60, 90), -1)
                    GameSound.WORD -> VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE)
                    GameSound.WIN -> VibrationEffect.createWaveform(longArrayOf(0, 80, 70, 80, 70, 200), -1)
                }
                v.vibrate(effect)
            }
        }
    }

    fun release() {
        tones?.release()
    }
}
