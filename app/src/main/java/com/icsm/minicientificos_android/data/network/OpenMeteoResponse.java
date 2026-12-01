package com.icsm.minicientificos_android.data.network;

import com.google.gson.annotations.SerializedName;

public class OpenMeteoResponse {

    @SerializedName("current_units")
    public CurrentUnits current_units;

    @SerializedName("current")
    public CurrentData current;

    public static class CurrentUnits {
        @SerializedName("temperature_2m")
        public String temperature_2m;

        @SerializedName("relative_humidity_2m")
        public String relative_humidity_2m;

        @SerializedName("wind_speed_10m")
        public String wind_speed_10m;
    }

    public static class CurrentData {
        @SerializedName("temperature_2m")
        public double temperature_2m;

        @SerializedName("relative_humidity_2m")
        public int relative_humidity_2m;

        @SerializedName("wind_speed_10m")
        public double wind_speed_10m;

        @SerializedName("is_day")
        public int is_day;

        @SerializedName("weather_code")
        public int weather_code;
    }
}
