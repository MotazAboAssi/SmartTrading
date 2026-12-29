package com.firas.smarttrading;

public class MarketQuote {
    public final double price, change24h, volume24h;
    public MarketQuote(double price, double change24h, double volume24h) {
        this.price = price; this.change24h = change24h; this.volume24h = volume24h;
    }
}
