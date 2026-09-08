package com.gregmarte.skanda

import android.os.Bundle
import android.content.res.AssetManager
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.ui.platform.LocalLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

private enum class AppView {
    HOME,
    LIST
}

private const val LEVEL_ONE_FOLDER = "level1"
private const val LUNAR_FOLDER = "lunar"
private const val SOLAR_FOLDER = "solar"
private const val LEVEL_ZERO_FOLDER = "level0"
private const val HOME_IMAGE_WIDTH_FRACTION = 0.7f
private val HOME_IMAGE_VERTICAL_PADDING = 8.dp
private val LIST_ROW_MIN_HEIGHT = 48.dp
private val LIST_ROW_HORIZONTAL_PADDING = 16.dp
private val LIST_ROW_VERTICAL_PADDING = 12.dp

private val energyStartDate = LocalDate.of(2026, 8, 27)

private val solarEnergyNames = mapOf(
    1 to "Red Dragon",
    2 to "White Wind",
    3 to "Blue Night",
    4 to "Yellow Seed",
    5 to "Red Serpent",
    6 to "White World Bridger",
    7 to "Blue Hand",
    8 to "Yellow Star",
    9 to "Red Moon",
    10 to "White Dog",
    11 to "Blue Monkey",
    12 to "Yellow Human",
    13 to "Red Skywalker",
    14 to "White Wizard",
    15 to "Blue Eagle",
    16 to "Yellow Warrior",
    17 to "Red Earth",
    18 to "White Mirror",
    19 to "Blue Storm",
    20 to "Yellow Sun"
)

private val lunarEnergyNames = mapOf(
    1 to "Magnetic",
    2 to "Lunar",
    3 to "Electric",
    4 to "Self-existing",
    5 to "Overtone",
    6 to "Rhythmic",
    7 to "Resonant",
    8 to "Galactic",
    9 to "Solar",
    10 to "Planetary",
    11 to "Spectral",
    12 to "Crystal",
    13 to "Cosmic"
)

private data class EnergyReading(
    val solarNumber: Int,
    val lunarNumber: Int,
    val combinedName: String
)

private data class AssetImage(
    val name: String,
    val bitmap: Bitmap
)

private data class AssetSpec(
    val folder: String,
    val number: Int
)

private fun energyNumber(date: LocalDate, cycleLength: Int): Int =
    Math.floorMod(date.toEpochDay() - energyStartDate.toEpochDay(), cycleLength.toLong()).toInt() + 1

private fun energyFor(date: LocalDate): EnergyReading {
    val solarNumber = energyNumber(date, 20)
    val lunarNumber = energyNumber(date, 13)
    val solarWords = solarEnergyNames.getValue(solarNumber).split(" ", limit = 2)
    val combinedName = "${solarWords.first()} ${lunarEnergyNames.getValue(lunarNumber)} ${solarWords.last()}"
    return EnergyReading(solarNumber, lunarNumber, combinedName)
}

private suspend fun listAssetNames(
    assetManager: AssetManager,
    folder: String
): List<String> = withContext(Dispatchers.IO) {
    assetManager.list(folder)?.toList().orEmpty()
}

private fun isToday(date: LocalDate, today: LocalDate): Boolean = date == today

private fun toggleHomeDate(date: LocalDate, today: LocalDate): LocalDate =
    if (isToday(date, today)) today.plusDays(1) else today

private suspend fun loadNumberedAsset(
    assetManager: AssetManager,
    folder: String,
    number: Int
): AssetImage? = withContext(Dispatchers.IO) {
    val prefix = "%02d-".format(number)
    val name = listAssetNames(assetManager, folder)
        .firstOrNull { it.startsWith(prefix) }
        ?: return@withContext null
    val bitmap = assetManager.open("$folder/$name").use { BitmapFactory.decodeStream(it) }
        ?: return@withContext null
    AssetImage(name, bitmap)
}

private suspend fun loadAssets(
    assetManager: AssetManager,
    specs: List<AssetSpec>
): List<AssetImage> = coroutineScope {
    specs
        .map { spec ->
            async { loadNumberedAsset(assetManager, spec.folder, spec.number) }
        }
        .awaitAll()
        .filterNotNull()
}

