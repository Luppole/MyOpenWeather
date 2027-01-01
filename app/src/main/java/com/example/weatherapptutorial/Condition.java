package com.example.weatherapptutorial;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

/** What the sky is doing, from the WMO weather codes that the forecast uses. */
enum Condition {
    CLEAR(R.string.clear, R.drawable.clear_day, R.drawable.clear_night, R.color.sky_clear),
    PARTLY(R.string.partly_cloudy, R.drawable.partly_day, R.drawable.partly_night, R.color.sky_clear),
    CLOUDY(R.string.cloudy, R.drawable.cloudy, R.drawable.cloudy, R.color.sky_cloudy),
    FOG(R.string.fog, R.drawable.fog, R.drawable.fog, R.color.sky_cloudy),
    RAIN(R.string.rain, R.drawable.rain, R.drawable.rain, R.color.sky_rain),
    SNOW(R.string.snow, R.drawable.snow, R.drawable.snow, R.color.sky_snow),
    STORM(R.string.storm, R.drawable.storm, R.drawable.storm, R.color.sky_storm);

    @StringRes final int label;
    @DrawableRes private final int day;
    @DrawableRes private final int night;
    @ColorRes private final int color;

    Condition(int label, int day, int night, int color) {
        this.label = label;
        this.day = day;
        this.night = night;
        this.color = color;
    }

    static Condition of(int code) {
        if (code <= 1) return CLEAR;
        if (code == 2) return PARTLY;
        if (code == 3) return CLOUDY;
        if (code <= 48) return FOG;
        if (code <= 67 || (code >= 80 && code <= 82)) return RAIN;
        if (code <= 77 || code == 85 || code == 86) return SNOW;
        return STORM;
    }

    boolean isWet() {
        return this == RAIN || this == STORM;
    }

    @DrawableRes
    int icon(boolean isDay) {
        return isDay ? day : night;
    }

    @ColorRes
    int color(boolean isDay) {
        return isDay ? color : R.color.sky_night;
    }
}
