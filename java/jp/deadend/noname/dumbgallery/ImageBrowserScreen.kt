package jp.deadend.noname.dumbgallery

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SelectionModeTopBar(onFinish: () -> Unit) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            titleContentColor = MaterialTheme.colorScheme.onSecondary,
            navigationIconContentColor = MaterialTheme.colorScheme.onSecondary,
            actionIconContentColor = MaterialTheme.colorScheme.onSecondary
        ),
        title = { Text(stringResource(R.string.appbar_selection)) },
        actions = {
            IconButton(onClick = onFinish) {
                Icon(
                    painter = painterResource(R.drawable.check_24px),
                    contentDescription = stringResource(R.string.appbar_done),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NormalTopBar(
    title: String,
    isSelected: Boolean,
    isRecursive: Boolean,
    onOpenSortDialog: () -> Unit,
    onRefresh: () -> Unit,
    onToggleSubdir: () -> Unit,
    onSelectionModeStart: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        title = { Text(title) },
        actions = {
            IconButton(onClick = { onOpenSortDialog() }) {
                Icon(
                    painter = painterResource(R.drawable.sort_24px),
                    contentDescription = stringResource(R.string.appbar_sort),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            IconButton(onClick = { onRefresh() }) {
                Icon(
                    painter = painterResource(R.drawable.refresh_24px),
                    contentDescription = stringResource(R.string.appbar_refresh),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            IconToggleButton(
                checked = isRecursive,
                onCheckedChange = { onToggleSubdir() },
                colors = IconButtonDefaults.iconToggleButtonColors(
                    checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.folder_tree_24px),
                    contentDescription = stringResource(R.string.appbar_subdir),
                )
            }
            Box {
                IconButton(onClick = { showMenu = !showMenu }) {
                    Icon(
                        painter = painterResource(R.drawable.more_vert_24px),
                        contentDescription = stringResource(R.string.appbar_menu),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.appbar_selection)) },
                        onClick = {
                            onSelectionModeStart()
                            showMenu = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_delete)) },
                        onClick = {
                            onDelete()
                            showMenu = false
                        },
                        enabled = isSelected
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_copy)) },
                        onClick = {
                            onCopy()
                            showMenu = false
                        },
                        enabled = isSelected
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_move)) },
                        onClick = {
                            onMove()
                            showMenu = false
                        },
                        enabled = isSelected
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageItemPopup(
    imageItem: ImageItem,
    content: @Composable () -> Unit
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            TooltipAnchorPosition.Above
        ),
        tooltip = {
            PlainTooltip {
                Column {
                    Text(text = imageItem.name, fontWeight = FontWeight.Bold)
                    Text(text = SimpleDateFormat(
                            "yyyy/MM/dd HH:mm", Locale.getDefault()
                        ).format(imageItem.lastModified)
                    )
                    Text(text = bytesToStr(imageItem.size))
                    Text(text = getImageResolutionStr(
                        imageItem, LocalContext.current
                    ))
                }
            }
        },
        state = rememberTooltipState()
    ) {
        content()
    }
}

@Composable
fun SelectableImageGridItem(
    imageItem: ImageItem,
    isSelected: Boolean,
    isInSelectionMode: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .padding(4.dp)
            .aspectRatio(1f)
            .border(
                width = if (isSelected) 3.dp else 0.dp,
                color = if (isSelected) MaterialTheme.colorScheme.secondary else Color.Transparent
            )
            .combinedClickable(
                onClick = {
                    if (isInSelectionMode) {
                        onToggle()
                    } else {
                        onClick()
                    }
                }
            )
    ) {
        ImageItemPopup(imageItem) {
            AsyncImage(
                model = imageItem.uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
                    .alpha(if (isSelected) 0.7f else 1f)
            )

            if (isVideo(imageItem)) {
                Icon(
                    painter = painterResource(R.drawable.play_circle_48px),
                    contentDescription = "Video",
                    tint = Color.Black,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            if (isSelected) {
                Icon(
                    painter = painterResource(R.drawable.check_circle_24px),
                    contentDescription = "Selected",
                    tint = Color.Black,
                    modifier = Modifier.padding(4.dp)
                )
            }
        }
    }
}

@Composable
fun LoadingOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary
        )
    }
}

