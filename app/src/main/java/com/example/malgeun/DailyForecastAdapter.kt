package com.example.malgeun

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DailyForecastAdapter : RecyclerView.Adapter<DailyForecastAdapter.ViewHolder>() {

    private var dailyList: List<DailyForecast> = emptyList()

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val dayText: TextView = view.findViewById(R.id.dayText)
        val dateText: TextView = view.findViewById(R.id.dateText)
        val weatherIcon: TextView = view.findViewById(R.id.weatherIcon)
        val precipitationText: TextView = view.findViewById(R.id.precipitationText)
        val maxTempText: TextView = view.findViewById(R.id.maxTempText)
        val minTempText: TextView = view.findViewById(R.id.minTempText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_daily_forecast, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = dailyList[position]
        
        // 오늘이면 "오늘"로 표시
        holder.dayText.text = if (position == 0) "오늘" else item.day
        holder.dateText.text = item.date
        holder.weatherIcon.text = getWeatherEmoji(item.icon)
        
        // 강수확률 (0%이면 숨기거나 희미하게)
        if (item.precipitation > 0) {
            holder.precipitationText.text = "${item.precipitation}%"
            holder.precipitationText.alpha = 1f
        } else {
            holder.precipitationText.text = "0%"
            holder.precipitationText.alpha = 0.5f
        }
        
        holder.maxTempText.text = "${item.maxTemp}°"
        holder.minTempText.text = "${item.minTemp}°"
    }

    override fun getItemCount(): Int = dailyList.size

    fun updateData(newData: List<DailyForecast>) {
        dailyList = newData
        notifyDataSetChanged()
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
