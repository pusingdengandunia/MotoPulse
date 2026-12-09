package com.motopulse.app.domain;

import org.junit.Test;

import java.io.IOException;
import java.util.EnumMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public final class HealthAnalysisTest {
    private static final String RESPONSE = """
            {
              "components": [
                {"name":"Oli Mesin","health_percent":26,"remaining_km":650,"status":"warning","advice":"Cek oli."},
                {"name":"Kampas Rem","health_percent":59,"remaining_km":8800,"status":"good","advice":"Periksa rem."},
                {"name":"V-Belt","health_percent":55,"remaining_km":10900,"status":"good","advice":"Periksa V-Belt."},
                {"name":"Ban","health_percent":64,"remaining_km":15900,"status":"good","advice":"Periksa usia dan kedalaman alur."}
              ],
              "summary":"Periksa oli mesin dan kondisi ban."
            }
            """;

    @Test
    public void parsesFourComponentsAndSummary() throws IOException {
        HealthJson.Result result = HealthJson.parse(RESPONSE, input());
        assertEquals(4, result.components().size());
        assertEquals(new HealthEstimate(26, 650, "Cek oli."), result.components().get(Component.ENGINE_OIL));
        assertEquals("Periksa oli mesin dan kondisi ban.", result.summary());
    }

    @Test
    public void rejectsNonIntegerDuplicatesWrongStatusAndExtraFields() {
        for (String invalid : new String[]{
                RESPONSE.replace(":26", ":26.0"),
                RESPONSE.replace(":26", ":101"),
                RESPONSE.replace("Kampas Rem", "Oli Mesin"),
                RESPONSE.replace("warning", "good"),
                RESPONSE.replace("8800", "-1"),
                RESPONSE.replace("\"summary\":", "\"summary\":\"Duplikat.\",\"summary\":"),
                RESPONSE.replace("\"remaining_km\":650", "\"extra\":1,\"remaining_km\":650"),
                RESPONSE.replace("Periksa oli mesin dan kondisi ban.", "Cek oli. Cek rem. Cek rantai. Cek ban."),
                RESPONSE + " {}"}) {
            assertThrows(IOException.class, () -> HealthJson.parse(invalid, input()));
        }
    }

    @Test
    public void formatsOnlyAggregateFieldsAsPrdExample() {
        assertEquals("""
                Motor: Honda Vario 125 (matic)
                Odometer: 12480 km
                Trip ini: 18.4 km, durasi 42 menit, rata-rata 26 km/jam, maks 61 km/jam
                Oli Mesin: 1850 km sejak servis, interval 2500 km
                Kampas Rem: 6200 km sejak servis, interval 15000 km
                V-Belt: 9100 km sejak servis, interval 20000 km
                Ban: 9100 km sejak servis, interval 25000 km""", input().prompt());
    }

    @Test
    public void localFallbackRoundsAndClamps() {
        assertEquals(new HealthEstimate(100, 2500, ""), HealthEstimate.local(0, 2500));
        assertEquals(new HealthEstimate(26, 650, ""), HealthEstimate.local(1850, 2500));
        assertEquals(new HealthEstimate(0, 0, ""), HealthEstimate.local(3000, 2500));
    }

    @Test
    public void statusUsesBothInclusiveWarningBoundaries() {
        assertEquals(HealthEstimate.Status.CRITICAL, new HealthEstimate(19, 0, "").status());
        assertEquals(HealthEstimate.Status.WARNING, new HealthEstimate(20, 0, "").status());
        assertEquals(HealthEstimate.Status.WARNING, new HealthEstimate(50, 0, "").status());
        assertEquals(HealthEstimate.Status.GOOD, new HealthEstimate(51, 0, "").status());
    }

    private static HealthInput input() {
        var usage = new EnumMap<Component, HealthInput.Usage>(Component.class);
        usage.put(Component.ENGINE_OIL, new HealthInput.Usage(1850, 2500, 0));
        usage.put(Component.BRAKE_PADS, new HealthInput.Usage(6200, 15000, 0));
        usage.put(Component.DRIVE, new HealthInput.Usage(9100, 20000, 0));
        usage.put(Component.TIRES, new HealthInput.Usage(9100, 25000, 0));
        return new HealthInput("Honda Vario 125", MotorcycleType.AUTOMATIC, 12480, 18.4, 2520, 26, 61, usage);
    }
}
