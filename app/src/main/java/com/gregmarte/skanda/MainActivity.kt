package com.gregmarte.skanda

import android.os.Bundle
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
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.text.font.FontWeight
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.ui.platform.LocalLocale

private enum class AppView {
    HOME,
    LIST
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val assetManager = assets
        val folders = listOf("level1", "lunar", "solar", "level0")
        val solarEnergyNumber = Math.floorMod(
            LocalDate.now().toEpochDay() - LocalDate.of(2026, 8, 27).toEpochDay(),
            20L
        ).toInt() + 1
        val lunarEnergyNumber = Math.floorMod(
            LocalDate.now().toEpochDay() - LocalDate.of(2026, 8, 27).toEpochDay(),
            13L
        ).toInt() + 1
        val solarEnergyMap = mapOf(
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
        val lunarEnergyMap = mapOf(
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
        val solarEnergy = solarEnergyMap.getValue(solarEnergyNumber)
        val lunarEnergy = lunarEnergyMap.getValue(lunarEnergyNumber)
        val solarWords = solarEnergy.split(" ", limit = 2)
        val combinedEnergy = "${solarWords.first()} $lunarEnergy ${solarWords.last()}"
        setContent {
            var currentView by remember { mutableStateOf(AppView.HOME) }
            var homeDate by remember { mutableStateOf(LocalDate.now()) }
            var selectedFolder by remember { mutableStateOf(folders.first()) }
            var images by remember { mutableStateOf(listOf<String>()) }
            var selectedImage by remember { mutableStateOf<String?>(null) }
            var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
            var homeImage by remember { mutableStateOf<String?>(null) }
            var homeBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
            var homeSolarImage by remember { mutableStateOf<String?>(null) }
            var homeSolarBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
            var homeLunarImage by remember { mutableStateOf<String?>(null) }
            var homeLunarBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
            var showFullScreenImage by remember { mutableStateOf(false) }
            var fullScreenImage by remember { mutableStateOf<String?>(null) }
            var fullScreenBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
            var loadedImage by remember { mutableStateOf<String?>(null) }
            var openImageWhenLoaded by remember { mutableStateOf(false) }
            var isInitialFolderLoad by remember { mutableStateOf(true) }

            val homeSolarEnergyNumber = Math.floorMod(
                homeDate.toEpochDay() - LocalDate.of(2026, 8, 27).toEpochDay(),
                20L
            ).toInt() + 1
            val homeLunarEnergyNumber = Math.floorMod(
                homeDate.toEpochDay() - LocalDate.of(2026, 8, 27).toEpochDay(),
                13L
            ).toInt() + 1
            val homeSolarEnergy = solarEnergyMap.getValue(homeSolarEnergyNumber)
            val homeLunarEnergy = lunarEnergyMap.getValue(homeLunarEnergyNumber)
            val homeSolarWords = homeSolarEnergy.split(" ", limit = 2)
            val homeCombinedEnergy =
                "${homeSolarWords.first()} $homeLunarEnergy ${homeSolarWords.last()}"

            LaunchedEffect(selectedFolder) {
                images = assetManager.list(selectedFolder)?.toList() ?: emptyList()
                selectedImage = if (isInitialFolderLoad && selectedFolder == "level1") {
                    val imagePrefix = "%02d-".format(solarEnergyNumber)
                    images.firstOrNull { image -> image.startsWith(imagePrefix) }
                } else {
                    null
                }
                if (isInitialFolderLoad && selectedFolder == "level1") {
                    homeImage = selectedImage
                }
                bitmap = null
                loadedImage = null
                isInitialFolderLoad = false
            }

            LaunchedEffect(homeDate) {
                homeBitmap = null
                homeSolarBitmap = null
                homeLunarBitmap = null
                val imagePrefix = "%02d-".format(homeSolarEnergyNumber)
                val levelImages = assetManager.list("level1")?.toList() ?: emptyList()
                val levelImage = levelImages.firstOrNull { it.startsWith(imagePrefix) }
                homeImage = levelImage
                homeBitmap = levelImage?.let {
                    val input = assetManager.open("level1/$it")
                    val loadedBitmap = BitmapFactory.decodeStream(input)
                    input.close()
                    loadedBitmap
                }
                val solarImages = assetManager.list("solar")?.toList() ?: emptyList()
                val solarImage = solarImages.firstOrNull { it.startsWith(imagePrefix) }
                homeSolarImage = solarImage
                homeSolarBitmap = solarImage?.let {
                    val input = assetManager.open("solar/$it")
                    val loadedBitmap = BitmapFactory.decodeStream(input)
                    input.close()
                    loadedBitmap
                }
                val lunarPrefix = "%02d-".format(homeLunarEnergyNumber)
                val lunarImages = assetManager.list("lunar")?.toList() ?: emptyList()
                val lunarImage = lunarImages.firstOrNull { it.startsWith(lunarPrefix) }
                homeLunarImage = lunarImage
                homeLunarBitmap = lunarImage?.let {
                    val input = assetManager.open("lunar/$it")
                    val loadedBitmap = BitmapFactory.decodeStream(input)
                    input.close()
                    loadedBitmap
                }
            }

            LaunchedEffect(selectedFolder, selectedImage) {
                selectedImage?.let { image ->
                    bitmap = null
                    loadedImage = null
                    val input = assetManager.open("$selectedFolder/$image")
                    val loadedBitmap = BitmapFactory.decodeStream(input)
                    input.close()
                    bitmap = loadedBitmap
                    loadedImage = image
                }
            }

            LaunchedEffect(openImageWhenLoaded, loadedImage) {
                if (openImageWhenLoaded && selectedImage == loadedImage && bitmap != null) {
                    fullScreenImage = selectedImage
                    fullScreenBitmap = bitmap
                    showFullScreenImage = true
                    openImageWhenLoaded = false
                }
            }

            Scaffold(
                bottomBar = {
                    Column {
                        if (currentView == AppView.HOME) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = if (homeDate == LocalDate.now()) "tomorrow" else "today",
                                    modifier = Modifier
                                        .clickable {
                                            homeDate = if (homeDate == LocalDate.now()) {
                                                LocalDate.now().plusDays(1)
                                            } else {
                                                LocalDate.now()
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        }
                        NavigationBar {
                            NavigationBarItem(
                                selected = currentView == AppView.HOME,
                                onClick = { currentView = AppView.HOME },
                                icon = { Text("H") },
                                label = { Text("Home") }
                            )
                            NavigationBarItem(
                                selected = currentView == AppView.LIST,
                                onClick = { currentView = AppView.LIST },
                                icon = { Text("L") },
                                label = { Text("List") }
                            )
                        }
                    }
                }
            ) { contentPadding ->
                when (currentView) {
                    AppView.HOME -> HomeView(
                        date = homeDate,
                        combinedEnergy = homeCombinedEnergy,
                        bitmap = homeBitmap,
                        selectedImage = homeImage,
                        onImageClick = {
                            fullScreenImage = homeImage
                            fullScreenBitmap = homeBitmap
                            showFullScreenImage = true
                        },
                        solarBitmap = homeSolarBitmap,
                        solarImage = homeSolarImage,
                        onSolarImageClick = {
                            fullScreenImage = homeSolarImage
                            fullScreenBitmap = homeSolarBitmap
                            showFullScreenImage = true
                        },
                        lunarBitmap = homeLunarBitmap,
                        lunarImage = homeLunarImage,
                        onLunarImageClick = {
                            fullScreenImage = homeLunarImage
                            fullScreenBitmap = homeLunarBitmap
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

            // Full-screen image display (conditionally shown)
            if (showFullScreenImage) {
                // State for zoom and pan for the full-screen image
                var scale by remember { mutableFloatStateOf(1f) }
                var offset by remember { mutableStateOf(Offset.Zero) }
                var fullScreenRotation by remember { mutableFloatStateOf(90f) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black) // Black background for full screen
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, rotation ->
                                scale = (scale * zoom).coerceIn(0.5f, 5f)
                                offset += pan * scale
                                fullScreenRotation += rotation
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    // Double-tap detected: close the image
                                    scale = 1f
                                    offset = Offset.Zero
                                    showFullScreenImage = false
                                }
                            )
                        },
                    contentAlignment = Alignment.Center // Center the image within the Box
                ) {
                    Image(
                        bitmap = fullScreenBitmap!!.asImageBitmap(),
                        contentDescription = fullScreenImage,
                        modifier = Modifier
                            .fillMaxSize() // Make image fill the full screen box
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                                rotationZ = fullScreenRotation // Apply rotation here
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeView(
    date: LocalDate,
    combinedEnergy: String,
    bitmap: android.graphics.Bitmap?,
    selectedImage: String?,
    onImageClick: () -> Unit,
    solarBitmap: android.graphics.Bitmap?,
    solarImage: String?,
    onSolarImageClick: () -> Unit,
    lunarBitmap: android.graphics.Bitmap?,
    lunarImage: String?,
    onLunarImageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(64.dp))
        Text(
            text = date.format(
                DateTimeFormatter.ofPattern("EEEE")
                    .withLocale(LocalLocale.current.platformLocale)
            )
        )
        Text(
            text = date.format(
                DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
                    .withLocale(LocalLocale.current.platformLocale)
            )
        )
        Spacer(Modifier.height(16.dp))
        Text(combinedEnergy, fontWeight = FontWeight.Bold)
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = selectedImage,
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .clickable(onClick = onImageClick),
                contentScale = ContentScale.Fit
            )
        }
        solarBitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = solarImage,
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .clickable(onClick = onSolarImageClick),
                contentScale = ContentScale.Fit
            )
        }
        lunarBitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = lunarImage,
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .clickable(onClick = onLunarImageClick),
                contentScale = ContentScale.Fit
            )
        }
    }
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
            Button(onClick = { expanded = true }) {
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
                Text(
                    image,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .background(
                            if (image == selectedImage) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                Color.Transparent
                            }
                        )
                        .clickable { onImageSelected(image) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}