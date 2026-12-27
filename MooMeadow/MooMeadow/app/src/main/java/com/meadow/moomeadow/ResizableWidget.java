package com.meadow.moomeadow;

import android.appwidget.AppWidgetManager;
import android.os.Bundle;

public class ResizableWidget extends BaseCowWidgetProvider {
    public ResizableWidget() { super(R.layout.w_garden, 3, true, false); }

    @Override protected ViewSpec specFor(AppWidgetManager manager, int widgetId) {
        Bundle options = manager.getAppWidgetOptions(widgetId);
        int width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 150);
        int height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110);
        if (height < 85) return new ViewSpec(R.layout.w_strip, 1, false);
        if (width < 175 || height < 145) return new ViewSpec(R.layout.w_card, 2, false);
        if (width >= 235) return new ViewSpec(R.layout.w_stats, 4, false);
        return new ViewSpec(R.layout.w_garden, 3, false);
    }
}
