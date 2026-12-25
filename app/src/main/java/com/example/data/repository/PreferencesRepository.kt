package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "docvault_prefs")

data class ReaderPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val readerFontSizeSp: Float = 15f,
    val pdfNightInvert: Boolean = false,
    val showLineNumbers: Boolean = true,
    val wrapLines: Boolean = true,
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size")
        val PDF_NIGHT_INVERT = booleanPreferencesKey("pdf_night_invert")
        val SHOW_LINE_NUMBERS = booleanPreferencesKey("show_line_numbers")
        val WRAP_LINES = booleanPreferencesKey("wrap_lines")
    }

    val preferences: Flow<ReaderPreferences> = context.dataStore.data.map { prefs ->
        val mode = prefs[Keys.THEME_MODE]?.let {
            runCatching { AppThemeMode.valueOf(it) }.getOrNull()
        } ?: AppThemeMode.DARK
        ReaderPreferences(
            themeMode = mode,
            readerFontSizeSp = prefs[Keys.READER_FONT_SIZE] ?: 15f,
            pdfNightInvert = prefs[Keys.PDF_NIGHT_INVERT] ?: false,
            showLineNumbers = prefs[Keys.SHOW_LINE_NUMBERS] ?: true,
            wrapLines = prefs[Keys.WRAP_LINES] ?: true,
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setReaderFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.READER_FONT_SIZE] = sizeSp.coerceIn(11f, 26f) }
    }

    suspend fun setPdfNightInvert(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PDF_NIGHT_INVERT] = enabled }
    }

    suspend fun setShowLineNumbers(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_LINE_NUMBERS] = enabled }
    }

    suspend fun setWrapLines(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WRAP_LINES] = enabled }
    }
}
