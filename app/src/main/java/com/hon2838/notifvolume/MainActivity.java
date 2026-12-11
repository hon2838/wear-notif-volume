package com.hon2838.notifvolume;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.wear.tiles.TileService;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private AudioManager audioManager;
    private TextView notifLevelText;
    private TextView ringerStatusText;
    private final List<View> notifBarSegments = new ArrayList<>();

    private static class StreamRow {
        final int streamType;
        final String label;
        TextView valueView;

        StreamRow(int streamType, String label) {
            this.streamType = streamType;
            this.label = label;
        }
    }

    private final List<StreamRow> extraRows = new ArrayList<>();
    private float rotaryAccum = 0f;

    private final BroadcastReceiver volumeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshUi();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.BLACK);
        scrollView.setFillViewport(true);
        scrollView.setVerticalScrollBarEnabled(false);

        int screenW = getResources().getDisplayMetrics().widthPixels;
        int sidePad = Math.max(dp(16), (int) (screenW * 0.08f));
        int topBottomPad = Math.max(dp(24), (int) (screenW * 0.11f));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(sidePad, topBottomPad, sidePad, topBottomPad + dp(12));
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);

        TextView title = new TextView(this);
        title.setText("Notification");
        title.setTextColor(Color.parseColor("#A8C7FA"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        ringerStatusText = new TextView(this);
        ringerStatusText.setTextColor(Color.parseColor("#9AA0A6"));
        ringerStatusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        ringerStatusText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = dp(2);
        statusLp.bottomMargin = dp(10);
        root.addView(ringerStatusText, statusLp);

        LinearLayout mainRow = new LinearLayout(this);
        mainRow.setOrientation(LinearLayout.HORIZONTAL);
        mainRow.setGravity(Gravity.CENTER);
        root.addView(mainRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView minusBtn = makeRoundButton("−", dp(46), 24, "#1F2933", "#E8EAED");
        minusBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            adjustStream(AudioManager.STREAM_NOTIFICATION, -1, true);
        });
        mainRow.addView(minusBtn);

        notifLevelText = new TextView(this);
        notifLevelText.setTextColor(Color.WHITE);
        notifLevelText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        notifLevelText.setTypeface(Typeface.DEFAULT_BOLD);
        notifLevelText.setGravity(Gravity.CENTER);
        mainRow.addView(notifLevelText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView plusBtn = makeRoundButton("+", dp(46), 24, "#1F3B57", "#A8C7FA");
        plusBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            adjustStream(AudioManager.STREAM_NOTIFICATION, +1, true);
        });
        mainRow.addView(plusBtn);

        int maxNotif = Math.max(1, audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION));
        LinearLayout notifBarContainer = new LinearLayout(this);
        notifBarContainer.setOrientation(LinearLayout.HORIZONTAL);
        notifBarContainer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
        barLp.topMargin = dp(12);
        barLp.bottomMargin = dp(12);
        barLp.leftMargin = dp(8);
        barLp.rightMargin = dp(8);
        root.addView(notifBarContainer, barLp);

        notifBarSegments.clear();
        for (int i = 0; i < maxNotif; i++) {
            View seg = new View(this);
            LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(0, dp(6), 1f);
            if (i > 0) segLp.leftMargin = dp(3);
            notifBarContainer.addView(seg, segLp);
            notifBarSegments.add(seg);
        }

        TextView testBtn = new TextView(this);
        testBtn.setText("Test Sound");
        testBtn.setTextColor(Color.parseColor("#081D33"));
        testBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        testBtn.setTypeface(Typeface.DEFAULT_BOLD);
        testBtn.setGravity(Gravity.CENTER);
        testBtn.setPadding(dp(18), dp(8), dp(18), dp(8));
        testBtn.setBackground(makePillDrawable("#A8C7FA", dp(20)));
        testBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            if (!VolumeHelper.playNotificationSample(this)) {
                Toast.makeText(this, "Notification volume is muted", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams testLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        testLp.bottomMargin = dp(16);
        root.addView(testBtn, testLp);

        TextView moreLabel = new TextView(this);
        moreLabel.setText("Other Streams");
        moreLabel.setTextColor(Color.parseColor("#7A828A"));
        moreLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        moreLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams moreLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        moreLp.topMargin = dp(4);
        moreLp.bottomMargin = dp(6);
        root.addView(moreLabel, moreLp);

        addExtraStreamRow(root, AudioManager.STREAM_RING, "Ring");
        addExtraStreamRow(root, AudioManager.STREAM_ALARM, "Alarm");
        addExtraStreamRow(root, AudioManager.STREAM_MUSIC, "Media");

        scrollView.addView(root);
        setContentView(scrollView);
        root.requestFocus();
        refreshUi();
    }

    private void addExtraStreamRow(LinearLayout parent, int streamType, String label) {
        StreamRow row = new StreamRow(streamType, label);
        extraRows.add(row);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(10), dp(6), dp(10), dp(6));
        card.setBackground(makePillDrawable("#161A1E", dp(18)));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = dp(6);
        parent.addView(card, cardLp);

        TextView minus = makeRoundButton("−", dp(32), 16, "#262C33", "#E8EAED");
        minus.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            adjustStream(streamType, -1, false);
        });
        card.addView(minus);

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        card.addView(center, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextColor(Color.parseColor("#BDC1C6"));
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        lbl.setGravity(Gravity.CENTER);
        center.addView(lbl);

        TextView val = new TextView(this);
        val.setTextColor(Color.WHITE);
        val.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        val.setTypeface(Typeface.DEFAULT_BOLD);
        val.setGravity(Gravity.CENTER);
        center.addView(val);
        row.valueView = val;

        TextView plus = makeRoundButton("+", dp(32), 16, "#262C33", "#A8C7FA");
        plus.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            adjustStream(streamType, +1, false);
        });
        card.addView(plus);
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.media.VOLUME_CHANGED_ACTION");
        filter.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);
        registerReceiver(volumeReceiver, filter, Context.RECEIVER_EXPORTED);
        refreshUi();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(volumeReceiver);
        } catch (IllegalArgumentException ignored) {
        }
        VolumeHelper.stopSample();
        TileService.getUpdater(this).requestUpdate(NotifVolumeTileService.class);
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_SCROLL
                && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
            float delta = -event.getAxisValue(MotionEvent.AXIS_SCROLL);
            rotaryAccum += delta;
            if (Math.abs(rotaryAccum) >= 1f) {
                int step = rotaryAccum > 0 ? 1 : -1;
                rotaryAccum = 0f;
                adjustStream(AudioManager.STREAM_NOTIFICATION, step, true);
            }
            return true;
        }
        return super.onGenericMotionEvent(event);
    }

    private void adjustStream(int streamType, int delta, boolean playFeedback) {
        if (!VolumeHelper.stepStream(this, streamType, delta, playFeedback)) {
            Toast.makeText(this, "Blocked by Do Not Disturb", Toast.LENGTH_SHORT).show();
        }
        refreshUi();
        if (streamType == AudioManager.STREAM_NOTIFICATION) {
            TileService.getUpdater(this).requestUpdate(NotifVolumeTileService.class);
        }
    }

    private void refreshUi() {
        int curNotif = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION);
        int maxNotif = Math.max(1, audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION));
        int ringer = audioManager.getRingerMode();

        notifLevelText.setText(curNotif + "/" + maxNotif);

        if (ringer == AudioManager.RINGER_MODE_SILENT) {
            ringerStatusText.setText("Ringer: Silent (muted)");
            ringerStatusText.setTextColor(Color.parseColor("#F28B82"));
        } else if (ringer == AudioManager.RINGER_MODE_VIBRATE) {
            ringerStatusText.setText("Ringer: Vibrate (muted)");
            ringerStatusText.setTextColor(Color.parseColor("#FDD663"));
        } else {
            ringerStatusText.setText(curNotif == 0 ? "Ringer: Normal (0 = silent)" : "Ringer: Normal");
            ringerStatusText.setTextColor(Color.parseColor("#81C995"));
        }

        for (int i = 0; i < notifBarSegments.size(); i++) {
            boolean filled = i < curNotif;
            notifBarSegments.get(i).setBackground(
                    makePillDrawable(filled ? "#A8C7FA" : "#283038", dp(3)));
        }

        for (StreamRow row : extraRows) {
            int c = audioManager.getStreamVolume(row.streamType);
            int m = audioManager.getStreamMaxVolume(row.streamType);
            row.valueView.setText(c + " / " + m);
        }
    }

    private TextView makeRoundButton(String text, int sizePx, float textSp, String bgHex, String fgHex) {
        TextView btn = new TextView(this);
        btn.setText(text);
        btn.setTextColor(Color.parseColor(fgHex));
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(makePillDrawable(bgHex, sizePx / 2));
        btn.setLayoutParams(new LinearLayout.LayoutParams(sizePx, sizePx));
        return btn;
    }

    private GradientDrawable makePillDrawable(String colorHex, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor(colorHex));
        d.setCornerRadius(radiusPx);
        return d;
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
