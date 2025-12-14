package com.example.gpsmaps;

public class WeatherResponse {
    public Main main;
    public Weather[] weather;

    public class Main {
        public float temp;
        public float feels_like;
    }

    public class Weather {
        public String main;
        public String description;
    }
}