private fun getCurrentDirName(
    uri: Uri?,
    contentResolver: ContentResolver,
    default: String = ""
): String {
    if (uri == null) return default

    val dirUri = DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
    contentResolver.query(
        dirUri,
        arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
        null,
        null,
        null
    ).use { cursor ->
        if (cursor != null) {
            cursor.moveToFirst()
            val index =
                cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            return cursor.getString(index)
        }
    }

    return default
}

@Composable
fun ImageBrowserScreen(
    viewModel: ImageBrowserViewModel,
    onImageClick: (Int) -> Unit
) {
    val context = LocalContext.current

//    val isRecursive by viewModel.isRecursive.collectAsState()

    val imageItems by viewModel.imageItems.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val isLoading by viewModel.isLoading.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedItems by viewModel.selectedItems.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val currentSortOrder by viewModel.sortOrder.collectAsState()
    var showSortDialog by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.onDirectorySelected(it)
        }
    }

    val copyDestinationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { destUri ->
        destUri?.let {
            viewModel.copySelectedImages(context, it)
        }
    }

    val moveDestinationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { destUri ->
        destUri?.let {
            viewModel.moveSelectedImages(context, it)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        topBar = {
            Crossfade(targetState = isSelectionMode) { isSelection ->
                if (isSelection) {
                    SelectionModeTopBar { viewModel.finishSelectionMode() }
                } else {
                    NormalTopBar(
                        title = getCurrentDirName(
                            settings.directoryUri,
                            context.contentResolver,
                            stringResource(R.string.app_name)
                        ),
                        isSelected = selectedItems.isNotEmpty(),
                        isRecursive = settings.isRecursive,
                        onOpenSortDialog = { showSortDialog = true },
                        onRefresh = {
                            settings.directoryUri?.let {
                                viewModel.onDirectorySelected(it)
                            }
                        },
                        onToggleSubdir = { viewModel.toggleRecursive() },
                        onSelectionModeStart = { viewModel.startSelectionMode() },
                        onDelete = { showDeleteConfirmDialog = true },
                        onCopy = { copyDestinationLauncher.launch(null) },
                        onMove = { moveDestinationLauncher.launch(null) },
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                containerColor = MaterialTheme.colorScheme.primary,
                onClick = { folderPickerLauncher.launch(null) }
            ) {
                Icon(
                    painter = painterResource(R.drawable.folder_open_24px),
                    contentDescription = stringResource(R.string.fab_open_directory),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { innerPadding ->
        if (imageItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.text_no_image_found),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isLoading) {
                    LoadingOverlay()
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 128.dp),
                    contentPadding = PaddingValues(4.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    itemsIndexed(imageItems) { index, item ->
                        SelectableImageGridItem(
                            imageItem = item,
                            isSelected = selectedItems.contains(item),
                            isInSelectionMode = isSelectionMode,
                            onClick = { onImageClick(index) },
                            onToggle = { viewModel.toggleSelection(item) }
                        )
                    }
                }

                if (isLoading) {
                    LoadingOverlay()
                }
            }
        }

        if (showSortDialog) {
            SortDialog(
                currentOrder = currentSortOrder,
                onDismiss = { showSortDialog = false },
                onConfirm = { newOrder ->
                    viewModel.updateSortOrder(newOrder)
                    showSortDialog = false
                }
            )
        }

        if (showDeleteConfirmDialog) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = { Text(text = stringResource(R.string.dialog_title_delete)) },
                text = { Text(text = stringResource(R.string.message_delete_confirmation, selectedItems.size)) },
                confirmButton = {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            viewModel.deleteSelectedImages(context)
                            showDeleteConfirmDialog = false
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.menu_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(
                        onClick = { showDeleteConfirmDialog = false }
                    ) {
                        Text(text = stringResource(android.R.string.cancel))
                    }
                }
            )
        }
    }
}
