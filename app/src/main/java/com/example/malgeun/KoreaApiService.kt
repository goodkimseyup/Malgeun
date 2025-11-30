package com.example.malgeun

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query

// ===== 기상청 단기예보 API =====
interface KmaApiService {
    // 초단기실황 조회
    @GET("1360000/VilageFcstInfoService_2.0/getUltraSrtNcst")
    fun getUltraSrtNcst(
        @Query("serviceKey", encoded = true) serviceKey: String,
        @Query("numOfRows") numOfRows: Int = 100,
        @Query("pageNo") pageNo: Int = 1,
        @Query("dataType") dataType: String = "JSON",
        @Query("base_date") baseDate: String,
        @Query("base_time") baseTime: String,
        @Query("nx") nx: Int,
        @Query("ny") ny: Int
    ): Call<KmaResponse>

    // 단기예보 조회
    @GET("1360000/VilageFcstInfoService_2.0/getVilageFcst")
    fun getVilageFcst(
        @Query("serviceKey", encoded = true) serviceKey: String,
        @Query("numOfRows") numOfRows: Int = 1000,
        @Query("pageNo") pageNo: Int = 1,
        @Query("dataType") dataType: String = "JSON",
        @Query("base_date") baseDate: String,
        @Query("base_time") baseTime: String,
        @Query("nx") nx: Int,
        @Query("ny") ny: Int
    ): Call<KmaResponse>
}

// ===== 에어코리아 API =====
interface AirKoreaApiService {
    // 측정소별 실시간 측정정보 조회
    @GET("B552584/ArpltnInforInqireSvc/getMsrstnAcctoRltmMesureDnsty")
    fun getRealTimeAirQuality(
        @Query("serviceKey", encoded = true) serviceKey: String,
        @Query("returnType") returnType: String = "json",
        @Query("numOfRows") numOfRows: Int = 1,
        @Query("pageNo") pageNo: Int = 1,
        @Query("stationName", encoded = true) stationName: String,
        @Query("dataTerm") dataTerm: String = "DAILY",
        @Query("ver") ver: String = "1.0"
    ): Call<AirKoreaResponse>

    // 시도별 실시간 측정정보 조회
    @GET("B552584/ArpltnInforInqireSvc/getCtprvnRltmMesureDnsty")
    fun getCityAirQuality(
        @Query("serviceKey", encoded = true) serviceKey: String,
        @Query("returnType") returnType: String = "json",
        @Query("numOfRows") numOfRows: Int = 100,
        @Query("pageNo") pageNo: Int = 1,
        @Query("sidoName", encoded = true) sidoName: String,
        @Query("ver") ver: String = "1.0"
    ): Call<AirKoreaResponse>
}

// ===== 기상청 응답 데이터 클래스 =====
data class KmaResponse(
    val response: KmaResponseBody
)

data class KmaResponseBody(
    val header: KmaHeader,
    val body: KmaBody?
)

data class KmaHeader(
    val resultCode: String,
    val resultMsg: String
)

data class KmaBody(
    val dataType: String?,
    val items: KmaItems?,
    val pageNo: Int?,
    val numOfRows: Int?,
    val totalCount: Int?
)

data class KmaItems(
    val item: List<KmaItem>
)

data class KmaItem(
    val baseDate: String?,
    val baseTime: String?,
    val category: String,  // T1H: 기온, RN1: 1시간강수량, REH: 습도, WSD: 풍속, VEC: 풍향, PTY: 강수형태
    val fcstDate: String?,
    val fcstTime: String?,
    val fcstValue: String?,
    val nx: Int?,
    val ny: Int?,
    val obsrValue: String?  // 실황값
)

// ===== 에어코리아 응답 데이터 클래스 =====
data class AirKoreaResponse(
    val response: AirKoreaResponseBody
)

data class AirKoreaResponseBody(
    val header: AirKoreaHeader,
    val body: AirKoreaBody?
)

data class AirKoreaHeader(
    val resultCode: String,
    val resultMsg: String
)

data class AirKoreaBody(
    val totalCount: Int?,
    val items: List<AirKoreaItem>?,
    val pageNo: Int?,
    val numOfRows: Int?
)

data class AirKoreaItem(
    val stationName: String?,      // 측정소명
    val dataTime: String?,         // 측정일시
    val pm10Value: String?,        // 미세먼지 PM10 농도
    val pm25Value: String?,        // 초미세먼지 PM2.5 농도
    val pm10Grade: String?,        // PM10 등급 (1:좋음, 2:보통, 3:나쁨, 4:매우나쁨)
    val pm25Grade: String?,        // PM2.5 등급
    val o3Value: String?,          // 오존 농도
    val o3Grade: String?,          // 오존 등급
    val no2Value: String?,         // 이산화질소 농도
    val no2Grade: String?,         // 이산화질소 등급
    val coValue: String?,          // 일산화탄소 농도
    val coGrade: String?,          // 일산화탄소 등급
    val so2Value: String?,         // 아황산가스 농도
    val so2Grade: String?,         // 아황산가스 등급
    val khaiValue: String?,        // 통합대기환경지수
    val khaiGrade: String?         // 통합대기환경지수 등급
)

