package com.example.weatherapptutorial;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;

import com.example.weatherapptutorial.databinding.ActivityCityBinding;
import com.example.weatherapptutorial.databinding.ItemCityBinding;
import com.example.weatherapptutorial.databinding.ItemHeadingBinding;
import com.example.weatherapptutorial.databinding.ItemNoteBinding;

import org.json.JSONException;

import java.io.IOException;
import java.util.List;

/** Finds a city by its name or by where the phone is. */
public final class CityActivity extends AppCompatActivity {
    /** Asks for a city as the result, and leaves the city of the main screen as it is. */
    static final String PICK = "pick";
    static final String CITY = "city";
    private static final long PAUSE = 300;

    private final Handler later = new Handler(Looper.getMainLooper());
    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::findLocation);
    private ActivityCityBinding views;
    private Settings settings;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        EdgeToEdge.enable(this);
        views = ActivityCityBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        Screen.avoidBars(views.root);
        settings = new Settings(this);
        views.toolbar.setNavigationOnClickListener(v -> finish());

        views.search.addTextChangedListener((AfterTyping) text -> {
            later.removeCallbacksAndMessages(null);
            // One letter would find nothing useful, and a search for every key is too many.
            if (query().length() < 2) showSaved();
            else later.postDelayed(this::search, PAUSE);
        });
        views.search.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            later.removeCallbacksAndMessages(null);
            search();
            return true;
        });
        showSaved();
    }

    @Override
    protected void onDestroy() {
        later.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private String query() {
        return views.search.getText().toString().trim();
    }

    private void search() {
        String query = query();
        Internet.later(() -> Internet.search(query), cities -> {
            if (isDestroyed() || !query.equals(query())) return;
            views.list.removeAllViews();
            if (cities == null) note(R.string.search_failed);
            else if (cities.isEmpty()) note(R.string.nothing_found);
            else cities.forEach(city -> row(city, false));
        });
    }

    private void showSaved() {
        views.list.removeAllViews();
        ItemCityBinding here = ItemCityBinding.inflate(getLayoutInflater(), views.list, true);
        here.name.setText(R.string.here);
        here.region.setText(R.string.here_hint);
        here.remove.setImageResource(R.drawable.place);
        here.remove.setClickable(false);
        here.remove.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        here.getRoot().setOnClickListener(v ->
                permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION));

        List<City> cities = settings.cities();
        if (cities.isEmpty()) return;
        ItemHeadingBinding.inflate(getLayoutInflater(), views.list, true)
                .getRoot().setText(R.string.saved_cities);
        cities.forEach(city -> row(city, true));
    }

    private void row(City city, boolean saved) {
        ItemCityBinding row = ItemCityBinding.inflate(getLayoutInflater(), views.list, true);
        row.name.setText(city.name());
        row.region.setText(city.region());
        row.region.setVisibility(city.region().isEmpty() ? View.GONE : View.VISIBLE);
        row.getRoot().setOnClickListener(v -> choose(city));
        row.remove.setVisibility(saved ? View.VISIBLE : View.GONE);
        row.remove.setContentDescription(getString(R.string.remove_city, city.name()));
        row.remove.setOnClickListener(v -> {
            settings.remove(city);
            showSaved();
        });
    }

    private void note(@StringRes int text) {
        ItemNoteBinding.inflate(getLayoutInflater(), views.list, true).getRoot().setText(text);
    }

    private void choose(City city) {
        if (getIntent().getBooleanExtra(PICK, false)) {
            try {
                setResult(RESULT_OK, new Intent().putExtra(CITY, city.toJson().toString()));
            } catch (JSONException e) {
                throw new IllegalStateException(e);
            }
        } else {
            settings.choose(city);
        }
        finish();
    }

    private void findLocation(boolean allowed) {
        LocationManager manager = getSystemService(LocationManager.class);
        String provider = LocationManager.NETWORK_PROVIDER;
        if (!allowed || ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
                || !manager.isProviderEnabled(provider)) {
            noLocation();
            return;
        }
        LocationManagerCompat.getCurrentLocation(manager, provider, (CancellationSignal) null,
                ContextCompat.getMainExecutor(this), location -> {
                    if (isDestroyed()) return;
                    if (location == null) noLocation();
                    else Internet.later(() -> name(location), city -> {
                        if (!isDestroyed()) choose(city);
                    });
                });
    }

    private void noLocation() {
        showSaved();
        note(R.string.no_location);
    }

    /** The name of the place, when this phone can look it up. */
    @SuppressWarnings("deprecation") // The new call needs Android 13.
    private City name(Location at) {
        String name = null;
        try {
            List<Address> found = new Geocoder(this)
                    .getFromLocation(at.getLatitude(), at.getLongitude(), 1);
            if (found != null && !found.isEmpty()) name = found.get(0).getLocality();
        } catch (IOException | IllegalArgumentException e) {
            // It works without a name too.
        }
        return name == null
                ? new City(getString(R.string.my_location), "", at.getLatitude(), at.getLongitude())
                : new City(name, getString(R.string.my_location), at.getLatitude(), at.getLongitude());
    }
}
