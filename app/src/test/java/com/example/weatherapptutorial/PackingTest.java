package com.example.weatherapptutorial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RunWith(RobolectricTestRunner.class)
public class PackingTest {
    /** What to take for the first days of the made-up week. Every day is a degree warmer than the last. */
    private static Map<Packing.Thing, Packing.Item> pack(Sample sample, int days) {
        return Packing.choose(sample.forecast(), Sample.DAY, Sample.DAY.plusDays(days - 1)).stream()
                .collect(Collectors.toMap(Packing.Item::thing, item -> item));
    }

    @Test
    public void aColdTripNeedsOneCoatForItsColdestDay() {
        Map<Packing.Thing, Packing.Item> bag = pack(new Sample().between(-4, 1), 4);
        assertEquals(List.of(Sample.DAY), bag.get(Packing.Thing.WINTER_COAT).days());
        assertFalse(bag.containsKey(Packing.Thing.WARM_COAT));
        assertEquals(4, bag.get(Packing.Thing.LONG_SLEEVES).count());
        assertEquals("One sweater for three days", 2, bag.get(Packing.Thing.SWEATERS).count());
        assertFalse(bag.containsKey(Packing.Thing.T_SHIRTS));
    }

    @Test
    public void aHotTripNeedsNoCoat() {
        Map<Packing.Thing, Packing.Item> bag = pack(new Sample().between(25, 31).uv(9), 7);
        assertEquals(7, bag.get(Packing.Thing.T_SHIRTS).count());
        assertEquals(3, bag.get(Packing.Thing.SHORTS).count());
        assertTrue(bag.containsKey(Packing.Thing.SWIMWEAR));
        assertEquals(7, bag.get(Packing.Thing.SUN).days().size());
        for (Packing.Thing coat : List.of(Packing.Thing.LIGHT_JACKET, Packing.Thing.JACKET,
                Packing.Thing.SWEATERS, Packing.Thing.TROUSERS)) assertFalse(bag.containsKey(coat));
    }

    @Test
    public void aMixedTripCountsWarmAndCoolDays() {
        // The warmest hours feel like 21 to 27 degrees.
        Map<Packing.Thing, Packing.Item> bag = pack(new Sample().between(14, 22), 7);
        assertEquals(2, bag.get(Packing.Thing.LONG_SLEEVES).count());
        assertEquals(5, bag.get(Packing.Thing.T_SHIRTS).count());
    }

    @Test
    public void rainIsForTheDaysThatHaveIt() {
        Map<Packing.Thing, Packing.Item> bag = pack(new Sample(), 3);
        assertEquals(List.of(Sample.DAY.plusDays(1)), bag.get(Packing.Thing.UMBRELLA).days());
        assertTrue(pack(new Sample().wind(50), 3).containsKey(Packing.Thing.RAIN_JACKET));
        assertFalse(pack(new Sample().wind(50), 3).containsKey(Packing.Thing.UMBRELLA));
        assertFalse(pack(new Sample(), 1).containsKey(Packing.Thing.UMBRELLA));
    }

    @Test
    public void daysWithoutAForecastAreLeftOut() {
        assertEquals(7, pack(new Sample(), 12).get(Packing.Thing.UNDERWEAR).count());
        assertTrue(Packing.choose(new Sample().forecast(), Sample.DAY.plusDays(20),
                Sample.DAY.plusDays(22)).isEmpty());
    }

    @Test
    public void tripsAreReadBackAsTheyWere() throws Exception {
        Trip trip = new Trip(new City("Oslo", "Norway", 59.91, 10.75), Sample.DAY, Sample.DAY.plusDays(3),
                Set.of(), List.of()).add("CHARGER").add("CHARGER").with(Trip.key("CHARGER"), true);
        assertEquals(List.of("CHARGER"), trip.extras());
        assertFalse("An own thing isn't the one with the same name", trip.packed().contains("CHARGER"));
        assertEquals(trip, Trip.fromJson(new JSONObject(trip.toJson().toString())));
        assertEquals(Set.of(), trip.remove("CHARGER").packed());
    }
}
