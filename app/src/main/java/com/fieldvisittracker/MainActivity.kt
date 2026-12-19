package com.fieldvisittracker

import android.os.Bundle
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fieldvisittracker.data.*
import com.fieldvisittracker.ui.theme.FieldVisitTrackerTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.window.Dialog
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); enableEdgeToEdge()
        setContent { FieldVisitTrackerTheme { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { VisitApp() } } }
    }
}

@HiltViewModel
class VisitViewModel @Inject constructor(private val repository: VisitRepository) : ViewModel() {
    val visits = repository.observeToday().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun add(shop: String, outcome: VisitOutcome, note: String, photoPath: String, done: () -> Unit) = viewModelScope.launch { repository.add(shop, outcome, note, photoPath); done() }
    fun retry(id: String) = viewModelScope.launch { repository.retry(id) }
}

@Composable
private fun VisitApp(vm: VisitViewModel = hiltViewModel()) {
    var adding by remember { mutableStateOf(false) }
    if (adding) AddVisitScreen(onBack = { adding = false }, onSave = { shop, outcome, note, photoPath -> vm.add(shop, outcome, note, photoPath) { adding = false } })
    else VisitsScreen(vm.visits.collectAsState().value, onAdd = { adding = true }, onRetry = vm::retry)
}

@Composable
private fun VisitsScreen(visits: List<Visit>, onAdd: () -> Unit, onRetry: (String) -> Unit) {
    Scaffold(floatingActionButton = { ExtendedFloatingActionButton(onClick = onAdd, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Add visit") }) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 22.dp)) {
            Spacer(Modifier.height(24.dp))
            Text("FIELD VISITS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text("Today", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("${visits.size} ${if (visits.size == 1) "visit" else "visits"} recorded", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 3.dp, bottom = 20.dp))
            if (visits.isEmpty()) EmptyState()
            else LazyColumn(contentPadding = PaddingValues(bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(visits, key = { it.id }) { VisitCard(it, onRetry) }
            }
        }
    }
}

@Composable private fun EmptyState() {
    Column(Modifier.fillMaxWidth().padding(top = 92.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(76.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp)) }
        Text("Your day starts here", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp))
        Text("Record your first shop visit. It will be saved\non this device, even when you’re offline.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable private fun VisitCard(visit: Visit, onRetry: (String) -> Unit) {
    val time = remember(visit.timestamp) { SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(visit.timestamp)) }
    var showPhoto by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(visit.shopName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(visit.outcome.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 3.dp))
                }
                StatusPill(visit.status)
            }
            if (visit.photoPath != null) {
                PhotoImage(visit.photoPath, 180, Modifier.padding(top = 12.dp).size(64.dp).clip(RoundedCornerShape(12.dp)).clickable { showPhoto = true }, ContentScale.Crop)
            }
            if (visit.note.isNotBlank()) Text(visit.note, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(time, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (visit.status == SyncStatus.FAILED) {
                    Spacer(Modifier.weight(1f)); TextButton(onClick = { onRetry(visit.id) }, contentPadding = PaddingValues(0.dp)) { Text("Retry sync") }
                }
            }
        }
    }
    if (showPhoto && visit.photoPath != null) {
        Dialog(onDismissRequest = { showPhoto = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { showPhoto = false }) { Text("Close") }
                    PhotoImage(visit.photoPath, 1400, Modifier.fillMaxWidth().heightIn(max = 560.dp).clip(RoundedCornerShape(14.dp)), ContentScale.Fit)
                }
            }
        }
    }
}

@Composable
private fun PhotoImage(path: String, maxDimension: Int, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Crop) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path, maxDimension) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (bounds.outWidth / sample > maxDimension * 2 || bounds.outHeight / sample > maxDimension * 2) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }.getOrNull()
        }
    }
    if (bitmap != null) Image(bitmap = bitmap!!, contentDescription = "Shop front photo", modifier = modifier, contentScale = scale)
    else Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) { Text("Photo unavailable", style = MaterialTheme.typography.labelSmall) }
}

