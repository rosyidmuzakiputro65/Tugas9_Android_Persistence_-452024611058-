package com.example.aplikasibusschedule

import android.app.Application
import com.example.aplikasibusschedule.data.AppDatabase

class BusScheduleApplication : Application() {
    // Database diinisialisasi secara lazy
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
}
