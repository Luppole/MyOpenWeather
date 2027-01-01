package com.example.weatherapptutorial;

import androidx.annotation.StringRes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Chooses clothes for the hours that somebody is likely to be outside. */
final class Outfit {
    private static final int MORNING = 7;
    private static final int NIGHT = 22;
    private static final int LATE = 20;
    private static final int LIKELY_RAIN = 40;
    private static final int STRONG_WIND = 35;
    private static final int HIGH_UV = 6;
    private static final int WIDE_RANGE = 9;

    /** One thing to wear or take. `value` and `time` are what it was chosen for. */
    record Item(Kind kind, double value, LocalDateTime time) {
    }

    record Advice(LocalDate date, double coldest, double warmest, List<Item> items) {
    }

    enum Kind {
        WINTER_COAT(R.string.winter_coat, R.string.because_cold),
        WARM_COAT(R.string.warm_coat, R.string.because_cold),
        JACKET(R.string.jacket, R.string.because_cold),
        LIGHT_JACKET(R.string.light_jacket, R.string.because_cold),
        LONG_SLEEVES(R.string.long_sleeves, R.string.because_cold),
        T_SHIRT(R.string.t_shirt, R.string.because_warm),
        LAYERS(R.string.layers, R.string.because_warm),
        UMBRELLA(R.string.umbrella, R.string.because_rain),
        RAIN_JACKET(R.string.rain_jacket, R.string.because_rain_wind),
        BOOTS(R.string.boots, R.string.because_snow),
        SUN(R.string.sun_protection, R.string.because_uv);

        @StringRes final int label;
        @StringRes final int reason;

        Kind(int label, int reason) {
            this.label = label;
            this.reason = reason;
        }
    }

    private Outfit() {
    }

    /** For the rest of today, or for tomorrow when the evening has started. */
    static Advice choose(Forecast forecast) {
        LocalDateTime now = forecast.now().time();
        LocalDate date = now.getHour() < LATE ? now.toLocalDate() : now.toLocalDate().plusDays(1);
        return on(forecast, date, now);
    }

    /** For the hours of a day that end after a time. Null when the forecast doesn't have them. */
    static Advice on(Forecast forecast, LocalDate date, LocalDateTime after) {
        Forecast.Hour coldest = null, warmest = null, rain = null, snow = null, sun = null;
        double wind = 0;
        for (Forecast.Hour hour : forecast.hours()) {
            int clock = hour.time().getHour();
            boolean out = hour.time().toLocalDate().equals(date) && clock >= MORNING
                    && clock <= NIGHT && hour.time().plusHours(1).isAfter(after);
            if (!out) continue;
            if (coldest == null || hour.feelsLike() < coldest.feelsLike()) coldest = hour;
            if (warmest == null || hour.feelsLike() > warmest.feelsLike()) warmest = hour;
            if (hour.condition().isWet() && hour.rainChance() >= LIKELY_RAIN) {
                if (rain == null || hour.rainChance() > rain.rainChance()) rain = hour;
                wind = Math.max(wind, hour.wind());
            }
            if (hour.condition() == Condition.SNOW && snow == null) snow = hour;
            if (hour.uv() >= HIGH_UV && (sun == null || hour.uv() > sun.uv())) sun = hour;
        }
        if (coldest == null) return null;

        List<Item> items = new ArrayList<>();
        Kind clothes = forTemperature(coldest.feelsLike());
        Forecast.Hour because = clothes == Kind.T_SHIRT ? warmest : coldest;
        items.add(new Item(clothes, because.feelsLike(), because.time()));
        if (warmest.feelsLike() - coldest.feelsLike() >= WIDE_RANGE) {
            items.add(new Item(Kind.LAYERS, warmest.feelsLike(), warmest.time()));
        }
        if (rain != null) {
            Kind kind = wind >= STRONG_WIND ? Kind.RAIN_JACKET : Kind.UMBRELLA;
            items.add(new Item(kind, rain.rainChance(), rain.time()));
        }
        if (snow != null) items.add(new Item(Kind.BOOTS, 0, snow.time()));
        if (sun != null) items.add(new Item(Kind.SUN, sun.uv(), sun.time()));
        return new Advice(date, coldest.feelsLike(), warmest.feelsLike(), items);
    }

    static Kind forTemperature(double feelsLike) {
        if (feelsLike < 3) return Kind.WINTER_COAT;
        if (feelsLike < 9) return Kind.WARM_COAT;
        if (feelsLike < 14) return Kind.JACKET;
        if (feelsLike < 18) return Kind.LIGHT_JACKET;
        if (feelsLike < 23) return Kind.LONG_SLEEVES;
        return Kind.T_SHIRT;
    }
}
