package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Unpublished
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BookItem
import com.example.data.model.CategoryItem
import com.example.data.model.HomeBannerSlide
import com.example.data.model.PdfSourceType
import com.example.data.model.SubcategoryItem
import com.example.data.service.PdfValidationResult
import com.example.ui.screens.student.bannerPresetDrawable
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import java.util.UUID

@Composable
fun AdminCatalogScreen(
    books: List<BookItem>,
    categories: List<CategoryItem>,
    subcategories: List<SubcategoryItem>,
    banners: List<HomeBannerSlide>,
    selectedSection: Int = 0,
    onSectionChange: (Int) -> Unit = {},
    onValidatePdfUri: (Uri, (PdfValidationResult) -> Unit) -> Unit,
    onFormatBytes: (Long) -> String,
    onSaveBook: (BookItem, Boolean) -> Unit,
    onTogglePublish: (BookItem) -> Unit,
    onDeleteBook: (BookItem) -> Unit,
    onSaveBanner: (HomeBannerSlide) -> Unit,
    onToggleBannerActive: (HomeBannerSlide) -> Unit,
    onDeleteBanner: (HomeBannerSlide) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var editingBook by remember { mutableStateOf<BookItem?>(null) }
    var isNewBook by remember { mutableStateOf(false) }
    var bookToDelete by remember { mutableStateOf<BookItem?>(null) }

    var editingBanner by remember { mutableStateOf<HomeBannerSlide?>(null) }
    var isNewBanner by remember { mutableStateOf(false) }
    var bannerToDelete by remember { mutableStateOf<HomeBannerSlide?>(null) }

    val filtered = remember(books, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) books else books.filter {
            it.title.lowercase().contains(q) || it.author.lowercase().contains(q) || it.categoryName.lowercase().contains(q)
        }
    }
    val sortedBanners = remember(banners) { banners.sortedBy { it.displayOrder } }

    Scaffold(
        floatingActionButton = {
            if (selectedSection == 0) {
                FloatingActionButton(
                    onClick = {
                        val defaultCat = categories.firstOrNull()
                        editingBook = BookItem(
                            id = "book_${UUID.randomUUID().toString().take(8)}",
                            title = "",
                            author = "",
                            description = "",
                            categoryId = defaultCat?.id ?: "cat_other",
                            categoryName = defaultCat?.name ?: "Other",
                            publisher = "StudyShelf Press",
                            publicationYear = 2026,
                            totalPages = 8,
                            fileSizeLabel = "1.0 MB",
                            pdfSourceType = PdfSourceType.ASSET.name,
                            pdfPathOrUri = "books/ds_algorithms.pdf",
                            published = false,
                            copyrightConfirmed = false
                        )
                        isNewBook = true
                    },
                    modifier = Modifier.testTag("admin_add_book_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add E-Book")
                }
            } else {
                FloatingActionButton(
                    onClick = {
                        val nextOrder = (banners.maxOfOrNull { it.displayOrder } ?: 0) + 1
                        editingBanner = HomeBannerSlide(
                            id = "banner_${UUID.randomUUID().toString().take(8)}",
                            imagePresetKey = "hero_library",
                            displayOrder = nextOrder,
                            active = true
                        )
                        isNewBanner = true
                    },
                    modifier = Modifier.testTag("admin_add_banner_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Slider Image")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Catalog & Home Slider", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedSection == 0,
                        onClick = { onSectionChange(0) },
                        label = { Text("Books (${books.size})") },
                        modifier = Modifier.testTag("admin_catalog_tab_books")
                    )
                    FilterChip(
                        selected = selectedSection == 1,
                        onClick = { onSectionChange(1) },
                        leadingIcon = {
                            Icon(Icons.Filled.Collections, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Home Slider (${banners.size})") },
                        modifier = Modifier.testTag("admin_catalog_tab_slider")
                    )
                }
                if (selectedSection == 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Filter books by title, author, category...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (selectedSection == 0) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { book ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(book.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${book.author} · ${book.categoryName} · ${if (book.freeDownload) "Free" else "₹${book.downloadPriceInr}"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = if (book.published) EmeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (book.published) "PUBLISHED" else "DRAFT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (book.published) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { editingBook = book; isNewBook = false },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    OutlinedButton(
                                        onClick = { onTogglePublish(book) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (book.published) Icons.Filled.Unpublished else Icons.Filled.Publish,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (book.published) "Unpublish" else "Publish")
                                    }
                                    IconButton(onClick = { bookToDelete = book }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete book", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "Active slides rotate automatically every 5 seconds on the student Home screen with pure imagery (no text overlays).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(sortedBanners, key = { it.id }) { slide ->
                        val linkedTitle = books.firstOrNull { it.id == slide.linkedBookId }?.title
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (!slide.imageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = slide.imageUrl,
                                        contentDescription = "Home slider image preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(124.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = bannerPresetDrawable(slide.imagePresetKey)),
                                        contentDescription = "Home slider image preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(124.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Slide #${slide.displayOrder} · ${if (slide.active) "Active" else "Hidden"}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = if (linkedTitle != null) "Opens: $linkedTitle" else "Display only (no book link)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = slide.active,
                                        onCheckedChange = { onToggleBannerActive(slide) }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { editingBanner = slide; isNewBanner = false },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    IconButton(onClick = { bannerToDelete = slide }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete slide", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(64.dp)) }
                }
            }
        }
    }

    editingBook?.let { initial ->
        BookEditorDialog(
            initial = initial,
            isNew = isNewBook,
            categories = categories,
            subcategories = subcategories,
            onValidatePdfUri = onValidatePdfUri,
            onFormatBytes = onFormatBytes,
            onDismiss = { editingBook = null },
            onSave = { updated ->
                onSaveBook(updated, isNewBook)
                editingBook = null
            }
        )
    }

    bookToDelete?.let { book ->
        AlertDialog(
            onDismissRequest = { bookToDelete = null },
            title = { Text("Delete E-Book?") },
            text = { Text("Permanently remove '${book.title}' from the cloud catalog? This action is logged.") },
            confirmButton = {
                Button(onClick = { onDeleteBook(book); bookToDelete = null }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { bookToDelete = null }) { Text("Cancel") }
            }
        )
    }

    editingBanner?.let { slide ->
        HomeBannerEditorDialog(
            initial = slide,
            isNew = isNewBanner,
            books = books,
            onDismiss = { editingBanner = null },
            onSave = { updated ->
                onSaveBanner(updated)
                editingBanner = null
            }
        )
    }

    bannerToDelete?.let { slide ->
        AlertDialog(
            onDismissRequest = { bannerToDelete = null },
            title = { Text("Delete Slider Image?") },
            text = { Text("Remove Slide #${slide.displayOrder} from the Home Image Slider?") },
            confirmButton = {
                Button(onClick = { onDeleteBanner(slide); bannerToDelete = null }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { bannerToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeBannerEditorDialog(
    initial: HomeBannerSlide,
    isNew: Boolean,
    books: List<BookItem>,
    onDismiss: () -> Unit,
    onSave: (HomeBannerSlide) -> Unit
) {
    var presetKey by remember { mutableStateOf(initial.imagePresetKey) }
    var imageUrl by remember { mutableStateOf(initial.imageUrl.orEmpty()) }
    var orderStr by remember { mutableStateOf(initial.displayOrder.toString()) }
    var linkedBookId by remember { mutableStateOf(initial.linkedBookId) }
    var active by remember { mutableStateOf(initial.active) }
    var bookMenuExpanded by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUrl = uri.toString()
        }
    }

    val presetOptions = listOf(
        "hero_library" to "Library",
        "cover_cs" to "Coding",
        "cover_science" to "Science",
        "empty_library" to "Desk"
    )
    val selectedBookTitle = books.firstOrNull { it.id == linkedBookId }?.title ?: "None (Image only)"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Add Home Slider Image" else "Edit Home Slider Image") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "Slider image preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Image(
                        painter = painterResource(id = bannerPresetDrawable(presetKey)),
                        contentDescription = "Slider image preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pick Image")
                    }
                    if (imageUrl.isNotBlank()) {
                        TextButton(onClick = { imageUrl = "" }) { Text("Use Preset") }
                    }
                }

                Text("Preset Artwork", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presetOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = presetKey == key && imageUrl.isBlank(),
                            onClick = { presetKey = key; imageUrl = "" },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("Image URL (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = orderStr,
                    onValueChange = { orderStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Display Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = bookMenuExpanded,
                    onExpandedChange = { bookMenuExpanded = !bookMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedBookTitle,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Linked Book on Tap (Optional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = bookMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = bookMenuExpanded,
                        onDismissRequest = { bookMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (Image only)") },
                            onClick = { linkedBookId = null; bookMenuExpanded = false }
                        )
                        books.forEach { b ->
                            DropdownMenuItem(
                                text = { Text(b.title) },
                                onClick = { linkedBookId = b.id; bookMenuExpanded = false }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active on Home Slider")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        imagePresetKey = presetKey,
                        imageUrl = imageUrl.trim().ifBlank { null },
                        linkedBookId = linkedBookId?.takeIf { it.isNotBlank() },
                        displayOrder = orderStr.toIntOrNull() ?: 1,
                        active = active
                    )
                )
            }) {
                Text("Save Slide")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookEditorDialog(
    initial: BookItem,
    isNew: Boolean,
    categories: List<CategoryItem>,
    subcategories: List<SubcategoryItem>,
    onValidatePdfUri: (Uri, (PdfValidationResult) -> Unit) -> Unit,
    onFormatBytes: (Long) -> String,
    onDismiss: () -> Unit,
    onSave: (BookItem) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var author by remember { mutableStateOf(initial.author) }
    var description by remember { mutableStateOf(initial.description) }
    var selectedCategory by remember {
        mutableStateOf(categories.firstOrNull { it.id == initial.categoryId } ?: categories.firstOrNull())
    }
    var selectedSubcategory by remember { mutableStateOf(initial.subcategoryName) }
    var publisher by remember { mutableStateOf(initial.publisher) }
    var yearStr by remember { mutableStateOf(initial.publicationYear.toString()) }
    var language by remember { mutableStateOf(initial.language) }
    var pages by remember { mutableIntStateOf(initial.totalPages) }
    var sizeLabel by remember { mutableStateOf(initial.fileSizeLabel) }
    var isbn by remember { mutableStateOf(initial.isbn) }
    var priceStr by remember { mutableStateOf(initial.downloadPriceInr.toString()) }
    var isFree by remember { mutableStateOf(initial.freeDownload) }
    var onlineReading by remember { mutableStateOf(initial.onlineReadingEnabled) }
    var isPublished by remember { mutableStateOf(initial.published) }
    var isFeatured by remember { mutableStateOf(initial.featured) }
    var copyrightConfirmed by remember { mutableStateOf(initial.copyrightConfirmed) }
    var coverUri by remember { mutableStateOf(initial.coverUri) }
    var pdfSourceType by remember { mutableStateOf(initial.pdfSourceType) }
    var pdfPath by remember { mutableStateOf(initial.pdfPathOrUri) }
    var validationMsg by remember { mutableStateOf<String?>(null) }
    var catMenuExpanded by remember { mutableStateOf(false) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            coverUri = uri.toString()
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onValidatePdfUri(uri) { result ->
                if (result.isValid) {
                    pdfSourceType = PdfSourceType.LOCAL_URI.name
                    pdfPath = uri.toString()
                    pages = result.pageCount
                    sizeLabel = onFormatBytes(result.sizeBytes)
                    validationMsg = "Verified PDF: ${result.pageCount} pages · $sizeLabel"
                } else {
                    validationMsg = result.errorMessage ?: "Invalid PDF."
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Add New E-Book" else "Edit E-Book") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Book Title *") }, singleLine = true)
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author *") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2)

                ExposedDropdownMenuBox(
                    expanded = catMenuExpanded,
                    onExpandedChange = { catMenuExpanded = !catMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory?.name ?: "Select Category",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = catMenuExpanded,
                        onDismissRequest = { catMenuExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCategory = cat
                                    selectedSubcategory = subcategories.firstOrNull { it.categoryId == cat.id }?.name.orEmpty()
                                    catMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (coverUri == null) "Pick Cover" else "Cover Set")
                    }
                    OutlinedButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pick PDF")
                    }
                }
                validationMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Price (₹)") },
                        enabled = !isFree,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = language,
                        onValueChange = { language = it },
                        label = { Text("Language") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = publisher,
                        onValueChange = { publisher = it },
                        label = { Text("Publisher") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = yearStr,
                        onValueChange = { yearStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Year") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = isbn, onValueChange = { isbn = it }, label = { Text("ISBN (Optional)") }, singleLine = true)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Free Download (₹0)")
                    Switch(checked = isFree, onCheckedChange = { isFree = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Online Reading Enabled")
                    Switch(checked = onlineReading, onCheckedChange = { onlineReading = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Featured on Home")
                    Switch(checked = isFeatured, onCheckedChange = { isFeatured = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Publish Immediately")
                    Switch(checked = isPublished, onCheckedChange = { isPublished = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = copyrightConfirmed, onCheckedChange = { copyrightConfirmed = it })
                    Text("I confirm legal distribution rights for this E-Book", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        title = title,
                        author = author,
                        description = description,
                        categoryId = selectedCategory?.id ?: initial.categoryId,
                        categoryName = selectedCategory?.name ?: initial.categoryName,
                        subcategoryName = selectedSubcategory,
                        publisher = publisher,
                        publicationYear = yearStr.toIntOrNull() ?: 2026,
                        language = language,
                        totalPages = pages,
                        fileSizeLabel = sizeLabel,
                        isbn = isbn,
                        coverUri = coverUri,
                        pdfSourceType = pdfSourceType,
                        pdfPathOrUri = pdfPath,
                        downloadPriceInr = if (isFree) 0 else (priceStr.toIntOrNull() ?: 29),
                        freeDownload = isFree,
                        onlineReadingEnabled = onlineReading,
                        featured = isFeatured,
                        published = isPublished,
                        copyrightConfirmed = copyrightConfirmed
                    )
                )
            }) { Text("Save Book") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminCategoriesScreen(
    categories: List<CategoryItem>,
    subcategories: List<SubcategoryItem>,
    onSaveCategory: (CategoryItem) -> Unit,
    onDeleteCategory: (CategoryItem) -> Unit,
    onSaveSubcategory: (SubcategoryItem) -> Unit,
    onDeleteSubcategory: (SubcategoryItem) -> Unit
) {
    var editingCategory by remember { mutableStateOf<CategoryItem?>(null) }
    var addingSubForCategory by remember { mutableStateOf<CategoryItem?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editingCategory = CategoryItem(
                    id = "cat_${UUID.randomUUID().toString().take(6)}",
                    name = "",
                    iconKey = "menu_book",
                    displayOrder = categories.size + 1
                )
            }) {
                Icon(Icons.Filled.Add, contentDescription = "Add Category")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Category Management", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Manage dynamic library subjects, display order, and subcategories",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(categories, key = { it.id }) { cat ->
                val subs = subcategories.filter { it.categoryId == cat.id }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${cat.displayOrder}. ${cat.name}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${subs.size} subcategories · ${if (cat.enabled) "Active" else "Disabled"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = cat.enabled,
                                onCheckedChange = { onSaveCategory(cat.copy(enabled = it)) }
                            )
                        }
                        if (subs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            subs.forEach { sub ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("• ${sub.name}", style = MaterialTheme.typography.bodySmall)
                                    IconButton(onClick = { onDeleteSubcategory(sub) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Remove subcategory", modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { editingCategory = cat }) { Text("Edit") }
                            TextButton(onClick = { addingSubForCategory = cat }) { Text("+ Subcategory") }
                            TextButton(onClick = { onDeleteCategory(cat) }) {
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    editingCategory?.let { cat ->
        var name by remember { mutableStateOf(cat.name) }
        var orderStr by remember { mutableStateOf(cat.displayOrder.toString()) }
        var iconKey by remember { mutableStateOf(cat.iconKey) }
        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text("Category Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") })
                    OutlinedTextField(
                        value = orderStr,
                        onValueChange = { orderStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Display Order") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(value = iconKey, onValueChange = { iconKey = it }, label = { Text("Icon Key (code, science, calculate, quiz)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveCategory(cat.copy(name = name, displayOrder = orderStr.toIntOrNull() ?: 1, iconKey = iconKey))
                    editingCategory = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingCategory = null }) { Text("Cancel") }
            }
        )
    }

    addingSubForCategory?.let { parent ->
        var subName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addingSubForCategory = null },
            title = { Text("Add Subcategory to ${parent.name}") },
            text = {
                OutlinedTextField(value = subName, onValueChange = { subName = it }, label = { Text("Subcategory Name") })
            },
            confirmButton = {
                Button(onClick = {
                    onSaveSubcategory(
                        SubcategoryItem(
                            id = "sub_${UUID.randomUUID().toString().take(6)}",
                            categoryId = parent.id,
                            name = subName
                        )
                    )
                    addingSubForCategory = null
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { addingSubForCategory = null }) { Text("Cancel") }
            }
        )
    }
}
