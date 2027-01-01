package com.example.weatherapptutorial;

import androidx.annotation.StringRes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Chooses what to take on a trip, from the clothes that {@link Outfit} advises for each day. */
final class Packing {
    /** Nobody takes more than this of one thing. After that it is time to do the laundry. */
    private static final int MOST = 8;
    /** Trousers and sweaters are worn for a few days. */
    private static final int DAYS_FOR_ONE = 3;
    private static final int SWEATER = 14;
    private static final int T_SHIRT = 23;
    private static final int SHORTS = 26;
    private static final int SWIMMING = 29;

    enum Thing {
        WINTER_COAT(R.string.winter_coat),
        WARM_COAT(R.string.warm_coat),
        JACKET(R.string.pack_jacket),
        LIGHT_JACKET(R.string.light_jacket),
        SWEATERS(R.string.pack_sweaters),
        LONG_SLEEVES(R.string.pack_long_sleeves),
        T_SHIRTS(R.string.pack_t_shirts),
        TROUSERS(R.string.pack_trousers),
        SHORTS(R.string.pack_shorts),
        UNDERWEAR(R.string.pack_underwear),
        UMBRELLA(R.string.umbrella),
        RAIN_JACKET(R.string.rain_jacket),
        BOOTS(R.string.boots),
        SUN(R.string.sun_protection),
        SWIMWEAR(R.string.pack_swimwear),
        TOILETRIES(R.string.pack_toiletries),
        CHARGER(R.string.pack_charger),
        DOCUMENTS(R.string.pack_documents);

        @StringRes final int label;

        Thing(int label) {
            this.label = label;
        }
    }

    /**
     * How many to take of one thing, and the days that it is for. `feelsLike` is the temperature that it
     * was chosen for, or NaN. What is needed on every trip has no days.
     */
    record Item(Thing thing, int count, List<LocalDate> days, double feelsLike) {
    }

    private Packing() {
    }

    static List<Item> choose(Forecast forecast, LocalDate from, LocalDate to) {
        List<LocalDate> all = new ArrayList<>(), sweaters = new ArrayList<>(), sleeves = new ArrayList<>(),
                shirts = new ArrayList<>(), shorts = new ArrayList<>(), trousers = new ArrayList<>(),
                rain = new ArrayList<>(), snow = new ArrayList<>(), sun = new ArrayList<>();
        Outfit.Advice coldest = null, warmest = null;
        boolean windy = false;
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            Outfit.Advice advice = Outfit.on(forecast, day, day.atStartOfDay());
            if (advice == null) continue;
            all.add(day);
            if (coldest == null || advice.coldest() < coldest.coldest()) coldest = advice;
            if (warmest == null || advice.warmest() > warmest.warmest()) warmest = advice;
            if (advice.coldest() < SWEATER) sweaters.add(day);
            (advice.warmest() >= T_SHIRT ? shirts : sleeves).add(day);
            (advice.warmest() >= SHORTS ? shorts : trousers).add(day);
            for (Outfit.Item item : advice.items()) {
                switch (item.kind()) {
                    case RAIN_JACKET -> {
                        windy = true;
                        rain.add(day);
                    }
                    case UMBRELLA -> rain.add(day);
                    case BOOTS -> snow.add(day);
                    case SUN -> sun.add(day);
                    default -> {
                    }
                }
            }
        }
        List<Item> items = new ArrayList<>();
        if (coldest == null) return items;

        Thing coat = switch (Outfit.forTemperature(coldest.coldest())) {
            case WINTER_COAT -> Thing.WINTER_COAT;
            case WARM_COAT -> Thing.WARM_COAT;
            case JACKET -> Thing.JACKET;
            case LIGHT_JACKET -> Thing.LIGHT_JACKET;
            default -> null;
        };
        if (coat != null) items.add(new Item(coat, 1, List.of(coldest.date()), coldest.coldest()));
        add(items, Thing.SWEATERS, forDays(sweaters), sweaters);
        add(items, Thing.LONG_SLEEVES, sleeves.size(), sleeves);
        add(items, Thing.T_SHIRTS, shirts.size(), shirts);
        add(items, Thing.TROUSERS, forDays(trousers), trousers);
        add(items, Thing.SHORTS, forDays(shorts), shorts);
        add(items, Thing.UNDERWEAR, all.size(), all);
        add(items, windy ? Thing.RAIN_JACKET : Thing.UMBRELLA, Math.min(1, rain.size()), rain);
        add(items, Thing.BOOTS, Math.min(1, snow.size()), snow);
        add(items, Thing.SUN, Math.min(1, sun.size()), sun);
        if (warmest.warmest() >= SWIMMING) {
            items.add(new Item(Thing.SWIMWEAR, 1, List.of(warmest.date()), warmest.warmest()));
        }
        for (Thing always : List.of(Thing.TOILETRIES, Thing.CHARGER, Thing.DOCUMENTS)) {
            items.add(new Item(always, 1, List.of(), Double.NaN));
        }
        return items;
    }

    private static int forDays(List<LocalDate> days) {
        return (days.size() + DAYS_FOR_ONE - 1) / DAYS_FOR_ONE;
    }

    private static void add(List<Item> items, Thing thing, int count, List<LocalDate> days) {
        if (count > 0) items.add(new Item(thing, Math.min(MOST, count), days, Double.NaN));
    }
}