private suspend fun loadAssetBitmap(
    assetManager: AssetManager,
    folder: String,
    name: String
): Bitmap? = withContext(Dispatchers.IO) {
    assetManager.open("$folder/$name").use { BitmapFactory.decodeStream(it) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val assetManager = assets
        val folders = listOf(LEVEL_ONE_FOLDER, LUNAR_FOLDER, SOLAR_FOLDER, LEVEL_ZERO_FOLDER)
        val today = LocalDate.now()
        val todayEnergy = energyFor(today)
        setContent {
            var currentView by remember { mutableStateOf(AppView.HOME) }
            var homeDate by remember { mutableStateOf(today) }
            var selectedFolder by remember { mutableStateOf(folders.first()) }
            var images by remember { mutableStateOf(listOf<String>()) }
            var selectedImage by remember { mutableStateOf<String?>(null) }
            var selectedBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
            var homeImages by remember { mutableStateOf(emptyList<AssetImage>()) }
            var showFullScreenImage by remember { mutableStateOf(false) }
            var fullScreenImage by remember { mutableStateOf<String?>(null) }
            var fullScreenBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
            var loadedImage by remember { mutableStateOf<String?>(null) }
            var openImageWhenLoaded by remember { mutableStateOf(false) }
            var isInitialFolderLoad by remember { mutableStateOf(true) }

            val homeEnergy = remember(homeDate) { energyFor(homeDate) }

            LaunchedEffect(selectedFolder) {
                images = listAssetNames(assetManager, selectedFolder)
                selectedImage = if (isInitialFolderLoad && selectedFolder == LEVEL_ONE_FOLDER) {
                    images.firstOrNull { image ->
                        image.startsWith("%02d-".format(todayEnergy.solarNumber))
                    }
                } else {
                    null
                }
                selectedBitmap = null
                loadedImage = null
                isInitialFolderLoad = false
            }

            LaunchedEffect(homeDate) {
                homeImages = emptyList()
                val homeAssetSpecs = listOf(
                    AssetSpec(LEVEL_ONE_FOLDER, homeEnergy.solarNumber),
                    AssetSpec(SOLAR_FOLDER, homeEnergy.solarNumber),
                    AssetSpec(LUNAR_FOLDER, homeEnergy.lunarNumber)
                )
                homeImages = loadAssets(assetManager, homeAssetSpecs)
            }

            LaunchedEffect(selectedFolder, selectedImage) {
                selectedImage?.let { image ->
                    if (image !in listAssetNames(assetManager, selectedFolder)) {
                        return@LaunchedEffect
                    }
                    selectedBitmap = null
                    loadedImage = null
                    selectedBitmap = loadAssetBitmap(assetManager, selectedFolder, image)
                    loadedImage = image
                }
            }

            LaunchedEffect(openImageWhenLoaded, loadedImage) {
                if (openImageWhenLoaded && selectedImage == loadedImage && selectedBitmap != null) {
                    fullScreenImage = selectedImage
                    fullScreenBitmap = selectedBitmap
                    showFullScreenImage = true
                    openImageWhenLoaded = false
                }
            }

            Scaffold(
                bottomBar = {
                    AppBottomBar(
                        currentView = currentView,
                        homeDate = homeDate,
                        today = today,
                        onViewSelected = { currentView = it },
                        onDateToggle = { homeDate = toggleHomeDate(homeDate, today) }
                    )
                }
            ) { contentPadding ->
                when (currentView) {
                    AppView.HOME -> HomeView(
                        date = homeDate,
                        combinedEnergy = homeEnergy.combinedName,
                        images = homeImages,
                        onImageClick = { image ->
                            fullScreenImage = image.name
                            fullScreenBitmap = image.bitmap
                            showFullScreenImage = true
                        },
                        modifier = Modifier.padding(contentPadding)
                    )
                    AppView.LIST -> ListView(
                        folders = folders,
                        selectedFolder = selectedFolder,
                        onFolderSelected = { selectedFolder = it },
                        images = images,
                        selectedImage = selectedImage,
                        onImageSelected = {
                            selectedImage = it
                            openImageWhenLoaded = true
                        },
                        modifier = Modifier.padding(contentPadding)
                    )
                }
            }

            if (showFullScreenImage) {
                fullScreenBitmap?.let { image ->
                    FullScreenImageView(
                        image = image,
                        contentDescription = fullScreenImage,
                        onClose = { showFullScreenImage = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppBottomBar(
    currentView: AppView,
    homeDate: LocalDate,
    today: LocalDate,
    onViewSelected: (AppView) -> Unit,
    onDateToggle: () -> Unit
) {
    Column {
        if (currentView == AppView.HOME) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = if (isToday(homeDate, today)) "tomorrow" else "today",
                    modifier = Modifier
                        .testTag("home-date-toggle")
                        .clickable(onClick = onDateToggle)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
        NavigationBar {
            NavigationBarItem(
                selected = currentView == AppView.HOME,
                onClick = { onViewSelected(AppView.HOME) },
                modifier = Modifier.testTag("home-tab"),
                icon = { Text("H") },
                label = { Text("Home") }
            )
            NavigationBarItem(
                selected = currentView == AppView.LIST,
                onClick = { onViewSelected(AppView.LIST) },
                modifier = Modifier.testTag("list-tab"),
                icon = { Text("L") },
                label = { Text("List") }
            )
        }
    }
}

@Composable
private fun FullScreenImageView(
    image: Bitmap,
    contentDescription: String?,
    onClose: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var rotation by remember { mutableFloatStateOf(90f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fullscreen-image")
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, gestureRotation ->
                    scale = (scale * zoom).coerceIn(0.5f, 5f)
                    offset += pan * scale
                    rotation += gestureRotation
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onClose() })
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                    rotationZ = rotation
                }
        )
    }
}

@Composable
private fun HomeView(
    date: LocalDate,
    combinedEnergy: String,
    images: List<AssetImage>,
    onImageClick: (AssetImage) -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalLocale.current.platformLocale
    val weekdayFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEEE").withLocale(locale)
    }
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(64.dp))
        Text(text = date.format(weekdayFormatter))
        Text(text = date.format(dateFormatter))
        Spacer(Modifier.height(16.dp))
        Text(combinedEnergy, fontWeight = FontWeight.Bold)
        images.forEach { image ->
            HomeBitmap(image = image, onClick = { onImageClick(image) })
        }
    }
}

@Composable
private fun ColumnScope.HomeBitmap(
    image: AssetImage,
    onClick: () -> Unit
) {
    Image(
        bitmap = image.bitmap.asImageBitmap(),
        contentDescription = image.name,
        modifier = Modifier
                    .testTag("home-image-${image.name}")
            .fillMaxWidth(HOME_IMAGE_WIDTH_FRACTION)
            .weight(1f)
            .padding(vertical = HOME_IMAGE_VERTICAL_PADDING)
            .clickable(onClick = onClick),
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun ListView(
    folders: List<String>,
    selectedFolder: String,
    onFolderSelected: (String) -> Unit,
    images: List<String>,
    selectedImage: String?,
    onImageSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Spacer(Modifier.height(32.dp))
        Text(
            text = "List",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(16.dp))
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            Button(
                onClick = { expanded = true },
                modifier = Modifier.testTag("folder-selector")
            ) {
                Text(selectedFolder)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                folders.forEach { folder ->
                    DropdownMenuItem(
                        text = { Text(folder) },
                        onClick = {
                            onFolderSelected(folder)
                            expanded = false
                        }
                    )
                }
            }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(images) { image ->
                ListImageRow(
                    image = image,
                    isSelected = image == selectedImage,
                    onClick = { onImageSelected(image) }
                )
            }
        }
    }
}

@Composable
private fun ListImageRow(
    image: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Text(
        text = image,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isSelected) Modifier.testTag("selected-list-image") else Modifier)
            .heightIn(min = LIST_ROW_MIN_HEIGHT)
            .background(
                if (isSelected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    Color.Transparent
                }
            )
            .clickable(onClick = onClick)
            .padding(
                horizontal = LIST_ROW_HORIZONTAL_PADDING,
                vertical = LIST_ROW_VERTICAL_PADDING
            )
    )
}