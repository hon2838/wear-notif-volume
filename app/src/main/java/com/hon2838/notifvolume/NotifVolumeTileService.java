package com.hon2838.notifvolume;

import android.content.Context;
import android.media.AudioManager;

import androidx.annotation.NonNull;
import androidx.wear.protolayout.ActionBuilders;
import androidx.wear.protolayout.ColorBuilders;
import androidx.wear.protolayout.DimensionBuilders;
import androidx.wear.protolayout.LayoutElementBuilders;
import androidx.wear.protolayout.ModifiersBuilders;
import androidx.wear.protolayout.ResourceBuilders;
import androidx.wear.protolayout.TimelineBuilders;
import androidx.wear.tiles.EventBuilders;
import androidx.wear.tiles.RequestBuilders;
import androidx.wear.tiles.TileBuilders;
import androidx.wear.tiles.TileService;

import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

public class NotifVolumeTileService extends TileService {

    private static final String RESOURCES_VERSION = "1";
    private static final String CLICK_DEC = "dec";
    private static final String CLICK_INC = "inc";
    private static final String CLICK_TEST = "test";
    private static final String CLICK_OPEN = "open";

    @NonNull
    @Override
    protected ListenableFuture<TileBuilders.Tile> onTileRequest(
            @NonNull RequestBuilders.TileRequest requestParams) {
        String lastClick = requestParams.getCurrentState() != null
                ? requestParams.getCurrentState().getLastClickableId()
                : "";

        if (CLICK_DEC.equals(lastClick)) {
            VolumeHelper.stepStream(this, AudioManager.STREAM_NOTIFICATION, -1, true);
        } else if (CLICK_INC.equals(lastClick)) {
            VolumeHelper.stepStream(this, AudioManager.STREAM_NOTIFICATION, +1, true);
        } else if (CLICK_TEST.equals(lastClick)) {
            VolumeHelper.playNotificationSample(this);
        }

        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        int cur = am != null ? am.getStreamVolume(AudioManager.STREAM_NOTIFICATION) : 0;
        int max = am != null ? Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION)) : 7;
        int ringer = am != null ? am.getRingerMode() : AudioManager.RINGER_MODE_NORMAL;

        LayoutElementBuilders.LayoutElement root = buildTileLayout(cur, max, ringer);

        TimelineBuilders.Timeline timeline = new TimelineBuilders.Timeline.Builder()
                .addTimelineEntry(
                        new TimelineBuilders.TimelineEntry.Builder()
                                .setLayout(
                                        new LayoutElementBuilders.Layout.Builder()
                                                .setRoot(root)
                                                .build())
                                .build())
                .build();

        TileBuilders.Tile tile = new TileBuilders.Tile.Builder()
                .setResourcesVersion(RESOURCES_VERSION)
                .setTileTimeline(timeline)
                .build();

        return Futures.immediateFuture(tile);
    }

    @NonNull
    @Override
    protected ListenableFuture<ResourceBuilders.Resources> onTileResourcesRequest(
            @NonNull RequestBuilders.ResourcesRequest requestParams) {
        return Futures.immediateFuture(
                new ResourceBuilders.Resources.Builder()
                        .setVersion(RESOURCES_VERSION)
                        .build());
    }

    @Override
    protected void onTileEnterEvent(@NonNull EventBuilders.TileEnterEvent requestParams) {
        super.onTileEnterEvent(requestParams);
        getUpdater(this).requestUpdate(NotifVolumeTileService.class);
    }

    private LayoutElementBuilders.LayoutElement buildTileLayout(int cur, int max, int ringer) {
        String statusText;
        int statusColor;
        if (ringer == AudioManager.RINGER_MODE_SILENT) {
            statusText = "Silent (muted)";
            statusColor = 0xFFF28B82;
        } else if (ringer == AudioManager.RINGER_MODE_VIBRATE) {
            statusText = "Vibrate (muted)";
            statusColor = 0xFFFDD663;
        } else {
            statusText = cur == 0 ? "Normal (0 = silent)" : "Normal";
            statusColor = 0xFF81C995;
        }

        ActionBuilders.LaunchAction openAppAction = new ActionBuilders.LaunchAction.Builder()
                .setAndroidActivity(
                        new ActionBuilders.AndroidActivity.Builder()
                                .setPackageName(getPackageName())
                                .setClassName(MainActivity.class.getName())
                                .build())
                .build();

        ModifiersBuilders.Clickable openClickable = new ModifiersBuilders.Clickable.Builder()
                .setId(CLICK_OPEN)
                .setOnClick(openAppAction)
                .build();

        // Header
        LayoutElementBuilders.Text titleText = new LayoutElementBuilders.Text.Builder()
                .setText("Notification")
                .setFontStyle(new LayoutElementBuilders.FontStyle.Builder()
                        .setSize(DimensionBuilders.sp(15))
                        .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                        .setColor(ColorBuilders.argb(0xFFA8C7FA))
                        .build())
                .setModifiers(new ModifiersBuilders.Modifiers.Builder()
                        .setClickable(openClickable)
                        .build())
                .build();

        LayoutElementBuilders.Text subtitleText = new LayoutElementBuilders.Text.Builder()
                .setText(statusText)
                .setFontStyle(new LayoutElementBuilders.FontStyle.Builder()
                        .setSize(DimensionBuilders.sp(11))
                        .setColor(ColorBuilders.argb(statusColor))
                        .build())
                .build();

        // Center row: [ - ]   1/7   [ + ]
        LayoutElementBuilders.Box minusBtn = buildRoundButton("−", CLICK_DEC, 0xFF1F2933, 0xFFE8EAED);
        LayoutElementBuilders.Box plusBtn = buildRoundButton("+", CLICK_INC, 0xFF1F3B57, 0xFFA8C7FA);

        LayoutElementBuilders.Box levelBox = new LayoutElementBuilders.Box.Builder()
                .setWidth(DimensionBuilders.dp(66))
                .setHeight(DimensionBuilders.dp(46))
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
                .setModifiers(new ModifiersBuilders.Modifiers.Builder()
                        .setClickable(openClickable)
                        .build())
                .addContent(new LayoutElementBuilders.Text.Builder()
                        .setText(cur + "/" + max)
                        .setFontStyle(new LayoutElementBuilders.FontStyle.Builder()
                                .setSize(DimensionBuilders.sp(24))
                                .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                .setColor(ColorBuilders.argb(0xFFFFFFFF))
                                .build())
                        .build())
                .build();

        LayoutElementBuilders.Row controlRow = new LayoutElementBuilders.Row.Builder()
                .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
                .addContent(minusBtn)
                .addContent(levelBox)
                .addContent(plusBtn)
                .build();

        // Segmented volume bar
        LayoutElementBuilders.Row.Builder barBuilder = new LayoutElementBuilders.Row.Builder()
                .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER);
        float segWidth = Math.max(8f, Math.min(20f, (132f - (max - 1) * 3f) / max));
        for (int i = 0; i < max; i++) {
            if (i > 0) {
                barBuilder.addContent(new LayoutElementBuilders.Spacer.Builder()
                        .setWidth(DimensionBuilders.dp(3))
                        .build());
            }
            int segColor = (i < cur) ? 0xFFA8C7FA : 0xFF283038;
            barBuilder.addContent(new LayoutElementBuilders.Box.Builder()
                    .setWidth(DimensionBuilders.dp(segWidth))
                    .setHeight(DimensionBuilders.dp(6))
                    .setModifiers(new ModifiersBuilders.Modifiers.Builder()
                            .setBackground(new ModifiersBuilders.Background.Builder()
                                    .setColor(ColorBuilders.argb(segColor))
                                    .setCorner(new ModifiersBuilders.Corner.Builder()
                                            .setRadius(DimensionBuilders.dp(3))
                                            .build())
                                    .build())
                            .build())
                    .build());
        }

        // Bottom Test Sound pill button
        LayoutElementBuilders.Box testBtn = new LayoutElementBuilders.Box.Builder()
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
                .setModifiers(new ModifiersBuilders.Modifiers.Builder()
                        .setBackground(new ModifiersBuilders.Background.Builder()
                                .setColor(ColorBuilders.argb(0xFFA8C7FA))
                                .setCorner(new ModifiersBuilders.Corner.Builder()
                                        .setRadius(DimensionBuilders.dp(18))
                                        .build())
                                .build())
                        .setPadding(new ModifiersBuilders.Padding.Builder()
                                .setStart(DimensionBuilders.dp(16))
                                .setEnd(DimensionBuilders.dp(16))
                                .setTop(DimensionBuilders.dp(7))
                                .setBottom(DimensionBuilders.dp(7))
                                .build())
                        .setClickable(new ModifiersBuilders.Clickable.Builder()
                                .setId(CLICK_TEST)
                                .setOnClick(new ActionBuilders.LoadAction.Builder().build())
                                .build())
                        .build())
                .addContent(new LayoutElementBuilders.Text.Builder()
                        .setText("Test Sound")
                        .setFontStyle(new LayoutElementBuilders.FontStyle.Builder()
                                .setSize(DimensionBuilders.sp(12))
                                .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                .setColor(ColorBuilders.argb(0xFF081D33))
                                .build())
                        .build())
                .build();

        LayoutElementBuilders.Column column = new LayoutElementBuilders.Column.Builder()
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .addContent(titleText)
                .addContent(new LayoutElementBuilders.Spacer.Builder()
                        .setHeight(DimensionBuilders.dp(2))
                        .build())
                .addContent(subtitleText)
                .addContent(new LayoutElementBuilders.Spacer.Builder()
                        .setHeight(DimensionBuilders.dp(10))
                        .build())
                .addContent(controlRow)
                .addContent(new LayoutElementBuilders.Spacer.Builder()
                        .setHeight(DimensionBuilders.dp(12))
                        .build())
                .addContent(barBuilder.build())
                .addContent(new LayoutElementBuilders.Spacer.Builder()
                        .setHeight(DimensionBuilders.dp(12))
                        .build())
                .addContent(testBtn)
                .build();

        return new LayoutElementBuilders.Box.Builder()
                .setWidth(DimensionBuilders.expand())
                .setHeight(DimensionBuilders.expand())
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
                .setModifiers(new ModifiersBuilders.Modifiers.Builder()
                        .setBackground(new ModifiersBuilders.Background.Builder()
                                .setColor(ColorBuilders.argb(0xFF000000))
                                .build())
                        .build())
                .addContent(column)
                .build();
    }

    private LayoutElementBuilders.Box buildRoundButton(
            String label, String clickId, int bgColor, int fgColor) {
        return new LayoutElementBuilders.Box.Builder()
                .setWidth(DimensionBuilders.dp(46))
                .setHeight(DimensionBuilders.dp(46))
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
                .setModifiers(new ModifiersBuilders.Modifiers.Builder()
                        .setBackground(new ModifiersBuilders.Background.Builder()
                                .setColor(ColorBuilders.argb(bgColor))
                                .setCorner(new ModifiersBuilders.Corner.Builder()
                                        .setRadius(DimensionBuilders.dp(23))
                                        .build())
                                .build())
                        .setClickable(new ModifiersBuilders.Clickable.Builder()
                                .setId(clickId)
                                .setOnClick(new ActionBuilders.LoadAction.Builder().build())
                                .build())
                        .build())
                .addContent(new LayoutElementBuilders.Text.Builder()
                        .setText(label)
                        .setFontStyle(new LayoutElementBuilders.FontStyle.Builder()
                                .setSize(DimensionBuilders.sp(22))
                                .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                .setColor(ColorBuilders.argb(fgColor))
                                .build())
                        .build())
                .build();
    }
}
