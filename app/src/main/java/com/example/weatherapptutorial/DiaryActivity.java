package com.example.weatherapptutorial;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.weatherapptutorial.databinding.ActivityDiaryBinding;
import com.example.weatherapptutorial.databinding.ItemCityBinding;
import com.example.weatherapptutorial.databinding.ItemHeadingBinding;
import com.example.weatherapptutorial.databinding.ItemNoteBinding;
import com.google.android.material.snackbar.Snackbar;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Locale;

/** Writes down what was worn, so that the main screen can suggest it again. */
public final class DiaryActivity extends AppCompatActivity {
    static final String FEELS_LIKE = "feels_like";

    private ActivityDiaryBinding views;
    private Settings settings;
    private Diary diary;
    private LocalDate date;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        EdgeToEdge.enable(this);
        views = ActivityDiaryBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        Screen.avoidBars(views.root);
        settings = new Settings(this);
        diary = new Diary(this);

        views.toolbar.setNavigationOnClickListener(v -> finish());
        views.changeDay.setOnClickListener(v -> pickDay());
        views.save.setOnClickListener(v -> save());
        views.outfit.addTextChangedListener((AfterTyping) text -> {
            views.save.setEnabled(!text.toString().isBlank());
        });
        if (saved == null) {
            open(LocalDate.now());
        } else {
            // The text and the choice come back by themselves.
            date = LocalDate.parse(saved.getString("date"));
            views.date.setText(title(date));
        }
        showList();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("date", date.toString());
    }

    @Override
    protected void onDestroy() {
        diary.close();
        super.onDestroy();
    }

    private void pickDay() {
        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, day) -> open(LocalDate.of(year, month + 1, day)),
                date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth());
        picker.getDatePicker().setMaxDate(LocalDate.now().atStartOfDay(ZoneId.systemDefault())
                .toInstant().toEpochMilli());
        picker.show();
    }

    private void open(LocalDate day) {
        date = day;
        Diary.Entry entry = diary.on(day);
        views.date.setText(title(day));
        views.outfit.setText(entry == null ? "" : entry.outfit());
        views.outfit.setSelection(views.outfit.length());
        views.verdict.check(button(entry == null ? Diary.Verdict.RIGHT : entry.verdict()));
    }

    private void save() {
        Diary.Entry old = diary.on(date);
        double today = getIntent().getDoubleExtra(FEELS_LIKE, Double.NaN);
        Double feelsLike = date.equals(LocalDate.now()) && !Double.isNaN(today) ? (Double) today
                : old == null ? null : old.feelsLike();
        int checked = views.verdict.getCheckedButtonId();
        Diary.Verdict verdict = checked == R.id.too_cold ? Diary.Verdict.TOO_COLD
                : checked == R.id.too_warm ? Diary.Verdict.TOO_WARM : Diary.Verdict.RIGHT;
        diary.save(new Diary.Entry(date, views.outfit.getText().toString().trim(), feelsLike, verdict));
        views.outfit.clearFocus();
        showList();
    }

    private void showList() {
        List<Diary.Entry> entries = diary.all();
        views.list.removeAllViews();
        ItemHeadingBinding.inflate(getLayoutInflater(), views.list, true)
                .getRoot().setText(R.string.earlier);
        if (entries.isEmpty()) {
            ItemNoteBinding.inflate(getLayoutInflater(), views.list, true)
                    .getRoot().setText(R.string.diary_empty);
        }
        for (Diary.Entry entry : entries) {
            ItemCityBinding row = ItemCityBinding.inflate(getLayoutInflater(), views.list, true);
            row.name.setText(entry.outfit());
            String weather = entry.feelsLike() == null ? getString(label(entry.verdict()))
                    : getString(R.string.entry_weather, settings.degrees(entry.feelsLike()),
                    getString(label(entry.verdict())).toLowerCase(Locale.getDefault()));
            row.region.setText(String.format("%s. %s", title(entry.date()), weather));
            row.getRoot().setOnClickListener(v -> open(entry.date()));
            row.remove.setContentDescription(getString(R.string.delete_day, title(entry.date())));
            row.remove.setOnClickListener(v -> delete(entry));
        }
    }

    private void delete(Diary.Entry entry) {
        diary.delete(entry.date());
        showList();
        Snackbar.make(views.root, getString(R.string.deleted, title(entry.date())), Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, (View v) -> {
                    diary.save(entry);
                    showList();
                }).show();
    }

    private static int button(Diary.Verdict verdict) {
        return switch (verdict) {
            case TOO_COLD -> R.id.too_cold;
            case RIGHT -> R.id.right;
            case TOO_WARM -> R.id.too_warm;
        };
    }

    private static int label(Diary.Verdict verdict) {
        return switch (verdict) {
            case TOO_COLD -> R.string.too_cold;
            case RIGHT -> R.string.right;
            case TOO_WARM -> R.string.too_warm;
        };
    }

    private static String title(LocalDate day) {
        return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(day);
    }
}
