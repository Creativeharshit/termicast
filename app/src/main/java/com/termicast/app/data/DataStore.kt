package com.termicast.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

val Context.termiDataStore: DataStore<Preferences> by preferencesDataStore(name = "termicast")
