package jp.deadend.noname.dumbgallery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import coil3.compose.AsyncImage
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import net.engawapg.lib.zoomable.rememberZoomState
import net.engawapg.lib.zoomable.zoomable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageDetailScreen(
    viewModel: ImageBrowserViewModel,
    initialIndex: Int,
    onBack: () -> Unit
) {
    var currentBrightness by remember { mutableFloatStateOf(0f) }
    var showBrightnessDialog by remember { mutableStateOf(false) }

    val images by viewModel.imageItems.collectAsState()
    if (images.isEmpty()) return

    val rotationMap = remember { mutableStateMapOf<Int, Float>() }
    val brightnessMap = remember { mutableStateMapOf<Int, Float>() }
    var isUiVisible by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current // バイブレーション用
    val virtualPageCount = images.size * 1000
    val initialPage = remember(images.size, initialIndex) {
        val centerIndex = virtualPageCount / 2
        val startOfCycle = centerIndex - (centerIndex % images.size)
        startOfCycle + initialIndex
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { virtualPageCount },
    )

    val messageFirstPage = stringResource(R.string.message_first_page)
    val messageLastPage = stringResource(R.string.message_last_page)
    var infoMessage by remember { mutableStateOf("") }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage % images.size }
            .distinctUntilChanged()
            .collect { currentIndex ->
                if (pagerState.lastScrolledForward) {
                    val previousPage = pagerState.currentPage - 1
                    val previousActualIndex = previousPage % images.size

                    if (previousActualIndex == images.size - 1 && currentIndex == 0) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        infoMessage = messageFirstPage
                        delay(1500)
                        infoMessage = ""
                    }
                } else {
                    val nextPage = pagerState.currentPage + 1
                    val nextActualIndex = nextPage % images.size
                    if (nextActualIndex == 0 && currentIndex == images.size - 1) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        infoMessage = messageLastPage
                        delay(1500)
                        infoMessage = ""
                    }

                }
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { isUiVisible = !isUiVisible }
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 4.dp,
            beyondViewportPageCount = 2,
        ) { page ->
            val imageFile = images[page % images.size]

            val currentRotation = rotationMap[page] ?: 0f
            val animatedRotation by animateFloatAsState(
                targetValue = currentRotation,
                label = "rotation"
            )

            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (isVideo(imageFile)) {
                    VideoPlayer(
                        uri = imageFile.uri,
                        isPagerSelected = (pagerState.currentPage == page),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = animatedRotation
                            }
                            .clickable { isUiVisible = !isUiVisible }
                    )
                } else {
                    val containerWidth = maxWidth.value
                    val containerHeight = maxHeight.value

                    var imageSize by remember { mutableStateOf(Size.Zero) }

                    val targetScale =
                        remember(currentRotation, imageSize, containerWidth, containerHeight) {
                            if (imageSize == Size.Zero) return@remember 1f

                            val normalizedRotation = (currentRotation % 360f + 360f) % 360f
                            val isPortraitMode =
                                normalizedRotation == 90f || normalizedRotation == 270f

                            val scaleX = containerWidth / imageSize.width
                            val scaleY = containerHeight / imageSize.height
                            val baseScale = min(scaleX, scaleY)

                            if (!isPortraitMode) {
                                1f // 0度、180度はそのまま (Coilにお任せ)
                            } else {
                                val rotatedScaleX = containerWidth / imageSize.height
                                val rotatedScaleY = containerHeight / imageSize.width
                                val rotatedBaseScale = min(rotatedScaleX, rotatedScaleY)

                                rotatedBaseScale / baseScale
                            }
                        }

                    val animatedScale by animateFloatAsState(
                        targetValue = targetScale,
                        label = "scale"
                    )

//                    val brightness = brightnessMap[page] ?: 0f
                    val brightness = currentBrightness
                    val colorMatrix = floatArrayOf(
                        1f, 0f, 0f, 0f, brightness,
                        0f, 1f, 0f, 0f, brightness,
                        0f, 0f, 1f, 0f, brightness,
                        0f, 0f, 0f, 1f, 0f
                    )
                    val zoomState = rememberZoomState()
                    AsyncImage(
                        model = imageFile.uri,
                        contentDescription = imageFile.name,
                        onSuccess = { state ->
                            imageSize = state.painter.intrinsicSize
                            zoomState.setContentSize(state.painter.intrinsicSize)
                        },
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.colorMatrix(ColorMatrix(colorMatrix)),
                        modifier = Modifier
                            .fillMaxSize()
                            .zoomable(
                                zoomState = zoomState,
                                onTap = { isUiVisible = !isUiVisible },
                                enableOneFingerZoom = false
                            )
                            .graphicsLayer {
                                rotationZ = animatedRotation
                                scaleX = animatedScale
                                scaleY = animatedScale
                            },
                    )

                    val isVisible = page == pagerState.settledPage
                    LaunchedEffect(isVisible) {
                        if (!isVisible) {
                            zoomState.reset()
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isUiVisible,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            CenterAlignedTopAppBar(
                title = { }, // タイトルなし（あるいは "1/10" などをここに置くのもアリ）
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back_24px),
                            contentDescription = stringResource(R.string.appbar_back),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val currentPage = pagerState.currentPage
                            val currentDegree = rotationMap[currentPage] ?: 0f
                            rotationMap[currentPage] = currentDegree - 90f
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.rotate_90_degrees_ccw_24px),
                            contentDescription = stringResource(R.string.appbar_rotate),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    IconButton(
                        onClick = { showBrightnessDialog = true }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.brightness_24px),
                            contentDescription = stringResource(R.string.appbar_brightness),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black.copy(alpha = 0.5f) // 半透明の黒
                )
            )
        }

        AnimatedVisibility(
            visible = isUiVisible,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${(pagerState.currentPage % images.size) + 1} / ${images.size}",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 60.dp)
        ) {
            AnimatedVisibility(
                visible = (infoMessage.isNotEmpty()),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    color = Color.DarkGray.copy(alpha = 0.8f),
                    shape = CircleShape,
                ) {
                    Text(
                        text = infoMessage,
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    if (showBrightnessDialog) {
        SliderDialog(
            valueRange = -255f..255f,
            defaultValue = 0f,
            currentValue = currentBrightness,
            onDismiss = { showBrightnessDialog = false },
            onConfirm = { newValue ->
                currentBrightness = newValue
                showBrightnessDialog = false
            }
        )
    }

}