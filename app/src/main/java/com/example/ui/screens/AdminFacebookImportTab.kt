package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Car
import com.example.data.DeduplicationUtil
import com.example.data.FolderPhotoLoader
import com.example.data.ImageCompressionUtil
import com.example.data.ImportedCarDraft
import com.example.data.StoreSettings
import com.example.data.ZawaliRepository
import com.example.data.formatMileageKm
import com.example.data.formatPriceCentimes
import com.example.data.formatPriceDzd
import com.example.ui.components.CarPhotoImage
import com.example.ui.components.ExternalActions
import com.example.ui.components.GenericStatusChip
import com.example.ui.theme.StatusAvailableColor
import com.example.ui.theme.StatusReservedColor
import com.example.ui.theme.StatusSoldColor
import kotlinx.coroutines.launch

private enum class ImportMode(val labelAr: String) {
    FACEBOOK_URL("رابط منشور Facebook"),
    CSV_EXCEL("ملف CSV / Excel"),
    META_GRAPH("Meta Graph API"),
    MANUAL("إدخال يدوي")
}

@Composable
fun AdminFacebookImportTab(
    existingCars: List<Car>,
    drafts: List<ImportedCarDraft>,
    isImporting: Boolean,
    isBusy: Boolean,
    importNotice: String?,
    settings: StoreSettings,
    onDismissNotice: () -> Unit,
    onImportMetaGraph: (pageId: String, token: String) -> Unit,
    onParseFacebookPost: (rawText: String, url: String?, date: String?, photos: List<String>) -> Boolean,
    onImportSpreadsheet: (Uri) -> Unit,
    onAttachPhotosToDraft: (draftId: String, photos: List<String>) -> Unit,
    onPreviewAndEditDraft: (ImportedCarDraft) -> Unit,
    onRemoveDraft: (String) -> Unit,
    onClearDrafts: () -> Unit,
    onSaveAllAsHidden: () -> Unit,
    onOpenManualEditor: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedMode by remember { mutableStateOf(ImportMode.FACEBOOK_URL) }

    // URL + Post Text state
    var postUrl by remember { mutableStateOf("") }
    var postDate by remember { mutableStateOf("") }
    var postText by remember { mutableStateOf("") }
    val urlDraftPhotos = remember { mutableStateListOf<String>() }
    var isLoadingPhotos by remember { mutableStateOf(false) }

    // Meta Graph API state (strictly in-memory; never persisted or hardcoded)
    var graphPageId by remember { mutableStateOf("Zawaliauto") }
    var graphAccessToken by remember { mutableStateOf("") }

    // Pending draft ID for folder photo attachment
    var folderTargetDraftId by remember { mutableStateOf<String?>(null) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = ZawaliRepository.MAX_PHOTOS)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            isLoadingPhotos = true
            val remaining = (ZawaliRepository.MAX_PHOTOS - urlDraftPhotos.size).coerceAtLeast(0)
            uris.take(remaining).forEach { uri ->
                val encoded = ImageCompressionUtil.compressUriToDataUri(context, uri)
                if (encoded != null) urlDraftPhotos.add(encoded)
            }
            isLoadingPhotos = false
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri == null) {
            folderTargetDraftId = null
            return@rememberLauncherForActivityResult
        }
        val targetDraft = folderTargetDraftId
        folderTargetDraftId = null
        scope.launch {
            isLoadingPhotos = true
            val loaded = FolderPhotoLoader.loadCompressedPhotosFromFolder(context, treeUri)
            isLoadingPhotos = false
            if (loaded.isEmpty()) {
                onShowMessage("لم يتم العثور على صور صالحة داخل المجلد المختار")
            } else if (targetDraft != null) {
                onAttachPhotosToDraft(targetDraft, loaded)
            } else {
                val remaining = (ZawaliRepository.MAX_PHOTOS - urlDraftPhotos.size).coerceAtLeast(0)
                urlDraftPhotos.addAll(loaded.take(remaining))
                onShowMessage("تم تحميل ${loaded.take(remaining).size} صور من المجلد")
            }
        }
    }

    val spreadsheetPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportSpreadsheet(uri)
        }
    }

    val duplicateDraftIds = remember(drafts, existingCars) {
        drafts.filter { draft -> DeduplicationUtil.isDuplicate(draft.toCar(), existingCars) }
            .map { it.draftId }
            .toSet()
    }
    val newDraftsCount = drafts.size - duplicateDraftIds.size

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Banner
            item(key = "import_header") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "استيراد السيارات من Facebook",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "انقل إعلانات صفحة ZAWALI AUTO إلى المتجر مع منع التكرار وتأكيد التوفر قبل النشر.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    ExternalActions.openUrl(
                                        context,
                                        settings.facebookUrl.ifBlank { StoreSettings.DEFAULT_FACEBOOK_URL },
                                        onShowMessage
                                    )
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("صفحة Facebook")
                            }
                        }

                        // Mode selector chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImportMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = selectedMode == mode,
                                    onClick = { selectedMode = mode },
                                    label = { Text(mode.labelAr) },
                                    modifier = Modifier.testTag("import_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Honest status/error notice card
            if (!importNotice.isNullOrBlank()) {
                item(key = "import_notice") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = importNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissNotice) {
                                Text("إغلاق")
                            }
                        }
                    }
                }
            }

            // Mode-specific Import Panel
            item(key = "import_panel_${selectedMode.name}") {
                when (selectedMode) {
                    ImportMode.FACEBOOK_URL -> {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "استيراد إعلان عبر رابط ونص منشور Facebook",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "انسخ رابط المنشور ونصه من صفحة ZAWALI AUTO، وسيقوم النظام تلقائياً باستخراج الماركة، الموديل، السنة، السعر، الكيلومترات، الوقود، ناقل الحركة ورقم الهاتف المنشور.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedTextField(
                                    value = postUrl,
                                    onValueChange = { postUrl = it },
                                    label = { Text("رابط منشور Facebook الأصلي") },
                                    placeholder = { Text("https://www.facebook.com/Zawaliauto/posts/...") },
                                    leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("fb_import_url_input")
                                )

                                OutlinedTextField(
                                    value = postDate,
                                    onValueChange = { postDate = it },
                                    label = { Text("تاريخ المنشور (اختياري)") },
                                    placeholder = { Text("مثال: 2025-02-15") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = postText,
                                    onValueChange = { postText = it },
                                    label = { Text("نص منشور Facebook (الوصف والمواصفات)") },
                                    placeholder = { Text("الصق نص الإعلان كما نُشر على Facebook...") },
                                    minLines = 3,
                                    maxLines = 7,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("fb_import_text_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            multiPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = urlDraftPhotos.size < ZawaliRepository.MAX_PHOTOS && !isLoadingPhotos,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("اختيار صور (${urlDraftPhotos.size})")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            folderTargetDraftId = null
                                            folderPicker.launch(null)
                                        },
                                        enabled = urlDraftPhotos.size < ZawaliRepository.MAX_PHOTOS && !isLoadingPhotos,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("fb_import_folder_button")
                                    ) {
                                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("رفع مجلد صور")
                                    }
                                }

                                if (isLoadingPhotos) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text("جاري ضغط وتجهيز الصور...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }

                                if (urlDraftPhotos.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(urlDraftPhotos) { photo ->
                                            CarPhotoImage(
                                                photoRef = photo,
                                                contentDescription = "صورة مستوردة",
                                                modifier = Modifier
                                                    .size(width = 96.dp, height = 68.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        val ok = onParseFacebookPost(
                                            postText,
                                            postUrl.ifBlank { null },
                                            postDate.ifBlank { null },
                                            urlDraftPhotos.toList()
                                        )
                                        if (ok) {
                                            postUrl = ""
                                            postDate = ""
                                            postText = ""
                                            urlDraftPhotos.clear()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("fb_parse_stage_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("استخراج البيانات وإضافة للمعاينة", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    ImportMode.CSV_EXCEL -> {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "استيراد دفعة سيارات من ملف CSV أو Excel (.xlsx)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "ارفع ملف جدول يحتوي على إعلانات صفحة ZAWALI AUTO. يدعم النظام العناوين بالعربية أو الإنجليزية أو الفرنسية:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "الأعمدة المدعومة:\nالماركة (brand) • الموديل (model) • السنة (year) • السعر (price) • الكيلومترات (mileage) • الوقود (fuel) • ناقل الحركة (transmission) • الوصف (description) • الهاتف (phone) • رابط المنشور (facebook_url) • التاريخ (date) • الصور (photos)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Button(
                                    onClick = {
                                        spreadsheetPicker.launch(
                                            arrayOf(
                                                "text/csv",
                                                "text/comma-separated-values",
                                                "text/tab-separated-values",
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                "application/octet-stream",
                                                "*/*"
                                            )
                                        )
                                    },
                                    enabled = !isImporting,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("fb_pick_spreadsheet_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    if (isImporting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("اختيار ملف CSV أو Excel (.xlsx)", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }

                    ImportMode.META_GRAPH -> {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "الربط الرسمي عبر Meta Graph API",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "يستخدم هذا القسم واجهة Meta Graph API الرسمية فقط بعد تفويض مالك الصفحة برمز وصول صالح (Page Access Token بصلاحية pages_read_engagement). لا يتم تجاوز تسجيل الدخول ولا عرض بيانات وهمية عند تعذر الوصول.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = graphPageId,
                                    onValueChange = { graphPageId = it },
                                    label = { Text("معرّف صفحة Facebook") },
                                    placeholder = { Text("Zawaliauto") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = graphAccessToken,
                                    onValueChange = { graphAccessToken = it },
                                    label = { Text("رمز وصول الصفحة (Page Access Token)") },
                                    placeholder = { Text("أدخل الرمز المصرح به من Meta Developers") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("fb_graph_token_input")
                                )
                                Button(
                                    onClick = { onImportMetaGraph(graphPageId, graphAccessToken) },
                                    enabled = !isImporting,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("fb_graph_fetch_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    if (isImporting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("جلب منشورات الصفحة عبر Meta Graph API", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }

                    ImportMode.MANUAL -> {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "إدخال بيانات سيارة من Facebook يدوياً",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "أدخل كافة مواصفات السيارة يدوياً مع رابط منشور Facebook الأصلي، رقم الهاتف إن وُجد، وترتيب الصور الرئيسية والإضافية.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onOpenManualEditor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("فتح نموذج الإدخال الكامل", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // Preview & Deduplication Staging Queue Header
            if (drafts.isNotEmpty()) {
                item(key = "staging_header") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "قائمة المعاينة قبل النشر (${drafts.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "جديدة: $newDraftsCount • مكررة: ${duplicateDraftIds.size} — لا يُنشر أي إعلان للزوار قبل تأكيد التوفر.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = onClearDrafts) {
                                    Icon(
                                        Icons.Filled.DeleteSweep,
                                        contentDescription = "مسح قائمة المعاينة",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            Button(
                                onClick = onSaveAllAsHidden,
                                enabled = newDraftsCount > 0 && !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("fb_save_all_drafts_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ جميع الجديدة ($newDraftsCount) كمسودات بانتظار تأكيد التوفر")
                            }
                        }
                    }
                }

                items(drafts, key = { it.draftId }) { draft ->
                    val isDup = draft.draftId in duplicateDraftIds
                    ImportDraftPreviewCard(
                        draft = draft,
                        isDuplicate = isDup,
                        onAttachFolder = {
                            folderTargetDraftId = draft.draftId
                            folderPicker.launch(null)
                        },
                        onEditAndPublish = { onPreviewAndEditDraft(draft) },
                        onOpenPostUrl = { url -> ExternalActions.openUrl(context, url, onShowMessage) },
                        onRemove = { onRemoveDraft(draft.draftId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportDraftPreviewCard(
    draft: ImportedCarDraft,
    isDuplicate: Boolean,
    onAttachFolder: () -> Unit,
    onEditAndPublish: () -> Unit,
    onOpenPostUrl: (String) -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDuplicate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarPhotoImage(
                    photoRef = draft.photos.firstOrNull(),
                    contentDescription = draft.fullTitle,
                    modifier = Modifier
                        .size(width = 92.dp, height = 72.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GenericStatusChip(
                            label = draft.importSource.labelAr,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (isDuplicate) {
                            GenericStatusChip(
                                label = "مكرر — موجود مسبقاً",
                                color = StatusSoldColor
                            )
                        } else {
                            GenericStatusChip(
                                label = "جديد • ${draft.photos.size} صور",
                                color = StatusReservedColor
                            )
                        }
                    }
                    Text(
                        text = "${draft.fullTitle} (${draft.year})",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val centimes = formatPriceCentimes(draft.priceDzd)
                    Text(
                        text = "${formatPriceDzd(draft.priceDzd)}${if (centimes.isNotEmpty()) " ($centimes)" else ""} • ${formatMileageKm(draft.mileageKm)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${draft.fuelType.labelAr} • ${draft.transmission.labelAr}" +
                            (draft.publishedPhone?.let { " • هاتف: $it" } ?: "") +
                            (draft.facebookPostDate?.let { " • $it" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (draft.description.isNotBlank()) {
                Text(
                    text = draft.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!draft.facebookPostUrl.isNullOrBlank()) {
                TextButton(
                    onClick = { onOpenPostUrl(draft.facebookPostUrl) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = draft.facebookPostUrl,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            if (isDuplicate) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "تم اكتشاف تطابق مع إعلان موجود مسبقاً لمنع التكرار.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onEditAndPublish,
                    enabled = !isDuplicate,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusAvailableColor,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("معاينة وتعديل", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onAttachFolder,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("مجلد صور", maxLines = 1)
                }

                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "إزالة المسودة",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