// ===== 좌표 변환 유틸리티 (위경도 -> 격자) =====
object GridConverter {
    private const val RE = 6371.00877     // 지구 반경(km)
    private const val GRID = 5.0          // 격자 간격(km)
    private const val SLAT1 = 30.0        // 투영 위도1(degree)
    private const val SLAT2 = 60.0        // 투영 위도2(degree)
    private const val OLON = 126.0        // 기준점 경도(degree)
    private const val OLAT = 38.0         // 기준점 위도(degree)
    private const val XO = 43.0           // 기준점 X좌표(GRID)
    private const val YO = 136.0          // 기준점 Y좌표(GRID)

    data class Grid(val nx: Int, val ny: Int)

    fun convertToGrid(lat: Double, lon: Double): Grid {
        val DEGRAD = Math.PI / 180.0

        val re = RE / GRID
        val slat1 = SLAT1 * DEGRAD
        val slat2 = SLAT2 * DEGRAD
        val olon = OLON * DEGRAD
        val olat = OLAT * DEGRAD

        var sn = Math.tan(Math.PI * 0.25 + slat2 * 0.5) / Math.tan(Math.PI * 0.25 + slat1 * 0.5)
        sn = Math.log(Math.cos(slat1) / Math.cos(slat2)) / Math.log(sn)
        var sf = Math.tan(Math.PI * 0.25 + slat1 * 0.5)
        sf = Math.pow(sf, sn) * Math.cos(slat1) / sn
        var ro = Math.tan(Math.PI * 0.25 + olat * 0.5)
        ro = re * sf / Math.pow(ro, sn)

        var ra = Math.tan(Math.PI * 0.25 + lat * DEGRAD * 0.5)
        ra = re * sf / Math.pow(ra, sn)
        var theta = lon * DEGRAD - olon
        if (theta > Math.PI) theta -= 2.0 * Math.PI
        if (theta < -Math.PI) theta += 2.0 * Math.PI
        theta *= sn

        val x = (ra * Math.sin(theta) + XO + 0.5).toInt()
        val y = (ro - ra * Math.cos(theta) + YO + 0.5).toInt()

        return Grid(x, y)
    }
}

// ===== 측정소 매핑 (주요 도시) =====
object StationMapper {
    // 위경도 기반으로 가장 가까운 측정소 반환
    fun getNearestStation(lat: Double, lon: Double): String {
        // 서울 주요 측정소
        val stations = mapOf(
            "중구" to Pair(37.564, 126.975),
            "종로구" to Pair(37.572, 126.979),
            "용산구" to Pair(37.532, 126.990),
            "성동구" to Pair(37.563, 127.037),
            "광진구" to Pair(37.538, 127.082),
            "동대문구" to Pair(37.574, 127.040),
            "중랑구" to Pair(37.607, 127.093),
            "성북구" to Pair(37.589, 127.017),
            "강북구" to Pair(37.640, 127.011),
            "도봉구" to Pair(37.668, 127.032),
            "노원구" to Pair(37.654, 127.057),
            "은평구" to Pair(37.603, 126.929),
            "서대문구" to Pair(37.579, 126.937),
            "마포구" to Pair(37.566, 126.901),
            "양천구" to Pair(37.517, 126.867),
            "강서구" to Pair(37.551, 126.850),
            "구로구" to Pair(37.495, 126.888),
            "금천구" to Pair(37.457, 126.896),
            "영등포구" to Pair(37.526, 126.896),
            "동작구" to Pair(37.512, 126.940),
            "관악구" to Pair(37.478, 126.952),
            "서초구" to Pair(37.484, 127.033),
            "강남구" to Pair(37.518, 127.047),
            "송파구" to Pair(37.515, 127.106),
            "강동구" to Pair(37.530, 127.124)
        )

        var nearest = "중구"
        var minDist = Double.MAX_VALUE

        for ((name, coord) in stations) {
            val dist = Math.pow(lat - coord.first, 2.0) + Math.pow(lon - coord.second, 2.0)
            if (dist < minDist) {
                minDist = dist
                nearest = name
            }
        }

        return nearest
    }

    // 시도명 반환
    fun getSidoName(lat: Double, lon: Double): String {
        // 간단한 범위 기반 판단
        return when {
            lat >= 37.4 && lat <= 37.7 && lon >= 126.7 && lon <= 127.2 -> "서울"
            lat >= 37.3 && lat <= 37.9 && lon >= 126.5 && lon <= 127.5 -> "경기"
            lat >= 37.3 && lat <= 37.6 && lon >= 126.5 && lon <= 126.8 -> "인천"
            lat >= 35.0 && lat <= 35.3 && lon >= 128.8 && lon <= 129.2 -> "부산"
            lat >= 35.7 && lat <= 36.0 && lon >= 128.5 && lon <= 128.8 -> "대구"
            lat >= 35.1 && lat <= 35.3 && lon >= 126.8 && lon <= 127.0 -> "광주"
            lat >= 36.3 && lat <= 36.5 && lon >= 127.3 && lon <= 127.5 -> "대전"
            lat >= 35.5 && lat <= 35.7 && lon >= 129.3 && lon <= 129.5 -> "울산"
            else -> "서울"  // 기본값
        }
    }
}
