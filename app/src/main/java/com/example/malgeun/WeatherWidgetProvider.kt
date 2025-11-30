package com.example.malgeun

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

class WeatherWidgetProvider : AppWidgetProvider() {

    companion object {
        private const val TAG = "WeatherWidget"
        private const val ACTION_REFRESH = "com.example.malgeun.WIDGET_REFRESH"
        private const val OPENWEATHER_API_KEY = "d983e807e961fcafc19bf05e944a60c6"
        private const val OPENWEATHER_BASE_URL = "https://api.openweathermap.org/data/2.5/"
        private const val PREF_NAME = "MalgeunWeatherPrefs"
        private const val KEY_LAST_LAT = "last_lat"
        private const val KEY_LAST_LON = "last_lon"
        private const val KEY_LAST_CITY = "last_city"

        fun updateWidget(context: Context) {
            val intent = Intent(context, WeatherWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                val ids = AppWidgetManager.getInstance(context)
                    .getAppWidgetIds(ComponentName(context, WeatherWidgetProvider::class.java))
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        
        if (intent.action == ACTION_REFRESH) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, WeatherWidgetProvider::class.java)
            )
            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }
    }

    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_weather)

        // 앱 실행 인텐트
        val appIntent = Intent(context, MainActivity::class.java)
        val appPendingIntent = PendingIntent.getActivity(
            context, 0, appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_container, appPendingIntent)

        // 새로고침 인텐트
        val refreshIntent = Intent(context, WeatherWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context, 0, refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_refresh_button, refreshPendingIntent)

        // 로딩 표시
        views.setTextViewText(R.id.widget_temperature, "--°")
        views.setTextViewText(R.id.widget_description, "로딩 중...")
        appWidgetManager.updateAppWidget(appWidgetId, views)

        // 저장된 위치 정보 가져오기
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val lat = prefs.getFloat(KEY_LAST_LAT, 37.5665f).toDouble()
        val lon = prefs.getFloat(KEY_LAST_LON, 126.9780f).toDouble()

        // 날씨 데이터 가져오기
        fetchWeatherData(context, appWidgetManager, appWidgetId, lat, lon)
    }

    private fun fetchWeatherData(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        lat: Double,
        lon: Double
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(OPENWEATHER_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val weatherService = retrofit.create(WeatherApiService::class.java)

        weatherService.getCurrentWeatherByCoords(lat, lon, OPENWEATHER_API_KEY)
            .enqueue(object : Callback<WeatherResponse> {
                override fun onResponse(
                    call: Call<WeatherResponse>,
                    response: Response<WeatherResponse>
                ) {
                    if (response.isSuccessful) {
                        response.body()?.let { weather ->
                            updateWidgetUI(context, appWidgetManager, appWidgetId, weather)
                        }
                    } else {
                        showError(context, appWidgetManager, appWidgetId)
                    }
                }

                override fun onFailure(call: Call<WeatherResponse>, t: Throwable) {
                    Log.e(TAG, "Weather fetch failed: ${t.message}")
                    showError(context, appWidgetManager, appWidgetId)
                }
            })
    }

    private fun updateWidgetUI(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        weather: WeatherResponse
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_weather)

        // 앱 실행 인텐트
        val appIntent = Intent(context, MainActivity::class.java)
        val appPendingIntent = PendingIntent.getActivity(
            context, 0, appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_container, appPendingIntent)

        // 새로고침 인텐트
        val refreshIntent = Intent(context, WeatherWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context, 0, refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_refresh_button, refreshPendingIntent)

        // 위치
        views.setTextViewText(R.id.widget_location, weather.name)

        // 온도
        val temp = weather.main.temp.roundToInt()
        views.setTextViewText(R.id.widget_temperature, "${temp}°")

        // 날씨 설명
        val description = weather.weather.firstOrNull()?.description ?: ""
        views.setTextViewText(R.id.widget_description, description)

        // 체감온도
        val feelsLike = weather.main.feelsLike.roundToInt()
        views.setTextViewText(R.id.widget_feels_like, "체감 ${feelsLike}°")

        // 습도
        views.setTextViewText(R.id.widget_humidity, "💧 ${weather.main.humidity}%")

        // 바람
        val windSpeed = String.format("%.1f", weather.wind.speed)
        views.setTextViewText(R.id.widget_wind, "💨 ${windSpeed}m/s")

        // 날씨 아이콘
        val iconCode = weather.weather.firstOrNull()?.icon ?: "01d"
        views.setTextViewText(R.id.widget_icon, getWeatherEmoji(iconCode))

        // 업데이트 시간
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val updateTime = timeFormat.format(Date())
        views.setTextViewText(R.id.widget_update_time, "업데이트 $updateTime")

        // 최고/최저 기온
        val maxTemp = weather.main.tempMax.roundToInt()
        val minTemp = weather.main.tempMin.roundToInt()
        views.setTextViewText(R.id.widget_high_low, "↑${maxTemp}° ↓${minTemp}°")

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun showError(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_weather)
        views.setTextViewText(R.id.widget_temperature, "--°")
        views.setTextViewText(R.id.widget_description, "업데이트 실패")

        // 앱 실행 인텐트
        val appIntent = Intent(context, MainActivity::class.java)
        val appPendingIntent = PendingIntent.getActivity(
            context, 0, appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_container, appPendingIntent)

        // 새로고침 인텐트
        val refreshIntent = Intent(context, WeatherWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context, 0, refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_refresh_button, refreshPendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun getWeatherEmoji(iconCode: String): String {
        return when (iconCode) {
            "01d" -> "☀️"
            "01n" -> "🌙"
            "02d" -> "⛅"
            "02n" -> "☁️"
            "03d", "03n", "04d", "04n" -> "☁️"
            "09d", "09n", "10d", "10n" -> "🌧️"
            "11d", "11n" -> "⛈️"
            "13d", "13n" -> "❄️"
            "50d", "50n" -> "🌫️"
            else -> "☀️"
        }
    }
}
