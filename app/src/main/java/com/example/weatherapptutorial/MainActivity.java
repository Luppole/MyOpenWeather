package com.example.weatherapptutorial;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;

import com.example.weatherapptutorial.databinding.ActivityMainBinding;
import com.example.weatherapptutorial.databinding.ItemDayBinding;
import com.example.weatherapptutorial.databinding.ItemDetailBinding;
import com.example.weatherapptutorial.databinding.ItemHourBinding;
import com.example.weatherapptutorial.databinding.ItemWearBinding;

import org.json.JSONException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/** The weather of the chosen city, and what to wear in it. */
public final class MainActivity extends AppCompatActivity {
    private ActivityMainBinding views;
    private Settings settings;
    private Diary diary;
    private Forecast forecast;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        // The sky is always darker than the text, so the system bars have light icons.
        SystemBarStyle bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT);
        EdgeToEdge.enable(this, bars, bars);
        views = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        Screen.avoidBars(views.scroll);
        settings = new Settings(this);
        diary = new Diary(this);

        views.city.setOnClickListener(v -> startActivity(new Intent(this, CityActivity.class)));
        views.openDiary.setOnClickListener(v -> startActivity(new Intent(this, DiaryActivity.class)
                .putExtra(DiaryActivity.FEELS_LIKE, todayFeelsLike())));
        views.openTrip.setOnClickListener(v -> startActivity(new Intent(this, TripActivity.class)));
        views.unit.setOnClickListener(v -> {
            settings.setFahrenheit(!settings.fahrenheit());
            showUnit();
            if (forecast != null) show(forecast);
        });
        views.source.setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com/"))));
        views.refresh.setOnRefreshListener(this::load);
    }

    @Override
    protected void onStart() {
        super.onStart();
        showUnit();
        City city = settings.city();
        if (city == null) {
            views.refresh.setEnabled(false);
            views.content.setVisibility(View.GONE);
            views.city.setText(R.string.choose_city);
            return;
        }
        views.refresh.setEnabled(true);
        views.city.setText(city.name());
        views.city.setContentDescription(city.name() + ". " + getString(R.string.change_city));
        forecast = null;
        views.message.setVisibility(View.GONE);
        showLast(city);
        load();
    }

    @Override
    protected void onDestroy() {
        diary.close();
        super.onDestroy();
    }

    private void showLast(City city) {
        String last = settings.lastForecast(city);
        if (last != null) {
            try {
                forecast = Forecast.parse(last);
                show(forecast);
                return;
            } catch (JSONException e) {
                // From an older version of the app. A new one is on its way.
            }
        }
        views.content.setVisibility(View.GONE);
    }

    private void load() {
        City city = settings.city();
        views.refresh.setRefreshing(true);
        Internet.later(() -> {
            String json = Internet.forecast(city);
            Forecast.parse(json);
            return json;
        }, json -> {
            // The user can have left, or chosen another city in the meantime.
            if (isDestroyed() || !city.equals(settings.city())) return;
            views.refresh.setRefreshing(false);
            if (json != null) {
                settings.keepForecast(city, json);
                views.message.setVisibility(View.GONE);
                showLast(city);
            } else {
                views.message.setText(forecast == null ? getString(R.string.offline_empty)
                        : getString(R.string.offline, DateTimeFormatter
                        .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                        .format(forecast.now().time())));
                views.message.setVisibility(View.VISIBLE);
            }
        });
    }

    private void showUnit() {
        boolean fahrenheit = settings.fahrenheit();
        views.unit.setText(fahrenheit ? "°F" : "°C");
        views.unit.setContentDescription(
                getString(fahrenheit ? R.string.use_celsius : R.string.use_fahrenheit));
    }

    private void show(Forecast forecast) {
        Forecast.Now now = forecast.now();
        views.refresh.setBackgroundResource(now.condition().color(now.isDay()));
        views.temperature.setText(settings.degrees(now.temperature()));
        views.icon.setImageResource(now.condition().icon(now.isDay()));
        views.state.setText(getString(R.string.state, getString(now.condition().label),
                settings.degrees(now.feelsLike())));
        showOutfit(forecast);
        showHours(forecast.nextHours(24));
        showDays(forecast.days());
        showDetails(forecast);
        views.content.setVisibility(View.VISIBLE);
    }

    private void showOutfit(Forecast forecast) {
        Outfit.Advice advice = Outfit.choose(forecast);
        boolean any = advice != null;
        views.wearTitle.setVisibility(any ? View.VISIBLE : View.GONE);
        views.items.removeAllViews();
        views.lastTime.setVisibility(View.GONE);
        if (!any) return;

        boolean today = advice.date().equals(forecast.now().time().toLocalDate());
        views.wearTitle.setText(today ? R.string.wear_today : R.string.wear_tomorrow);
        for (Outfit.Item item : advice.items()) {
            ItemWearBinding row = ItemWearBinding.inflate(getLayoutInflater(), views.items, true);
            row.name.setText(item.kind().label);
            row.reason.setText(reason(item));
        }
        Diary.Entry entry = diary.forWeather(advice.coldest(), advice.date());
        if (entry != null) {
            views.lastTime.setText(getString(R.string.last_time,
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(entry.date()),
                    settings.degrees(entry.feelsLike()), entry.outfit()));
            views.lastTime.setVisibility(View.VISIBLE);
        }
    }

    private String reason(Outfit.Item item) {
        String time = time(item.time());
        int number = (int) Math.round(item.value());
        return switch (item.kind()) {
            case BOOTS -> getString(item.kind().reason, time);
            case UMBRELLA, RAIN_JACKET, SUN -> getString(item.kind().reason, number, time);
            default -> getString(item.kind().reason, settings.degrees(item.value()), time);
        };
    }

    private void showHours(List<Forecast.Hour> hours) {
        views.hours.removeAllViews();
        for (Forecast.Hour hour : hours) {
            ItemHourBinding cell = ItemHourBinding.inflate(getLayoutInflater(), views.hours, true);
            boolean first = views.hours.getChildCount() == 1;
            cell.time.setText(first ? getString(R.string.now) : time(hour.time()));
            cell.icon.setImageResource(hour.condition().icon(hour.isDay()));
            cell.temperature.setText(settings.degrees(hour.temperature()));
            cell.rain.setText(rain(hour.rainChance()));
        }
    }

    private void showDays(List<Forecast.Day> days) {
        double low = days.stream().mapToDouble(Forecast.Day::low).min().orElse(0);
        double high = days.stream().mapToDouble(Forecast.Day::high).max().orElse(0);
        views.days.removeAllViews();
        for (Forecast.Day day : days) {
            ItemDayBinding row = ItemDayBinding.inflate(getLayoutInflater(), views.days, true);
            boolean first = views.days.getChildCount() == 1;
            row.day.setText(first ? getString(R.string.today)
                    : day.date().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.getDefault()));
            row.rain.setText(rain(day.rainChance()));
            row.icon.setImageResource(day.condition().icon(true));
            row.low.setText(settings.degrees(day.low()));
            row.high.setText(settings.degrees(day.high()));
            row.range.show(day.low(), day.high(), low, high);
        }
    }

    private void showDetails(Forecast forecast) {
        Forecast.Day today = forecast.days().get(0);
        double wind = forecast.now().wind();
        views.details.removeAllViews();
        detail(R.string.wind, settings.fahrenheit()
                ? getString(R.string.wind_mph, Math.round(wind * 0.621371))
                : getString(R.string.wind_kmh, Math.round(wind)));
        detail(R.string.humidity, getString(R.string.percent, forecast.now().humidity()));
        detail(R.string.uv, String.valueOf(Math.round(today.uv())));
        detail(R.string.sunrise, time(today.sunrise()));
        detail(R.string.sunset, time(today.sunset()));
    }

    private void detail(int name, String value) {
        ItemDetailBinding row = ItemDetailBinding.inflate(getLayoutInflater(), views.details, true);
        row.name.setText(name);
        row.value.setText(value);
    }

    private String rain(int chance) {
        return chance >= 10 ? getString(R.string.percent, chance) : "";
    }

    private String time(LocalDateTime time) {
        String pattern = DateFormat.is24HourFormat(this) ? "HH:mm" : "h:mm a";
        return time.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()));
    }

    /** NaN when there is no forecast. */
    private double todayFeelsLike() {
        if (forecast == null) return Double.NaN;
        return forecast.hours().stream()
                .filter(h -> h.time().toLocalDate().equals(forecast.now().time().toLocalDate()))
                .filter(h -> h.time().getHour() >= 7 && h.time().getHour() <= 22)
                .mapToDouble(Forecast.Hour::feelsLike).min().orElse(Double.NaN);
    }
}
