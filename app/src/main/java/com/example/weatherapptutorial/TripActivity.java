package com.example.weatherapptutorial;

import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;

import com.example.weatherapptutorial.databinding.ActivityTripBinding;
import com.example.weatherapptutorial.databinding.ItemDayBinding;
import com.example.weatherapptutorial.databinding.ItemPackBinding;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.CompositeDateValidator;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** A packing list for a trip, made from the weather that waits there. */
public final class TripActivity extends AppCompatActivity {
    private static final String DATES = "dates";

    private final ActivityResultLauncher<Intent> cities = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::cityPicked);
    private ActivityTripBinding views;
    private Settings settings;
    private Trip trip;
    private List<Packing.Item> items = List.of();

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        EdgeToEdge.enable(this);
        views = ActivityTripBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        Screen.avoidBars(views.root);
        settings = new Settings(this);
        trip = settings.trip();
        LocalDate today = LocalDate.now();
        if (trip == null) trip = Trip.fresh(settings.city(), today, List.of());
        // The next trip starts with an empty suitcase, but with the same own things.
        else if (trip.to().isBefore(today)) trip = Trip.fresh(trip.city(), today, trip.extras());

        views.toolbar.setNavigationOnClickListener(v -> finish());
        views.city.setOnClickListener(v ->
                cities.launch(new Intent(this, CityActivity.class).putExtra(CityActivity.PICK, true)));
        views.dates.setOnClickListener(v -> pickDates());
        views.retry.setOnClickListener(v -> load());
        views.unpack.setOnClickListener(v -> {
            keep(trip.unpacked());
            showList();
        });
        views.share.setOnClickListener(v -> share());
        views.add.setOnClickListener(v -> addExtra());
        views.extra.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            addExtra();
            return true;
        });
        // After the phone was turned, the open calendar needs its listener again.
        Fragment open = getSupportFragmentManager().findFragmentByTag(DATES);
        if (open instanceof MaterialDatePicker<?> picker) listen(picker);
        change(trip);
    }

    private void cityPicked(ActivityResult result) {
        if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
        try {
            change(trip.to(City.fromJson(new JSONObject(result.getData().getStringExtra(CityActivity.CITY)))));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private void keep(Trip changed) {
        trip = changed;
        settings.keepTrip(trip);
    }

    /** Shows another trip. What is known about its weather comes first, then a new forecast. */
    void change(Trip changed) {
        keep(changed);
        views.city.setText(trip.city().name());
        views.dates.setText(getString(R.string.trip_dates, day(trip.from()), day(trip.to())));
        show(settings.lastTripForecast(trip));
        load();
    }

    private void pickDates() {
        LocalDate today = LocalDate.now();
        CalendarConstraints limits = new CalendarConstraints.Builder()
                .setStart(millis(today)).setEnd(millis(today.plusDays(Trip.DAYS_AHEAD)))
                .setValidator(CompositeDateValidator.allOf(List.of(
                        DateValidatorPointForward.from(millis(today)),
                        DateValidatorPointBackward.before(millis(today.plusDays(Trip.DAYS_AHEAD))))))
                .build();
        MaterialDatePicker.Builder<Pair<Long, Long>> builder = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText(R.string.trip_when).setCalendarConstraints(limits);
        if (!trip.from().isBefore(today)) {
            builder.setSelection(new Pair<>(millis(trip.from()), millis(trip.to())));
        }
        MaterialDatePicker<Pair<Long, Long>> picker = builder.build();
        listen(picker);
        picker.show(getSupportFragmentManager(), DATES);
    }

    private void listen(MaterialDatePicker<?> picker) {
        picker.addOnPositiveButtonClickListener(chosen -> {
            if (chosen instanceof Pair<?, ?> range && range.first instanceof Long first
                    && range.second instanceof Long last) {
                change(trip.on(date(first), date(last)));
            }
        });
    }

    /** The calendar counts every day from midnight in UTC. */
    private static long millis(LocalDate day) {
        return day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    private static LocalDate date(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate();
    }

    private void load() {
        Trip asked = trip;
        views.message.setText(R.string.trip_loading);
        views.message.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        views.retry.setVisibility(View.GONE);
        Internet.later(() -> {
            String json = Internet.trip(asked);
            Forecast.parse(json);
            return json;
        }, json -> {
            if (isDestroyed() || !asked.sameWeather(trip)) return;
            views.message.setVisibility(json == null ? View.VISIBLE : View.GONE);
            views.retry.setVisibility(json == null ? View.VISIBLE : View.GONE);
            if (json == null) {
                views.message.setText(items.isEmpty() ? R.string.trip_offline_empty : R.string.trip_offline);
                return;
            }
            settings.keepTripForecast(trip, json);
            show(json);
        });
    }

    private void show(String json) {
        Forecast forecast = null;
        if (json != null) {
            try {
                forecast = Forecast.parse(json);
            } catch (JSONException e) {
                // From an older version of the app. A new one is on its way.
            }
        }
        items = forecast == null ? List.of() : Packing.choose(forecast, trip.from(), trip.to());
        showList();
        views.days.removeAllViews();
        if (forecast != null) {
            showDays(forecast.days().stream().filter(day -> !day.date().isBefore(trip.from())
                    && !day.date().isAfter(trip.to())).collect(Collectors.toList()));
        }
        views.weather.setVisibility(forecast == null ? View.GONE : View.VISIBLE);
    }

    private void showList() {
        views.list.removeAllViews();
        for (Packing.Item item : items) row(name(item), reason(item), item.thing().name(), null);
        for (String extra : trip.extras()) row(extra, null, Trip.key(extra), extra);
        showProgress();
    }

    private void row(String name, String reason, String key, String extra) {
        ItemPackBinding row = ItemPackBinding.inflate(getLayoutInflater(), views.list, true);
        row.name.setText(name);
        row.reason.setText(reason);
        row.reason.setVisibility(reason == null ? View.GONE : View.VISIBLE);
        // Every row has the same ids, so the state must not come back by id.
        row.name.setSaveEnabled(false);
        row.name.setChecked(trip.packed().contains(key));
        row.name.setOnCheckedChangeListener((box, checked) -> {
            keep(trip.with(key, checked));
            showProgress();
        });
        row.remove.setVisibility(extra == null ? View.GONE : View.VISIBLE);
        row.remove.setContentDescription(getString(R.string.remove_city, name));
        row.remove.setOnClickListener(v -> {
            keep(trip.remove(extra));
            showList();
        });
    }

    private void showProgress() {
        int all = items.size() + trip.extras().size();
        long packed = items.stream().filter(item -> trip.packed().contains(item.thing().name())).count()
                + trip.extras().stream().filter(extra -> trip.packed().contains(Trip.key(extra))).count();
        views.progress.setText(all > 0 && packed == all ? getString(R.string.all_packed)
                : getString(R.string.packed, packed, all));
        views.header.setVisibility(all > 0 ? View.VISIBLE : View.GONE);
        views.unpack.setEnabled(packed > 0);
    }

    private void addExtra() {
        String extra = views.extra.getText().toString().trim();
        if (extra.isEmpty()) return;
        keep(trip.add(extra));
        views.extra.setText("");
        showList();
    }

    private String name(Packing.Item item) {
        String name = getString(item.thing().label);
        return item.count() == 1 ? name : getString(R.string.pack_count, item.count(), name);
    }

    private String reason(Packing.Item item) {
        if (item.days().isEmpty()) return null;
        int count = item.days().size();
        return switch (item.thing()) {
            case UMBRELLA -> getString(R.string.rain_on, days(item));
            case RAIN_JACKET -> getString(R.string.rain_wind_on, days(item));
            case BOOTS -> getString(R.string.snow_on, days(item));
            case SUN -> getString(R.string.sun_on, days(item));
            case WINTER_COAT, WARM_COAT, JACKET, LIGHT_JACKET, SWIMWEAR -> getString(R.string.feels_on,
                    settings.degrees(item.feelsLike()), days(item));
            case SWEATERS -> getResources().getQuantityString(R.plurals.cold_days, count, count);
            case LONG_SLEEVES, TROUSERS -> getResources().getQuantityString(R.plurals.cool_days, count, count);
            case T_SHIRTS, SHORTS -> getResources().getQuantityString(R.plurals.warm_days, count, count);
            default -> getResources().getQuantityString(R.plurals.all_days, count, count);
        };
    }

    private String days(Packing.Item item) {
        return item.days().stream().map(this::day).collect(Collectors.joining("; "));
    }

    private String day(LocalDate day) {
        Locale locale = Locale.getDefault();
        return day.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEMMMd"), locale));
    }

    private void showDays(List<Forecast.Day> days) {
        double low = days.stream().mapToDouble(Forecast.Day::low).min().orElse(0);
        double high = days.stream().mapToDouble(Forecast.Day::high).max().orElse(0);
        for (Forecast.Day day : days) {
            ItemDayBinding row = ItemDayBinding.inflate(getLayoutInflater(), views.days, true);
            row.day.setText(day(day.date()));
            row.rain.setText(day.rainChance() >= 10 ? getString(R.string.percent, day.rainChance()) : "");
            row.icon.setImageResource(day.condition().icon(true));
            row.low.setText(settings.degrees(day.low()));
            row.high.setText(settings.degrees(day.high()));
            row.range.show(day.low(), day.high(), low, high);
        }
    }

    /** Sends the list as text, with a mark for what is packed. */
    private void share() {
        List<String> lines = new ArrayList<>();
        lines.add(getString(R.string.share_title, trip.city().name(), day(trip.from()), day(trip.to())));
        for (Packing.Item item : items) lines.add(line(name(item), item.thing().name()));
        for (String extra : trip.extras()) lines.add(line(extra, Trip.key(extra)));
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, String.join("\n", lines)), getString(R.string.share_list)));
    }

    private String line(String name, String key) {
        return (trip.packed().contains(key) ? "[x] " : "[ ] ") + name;
    }
}
