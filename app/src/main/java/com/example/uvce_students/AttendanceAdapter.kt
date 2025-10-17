package com.example.uvce_students

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class AttendanceAdapter(private val attendanceList: List<Attendance>) :
    RecyclerView.Adapter<AttendanceAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_attendance, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val attendance = attendanceList[position]

        holder.subjectName.text = attendance.subjectName
        holder.attendedClasses.text = "Attended: ${attendance.attendedClasses}"
        holder.totalClasses.text = "Total: ${attendance.totalClasses}"

        // Calculate percentage safely
        val percentageValue = if (attendance.totalClasses > 0)
            (attendance.attendedClasses * 100 / attendance.totalClasses)
        else 0

        holder.percentage.text = "$percentageValue%"
        holder.progress.progress = percentageValue

        // Change color dynamically based on percentage
        val color = when {
            percentageValue < 50 -> Color.parseColor("#F44336") // Red
            percentageValue < 75 -> Color.parseColor("#FFC107") // Amber
            else -> Color.parseColor("#4CAF50") // Green
        }

        holder.percentage.setTextColor(color)
        holder.progress.progressTintList = ColorStateList.valueOf(color)
    }

    override fun getItemCount(): Int = attendanceList.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val subjectName: TextView = itemView.findViewById(R.id.tvSubjectName)
        val attendedClasses: TextView = itemView.findViewById(R.id.tvAttendedClasses)
        val totalClasses: TextView = itemView.findViewById(R.id.tvTotalClasses)
        val percentage: TextView = itemView.findViewById(R.id.tvPercentage)
        val progress: ProgressBar = itemView.findViewById(R.id.progressAttendance)
    }
}
