package edu.lab.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Test suite for the {@link NbpCurrencyConverter} class.
 * <p>These tests verify the core logic of URL generation, JSON parsing,
 * and mathematical conversions completely offline, without requiring a network connection.</p>
 */
public class NbpCurrencyConverterTest {

    private final NbpCurrencyConverter converter = new NbpCurrencyConverter();

    /**
     * Verifies that the correct NBP API URL is generated for current exchange rates.
     */
    @Test
    void buildCurrentRateUrlReturnsCorrectUrlForEur() {
        String result = converter.buildCurrentRateUrl("EUR");
        assertEquals("https://api.nbp.pl/api/exchangerates/rates/a/eur/?format=json", result);
    }

    /**
     * Verifies that the correct NBP API URL is generated for historical exchange rates
     * using a specific date.
     */
    @Test
    void buildHistoricalRateUrlReturnsCorrectUrlForSelectedDate() {
        String result = converter.buildHistoricalRateUrl("EUR", LocalDate.of(2024, 5, 10));
        assertEquals("https://api.nbp.pl/api/exchangerates/rates/a/eur/2024-05-10/?format=json", result);
    }

    /**
     * Ensures that invalid currency codes (null, blank, or incorrect length)
     * are properly rejected when building current rate URLs.
     * * @param invalidCode the invalid currency code supplied by the parameterized test
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "EU", "EURO", "12A" })
    void buildCurrentRateUrlRejectsInvalidCurrencyCodes(String invalidCode) {
        assertThrows(IllegalArgumentException.class, () -> converter.buildCurrentRateUrl(invalidCode));
    }

    /**
     * Ensures that requests for historical rates in the future are rejected.
     */
    @Test
    void buildHistoricalRateUrlRejectsFutureCodes() {
        assertThrows(IllegalArgumentException.class, () -> converter.buildHistoricalRateUrl("EU", LocalDate.now()));
    }

    /**
     * Verifies that the 'mid' exchange rate is correctly extracted from a valid NBP JSON response.
     */
    @Test
    void extractMidRateReturnsRateFromValidJson() {
        String json = """
                {
                "table": "A",
                "currency": "euro",
                "code": "EUR",
                "rates": [
                {
                "no": "001/A/NBP/2026",
                "effectiveDate": "2026-01-02",
                9
                "mid": 4.2531
                }
                ]
                }
                """;
                double result = converter.extractMidRate(json);
                assertEquals(4.2531, result, 0.0001);
    }

    @Test
    void extractMidRateRejectsInvalidJson() {
        String invalidJson = "{\"code\": \"EUR\"}";
        assertThrows(IllegalArgumentException.class, () -> converter.extractMidRate(invalidJson));
    }

    @Test
    void convertPlnToForeignCurrencyReturnsCorrectValue() {
        double result = converter.convertPlnToForeignCurrency(425.0, 4.25);
        assertEquals(100.0, result, 0.0001);
    }

    @Test
    void convertForeignCurrencyToPlnReturnsCorrectValue() {
        double result = converter.convertForeignCurrencyToPln(100.0, 4.25);
        assertEquals(425.0, result, 0.0001);
    }

    @Test
    void convertBetweenForeignCurrenciesReturnsCorrectValue() {
        double result = converter.convertBetweenForeignCurrencies(100.0, 4.30, 4.00);
        assertEquals(107.5, result, 0.0001);
    }

    @Test
    void conversionMethodsRejectNegativeAmounts() {
        assertThrows(IllegalArgumentException.class, () -> converter.convertPlnToForeignCurrency(-100.0, 4.25));
        assertThrows(IllegalArgumentException.class, () -> converter.convertForeignCurrencyToPln(-100.0, 4.25));
    }

    @Test
    void calculateAverageRateReturnsArithmeticMean() {
        Map<String, Double> rates = Map.of("EUR", 4.30, "USD", 4.00, "CHF", 4.50);
        double result = converter.calculateAverageRate(rates);
        assertEquals(4.2666, result, 0.0001);
    }

    @Test
    void findMostExpensiveCurrencyReturnsCurrencyWithHighestRate() {
        Map<String, Double> rates = Map.of("EUR", 4.25, "USD", 4.50, "CHF", 4.55, "GBP", 5.10 );
        String result = converter.findMostExpensiveCurrency(rates);
        assertEquals("GBP", result);
    }

    @Test
    void mapMethodsRejectEmptyOrInvalidMaps() {
        assertThrows(IllegalArgumentException.class, () -> converter.calculateAverageRate(null));
        assertThrows(IllegalArgumentException.class, () -> converter.findMostExpensiveCurrency(Map.of()));

        Map<String, Double> badMap = Map.of("EUR", -1.0);
        assertThrows(IllegalArgumentException.class, () -> converter.calculateAverageRate(badMap));
    }
}
