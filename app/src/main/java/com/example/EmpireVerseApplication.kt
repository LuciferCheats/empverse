package com.example

import android.app.Application
import com.example.core.audio.SoundEngine
import com.example.data.firebase.CloudEmpireRepository
import com.example.data.local.EmpireDatabase
import com.example.data.local.SettingsDataStore
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore

class EmpireVerseApplication : Application() {

    lateinit var soundEngine: SoundEngine
        private set

    lateinit var database: EmpireDatabase
        private set

    lateinit var settingsStore: SettingsDataStore
        private set

    val cloudRepository: CloudEmpireRepository by lazy {
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)
        }
        val firestore = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
        CloudEmpireRepository(firestore)
    }

    override fun onCreate() {
        super.onCreate()
        soundEngine = SoundEngine(this)
        database = EmpireDatabase.getInstance(this)
        settingsStore = SettingsDataStore(this)
    }
}
