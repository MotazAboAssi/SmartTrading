package com.firas.smarttrading;

import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/** CoinGecko aggregated market data. This endpoint is not a Binance ticker feed. */
public final class MarketApi {
    private MarketApi() {}

    public static MarketQuote fetch(String coinId) throws Exception {
        String endpoint = "https://api.coingecko.com/api/v3/simple/price?ids=" + coinId
                + "&vs_currencies=usd&include_24hr_change=true&include_24hr_vol=true";
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(12000);
        connection.setReadTimeout(12000);
        connection.setRequestProperty("Accept", "application/json");
        try {
            int code = connection.getResponseCode();
            if (code != 200) throw new Exception("تعذر جلب بيانات السوق (HTTP " + code + ")");
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
            reader.close();
            JSONObject root = new JSONObject(body.toString());
            JSONObject coin = root.getJSONObject(coinId);
            return new MarketQuote(coin.getDouble("usd"), coin.optDouble("usd_24h_change", 0), coin.optDouble("usd_24h_vol", 0));
        } finally { connection.disconnect(); }
    }
}
