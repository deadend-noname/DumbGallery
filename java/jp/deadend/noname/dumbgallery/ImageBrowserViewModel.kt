package jp.deadend.noname.dumbgallery

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.lang.Exception

class ImageBrowserViewModel(
    private val appRepository: AppRepository
) : ViewModel() {
    private val _imageItems = MutableStateFlow<List<ImageItem>>(emptyList())

    private val _sortOrder = MutableStateFlow(SortOrder.DATE_DESC)
    val sortOrder = _sortOrder.asStateFlow()
    val imageItems = combine(_imageItems, _sortOrder) { list, order ->
        when (order) {
            SortOrder.DATE_DESC -> list.sortedByDescending { it.lastModified }
            SortOrder.DATE_ASC  -> list.sortedBy { it.lastModified }
            SortOrder.NAME_DESC -> list.sortedByDescending { it.name }
            SortOrder.NAME_ASC  -> list.sortedBy { it.name }
            SortOrder.RANDOM    -> list.shuffled()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val settings = appRepository.settingsFlow
        .stateIn(
            viewModelScope, SharingStarted.Eagerly, UserPreferences()
        )

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _selectedItems = MutableStateFlow<Set<ImageItem>>(emptySet())
    val selectedItems = _selectedItems.asStateFlow()
    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode = _isSelectionMode.asStateFlow()

    private val _uiEvent = Channel<String>()
    val uiEvent = _uiEvent.receiveAsFlow()

    init  {
        viewModelScope.launch {
            appRepository.settingsFlow.collect {
                it.directoryUri?.let { uri ->
                    _isLoading.value = true
                    _imageItems.value = appRepository.findImagesFromDirectory(uri, it.isRecursive)
                    _isLoading.value = false
                }
                it.sortOrder.let { order -> _sortOrder.value = order }
            }
        }
    }

    fun toggleRecursive() {
        val enable = !(settings.value.isRecursive)
        viewModelScope.launch {
            appRepository.setRecursive(enable)
        }
    }

    fun updateSortOrder(newOrder: SortOrder) {
        _sortOrder.value = newOrder
        viewModelScope.launch {
            appRepository.setSortOrder(newOrder)
        }
    }

    fun toggleSelection(item: ImageItem) {
        val currentSelection = _selectedItems.value.toMutableSet()

        if (currentSelection.contains(item)) {
            currentSelection.remove(item)
        } else {
            currentSelection.add(item)
        }
        _selectedItems.value = currentSelection
    }

    fun startSelectionMode() {
        _isSelectionMode.value = true
    }

    fun finishSelectionMode() {
        _isSelectionMode.value = false
    }

    fun clearSelection() {
        _selectedItems.value = emptySet()
    }

    private suspend fun reloadImages() {
        _isLoading.value = true
        settings.value.directoryUri?.let {
            _imageItems.value = appRepository.findImagesFromDirectory(
                it, settings.value.isRecursive
            )
        }
        _isLoading.value = false
    }

    private suspend fun deleteImages(context: Context, targets: Set<ImageItem>): Int {
        return withContext(Dispatchers.IO) {
            var successCount = 0

            targets.forEach { item ->
                try {
                    if (DocumentsContract.deleteDocument(context.contentResolver, item.uri)) {
                        successCount++
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            successCount
        }
    }

    private suspend fun copyImages(context: Context, destTreeUri: Uri, targets: Set<ImageItem>): Int {
        return withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val destDir = DocumentFile.fromTreeUri(context, destTreeUri) ?: return@withContext 0
            var successCount = 0

            targets.forEach { item ->
                try {
                    val sourceFile =
                        DocumentFile.fromSingleUri(context, item.uri) ?: return@forEach
                    val fileName = sourceFile.name ?: return@forEach
                    val mimeType = sourceFile.type ?: return@forEach
                    val newFile = destDir.createFile(mimeType, fileName)

                    if (newFile != null) {
                        resolver.openInputStream(item.uri)?.use { input ->
                            resolver.openOutputStream(newFile.uri)?.use { output ->
                                input.copyTo(output)
                            }
                        }
                        successCount++
                    }
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }

            successCount
        }
    }

    fun deleteSelectedImages(context: Context) {
        viewModelScope.launch {
            try {
                _isLoading.value = true

                val count = deleteImages(context, _selectedItems.value)
                clearSelection()
                reloadImages()

                _uiEvent.send(context.getString(R.string.snackbar_deleted, count))
            } catch (e: Exception) {
                _uiEvent.send(context.getString(R.string.snackbar_error, e.message))
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun copySelectedImages(context: Context, destTreeUri: Uri) {
        viewModelScope.launch {
            try {
                _isLoading.value = true

                val count = copyImages(context, destTreeUri, _selectedItems.value)
                clearSelection()
                // TODO コピー先が現在開いているフォルダと同じ場合のみ、再ロードする？

                _uiEvent.send(context.getString(R.string.snackbar_copied, count))
            } catch (e: kotlin.Exception) {
                _uiEvent.send(context.getString(R.string.snackbar_error, e.message))
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun moveSelectedImages(context: Context, destTreeUri: Uri) {
        viewModelScope.launch {
            try {
                _isLoading.value = true

                val count_copied  = copyImages(context, destTreeUri, _selectedItems.value)
                val count_deleted = deleteImages(context, _selectedItems.value)
                clearSelection()
                reloadImages()

                if (count_copied == count_deleted) {
                    _uiEvent.send(context.getString(R.string.snackbar_moved, count_copied))
                } else {
                    throw IOException("$count_copied files copied, but $count_deleted files deleted")
                }
            } catch (e: kotlin.Exception) {
                _uiEvent.send(context.getString(R.string.snackbar_error, e.message))
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onDirectorySelected(uri: Uri) {
        viewModelScope.launch {
            appRepository.setDirectory(uri)
            reloadImages()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as DumbGalleryApplication)
                val repository = application.appRepository

                ImageBrowserViewModel(repository)
            }
        }
    }
}