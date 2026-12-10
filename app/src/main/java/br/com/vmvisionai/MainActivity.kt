package br.com.vmvisionai

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

private val Navy = Color(0xFF08111F)
private val Panel = Color(0xFF142235)
private val Cyan = Color(0xFF55D6FF)
private val Soft = Color(0xFFCFD8E3)

data class PersonRecord(val id: String, val name: String, val consentAt: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, background = Navy, surface = Panel)) { VisionHome() } }
    }
}

@Composable
private fun VisionHome() {
    val context = LocalContext.current
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraGranted = it }
    var selectedTab by remember { mutableStateOf(0) }
    var people by remember { mutableStateOf(loadPeople(context)) }
    var detections by remember { mutableStateOf("Aguardando a câmera…") }
    var faceStatus by remember { mutableStateOf("Nenhum rosto analisado") }

    Surface(Modifier.fillMaxSize(), color = Navy) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("VM VISION AI", style = MaterialTheme.typography.headlineMedium, color = Cyan)
            Text("Visão inteligente • processamento no aparelho", color = Soft)
            Spacer(Modifier.height(14.dp))
            TabRow(selectedTabIndex = selectedTab, containerColor = Panel) {
                Tab(selectedTab == 0, { selectedTab = 0 }, text = { Text("Câmera") })
                Tab(selectedTab == 1, { selectedTab = 1 }, text = { Text("Pessoas") })
            }
            Spacer(Modifier.height(12.dp))
            if (selectedTab == 0) {
                if (cameraGranted) {
                    CameraPreview(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        onObjects = { detections = it },
                        onFaces = { faceStatus = it }
                    )
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("A câmera precisa de autorização", color = Color.White)
                            Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) { Text("Permitir câmera") }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                InfoCard("OBJETOS", detections)
                Spacer(Modifier.height(8.dp))
                InfoCard("ROSTOS", faceStatus)
                Text("A detecção facial apenas localiza rostos. Ela ainda não identifica automaticamente quem é a pessoa.", color = Soft, style = MaterialTheme.typography.bodySmall)
            } else {
                PersonRegistration(
                    people = people,
                    onSave = { name ->
                        val updated = people + PersonRecord(java.util.UUID.randomUUID().toString(), name, nowText())
                        savePeople(context, updated)
                        people = updated
                    },
                    onDelete = { id ->
                        val updated = people.filterNot { it.id == id }
                        savePeople(context, updated)
                        people = updated
                    }
                )
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, value: String) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(12.dp)) {
        Text(title, color = Cyan, style = MaterialTheme.typography.labelLarge)
        Text(value, color = Color.White)
    }
}

@Composable
private fun PersonRegistration(people: List<PersonRecord>, onSave: (String) -> Unit, onDelete: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Text("Cadastro autorizado", color = Cyan, style = MaterialTheme.typography.titleLarge)
        Text("Cadastre somente pessoas que saibam do uso e autorizem expressamente o registro. Os dados ficam armazenados localmente neste aparelho.", color = Soft)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = name, onValueChange = { name = it }, label = { Text("Nome da pessoa") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = consent, onCheckedChange = { consent = it })
            Text("A pessoa autorizou o cadastro e o uso da imagem/dados para esta função.", color = Soft)
        }
        Button(
            onClick = { onSave(name.trim()); name = ""; consent = false },
            enabled = name.trim().length >= 2 && consent,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Salvar pessoa autorizada") }
        Spacer(Modifier.height(14.dp))
        Text("Pessoas cadastradas: ${people.size}", color = Cyan, style = MaterialTheme.typography.titleMedium)
        if (people.isEmpty()) Text("Nenhuma pessoa cadastrada.", color = Soft)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(people, key = { it.id }) { person ->
                Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(person.name, color = Color.White)
                        Text("Autorização registrada: ${person.consentAt}", color = Soft, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onDelete(person.id) }) { Text("Excluir", color = Color(0xFFFF8A80)) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Importante: este cadastro registra nome e consentimento, mas não armazena biometria nem faz correspondência facial. O reconhecimento de identidade será uma etapa separada, com validação e controles de privacidade.", color = Soft, style = MaterialTheme.typography.bodySmall)
    }
}

private fun nowText(): String = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date())

private fun loadPeople(context: Context): List<PersonRecord> {
    val raw = context.getSharedPreferences("vm_vision_private", Context.MODE_PRIVATE).getString("people", "[]") ?: "[]"
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            PersonRecord(item.getString("id"), item.getString("name"), item.getString("consentAt"))
        }
    } catch (_: Exception) { emptyList() }
}

private fun savePeople(context: Context, people: List<PersonRecord>) {
    val array = JSONArray()
    people.forEach { person ->
        array.put(JSONObject().put("id", person.id).put("name", person.name).put("consentAt", person.consentAt))
    }
    context.getSharedPreferences("vm_vision_private", Context.MODE_PRIVATE).edit().putString("people", array.toString()).apply()
}

@Composable
private fun CameraPreview(
    modifier: Modifier = Modifier,
    onObjects: (String) -> Unit,
    onFaces: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val objectDetector = remember {
        ObjectDetection.getClient(
            ObjectDetectorOptions.Builder()
                .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
                .enableMultipleObjects()
                .enableClassification()
                .build()
        )
    }
    val faceDetector = remember {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .enableTracking()
                .build()
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            objectDetector.close()
            faceDetector.close()
            executor.shutdown()
        }
    }
    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            val previewView = PreviewView(viewContext).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
            val providerFuture = ProcessCameraProvider.getInstance(viewContext)
            providerFuture.addListener({
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { proxy -> analyzeFrame(proxy, objectDetector, faceDetector, onObjects, onFaces) }
                try {
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                } catch (e: Exception) {
                    onObjects("Não foi possível iniciar a câmera: ${e.localizedMessage}")
                }
            }, ContextCompat.getMainExecutor(viewContext))
            previewView
        }
    )
}

private fun analyzeFrame(
    proxy: ImageProxy,
    objectDetector: com.google.mlkit.vision.objects.ObjectDetector,
    faceDetector: com.google.mlkit.vision.face.FaceDetector,
    onObjects: (String) -> Unit,
    onFaces: (String) -> Unit
) {
    val mediaImage = proxy.image
    if (mediaImage == null) { proxy.close(); return }
    val image = InputImage.fromMediaImage(mediaImage, proxy.imageInfo.rotationDegrees)
    objectDetector.process(image)
        .addOnSuccessListener { objects ->
            val labels = objects.flatMap { it.labels }.map { "${it.text} (${(it.confidence * 100).toInt()}%)" }.distinct()
            onObjects(if (labels.isEmpty()) "Nenhum objeto classificado neste quadro." else labels.take(8).joinToString(" • "))
        }
        .addOnFailureListener { onObjects("Falha na análise de objetos.") }
        .addOnCompleteListener {
            faceDetector.process(image)
                .addOnSuccessListener { faces ->
                    onFaces(if (faces.isEmpty()) "Nenhum rosto detectado." else "${faces.size} rosto(s) detectado(s) — sem identificação nominal.")
                }
                .addOnFailureListener { onFaces("Falha na detecção facial.") }
                .addOnCompleteListener { proxy.close() }
        }
}