@Composable private fun StatusPill(status: SyncStatus) {
    val (label, color, bg) = when(status) {
        SyncStatus.PENDING -> Triple("Pending", Color(0xFF8B5E00), Color(0xFFFFE8B2))
        SyncStatus.SYNCING -> Triple("Syncing", Color(0xFF245AA5), Color(0xFFDCEBFF))
        SyncStatus.SYNCED -> Triple("Synced", Color(0xFF24734A), Color(0xFFD9F3E4))
        SyncStatus.FAILED -> Triple("Failed", Color(0xFFB3261E), Color(0xFFFFDAD6))
    }
    Surface(color = bg, shape = RoundedCornerShape(30.dp)) { Text(label, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun AddVisitScreen(onBack: () -> Unit, onSave: (String, VisitOutcome, String, String) -> Unit) {
    var shop by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }
    var outcome by remember { mutableStateOf(VisitOutcome.SUCCESSFUL) }; var expanded by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val photoStore = remember(context) { VisitPhotoStore(context) }
    val scope = rememberCoroutineScope()
    var photoPath by remember { mutableStateOf<String?>(null) }
    var captureFile by remember { mutableStateOf<File?>(null) }
    var photoError by remember { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = captureFile
        if (success && file != null) scope.launch {
            val saved = withContext(Dispatchers.IO) { photoStore.persistCameraFile(file) }
            if (saved != null) { photoStore.delete(photoPath); photoPath = saved; photoError = null }
            else photoError = "The camera photo could not be saved. Please try again."
        } else {
            file?.delete()
            if (!success) photoError = "Camera capture was cancelled or unavailable."
        }
    }
    Scaffold(topBar = { TopAppBar(title = { Text("New visit", fontWeight = FontWeight.SemiBold) }, navigationIcon = { IconButton(onClick = { photoStore.delete(photoPath); captureFile?.delete(); onBack() }) { Icon(Icons.Default.ArrowBack, "Back") } }) },
        bottomBar = { Surface(shadowElevation = 8.dp) { Button(onClick = { attempted = true; if (VisitInputValidator.isValid(shop, photoPath)) onSave(shop, outcome, note, photoPath!!) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp).height(54.dp), shape = RoundedCornerShape(16.dp)) { Text("Save visit") } } }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 22.dp, vertical = 18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text("Capture the details while they’re fresh. Your visit is saved on this device first.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column {
                Text("SHOP NAME", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(shop, { shop = it }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), placeholder = { Text("e.g. Corner Market") }, singleLine = true, isError = attempted && shop.isBlank(), keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words), shape = RoundedCornerShape(14.dp))
                if (attempted && shop.isBlank()) Text("Shop name is required", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Column {
                Text("VISIT OUTCOME", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(16.dp)) { Text(outcome.label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface); Text("⌄", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    DropdownMenu(expanded, { expanded = false }) { VisitOutcome.entries.forEach { item -> DropdownMenuItem(text = { Text(item.label) }, onClick = { outcome = item; expanded = false }) } }
                }
            }
            Column {
                Text("NOTE", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(note, { note = it }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), placeholder = { Text("Add a detail (optional)") }, minLines = 3, maxLines = 5, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), shape = RoundedCornerShape(14.dp))
            }
            Column {
                Text("SHOP FRONT PHOTO · REQUIRED", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (photoPath != null) {
                    PhotoImage(photoPath!!, 700, Modifier.fillMaxWidth().height(190.dp).padding(top = 8.dp).clip(RoundedCornerShape(16.dp)), ContentScale.Crop)
                    Column {
                        OutlinedButton(onClick = { launchCamera(photoStore, { file, uri -> captureFile = file; cameraLauncher.launch(uri) }, { photoError = it }) }, modifier = Modifier.fillMaxWidth()) { Text("Retake photo") }
                        TextButton(onClick = { photoStore.delete(photoPath); photoPath = null }) { Text("Remove") }
                    }
                } else {
                    OutlinedButton(onClick = { launchCamera(photoStore, { file, uri -> captureFile = file; cameraLauncher.launch(uri) }, { photoError = it }) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Capture shop-front photo") }
                }
                if ((attempted && photoPath == null) || photoError != null) Text(photoError ?: "A shop front photo is required", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Text("Visits sync automatically when you’re back online.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun launchCamera(store: VisitPhotoStore, launch: (File, Uri) -> Unit, onError: (String) -> Unit) {
    var file: File? = null
    runCatching {
        file = store.createCameraFile()
        launch(file!!, store.cameraUri(file!!))
    }.onFailure { file?.delete(); onError("Camera is unavailable. Please try again.") }
}
