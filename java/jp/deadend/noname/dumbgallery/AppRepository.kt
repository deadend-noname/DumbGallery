package jp.deadend.noname.dumbgallery

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.lang.Exception


private const val IMAGE_MIME = "image/"
const val VIDEO_MIME = "video/"
private val IMAGE_PROJECTION = arrayOf(
    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
    DocumentsContract.Document.COLUMN_LAST_MODIFIED,
    DocumentsContract.Document.COLUMN_MIME_TYPE,
    DocumentsContract.Document.COLUMN_SIZE,
)

class AppRepository(private val context: Context) {
    private val dataStore = context.dataStore

    private object Keys {
        val DIRECTORY_URI = stringPreferencesKey("last_directory_uri")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val IS_RECURSIVE = booleanPreferencesKey("is_recursive")
    }

    val settingsFlow: Flow<UserPreferences> = dataStore.data
        .catch { _ ->
            // 読み込みエラー時のハンドリング（空の設定を返すなど）
            emit(emptyPreferences())
        }.map { preferences ->
            UserPreferences(
                directoryUri = preferences[Keys.DIRECTORY_URI]?.toUri(),
                sortOrder = enumValueOf(preferences[Keys.SORT_ORDER] ?: UserPreferences().sortOrder.toString()),
                isRecursive = preferences[Keys.IS_RECURSIVE] ?: false
            )
        }

    suspend fun setDirectory(uri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )

        dataStore.edit { prefs ->
            prefs[Keys.DIRECTORY_URI] = uri.toString()
        }
    }

    suspend fun setSortOrder(order: SortOrder) {
        dataStore.edit { prefs ->
            prefs[Keys.SORT_ORDER] = order.toString()
        }
    }

    suspend fun setRecursive(enable: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.IS_RECURSIVE] = enable
        }
    }

    suspend fun clearAllSettings() {
        dataStore.edit { prefs ->
            prefs.clear()
        }
    }

    suspend fun findImagesFromDirectory(dirUri: Uri, isRecursive: Boolean): List<ImageItem> {
        return withContext(Dispatchers.IO) {
            val list = mutableListOf<ImageItem>()
            val dirs = mutableListOf<Uri>()

            try {
                DocumentsContract.buildChildDocumentsUriUsingTree(
                    dirUri, DocumentsContract.getTreeDocumentId(dirUri)
                )?.let { rootUri ->
                    dirs.add(rootUri)

                    while (dirs.isNotEmpty()) {
                        val childrenUri = dirs.removeAt(0)
                        context.contentResolver.query(
                            childrenUri, IMAGE_PROJECTION, null, null, null
                        ).use { cursor ->
                            if (cursor != null && cursor.count > 0) {
                                cursor.moveToFirst()
                                do {
                                    val mimeIndex =
                                        cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                                    val mime = cursor.getString(mimeIndex)
                                    val idIndex =
                                        cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                                    val idStr = cursor.getString(idIndex)
                                    if (mime.startsWith(IMAGE_MIME) or mime.startsWith(VIDEO_MIME)) {
                                        val nameIndex =
                                            cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                                        val lastModifiedIndex =
                                            cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                                        val sizeIndex =
                                            cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                                        list.add(
                                            ImageItem(
                                                DocumentsContract.buildDocumentUriUsingTree(
                                                    rootUri,
                                                    idStr
                                                ),
                                                cursor.getString(nameIndex),
                                                cursor.getLong(lastModifiedIndex),
                                                mime,
                                                cursor.getLong(sizeIndex)
                                            )
                                        )
                                    }
                                    if (isRecursive) {
                                        if (mime.equals(DocumentsContract.Document.MIME_TYPE_DIR)) {
                                            dirs.add(
                                                DocumentsContract.buildChildDocumentsUriUsingTree(
                                                    rootUri,
                                                    idStr
                                                )
                                            )
                                        }
                                    }
                                } while (cursor.moveToNext())
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("DumbGallery", "open directory failed")
                e.printStackTrace()
            }

            list
        }
    }
}