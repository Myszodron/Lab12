package edu.lab.api;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An advanced converter that communicates with the NBP Web API to retrieve
 * currency exchange rates and performs various financial calculations.
 * * @since 1.0
 */
public class NbpCurrencyConverter {

    private static final String NBP_API_BASE_URL = "https://api.nbp.pl/api/exchangerates/rates/a/";
    private static final Pattern MID_RATE_PATTERN = Pattern.compile("\"mid\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");

    private final HttpClient client;

    /**
     * Initializes the converter with a default HTTP client.
     */
    public NbpCurrencyConverter() {
        this.client = HttpClient.newHttpClient();
    }

    /**
     * Builds the NBP API URL for retrieving the current exchange rate of a currency.
     * * @param currencyCode a 3-letter currency code (e.g., "EUR"); must not be null or blank
     * @return the fully qualified URL string for the JSON response
     * @throws IllegalArgumentException if the currency code is null, blank, or not 3 letters
     */
    public String buildCurrentRateUrl(String currencyCode) {
        validateCurrencyCode(currencyCode);
        return NBP_API_BASE_URL + currencyCode.toLowerCase(Locale.ROOT) + "/?format=json";
    }


    /**
     * Builds the NBP API URL for retrieving the historical exchange rate of a currency.
     * * @param currencyCode a 3-letter currency code (e.g., "EUR")
     * @param date the specific historical date; must not be null or in the future
     * @return the fully qualified URL string for the historical JSON response
     * @throws IllegalArgumentException if the currency code is invalid, or the date is null/in the future
     */
    public String buildHistoricalRateUrl(String currencyCode, LocalDate date) {
        validateCurrencyCode(currencyCode);
        return NBP_API_BASE_URL + currencyCode.toLowerCase(Locale.ROOT) + "/" + date.toString() + "/?format=json";
    }

    /**
     * Sends an HTTPS GET request to the NBP API to fetch the current JSON rate data.
     * <p>This method requires an active internet connection.</p>
     * * @param currencyCode a 3-letter currency code
     * @return the JSON response body as a string
     * @throws IOException if a network or input/output problem occurs
     * @throws InterruptedException if the request thread is interrupted
     * @throws IllegalStateException if the HTTP status code is not 200
     */
    public String fetchRateJson(String currencyCode) throws IOException, InterruptedException {
        String url = buildCurrentRateUrl(currencyCode);
        return executeGetRequest(url);
    }

    /**
     * Sends an HTTPS GET request to the NBP API to fetch historical JSON rate data.
     * <p>This method requires an active internet connection.</p>
     * * @param currencyCode a 3-letter currency code
     * @param date the historical date
     * @return the JSON response body as a string
     * @throws IOException if a network or input/output problem occurs
     * @throws InterruptedException if the request thread is interrupted
     * @throws IllegalStateException if the HTTP status code is not 200
     */
    public String fetchHistoricalRateJson(String currencyCode, LocalDate date)
            throws IOException, InterruptedException {
        String url = buildHistoricalRateUrl(currencyCode, date);
        return executeGetRequest(url);
    }

    /**
     * Extracts the average exchange rate ('mid' value) from an NBP JSON response.
     * * @param json the raw JSON string retrieved from the NBP API
     * @return the exchange rate as a double
     * @throws IllegalArgumentException if the JSON is null/blank, or if the 'mid' field cannot be found
     */
    public double extractMidRate(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("JSON cannot be null or blank.");
        }

