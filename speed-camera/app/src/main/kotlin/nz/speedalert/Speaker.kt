package nz.speedalert

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlin.math.roundToInt

/** Speaks warnings, lowering other audio while it talks. Use from the main thread. */
class Speaker(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes).build()
    private val main = Handler(Looper.getMainLooper())
    private val waiting = mutableListOf<String>()
    private var ready = false
    private var pending = 0
    private var nextId = 0

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) main.post { onReady() }
    }

    private fun onReady() {
        tts.setAudioAttributes(attributes)
        if (tts.setLanguage(Locale("en", "NZ")) < TextToSpeech.LANG_AVAILABLE) tts.setLanguage(Locale.ENGLISH)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = finished()

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = finished()
        })
        ready = true
        waiting.forEach(::say)
        waiting.clear()
    }

    fun say(text: String) {
        if (!ready) {
            waiting += text
            return
        }
        pending++
        audio.requestAudioFocus(focus)
        if (tts.speak(text, TextToSpeech.QUEUE_ADD, null, "alert-${nextId++}") != TextToSpeech.SUCCESS) finished()
    }

    private fun finished() {
        main.post { if (--pending <= 0) { pending = 0; audio.abandonAudioFocusRequest(focus) } }
    }

    fun close() {
        audio.abandonAudioFocusRequest(focus)
        tts.shutdown()
    }
}

private fun rounded(metres: Int) = (metres / 50.0).roundToInt() * 50

private fun kilometres(metres: Int): String {
    val tenths = (metres / 100.0).roundToInt()
    return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}

fun Alert.spoken(): String = when (this) {
    is Alert.CameraAhead -> {
        val kind = if (camera.type == CameraType.SPOT) "Speed camera" else "Red light camera"
        "$kind in ${rounded(distanceM)} metres."
    }
    is Alert.ZoneAhead -> "Average speed camera zone in ${rounded(distanceM)} metres."
    is Alert.ZoneStarted -> {
        val limit = if (zone.limits.size == 1) "Limit ${zone.limits[0]}." else "The speed limit changes in this zone."
        "Average speed zone started, ${kilometres(zone.lengthM)} kilometres. $limit"
    }
    is Alert.ZoneEnded -> "Average speed zone ended. Your average was about $averageKmh."
}
