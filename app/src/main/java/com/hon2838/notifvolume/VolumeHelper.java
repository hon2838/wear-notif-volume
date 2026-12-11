package com.hon2838.notifvolume;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

final class VolumeHelper {

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static Ringtone activeRingtone;
    private static ToneGenerator activeTone;

    private VolumeHelper() {}

    static boolean stepStream(Context context, int streamType, int delta, boolean playFeedback) {
        AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audioManager == null) return false;
        int cur = audioManager.getStreamVolume(streamType);
        int min = audioManager.getStreamMinVolume(streamType);
        int max = audioManager.getStreamMaxVolume(streamType);
        int next = Math.max(min, Math.min(max, cur + delta));
        try {
            if (streamType == AudioManager.STREAM_NOTIFICATION
                    && next > 0
                    && audioManager.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) {
                audioManager.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
            }
            int flags = playFeedback ? AudioManager.FLAG_PLAY_SOUND : 0;
            audioManager.setStreamVolume(streamType, next, flags);
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    static boolean playNotificationSample(Context context) {
        stopSample();
        AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audioManager == null
                || audioManager.getRingerMode() != AudioManager.RINGER_MODE_NORMAL
                || audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION) == 0) {
            return false;
        }
        try {
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            if (uri == null) {
                uri = Settings.System.DEFAULT_NOTIFICATION_URI;
            }
            Ringtone ringtone = RingtoneManager.getRingtone(context.getApplicationContext(), uri);
            if (ringtone != null) {
                ringtone.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
                activeRingtone = ringtone;
                ringtone.play();
                MAIN_HANDLER.postDelayed(VolumeHelper::stopSample, 2000);
                return true;
            }
        } catch (Exception ignored) {
        }
        try {
            activeTone = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85);
            activeTone.startTone(ToneGenerator.TONE_PROP_BEEP2, 300);
            MAIN_HANDLER.postDelayed(VolumeHelper::stopSample, 500);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    static void stopSample() {
        MAIN_HANDLER.removeCallbacksAndMessages(null);
        if (activeRingtone != null) {
            try {
                if (activeRingtone.isPlaying()) activeRingtone.stop();
            } catch (Exception ignored) {
            }
            activeRingtone = null;
        }
        if (activeTone != null) {
            try {
                activeTone.release();
            } catch (Exception ignored) {
            }
            activeTone = null;
        }
    }
}