        Matcher matcher = MID_RATE_PATTERN.matcher(json);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Cannot find mid rate in JSON.");
        }
        return Double.parseDouble(matcher.group(1));
    }

    /**
     * Fetches and extracts the current exchange rate for the given currency.
     * <p>This is a convenience method that combines fetching and parsing. It requires the internet.</p>
     * * @param currencyCode a 3-letter currency code
     * @return the current exchange rate
     * @throws IOException if a network error occurs
     * @throws InterruptedException if the thread is interrupted
     */
    public double getExchangeRate(String currencyCode)
            throws IOException, InterruptedException {
        String json = fetchRateJson(currencyCode);
        return extractMidRate(json);
    }

    /**
     * Fetches and extracts the historical exchange rate for the given currency and date.
     * <p>This is a convenience method that combines fetching and parsing. It requires the internet.</p>
     * * @param currencyCode a 3-letter currency code
     * @param date the historical date
     * @return the historical exchange rate
     * @throws IOException if a network error occurs
     * @throws InterruptedException if the thread is interrupted
     */
    public double getHistoricalExchangeRate(String currencyCode, LocalDate date)
            throws IOException, InterruptedException {
        String json = fetchHistoricalRateJson(currencyCode, date);
        return extractMidRate(json);
    }

    /**
     * Converts an amount in PLN to a foreign currency.
     * * @param amountInPln the amount in PLN; must not be negative
     * @param exchangeRate the exchange rate of the foreign currency; must be positive
     * @return the converted amount in the foreign currency
     * @throws IllegalArgumentException if the amount is negative or the rate is zero/negative
     */
    public double convertPlnToForeignCurrency(double amountInPln, double exchangeRate) {
        if (amountInPln < 0) {
            throw new IllegalArgumentException("Amount cannot be negative.");
        }
        if (exchangeRate <= 0) {
            throw new IllegalArgumentException(
                    "Exchange rate must be positive.");
        }
        return amountInPln / exchangeRate;
    }

    /**
     * Converts an amount in a foreign currency to PLN.
     * * @param amount the amount in the foreign currency; must not be negative
     * @param exchangeRate the exchange rate of the foreign currency; must be positive
     * @return the converted amount in PLN
     * @throws IllegalArgumentException if the amount is negative or the rate is zero/negative
     */
    public double convertForeignCurrencyToPln(double amount, double exchangeRate) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative.");
        }
        if (exchangeRate <= 0) {
            throw new IllegalArgumentException("Exchange rate must be positive.");
        }
        return amount * exchangeRate;
    }

    /**
     * Converts an amount from one foreign currency to another using PLN as an intermediary.
     * * @param amount the amount in the source currency; must not be negative
     * @param sourceCurrencyRate the exchange rate of the source currency; must be positive
     * @param targetCurrencyRate the exchange rate of the target currency; must be positive
     * @return the converted amount in the target currency
     * @throws IllegalArgumentException if the amount is negative or either rate is zero/negative
     */
    public double convertBetweenForeignCurrencies(double amount, double sourceCurrencyRate, double targetCurrencyRate) {
        double amountInPln = convertForeignCurrencyToPln(amount, sourceCurrencyRate);
        return convertPlnToForeignCurrency(amountInPln, targetCurrencyRate);
    }

    /**
     * Calculates the arithmetic mean (average) of a collection of exchange rates.
     * * @param rates a map containing currency codes and their rates
     * @return the average exchange rate
     * @throws IllegalArgumentException if the map is null or empty, or contains non-positive rates
     */
    public double calculateAverageRate(Map<String, Double> rates) {
        validateRatesMap(rates);
        double sum = 0;
        for (double rate : rates.values()) {
            sum += rate;
        }
        return sum / rates.size();
    }

    /**
     * Finds the currency code associated with the highest exchange rate in the map.
     * * @param rates a map containing currency codes and their rates
     * @return the currency code (key) with the highest rate
     * @throws IllegalArgumentException if the map is null or empty, or contains non-positive rates
     */
    public String findMostExpensiveCurrency(Map<String, Double> rates) {
        validateRatesMap(rates);
        String mostExpensive = null;
        double maxRate = -1.0;

        for (Map.Entry<String, Double> entry : rates.entrySet()) {
            if (entry.getValue() > maxRate) {
                maxRate = entry.getValue();
                mostExpensive = entry.getKey();
            }
        }
        return mostExpensive;
    }

    // Helper methods

    private void validateCurrencyCode(String code) {
        if (code == null || code.isBlank() || !code.trim().matches("^[a-zA-Z]{3}$")) {
            throw new IllegalArgumentException("Currency code must be exactly 3 letters.");
        }
    }

    private void validateRatesMap(Map<String, Double> rates) {
        if (rates == null || rates.isEmpty()) {
            throw new IllegalArgumentException("Rates map cannot be null or empty.");
        }
        for (double rate : rates.values()) {
            if (rate <= 0) {
                throw new IllegalArgumentException("All rates in the map must be positive.");
            }
        }
    }

    private String executeGetRequest(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IllegalStateException("NBP API returned status code: " + response.statusCode());
        }
        return response.body();
    }
}






















