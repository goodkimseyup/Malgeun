package com.example.malgeun

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class HourlyForecastAdapter : RecyclerView.Adapter<HourlyForecastAdapter.ViewHolder>() {

    private var hourlyList: List<HourlyForecast> = emptyList()

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val timeText: TextView = view.findViewById(R.id.timeText)
        val weatherIcon: TextView = view.findViewById(R.id.weatherIcon)
        val precipitationText: TextView = view.findViewById(R.id.precipitationText)
        val tempText: TextView = view.findViewById(R.id.tempText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_hourly_forecast, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = hourlyList[position]
        
        holder.timeText.text = item.time
        holder.weatherIcon.text = getWeatherEmoji(item.icon)
        holder.tempText.text = "${item.temperature}°"
        
        // 강수확률 표시
        if (item.precipitation > 0) {
            holder.precipitationText.text = "${item.precipitation}%"
            holder.precipitationText.visibility = View.VISIBLE
        } else {
            holder.precipitationText.text = "0%"
            holder.precipitationText.visibility = View.INVISIBLE
        }
    }

    override fun getItemCount(): Int = hourlyList.size

    fun updateData(newData: List<HourlyForecast>) {
        hourlyList = newData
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
