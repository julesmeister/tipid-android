package com.julesmeister.tipid.feature.cooking

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper

/** Plays the cooking alarm on the alarm volume, looping until stopped. The chosen sound is saved. */
object CookingAlarmPlayer {
    private const val PREFS = "tipid_cooking_prefs"
    private const val KEY = "alarm_uri"
    private var ringtone: Ringtone? = null
    private val handler = Handler(Looper.getMainLooper())

    fun soundUri(context: Context): Uri? {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return saved?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    fun soundName(context: Context): String = runCatching {
        soundUri(context)?.let { RingtoneManager.getRingtone(context, it)?.getTitle(context) }
    }.getOrNull() ?: "Default alarm"

    fun save(context: Context, uri: Uri?) {
        val edit = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (uri == null) edit.remove(KEY) else edit.putString(KEY, uri.toString())
        edit.apply()
    }

    fun play(context: Context, seconds: Long = 30L) {
        stop()
        val uri = soundUri(context) ?: return
        val tone = RingtoneManager.getRingtone(context.applicationContext, uri) ?: return
        tone.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        if (Build.VERSION.SDK_INT >= 28) tone.setLooping(true)
        tone.play()
        ringtone = tone
        handler.postDelayed({ stop() }, seconds * 1000L)
    }

    fun preview(context: Context) = play(context, 3L)

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        runCatching { ringtone?.stop() }
        ringtone = null
    }
}
