package com.example.malgeun

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.textfield.TextInputEditText
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.ln
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    // UI Components - Main
    private lateinit var currentTemperature: TextView
    private lateinit var weatherDescription: TextView
    private lateinit var timeInfo: TextView
    private lateinit var dateInfo: TextView
    private lateinit var feelsLikeTemp: TextView
    private lateinit var humidity: TextView
    private lateinit var windSpeed: TextView
    private lateinit var uvIndex: TextView
    private lateinit var weatherIcon: TextView
    private lateinit var locationText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var precipitationInfo: TextView

    // UI Components - Search
    private lateinit var locationContainer: LinearLayout
    private lateinit var searchLayout: LinearLayout
    private lateinit var citySearchEditText: TextInputEditText
    private lateinit var searchButton: Button
    private lateinit var addButton: FrameLayout
    private lateinit var menuButton: FrameLayout

    // UI Components - RecyclerViews
    private lateinit var hourlyForecastRecyclerView: RecyclerView
    private lateinit var dailyForecastRecyclerView: RecyclerView

    // UI Components - Charts
    private lateinit var hourlyTempChart: LineChart
    private lateinit var dailyTempChart: LineChart
    private lateinit var windChart: LineChart
    private lateinit var precipitationChart: BarChart
    private lateinit var windDirectionContainer: LinearLayout

    // UI Components - Air Quality
    private lateinit var aqiProgressBar: ProgressBar
    private lateinit var aqiValue: TextView
    private lateinit var aqiText: TextView
    private lateinit var pm10Value: TextView
    private lateinit var pm25Value: TextView
    private lateinit var coValue: TextView
    private lateinit var no2Value: TextView
    private lateinit var so2Value: TextView
    private lateinit var o3Value: TextView
    private lateinit var pm10Bar: View
    private lateinit var pm25Bar: View
    private lateinit var coBar: View
    private lateinit var no2Bar: View
    private lateinit var so2Bar: View
    private lateinit var o3Bar: View

    // UI Components - Detail Info
    private lateinit var dewPoint: TextView
    private lateinit var visibilityValue: TextView
    private lateinit var pressureValue: TextView

    // UI Components - Sun Info
    private lateinit var sunriseTime: TextView
    private lateinit var sunsetTime: TextView
    private lateinit var daylightDuration: TextView

    // Services - OpenWeatherMap (해외용)
    private lateinit var weatherApiService: WeatherApiService
    private lateinit var airQualityApiService: AirQualityApiService
    
    // Services - 한국 공공데이터 (국내용)
    private lateinit var kmaApiService: KmaApiService
    private lateinit var airKoreaApiService: AirKoreaApiService
    
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var sharedPreferences: SharedPreferences

    // Adapters
    private lateinit var hourlyAdapter: HourlyForecastAdapter
    private lateinit var dailyAdapter: DailyForecastAdapter

    // State
    private var isSearchMode = false
    private var currentLat: Double = 0.0
    private var currentLon: Double = 0.0
    private var isKoreaLocation = false  // 한국 위치 여부

    // API Keys
    private val OPENWEATHER_API_KEY = "d983e807e961fcafc19bf05e944a60c6"
    
    // ⚠️ 여기에 발급받은 API 키를 입력하세요!
    private val KMA_API_KEY = "YOUR_KMA_API_KEY_HERE"  // 기상청 API 키
    private val AIRKOREA_API_KEY = "YOUR_AIRKOREA_API_KEY_HERE"  // 에어코리아 API 키
    
    private val OPENWEATHER_BASE_URL = "https://api.openweathermap.org/data/2.5/"
    private val KMA_BASE_URL = "https://apis.data.go.kr/"
    private val AIRKOREA_BASE_URL = "https://apis.data.go.kr/"
    
    // SharedPreferences Keys
    private val PREF_NAME = "MalgeunWeatherPrefs"
    private val KEY_LAST_CITY = "last_city"
    private val KEY_LAST_LAT = "last_lat"
    private val KEY_LAST_LON = "last_lon"
    private val KEY_USE_GPS = "use_gps"

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        when {
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true -> {
                loadSavedLocationOrGPS()
            }
            else -> {
                Toast.makeText(this, getString(R.string.msg_location_permission_denied), Toast.LENGTH_SHORT).show()
                loadSavedCityOrDefault()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sharedPreferences = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        initializeViews()
        setupRetrofit()
        setupRecyclerViews()
        setupCharts()
        setupClickListeners()
        
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        
        if (hasSavedLocation()) {
            loadSavedCityOrDefault()
        } else {
            requestLocationPermission()
        }
    }

    private fun hasSavedLocation(): Boolean {
        return sharedPreferences.contains(KEY_LAST_CITY)
    }

    private fun loadSavedLocationOrGPS() {
        val useGPS = sharedPreferences.getBoolean(KEY_USE_GPS, true)
        if (useGPS) {
            getCurrentLocationWeather()
        } else {
            loadSavedCityOrDefault()
        }
    }

    private fun loadSavedCityOrDefault() {
        val savedCity = sharedPreferences.getString(KEY_LAST_CITY, null)
        val savedLat = sharedPreferences.getFloat(KEY_LAST_LAT, 0f).toDouble()
        val savedLon = sharedPreferences.getFloat(KEY_LAST_LON, 0f).toDouble()
        
        if (savedCity != null && savedLat != 0.0 && savedLon != 0.0) {
            currentLat = savedLat
            currentLon = savedLon
            locationText.text = savedCity
            checkKoreaAndLoadWeather(savedLat, savedLon)
        } else {
            loadWeatherByCity("Seoul")
        }
    }

    private fun saveCurrentLocation(cityName: String, lat: Double, lon: Double, useGPS: Boolean) {
        sharedPreferences.edit().apply {
            putString(KEY_LAST_CITY, cityName)
            putFloat(KEY_LAST_LAT, lat.toFloat())
            putFloat(KEY_LAST_LON, lon.toFloat())
            putBoolean(KEY_USE_GPS, useGPS)
            apply()
        }
    }

    private fun initializeViews() {
        currentTemperature = findViewById(R.id.currentTemperature)
        weatherDescription = findViewById(R.id.weatherDescription)
        timeInfo = findViewById(R.id.timeInfo)
        dateInfo = findViewById(R.id.dateInfo)
        feelsLikeTemp = findViewById(R.id.feelsLikeTemp)
        humidity = findViewById(R.id.humidity)
        windSpeed = findViewById(R.id.windSpeed)
        uvIndex = findViewById(R.id.uvIndex)
        weatherIcon = findViewById(R.id.weatherIcon)
        locationText = findViewById(R.id.locationText)
        progressBar = findViewById(R.id.progressBar)
        precipitationInfo = findViewById(R.id.precipitationInfo)
        
        locationContainer = findViewById(R.id.locationContainer)
        searchLayout = findViewById(R.id.searchLayout)
        citySearchEditText = findViewById(R.id.citySearchEditText)
        searchButton = findViewById(R.id.searchButton)
        addButton = findViewById(R.id.addButton)
        menuButton = findViewById(R.id.menuButton)
        
        hourlyForecastRecyclerView = findViewById(R.id.hourlyForecastRecyclerView)
        dailyForecastRecyclerView = findViewById(R.id.dailyForecastRecyclerView)

        hourlyTempChart = findViewById(R.id.hourlyTempChart)
        dailyTempChart = findViewById(R.id.dailyTempChart)
        windChart = findViewById(R.id.windChart)
        precipitationChart = findViewById(R.id.precipitationChart)
        windDirectionContainer = findViewById(R.id.windDirectionContainer)

        aqiProgressBar = findViewById(R.id.aqiProgressBar)
        aqiValue = findViewById(R.id.aqiValue)
        aqiText = findViewById(R.id.aqiText)
        pm10Value = findViewById(R.id.pm10Value)
        pm25Value = findViewById(R.id.pm25Value)
        coValue = findViewById(R.id.coValue)
        no2Value = findViewById(R.id.no2Value)
        so2Value = findViewById(R.id.so2Value)
        o3Value = findViewById(R.id.o3Value)
        pm10Bar = findViewById(R.id.pm10Bar)
        pm25Bar = findViewById(R.id.pm25Bar)
        coBar = findViewById(R.id.coBar)
        no2Bar = findViewById(R.id.no2Bar)
        so2Bar = findViewById(R.id.so2Bar)
        o3Bar = findViewById(R.id.o3Bar)

        dewPoint = findViewById(R.id.dewPoint)
        visibilityValue = findViewById(R.id.visibilityValue)
        pressureValue = findViewById(R.id.pressureValue)

        sunriseTime = findViewById(R.id.sunriseTime)
        sunsetTime = findViewById(R.id.sunsetTime)
        daylightDuration = findViewById(R.id.daylightDuration)
    }

    private fun setupRetrofit() {
        // OpenWeatherMap (해외/백업)
        val openWeatherRetrofit = Retrofit.Builder()
            .baseUrl(OPENWEATHER_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        weatherApiService = openWeatherRetrofit.create(WeatherApiService::class.java)
        airQualityApiService = openWeatherRetrofit.create(AirQualityApiService::class.java)

        // 기상청 API
        val kmaRetrofit = Retrofit.Builder()
            .baseUrl(KMA_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        kmaApiService = kmaRetrofit.create(KmaApiService::class.java)

        // 에어코리아 API
        val airKoreaRetrofit = Retrofit.Builder()
            .baseUrl(AIRKOREA_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        airKoreaApiService = airKoreaRetrofit.create(AirKoreaApiService::class.java)
    }

    private fun setupRecyclerViews() {
        hourlyAdapter = HourlyForecastAdapter()
        hourlyForecastRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = hourlyAdapter
        }

        dailyAdapter = DailyForecastAdapter()
        dailyForecastRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = dailyAdapter
        }
    }

    private fun setupCharts() {
        setupLineChart(hourlyTempChart)
        setupLineChart(dailyTempChart)
        setupLineChart(windChart)
        setupBarChart(precipitationChart)
    }

    private fun setupLineChart(chart: LineChart) {
        chart.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setTouchEnabled(false)
            setDrawGridBackground(false)
            setBackgroundColor(Color.TRANSPARENT)
            
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                textColor = Color.WHITE
                textSize = 10f
                axisLineColor = Color.TRANSPARENT
            }
            
            axisLeft.apply {
                setDrawGridLines(true)
                gridColor = Color.argb(50, 255, 255, 255)
                textColor = Color.WHITE
                textSize = 10f
                axisLineColor = Color.TRANSPARENT
            }
            
            axisRight.isEnabled = false
            setExtraOffsets(8f, 8f, 8f, 8f)
        }
    }

    private fun setupBarChart(chart: BarChart) {
        chart.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setTouchEnabled(false)
            setDrawGridBackground(false)
            setBackgroundColor(Color.TRANSPARENT)
            
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                textColor = Color.WHITE
                textSize = 10f
                axisLineColor = Color.TRANSPARENT
            }
            
            axisLeft.apply {
                setDrawGridLines(true)
                gridColor = Color.argb(50, 255, 255, 255)
                textColor = Color.WHITE
                textSize = 10f
                axisLineColor = Color.TRANSPARENT
                axisMinimum = 0f
            }
            
            axisRight.isEnabled = false
            setExtraOffsets(8f, 8f, 8f, 8f)
        }
    }

    private fun setupClickListeners() {
        locationContainer.setOnClickListener { toggleSearchMode() }
        addButton.setOnClickListener { showSearchMode() }
        menuButton.setOnClickListener { returnToCurrentLocation() }
        searchButton.setOnClickListener { searchCity() }

        citySearchEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchCity()
                true
            } else false
        }
    }

    private fun toggleSearchMode() {
        if (isSearchMode) hideSearchMode() else showSearchMode()
    }

    private fun showSearchMode() {
        isSearchMode = true
        searchLayout.visibility = View.VISIBLE
        searchLayout.alpha = 0f
        searchLayout.animate().alpha(1f).setDuration(300).start()
        
        citySearchEditText.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(citySearchEditText, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun hideSearchMode() {
        isSearchMode = false
        searchLayout.animate().alpha(0f).setDuration(300)
            .withEndAction { searchLayout.visibility = View.GONE }.start()
        
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(citySearchEditText.windowToken, 0)
        citySearchEditText.text?.clear()
    }

    private fun searchCity() {
        val cityName = citySearchEditText.text.toString().trim()
        if (cityName.isNotEmpty()) {
            hideSearchMode()
            loadWeatherByCity(cityName)
        } else {
            Toast.makeText(this, getString(R.string.msg_enter_city_name), Toast.LENGTH_SHORT).show()
        }
    }

    private fun returnToCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            sharedPreferences.edit().putBoolean(KEY_USE_GPS, true).apply()
            getCurrentLocationWeather()
        } else {
            Toast.makeText(this, getString(R.string.msg_location_permission_required), Toast.LENGTH_SHORT).show()
            requestLocationPermission()
        }
    }

    private fun requestLocationPermission() {
        when {
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED -> {
                loadSavedLocationOrGPS()
            }
            else -> {
                requestPermissionLauncher.launch(arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ))
            }
        }
    }

    private fun getCurrentLocationWeather() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return

        showLoading()
        
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location: Location? ->
                location?.let {
                    currentLat = it.latitude
                    currentLon = it.longitude
                    checkKoreaAndLoadWeather(it.latitude, it.longitude)
                } ?: run {
                    hideLoading()
                    Toast.makeText(this, getString(R.string.msg_location_unavailable), Toast.LENGTH_SHORT).show()
                    loadSavedCityOrDefault()
                }
            }
            .addOnFailureListener {
                hideLoading()
                Toast.makeText(this, getString(R.string.msg_location_service_error), Toast.LENGTH_SHORT).show()
                loadSavedCityOrDefault()
            }
    }

    // 한국 위치인지 확인 후 적절한 API 호출
    private fun checkKoreaAndLoadWeather(lat: Double, lon: Double) {
        isKoreaLocation = isInKorea(lat, lon)
        
        Log.d("MalgeunWeather", "Location: ($lat, $lon), isKorea: $isKoreaLocation")
        
        if (isKoreaLocation && isKoreaApiKeyValid()) {
            // 한국이고 API 키가 설정됨 → 한국 API 사용
            loadKoreaWeather(lat, lon)
            loadAirKoreaData(lat, lon)
        } else {
            // 해외 또는 API 키 미설정 → OpenWeatherMap 사용
            loadAllWeatherDataFromOpenWeather(lat, lon)
        }
        
        // OpenWeatherMap에서 도시명, 일출/일몰 등 기본 정보 가져오기
        loadBasicInfoFromOpenWeather(lat, lon)
    }

    private fun isInKorea(lat: Double, lon: Double): Boolean {
        // 한국 범위: 위도 33~39, 경도 124~132
        return lat >= 33.0 && lat <= 39.0 && lon >= 124.0 && lon <= 132.0
    }

    private fun isKoreaApiKeyValid(): Boolean {
        return KMA_API_KEY != "YOUR_KMA_API_KEY_HERE" && 
               AIRKOREA_API_KEY != "YOUR_AIRKOREA_API_KEY_HERE"
    }

    private fun loadWeatherByCity(cityName: String) {
        showLoading()
        
        val call = weatherApiService.getCurrentWeather(cityName, OPENWEATHER_API_KEY)
        call.enqueue(object : Callback<WeatherResponse> {
            override fun onResponse(call: Call<WeatherResponse>, response: Response<WeatherResponse>) {
                if (response.isSuccessful) {
                    response.body()?.let { weatherData ->
                        currentLat = weatherData.coord.lat
                        currentLon = weatherData.coord.lon
                        saveCurrentLocation(weatherData.name, currentLat, currentLon, false)
                        locationText.text = weatherData.name
                        checkKoreaAndLoadWeather(currentLat, currentLon)
                    }
                } else {
                    hideLoading()
                    handleWeatherError(response.code())
                }
            }

            override fun onFailure(call: Call<WeatherResponse>, t: Throwable) {
                hideLoading()
                Toast.makeText(this@MainActivity, getString(R.string.msg_network_error, t.message ?: "Unknown"), Toast.LENGTH_SHORT).show()
                showSearchMode()
            }
        })
    }

    private fun handleWeatherError(code: Int) {
        when (code) {
            401 -> Toast.makeText(this, getString(R.string.msg_api_key_invalid), Toast.LENGTH_LONG).show()
            404 -> {
                Toast.makeText(this, getString(R.string.msg_city_not_found), Toast.LENGTH_LONG).show()
                showSearchMode()
            }
            else -> {
                Toast.makeText(this, getString(R.string.msg_weather_load_error, code), Toast.LENGTH_SHORT).show()
                showSearchMode()
            }
        }
    }

    // ===== 한국 기상청 API =====
    private fun loadKoreaWeather(lat: Double, lon: Double) {
        val grid = GridConverter.convertToGrid(lat, lon)
        val now = Calendar.getInstance()
        
        val baseDate = SimpleDateFormat("yyyyMMdd", Locale.KOREA).format(now.time)
        
        // 초단기실황은 매시 30분에 발표, 10분 뒤부터 조회 가능
        // 현재 시각 기준으로 가장 최근 발표 시각 계산
        val minute = now.get(Calendar.MINUTE)
        if (minute < 40) {
            now.add(Calendar.HOUR_OF_DAY, -1)
        }
        val baseTime = String.format("%02d00", now.get(Calendar.HOUR_OF_DAY))

        Log.d("MalgeunWeather", "KMA API: date=$baseDate, time=$baseTime, nx=${grid.nx}, ny=${grid.ny}")

        val call = kmaApiService.getUltraSrtNcst(
            serviceKey = KMA_API_KEY,
            baseDate = baseDate,
            baseTime = baseTime,
            nx = grid.nx,
            ny = grid.ny
        )

        call.enqueue(object : Callback<KmaResponse> {
            override fun onResponse(call: Call<KmaResponse>, response: Response<KmaResponse>) {
                hideLoading()
                if (response.isSuccessful) {
                    response.body()?.let { kmaData ->
                        Log.d("MalgeunWeather", "KMA Response: ${kmaData.response.header.resultCode}")
                        if (kmaData.response.header.resultCode == "00") {
                            displayKmaWeather(kmaData)
                        } else {
                            Log.e("MalgeunWeather", "KMA Error: ${kmaData.response.header.resultMsg}")
                            // 실패시 OpenWeatherMap 사용
                            loadAllWeatherDataFromOpenWeather(lat, lon)
                        }
                    }
                } else {
                    Log.e("MalgeunWeather", "KMA HTTP Error: ${response.code()}")
                    loadAllWeatherDataFromOpenWeather(lat, lon)
                }
            }

            override fun onFailure(call: Call<KmaResponse>, t: Throwable) {
                hideLoading()
                Log.e("MalgeunWeather", "KMA Network Error: ${t.message}")
                loadAllWeatherDataFromOpenWeather(lat, lon)
            }
        })
        
        // 예보 데이터는 OpenWeatherMap에서 가져오기 (기상청 단기예보는 복잡함)
        loadForecastFromOpenWeather(lat, lon)
    }

    private fun displayKmaWeather(kmaData: KmaResponse) {
        val items = kmaData.response.body?.items?.item ?: return
        
        var temp: String? = null
        var humid: String? = null
        var windSpd: String? = null
        var windDir: String? = null
        var pty: String? = null  // 강수형태
        var rn1: String? = null  // 1시간 강수량

        for (item in items) {
            when (item.category) {
                "T1H" -> temp = item.obsrValue       // 기온
                "REH" -> humid = item.obsrValue      // 습도
                "WSD" -> windSpd = item.obsrValue    // 풍속
                "VEC" -> windDir = item.obsrValue    // 풍향
                "PTY" -> pty = item.obsrValue        // 강수형태
                "RN1" -> rn1 = item.obsrValue        // 1시간 강수량
            }
        }

        Log.d("MalgeunWeather", "=== KMA WEATHER DATA ===")
        Log.d("MalgeunWeather", "Temp: $temp°C")
        Log.d("MalgeunWeather", "Humidity: $humid%")
        Log.d("MalgeunWeather", "Wind: $windSpd m/s, $windDir°")
        Log.d("MalgeunWeather", "PTY: $pty, RN1: $rn1")

        // UI 업데이트
        temp?.let {
            currentTemperature.text = it.toDoubleOrNull()?.roundToInt()?.toString() ?: it
        }
        
        humid?.let {
            humidity.text = "${it}%"
        }
        
        if (windSpd != null && windDir != null) {
            val dir = getWindDirection16(windDir.toIntOrNull() ?: 0)
            windSpeed.text = "$dir · ${windSpd} m/s"
        }

        // 날씨 상태
        val weatherDesc = when (pty) {
            "0" -> "맑음"
            "1" -> "비"
            "2" -> "비/눈"
            "3" -> "눈"
            "5" -> "빗방울"
            "6" -> "빗방울눈날림"
            "7" -> "눈날림"
            else -> "맑음"
        }
        weatherDescription.text = weatherDesc
        setWeatherIconByPty(pty ?: "0")

        // 강수 정보
        if (rn1 != null && rn1 != "강수없음" && rn1 != "0") {
            precipitationInfo.text = "1시간 강수량: ${rn1}mm"
        } else {
            precipitationInfo.text = getString(R.string.msg_no_precipitation, 120)
        }

        // 체감온도 계산 (간단 버전)
        if (temp != null && windSpd != null) {
            val t = temp.toDoubleOrNull() ?: 0.0
            val v = windSpd.toDoubleOrNull() ?: 0.0
            val feelsLike = if (t <= 10 && v >= 1.3) {
                13.12 + 0.6215 * t - 11.37 * Math.pow(v * 3.6, 0.16) + 0.3965 * t * Math.pow(v * 3.6, 0.16)
            } else t
            feelsLikeTemp.text = "${feelsLike.roundToInt()}°"
        }

        // 이슬점 계산
        if (temp != null && humid != null) {
            val t = temp.toDoubleOrNull() ?: 0.0
            val rh = humid.toDoubleOrNull() ?: 50.0
            if (rh > 0) {
                val a = 17.27
                val b = 237.7
                val alpha = ((a * t) / (b + t)) + ln(rh / 100.0)
                val dp = (b * alpha) / (a - alpha)
                dewPoint.text = "${dp.roundToInt()}°"
            }
        }

        updateTimeInfo()
    }

    private fun setWeatherIconByPty(pty: String) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val isDay = hour in 6..18
        
        weatherIcon.text = when (pty) {
            "0" -> if (isDay) "☀️" else "🌙"
            "1", "5" -> "🌧️"
            "2", "6" -> "🌨️"
            "3", "7" -> "❄️"
            else -> if (isDay) "☀️" else "🌙"
        }
    }

    // ===== 에어코리아 API =====
    private fun loadAirKoreaData(lat: Double, lon: Double) {
        val stationName = StationMapper.getNearestStation(lat, lon)
        val sidoName = StationMapper.getSidoName(lat, lon)
        
        Log.d("MalgeunWeather", "AirKorea: station=$stationName, sido=$sidoName")

        // URL 인코딩
        val encodedStation = URLEncoder.encode(stationName, "UTF-8")

        val call = airKoreaApiService.getRealTimeAirQuality(
            serviceKey = AIRKOREA_API_KEY,
            stationName = encodedStation
        )

        call.enqueue(object : Callback<AirKoreaResponse> {
            override fun onResponse(call: Call<AirKoreaResponse>, response: Response<AirKoreaResponse>) {
                if (response.isSuccessful) {
                    response.body()?.let { airData ->
                        Log.d("MalgeunWeather", "AirKorea Response: ${airData.response.header.resultCode}")
                        if (airData.response.header.resultCode == "00") {
                            displayAirKoreaData(airData)
                        } else {
                            Log.e("MalgeunWeather", "AirKorea Error: ${airData.response.header.resultMsg}")
                            loadAirQualityFromOpenWeather(lat, lon)
                        }
                    }
                } else {
                    Log.e("MalgeunWeather", "AirKorea HTTP Error: ${response.code()}")
                    loadAirQualityFromOpenWeather(lat, lon)
                }
            }

            override fun onFailure(call: Call<AirKoreaResponse>, t: Throwable) {
                Log.e("MalgeunWeather", "AirKorea Network Error: ${t.message}")
                loadAirQualityFromOpenWeather(lat, lon)
            }
        })
    }

    private fun displayAirKoreaData(airData: AirKoreaResponse) {
        val item = airData.response.body?.items?.firstOrNull() ?: return

        Log.d("MalgeunWeather", "=== AIRKOREA DATA ===")
        Log.d("MalgeunWeather", "Station: ${item.stationName}")
        Log.d("MalgeunWeather", "PM10: ${item.pm10Value} (Grade: ${item.pm10Grade})")
        Log.d("MalgeunWeather", "PM2.5: ${item.pm25Value} (Grade: ${item.pm25Grade})")
        Log.d("MalgeunWeather", "O3: ${item.o3Value}")
        Log.d("MalgeunWeather", "NO2: ${item.no2Value}")
        Log.d("MalgeunWeather", "CO: ${item.coValue}")
        Log.d("MalgeunWeather", "SO2: ${item.so2Value}")
        Log.d("MalgeunWeather", "KHAI: ${item.khaiValue} (Grade: ${item.khaiGrade})")

        // PM2.5로 대표 AQI 표시
        val pm25 = item.pm25Value?.toIntOrNull() ?: 0
        val pm25Grade = item.pm25Grade?.toIntOrNull() ?: 2

        aqiValue.text = "$pm25"
        aqiText.text = getKoreaAqiText(pm25Grade)
        aqiProgressBar.progress = (pm25Grade * 25).coerceIn(0, 100)

        // 각 오염물질 값
        pm10Value.text = item.pm10Value ?: "--"
        pm25Value.text = item.pm25Value ?: "--"
        coValue.text = item.coValue ?: "--"
        no2Value.text = item.no2Value ?: "--"
        so2Value.text = item.so2Value ?: "--"
        o3Value.text = item.o3Value ?: "--"

        // 색상 바
        setAqiBarColor(pm10Bar, item.pm10Grade?.toIntOrNull() ?: 2)
        setAqiBarColor(pm25Bar, item.pm25Grade?.toIntOrNull() ?: 2)
        setAqiBarColor(coBar, item.coGrade?.toIntOrNull() ?: 2)
        setAqiBarColor(no2Bar, item.no2Grade?.toIntOrNull() ?: 2)
        setAqiBarColor(so2Bar, item.so2Grade?.toIntOrNull() ?: 2)
        setAqiBarColor(o3Bar, item.o3Grade?.toIntOrNull() ?: 2)
    }

    private fun getKoreaAqiText(grade: Int): String = when (grade) {
        1 -> getString(R.string.aqi_good)
        2 -> getString(R.string.aqi_moderate)
        3 -> getString(R.string.aqi_poor)
        4 -> getString(R.string.aqi_very_poor)
        else -> getString(R.string.aqi_moderate)
    }

    // ===== OpenWeatherMap (백업/해외용) =====
    private fun loadAllWeatherDataFromOpenWeather(lat: Double, lon: Double) {
        showLoading()
        loadCurrentWeatherFromOpenWeather(lat, lon)
        loadForecastFromOpenWeather(lat, lon)
        loadAirQualityFromOpenWeather(lat, lon)
    }

    private fun loadBasicInfoFromOpenWeather(lat: Double, lon: Double) {
        val call = weatherApiService.getCurrentWeatherByCoords(lat, lon, OPENWEATHER_API_KEY)
        call.enqueue(object : Callback<WeatherResponse> {
            override fun onResponse(call: Call<WeatherResponse>, response: Response<WeatherResponse>) {
                if (response.isSuccessful) {
                    response.body()?.let { weatherData ->
                        locationText.text = weatherData.name
                        val useGPS = sharedPreferences.getBoolean(KEY_USE_GPS, true)
                        if (useGPS) {
                            saveCurrentLocation(weatherData.name, lat, lon, true)
                        }
                        displaySunInfo(weatherData.sys.sunrise, weatherData.sys.sunset)
                        
                        // 가시거리, 기압 (기상청에서 안주는 정보)
                        val visKm = (weatherData.visibility ?: 10000) / 1000.0
                        visibilityValue.text = "${String.format("%.1f", visKm)} km"
                        
                        val pressureHpa = weatherData.main.pressure
                        val pressureMmHg = pressureHpa * 0.75006
                        pressureValue.text = "${String.format("%.1f", pressureMmHg)}mmHg"
                    }
                }
            }
            override fun onFailure(call: Call<WeatherResponse>, t: Throwable) {}
        })
    }

    private fun loadCurrentWeatherFromOpenWeather(lat: Double, lon: Double) {
        val call = weatherApiService.getCurrentWeatherByCoords(lat, lon, OPENWEATHER_API_KEY)
        call.enqueue(object : Callback<WeatherResponse> {
            override fun onResponse(call: Call<WeatherResponse>, response: Response<WeatherResponse>) {
                if (response.isSuccessful) {
                    response.body()?.let { displayCurrentWeather(it) }
                }
            }
            override fun onFailure(call: Call<WeatherResponse>, t: Throwable) {}
        })
    }

    private fun loadForecastFromOpenWeather(lat: Double, lon: Double) {
        val call = weatherApiService.getForecast(lat, lon, OPENWEATHER_API_KEY)
        call.enqueue(object : Callback<ForecastResponse> {
            override fun onResponse(call: Call<ForecastResponse>, response: Response<ForecastResponse>) {
                hideLoading()
                if (response.isSuccessful) {
                    response.body()?.let { displayForecast(it) }
                }
            }
            override fun onFailure(call: Call<ForecastResponse>, t: Throwable) {
                hideLoading()
            }
        })
    }

    private fun loadAirQualityFromOpenWeather(lat: Double, lon: Double) {
        val call = airQualityApiService.getAirQuality(lat, lon, OPENWEATHER_API_KEY)
        call.enqueue(object : Callback<AirQualityResponse> {
            override fun onResponse(call: Call<AirQualityResponse>, response: Response<AirQualityResponse>) {
                if (response.isSuccessful) {
                    response.body()?.let { displayAirQuality(it) }
                }
            }
            override fun onFailure(call: Call<AirQualityResponse>, t: Throwable) {}
        })
    }

    private fun displayCurrentWeather(weatherData: WeatherResponse) {
        try {
            if (!isKoreaLocation || !isKoreaApiKeyValid()) {
                // 한국 API 미사용시만 OpenWeatherMap 데이터 표시
                locationText.text = weatherData.name
                currentTemperature.text = "${weatherData.main.temp.roundToInt()}"
                weatherDescription.text = weatherData.weather.firstOrNull()?.description ?: ""
                feelsLikeTemp.text = "${weatherData.main.feelsLike.roundToInt()}°"
                humidity.text = "${weatherData.main.humidity}%"
                
                val windDeg = weatherData.wind.deg ?: 0
                val windSpeedValue = weatherData.wind.speed
                val windDirection = getWindDirection16(windDeg)
                windSpeed.text = "$windDirection · ${String.format("%.1f", windSpeedValue)} m/s"
                
                setWeatherIcon(weatherData.weather.firstOrNull()?.icon ?: "01d")
                precipitationInfo.text = getString(R.string.msg_no_precipitation, 120)
                
                // 이슬점
                val temp = weatherData.main.temp
                val rh = weatherData.main.humidity.toDouble()
                if (rh > 0) {
                    val a = 17.27
                    val b = 237.7
                    val alpha = ((a * temp) / (b + temp)) + ln(rh / 100.0)
                    val dp = (b * alpha) / (a - alpha)
                    dewPoint.text = "${dp.roundToInt()}°"
                }
            }
            
            uvIndex.text = "${getString(R.string.uv_low)} (1)"
            updateTimeInfo()
        } catch (e: Exception) {
            Log.e("MalgeunWeather", "Error displaying weather: ${e.message}")
        }
    }

    private fun displaySunInfo(sunriseTimestamp: Long, sunsetTimestamp: Long) {
        try {
            val sunriseDate = Date(sunriseTimestamp * 1000)
            val sunsetDate = Date(sunsetTimestamp * 1000)
            
            val timeFormat = SimpleDateFormat("h:mm", Locale.getDefault())
            val hourFormat = SimpleDateFormat("H", Locale.getDefault())
            
            val sunriseHour = hourFormat.format(sunriseDate).toInt()
            val sunsetHour = hourFormat.format(sunsetDate).toInt()
            
            val sunriseAmPm = if (sunriseHour >= 12) getString(R.string.pm) else getString(R.string.am)
            val sunsetAmPm = if (sunsetHour >= 12) getString(R.string.pm) else getString(R.string.am)
            
            sunriseTime.text = "${timeFormat.format(sunriseDate)} $sunriseAmPm"
            sunsetTime.text = "${timeFormat.format(sunsetDate)} $sunsetAmPm"
            
            // 일조 시간 계산
            val daylightSeconds = sunsetTimestamp - sunriseTimestamp
            val hours = daylightSeconds / 3600
            val minutes = (daylightSeconds % 3600) / 60
            daylightDuration.text = "${hours}시간 ${minutes}분"
        } catch (e: Exception) {
            Log.e("MalgeunWeather", "Error displaying sun info: ${e.message}")
        }
    }

    private fun displayAirQuality(airData: AirQualityResponse) {
        try {
            if (airData.list.isEmpty()) return
            
            val data = airData.list[0]
            val aqi = data.main.aqi
            val components = data.components
            
            val aqiPercent = (aqi * 20).coerceIn(0, 100)
            aqiProgressBar.progress = aqiPercent
            aqiValue.text = "${components.pm25.roundToInt()}"
            aqiText.text = getAqiText(aqi)
            
            pm10Value.text = "${components.pm10.roundToInt()}"
            pm25Value.text = "${components.pm25.roundToInt()}"
            coValue.text = String.format("%.1f", components.co / 1000.0)
            no2Value.text = "${components.no2.roundToInt()}"
            so2Value.text = "${components.so2.roundToInt()}"
            o3Value.text = "${components.o3.roundToInt()}"
            
            setAqiBarColor(pm10Bar, getPm10Level(components.pm10))
            setAqiBarColor(pm25Bar, getPm25Level(components.pm25))
            setAqiBarColor(coBar, getCoLevel(components.co))
            setAqiBarColor(no2Bar, getNo2Level(components.no2))
            setAqiBarColor(so2Bar, getSo2Level(components.so2))
            setAqiBarColor(o3Bar, getO3Level(components.o3))
        } catch (e: Exception) {
            Log.e("MalgeunWeather", "Error displaying air quality: ${e.message}")
        }
    }

    private fun getAqiText(aqi: Int): String = when (aqi) {
        1 -> getString(R.string.aqi_good)
        2 -> getString(R.string.aqi_fair)
        3 -> getString(R.string.aqi_moderate)
        4 -> getString(R.string.aqi_poor)
        5 -> getString(R.string.aqi_very_poor)
        else -> getString(R.string.aqi_moderate)
    }

    private fun setAqiBarColor(bar: View, level: Int) {
        val colorRes = when (level) {
            1 -> R.color.aqi_good
            2 -> R.color.aqi_fair
            3 -> R.color.aqi_moderate
            4 -> R.color.aqi_poor
            5 -> R.color.aqi_very_poor
            else -> R.color.aqi_moderate
        }
        bar.setBackgroundColor(ContextCompat.getColor(this, colorRes))
    }

    private fun getPm10Level(value: Double): Int = when { value <= 30 -> 1; value <= 80 -> 2; value <= 150 -> 3; value <= 200 -> 4; else -> 5 }
    private fun getPm25Level(value: Double): Int = when { value <= 15 -> 1; value <= 35 -> 2; value <= 75 -> 3; value <= 100 -> 4; else -> 5 }
    private fun getCoLevel(value: Double): Int = when { value <= 4400 -> 1; value <= 9400 -> 2; value <= 12400 -> 3; value <= 15400 -> 4; else -> 5 }
    private fun getNo2Level(value: Double): Int = when { value <= 30 -> 1; value <= 60 -> 2; value <= 200 -> 3; value <= 400 -> 4; else -> 5 }
    private fun getSo2Level(value: Double): Int = when { value <= 20 -> 1; value <= 80 -> 2; value <= 250 -> 3; value <= 500 -> 4; else -> 5 }
    private fun getO3Level(value: Double): Int = when { value <= 60 -> 1; value <= 100 -> 2; value <= 140 -> 3; value <= 180 -> 4; else -> 5 }

    private fun displayForecast(forecastData: ForecastResponse) {
        try {
            val hourlyData = createHourlyForecast(forecastData.list.take(8))
            hourlyAdapter.updateData(hourlyData)
            
            val dailyData = createDailyForecast(forecastData.list)
            dailyAdapter.updateData(dailyData)
            
            if (hourlyData.isNotEmpty()) updateHourlyTempChart(hourlyData)
            if (dailyData.isNotEmpty()) {
                updateDailyTempChart(dailyData)
                updateWindChart(dailyData)
                updatePrecipitationChart(dailyData)
            }
        } catch (e: Exception) {
            Log.e("MalgeunWeather", "Error displaying forecast: ${e.message}")
        }
    }

    private fun updateHourlyTempChart(hourlyData: List<HourlyForecast>) {
        val entries = hourlyData.mapIndexed { index, data -> Entry(index.toFloat(), data.temperature.toFloat()) }
        
        val dataSet = LineDataSet(entries, "Temperature").apply {
            color = Color.parseColor("#FFC107")
            setCircleColor(Color.parseColor("#FFC107"))
            circleRadius = 4f
            lineWidth = 2f
            setDrawValues(true)
            valueTextColor = Color.WHITE
            valueTextSize = 10f
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = Color.parseColor("#FFC107")
            fillAlpha = 50
        }
        
        hourlyTempChart.apply {
            data = LineData(dataSet)
            xAxis.valueFormatter = IndexAxisValueFormatter(hourlyData.map { it.time.split(" ")[0] })
            animateX(500)
            invalidate()
        }
    }

    private fun updateDailyTempChart(dailyData: List<DailyForecast>) {
        val maxEntries = dailyData.mapIndexed { index, data -> Entry(index.toFloat(), data.maxTemp.toFloat()) }
        val minEntries = dailyData.mapIndexed { index, data -> Entry(index.toFloat(), data.minTemp.toFloat()) }
        
        val maxDataSet = LineDataSet(maxEntries, "Max").apply {
            color = Color.parseColor("#FF6B6B")
            setCircleColor(Color.parseColor("#FF6B6B"))
            circleRadius = 4f
            lineWidth = 2f
            setDrawValues(true)
            valueTextColor = Color.parseColor("#FF6B6B")
            valueTextSize = 10f
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }
        
        val minDataSet = LineDataSet(minEntries, "Min").apply {
            color = Color.parseColor("#64B5F6")
            setCircleColor(Color.parseColor("#64B5F6"))
            circleRadius = 4f
            lineWidth = 2f
            setDrawValues(true)
            valueTextColor = Color.parseColor("#64B5F6")
            valueTextSize = 10f
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }
        
        dailyTempChart.apply {
            data = LineData(maxDataSet, minDataSet)
            xAxis.valueFormatter = IndexAxisValueFormatter(dailyData.map { it.day })
            animateX(500)
            invalidate()
        }
    }

    private fun updateWindChart(dailyData: List<DailyForecast>) {
        val entries = dailyData.mapIndexed { index, data -> Entry(index.toFloat(), data.windSpeed.toFloat()) }
        
        val dataSet = LineDataSet(entries, "Wind").apply {
            color = Color.parseColor("#4FC3F7")
            setCircleColor(Color.parseColor("#4FC3F7"))
            circleRadius = 5f
            lineWidth = 2f
            setDrawValues(true)
            valueTextColor = Color.WHITE
            valueTextSize = 10f
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }
        
        windChart.apply {
            data = LineData(dataSet)
            xAxis.valueFormatter = IndexAxisValueFormatter(dailyData.map { "${it.day}\n${it.date}" })
            animateX(500)
            invalidate()
        }
        
        windDirectionContainer.removeAllViews()
        dailyData.forEach { data ->
            val dirText = TextView(this).apply {
                text = getWindDirection16Short(data.windDeg)
                setTextColor(Color.parseColor("#4FC3F7"))
                textSize = 11f
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            windDirectionContainer.addView(dirText)
        }
    }

    private fun updatePrecipitationChart(dailyData: List<DailyForecast>) {
        val entries = dailyData.mapIndexed { index, data -> BarEntry(index.toFloat(), data.precipitation.toFloat()) }
        
        val dataSet = BarDataSet(entries, "Precipitation").apply {
            color = Color.parseColor("#64B5F6")
            setDrawValues(true)
            valueTextColor = Color.WHITE
            valueTextSize = 10f
        }
        
        precipitationChart.apply {
            data = BarData(dataSet).apply { barWidth = 0.6f }
            xAxis.valueFormatter = IndexAxisValueFormatter(dailyData.map { "${it.day}\n${it.date}" })
            animateY(500)
            invalidate()
        }
    }

    private fun createHourlyForecast(forecastList: List<ForecastItem>): List<HourlyForecast> {
        return forecastList.map { item ->
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = item.dt * 1000
            
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val amPm = if (hour >= 12) getString(R.string.pm) else getString(R.string.am)
            val displayHour = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
            
            HourlyForecast(
                time = "${displayHour}:00 $amPm",
                temperature = item.main.temp.roundToInt(),
                icon = item.weather.firstOrNull()?.icon ?: "01d",
                precipitation = ((item.pop ?: 0.0) * 100).roundToInt(),
                windSpeed = item.wind.speed,
                windDeg = item.wind.deg ?: 0
            )
        }
    }

    private fun createDailyForecast(forecastList: List<ForecastItem>): List<DailyForecast> {
        val groupedByDay = forecastList.groupBy { 
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = it.dt * 1000
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
        }
        
        return groupedByDay.entries.take(5).mapIndexed { index, (_, items) ->
            val maxTemp = items.maxOf { it.main.tempMax }.roundToInt()
            val minTemp = items.minOf { it.main.tempMin }.roundToInt()
            val avgPrecip = (items.mapNotNull { it.pop }.average() * 100).takeIf { !it.isNaN() }?.roundToInt() ?: 0
            val avgWind = items.map { it.wind.speed }.average()
            val mainWeather = items[items.size / 2]
            
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = items[0].dt * 1000
            val dayName = if (index == 0) getString(R.string.today) else SimpleDateFormat("E", Locale.KOREAN).format(calendar.time)
            val dateStr = SimpleDateFormat("M/d", Locale.getDefault()).format(calendar.time)
            
            DailyForecast(
                day = dayName,
                date = dateStr,
                maxTemp = maxTemp,
                minTemp = minTemp,
                icon = mainWeather.weather.firstOrNull()?.icon ?: "01d",
                description = mainWeather.weather.firstOrNull()?.description ?: "",
                precipitation = avgPrecip,
                windSpeed = avgWind,
                windDeg = mainWeather.wind.deg ?: 0
            )
        }
    }

    private fun getWindDirection16(degree: Int): String {
        val directions = arrayOf(
            getString(R.string.wind_n), getString(R.string.wind_nne), getString(R.string.wind_ne), getString(R.string.wind_ene),
            getString(R.string.wind_e), getString(R.string.wind_ese), getString(R.string.wind_se), getString(R.string.wind_sse),
            getString(R.string.wind_s), getString(R.string.wind_ssw), getString(R.string.wind_sw), getString(R.string.wind_wsw),
            getString(R.string.wind_w), getString(R.string.wind_wnw), getString(R.string.wind_nw), getString(R.string.wind_nnw)
        )
        return directions[((degree + 11.25) / 22.5).toInt() % 16]
    }

    private fun getWindDirection16Short(degree: Int): String {
        val directions = arrayOf("북", "북북동", "북동", "동북동", "동", "동남동", "남동", "남남동", "남", "남남서", "남서", "서남서", "서", "서북서", "북서", "북북서")
        return directions[((degree + 11.25) / 22.5).toInt() % 16]
    }

    private fun setWeatherIcon(iconCode: String) {
        weatherIcon.text = when (iconCode) {
            "01d" -> "☀️"; "01n" -> "🌙"; "02d" -> "⛅"; "02n" -> "☁️"
            "03d", "03n", "04d", "04n" -> "☁️"; "09d", "09n", "10d", "10n" -> "🌧️"
            "11d", "11n" -> "⛈️"; "13d", "13n" -> "❄️"; "50d", "50n" -> "🌫️"; else -> "☀️"
        }
    }

    private fun updateTimeInfo() {
        val calendar = Calendar.getInstance()
        val timeFormat = SimpleDateFormat("h:mm", Locale.getDefault())
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val amPm = if (hour >= 12) getString(R.string.pm) else getString(R.string.am)
        timeInfo.text = "${timeFormat.format(calendar.time)} $amPm"
        
        val dateFormat = SimpleDateFormat("yyyy년 M월 d일. E", Locale.KOREAN)
        dateInfo.text = dateFormat.format(calendar.time)
    }

    private fun showLoading() { progressBar.visibility = View.VISIBLE }
    private fun hideLoading() { progressBar.visibility = View.GONE }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isSearchMode) hideSearchMode() else super.onBackPressed()
    }
}
