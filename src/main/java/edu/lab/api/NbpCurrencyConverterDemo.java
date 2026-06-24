package edu.lab.api;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;

public class NbpCurrencyConverterDemo {

    public static void main(String[] args) throws IOException, InterruptedException {
        NbpCurrencyConverter converter = new NbpCurrencyConverter();

        double eur = converter.getExchangeRate("EUR");
        double usd = converter.getExchangeRate("USD");
        double chf = converter.getExchangeRate("CHF");
        double gbp = converter.getExchangeRate("GBP");

        Map<String, Double> rates = Map.of("EUR", eur, "USD", usd, "CHF", chf, "GBP", gbp);

        double plnAmount = 1000.0;
        double eurAmount = converter.convertPlnToForeignCurrency(plnAmount, eur);

        double usdAmount = converter.convertBetweenForeignCurrencies(plnAmount, eur, usd);

        double historicalEur = converter.getHistoricalExchangeRate("EUR", LocalDate.of(2024, 5, 10));

        System.out.println("Current rates: " + rates);
        System.out.println(plnAmount + " PLN = " + eurAmount + " EUR");
        System.out.println("100 EUR = " + usdAmount + " USD");
        System.out.println("Historical EUR rate (2024-05-10): " + historicalEur);

        System.out.println("Average rate: " + converter.calculateAverageRate(rates));
        System.out.println("Most expensive currency: " + converter.findMostExpensiveCurrency(rates));
    }
}
