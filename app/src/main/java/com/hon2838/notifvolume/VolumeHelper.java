package com.hon2838.notifvolume;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

final class VolumeHelper {

    private static final String TAG = "NotifVolume";
    private static final int SAMPLE_RATE = 24000;
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static AudioTrack activeTrack;
    private static short[] cachedChimePcm;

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

    /**
     * Plays a short two-note chime calibrated to the current STREAM_NOTIFICATION speaker dB level.
     *
     * On Wear OS, com.google.wear.services suppresses direct USAGE_NOTIFICATION playback from
     * third-party apps via AppOps (PLAY_AUDIO usage=USAGE_NOTIFICATION: mode=ignore), and many
     * watches leave settings/system/notification_sound unset. Playing a synthesized chime over an
     * unmuted carrier stream (ALARM or MEDIA) with AudioTrack gain matched to
     * getStreamVolumeDb(STREAM_NOTIFICATION, ...) works reliably from both MainActivity and the
     * Wear OS Tile without root or privileged permissions.
     */
    static synchronized boolean playNotificationSample(Context context) {
        stopSample();
        AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audioManager == null
                || audioManager.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) {
            return false;
        }

        int curNotif = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION);
        int maxNotif = Math.max(1, audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION));
        if (curNotif <= 0) {
            return false;
        }

        // Pick an unmuted carrier stream with the highest available headroom on the speaker.
        int alarmVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM);
        int mediaVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);

        int carrierStream;
        int carrierUsage;
        int carrierVol;
        float alarmDb = alarmVol > 0
                ? safeStreamDb(audioManager, AudioManager.STREAM_ALARM, alarmVol)
                : Float.NEGATIVE_INFINITY;
        float mediaDb = mediaVol > 0
                ? safeStreamDb(audioManager, AudioManager.STREAM_MUSIC, mediaVol)
                : Float.NEGATIVE_INFINITY;

        if (alarmDb >= mediaDb && alarmVol > 0) {
            carrierStream = AudioManager.STREAM_ALARM;
            carrierUsage = AudioAttributes.USAGE_ALARM;
            carrierVol = alarmVol;
        } else if (mediaVol > 0) {
            carrierStream = AudioManager.STREAM_MUSIC;
            carrierUsage = AudioAttributes.USAGE_MEDIA;
            carrierVol = mediaVol;
        } else {
            // Both alarm and media are at 0; fall back to USAGE_ALARM.
            carrierStream = AudioManager.STREAM_ALARM;
            carrierUsage = AudioAttributes.USAGE_ALARM;
            carrierVol = 0;
        }

        float targetDb = safeStreamDb(audioManager, AudioManager.STREAM_NOTIFICATION, curNotif);
        float carrierDb = carrierVol > 0
                ? safeStreamDb(audioManager, carrierStream, carrierVol)
                : 0f;

        float gain;
        if (Float.isFinite(targetDb) && Float.isFinite(carrierDb)) {
            float deltaDb = targetDb - carrierDb;
            gain = (float) Math.pow(10.0, Math.min(0.0, deltaDb) / 20.0);
        } else {
            gain = (float) curNotif / (float) maxNotif;
        }
        gain = Math.max(0.02f, Math.min(1.0f, gain));

        Log.d(TAG, "playNotificationSample: notif=" + curNotif + "/" + maxNotif
                + " targetDb=" + targetDb + " carrierStream=" + carrierStream
                + " carrierVol=" + carrierVol + " carrierDb=" + carrierDb + " gain=" + gain);

        try {
            short[] pcm = getChimePcm();
            int byteLen = pcm.length * 2;
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(carrierUsage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            AudioFormat format = new AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build();
            AudioTrack track = new AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteLen)
                    .build();
            track.write(pcm, 0, pcm.length);
            track.setVolume(gain);
            activeTrack = track;
            track.play();
            MAIN_HANDLER.postDelayed(VolumeHelper::stopSample, 650);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "Failed to play notification sample", e);
            stopSample();
            return false;
        }
    }

    static synchronized void stopSample() {
        MAIN_HANDLER.removeCallbacksAndMessages(null);
        if (activeTrack != null) {
            try {
                if (activeTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                    activeTrack.stop();
                }
            } catch (Exception ignored) {
            }
            try {
                activeTrack.release();
            } catch (Exception ignored) {
            }
            activeTrack = null;
        }
    }

    private static float safeStreamDb(AudioManager am, int stream, int index) {
        try {
            return am.getStreamVolumeDb(stream, index, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER);
        } catch (Exception e) {
            return Float.NaN;
        }
    }

    /** Generates a clean 360ms two-note bell chime (880 Hz -> 1318.5 Hz, A5 -> E6). */
    private static short[] getChimePcm() {
        if (cachedChimePcm != null) return cachedChimePcm;
        int totalSamples = (int) (SAMPLE_RATE * 0.38f);
        short[] pcm = new short[totalSamples];
        int note1Len = (int) (SAMPLE_RATE * 0.14f);
        int note2Start = (int) (SAMPLE_RATE * 0.12f);
        int note2Len = totalSamples - note2Start;

        for (int i = 0; i < totalSamples; i++) {
            double sample = 0.0;
            if (i < note1Len) {
                double t = i / (double) SAMPLE_RATE;
                double attack = Math.min(1.0, i / (SAMPLE_RATE * 0.008));
                double env = attack * Math.exp(-t * 18.0);
                sample += env * (0.75 * Math.sin(2.0 * Math.PI * 880.0 * t)
                        + 0.25 * Math.sin(2.0 * Math.PI * 1760.0 * t));
            }
            if (i >= note2Start) {
                int j = i - note2Start;
                double t = j / (double) SAMPLE_RATE;
                double attack = Math.min(1.0, j / (SAMPLE_RATE * 0.008));
                double env = attack * Math.exp(-t * 12.0);
                sample += env * (0.75 * Math.sin(2.0 * Math.PI * 1318.5 * t)
                        + 0.25 * Math.sin(2.0 * Math.PI * 2637.0 * t));
            }
            double clamped = Math.max(-1.0, Math.min(1.0, sample * 0.85));
            pcm[i] = (short) (clamped * Short.MAX_VALUE);
        }
        cachedChimePcm = pcm;
        return pcm;
    }
}
