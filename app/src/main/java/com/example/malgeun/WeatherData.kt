package com.example.malgeun

import com.google.gson.annotations.SerializedName

// ===== 현재 날씨 응답 =====
data class WeatherResponse(
    val coord: Coord,
    val weather: List<Weather>,
    val main: Main,
    val visibility: Int?,
    val wind: Wind,
    val clouds: Clouds?,
    val dt: Long,
    val sys: Sys,
    val timezone: Int,
    val id: Int,
    val name: String
)

data class Coord(
    val lon: Double,
    val lat: Double
)

data class Weather(
    val id: Int,
    val main: String,
    val description: String,
    val icon: String
)

data class Main(
    val temp: Double,
    @SerializedName("feels_like")
    val feelsLike: Double,
    @SerializedName("temp_min")
    val tempMin: Double,
    @SerializedName("temp_max")
    val tempMax: Double,
    val pressure: Int,
    val humidity: Int,
    @SerializedName("sea_level")
    val seaLevel: Int?,
    @SerializedName("grnd_level")
    val grndLevel: Int?
)

data class Wind(
    val speed: Double,
    val deg: Int?,
    val gust: Double?
)

data class Clouds(
    val all: Int
)

data class Sys(
    val type: Int?,
    val id: Int?,
    val country: String?,
    val sunrise: Long,
    val sunset: Long
)

// ===== 예보 응답 =====
data class ForecastResponse(
    val cod: String,
    val message: Int,
    val cnt: Int,
    val list: List<ForecastItem>,
    val city: City
)

data class ForecastItem(
    val dt: Long,
    val main: Main,
    val weather: List<Weather>,
    val clouds: Clouds?,
    val wind: Wind,
    val visibility: Int?,
    val pop: Double?,
    @SerializedName("dt_txt")
    val dtTxt: String
)

data class City(
    val id: Int,
    val name: String,
    val coord: Coord,
    val country: String,
    val population: Int?,
    val timezone: Int,
    val sunrise: Long,
    val sunset: Long
)

// ===== 대기질 응답 =====
data class AirQualityResponse(
    val coord: Coord,
    val list: List<AirQualityItem>
)

data class AirQualityItem(
    val main: AirQualityMain,
    val components: AirQualityComponents,
    val dt: Long
)

data class AirQualityMain(
    val aqi: Int  // 1: Good, 2: Fair, 3: Moderate, 4: Poor, 5: Very Poor
)

data class AirQualityComponents(
    val co: Double,      // Carbon monoxide
    val no: Double?,     // Nitrogen monoxide
    val no2: Double,     // Nitrogen dioxide
    @SerializedName("o3")
    val o3: Double,      // Ozone
    val so2: Double,     // Sulphur dioxide
    @SerializedName("pm2_5")
    val pm25: Double,    // Fine particles
    val pm10: Double,    // Coarse particles
    val nh3: Double?     // Ammonia
)

// ===== 앱 내부 사용 데이터 =====
data class HourlyForecast(
    val time: String,
    val temperature: Int,
    val icon: String,
    val precipitation: Int,
    val windSpeed: Double = 0.0,
    val windDeg: Int = 0
)

data class DailyForecast(
    val day: String,
    val date: String,
    val maxTemp: Int,
    val minTemp: Int,
    val icon: String,
    val description: String,
    val precipitation: Int,
    val windSpeed: Double = 0.0,
    val windDeg: Int = 0
)

data class AirQuality(
    val aqi: Int,
    val aqiText: String,
    val pm10: Int,
    val pm25: Int,
    val co: Int,
    val no2: Int,
    val so2: Int,
    val o3: Int
)

data class SunInfo(
    val sunrise: String,
    val sunset: String,
    val sunriseTimestamp: Long,
    val sunsetTimestamp: Long
)

data class DetailInfo(
    val dewPoint: Int,        // 이슬점
    val visibility: Double,   // 가시거리 (km)
    val pressure: Double,     // 기압 (mmHg)
    val cloudiness: Int       // 구름량 (%)
)
