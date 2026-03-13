package jp.deadend.noname.dumbgallery

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.preferencesDataStore

val Context.dataStore by preferencesDataStore(name = "user_preferences")

data class UserPreferences(
    val directoryUri: Uri? = null,
    val sortOrder: SortOrder = SortOrder.DATE_DESC,
    val isRecursive: Boolean = false,
)
