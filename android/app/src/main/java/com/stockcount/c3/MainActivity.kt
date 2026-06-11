package com.stockcount.c3

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SleeveCategory(val id: String, val label: String, val accent: Color)

val CATEGORIES = listOf(
    SleeveCategory("SS", "Short Sleeve", Color(0xFF1A73E8)),
    SleeveCategory("LS", "Long Sleeve", Color(0xFF7C3AED)),
)
val PRICES = listOf("RM25", "RM35", "RM45", "RM55")
val SIZES = listOf("XS", "S", "M", "L", "XL", "2XL", "3XL", "4XL", "5XL")

private const val PREFS_NAME = "c3_stock_count"

private fun key(cat: String, price: String, size: String) = "$cat-$price-$size"

private val LightColors = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E6FB),
    onPrimaryContainer = Color(0xFF0B3D7A),
    secondaryContainer = Color(0xFFE8EDF4),
    onSecondaryContainer = Color(0xFF3C4858),
    surface = Color(0xFFFFFFFF),
    background = Color(0xFFF4F6FA),
    error = Color(0xFFC81E1E),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF284B7E),
    onPrimaryContainer = Color(0xFFD8E6FB),
    surface = Color(0xFF1B2025),
    background = Color(0xFF111418),
    error = Color(0xFFF87171),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors) {
                StockCountApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockCountApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    val counts = remember {
        mutableStateMapOf<String, Int>().apply {
            // Migrate v1 data (no sleeve category) into Short Sleeve
            val editor = prefs.edit()
            var migrated = false
            PRICES.forEach { p ->
                SIZES.forEach { s ->
                    val oldKey = "$p-$s"
                    if (prefs.contains(oldKey)) {
                        editor.putInt(key("SS", p, s), prefs.getInt(oldKey, 0))
                        editor.remove(oldKey)
                        migrated = true
                    }
                }
            }
            if (migrated) editor.apply()
            CATEGORIES.forEach { c ->
                PRICES.forEach { p ->
                    SIZES.forEach { s ->
                        put(key(c.id, p, s), prefs.getInt(key(c.id, p, s), 0))
                    }
                }
            }
        }
    }

    fun setCount(cat: String, price: String, size: String, value: Int) {
        val v = value.coerceIn(0, 99999)
        counts[key(cat, price, size)] = v
        prefs.edit().putInt(key(cat, price, size), v).apply()
    }

    var selectedCatId by remember { mutableStateOf(CATEGORIES.first().id) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSummary by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    val selectedCat = CATEGORIES.first { it.id == selectedCatId }

    fun subtotal(cat: String, price: String) = SIZES.sumOf { counts[key(cat, price, it)] ?: 0 }
    fun catTotal(cat: String) = PRICES.sumOf { subtotal(cat, it) }
    val grandTotal = CATEGORIES.sumOf { catTotal(it.id) }

    fun buildSummary(): String = buildString {
        appendLine("C3 Stock Count")
        appendLine("Date: " + SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date()))
        CATEGORIES.forEach { c ->
            appendLine()
            appendLine("== ${c.label.uppercase()} ==")
            PRICES.forEach { p ->
                appendLine()
                appendLine(p)
                SIZES.forEach { s -> appendLine("$s : ${counts[key(c.id, p, s)] ?: 0} pcs") }
                appendLine("Subtotal : ${subtotal(c.id, p)} pcs")
            }
            appendLine()
            appendLine("${c.label} Total : ${catTotal(c.id)} pcs")
        }
        appendLine()
        append("GRAND TOTAL : $grandTotal pcs")
    }

    fun restoreSnapshot(snapshot: Map<String, Int>) {
        val editor = prefs.edit()
        snapshot.forEach { (k, v) ->
            counts[k] = v
            editor.putInt(k, v)
        }
        editor.apply()
    }

    fun resetCounts(catId: String?) {
        val snapshot = counts.toMap()
        val editor = prefs.edit()
        CATEGORIES.filter { catId == null || it.id == catId }.forEach { c ->
            PRICES.forEach { p ->
                SIZES.forEach { s ->
                    counts[key(c.id, p, s)] = 0
                    editor.putInt(key(c.id, p, s), 0)
                }
            }
        }
        editor.apply()
        val label = if (catId == null) "All counts" else CATEGORIES.first { it.id == catId }.label
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "$label reset",
                actionLabel = "UNDO"
            )
            if (result == SnackbarResult.ActionPerformed) restoreSnapshot(snapshot)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("C3 Stock Count", fontWeight = FontWeight.Bold)
                        Text(
                            "Count by sleeve, price & size · auto-saved",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "$grandTotal pcs",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.animateContentSize()
                        )
                        Text(
                            CATEGORIES.joinToString("  ·  ") {
                                "${it.label.split(" ").first()} ${catTotal(it.id)}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reset", color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { showSummary = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = selectedCat.accent)
                    ) {
                        Text("Summary", color = Color.White)
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {

            // Sleeve category switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CATEGORIES.forEach { cat ->
                    val selected = cat.id == selectedCatId
                    val bg by animateColorAsState(
                        if (selected) cat.accent else MaterialTheme.colorScheme.surface,
                        label = "catBg"
                    )
                    Surface(
                        onClick = { selectedCatId = cat.id },
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = if (selected) null else BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                cat.label,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) Color.White
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${catTotal(cat.id)} pcs",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = selectedCat.accent
            ) {
                PRICES.forEachIndexed { i, price ->
                    Tab(
                        selected = selectedTab == i,
                        onClick = { selectedTab = i },
                        text = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(price, fontWeight = FontWeight.Bold)
                                Text(
                                    "${subtotal(selectedCatId, price)} pcs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedTab == i) selectedCat.accent
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                    )
                }
            }

            val price = PRICES[selectedTab]
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(SIZES.size) { idx ->
                    val size = SIZES[idx]
                    SizeRow(
                        size = size,
                        accent = selectedCat.accent,
                        count = counts[key(selectedCatId, price, size)] ?: 0,
                        onChange = { delta ->
                            setCount(
                                selectedCatId, price, size,
                                (counts[key(selectedCatId, price, size)] ?: 0) + delta
                            )
                        },
                        onEdit = { editTarget = Triple(selectedCatId, price, size) }
                    )
                }
                item {
                    Text(
                        "Tip: long-press + or − to count by 5. Tap the number to type it in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    )
                }
            }
        }
    }

    // Direct-entry dialog
    editTarget?.let { (cat, price, size) ->
        val catLabel = CATEGORIES.first { it.id == cat }.label
        var text by remember(editTarget) {
            mutableStateOf((counts[key(cat, price, size)] ?: 0).toString())
        }
        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("$catLabel · $price · $size") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter(Char::isDigit).take(5) },
                    label = { Text("Quantity (pcs)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    setCount(cat, price, size, text.toIntOrNull() ?: 0)
                    editTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Reset dialog: current category or everything
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset counts?") },
            text = { Text("Choose what to reset. You can undo right after.") },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = {
                        showResetDialog = false
                        resetCounts(selectedCatId)
                    }) { Text("Reset ${selectedCat.label} only") }
                    TextButton(onClick = {
                        showResetDialog = false
                        resetCounts(null)
                    }) { Text("Reset EVERYTHING", color = MaterialTheme.colorScheme.error) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Summary bottom sheet
    if (showSummary) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val summary = buildSummary()
        ModalBottomSheet(
            onDismissRequest = { showSummary = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    "Stock Count Summary",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        summary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                }
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(summary))
                            scope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
                            showSummary = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share stock count"))
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        try {
                            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                            val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.getDefault())
                                .format(Date())
                            val file = File(dir, "C3-Stock-Count_$stamp.xlsx")
                            val dateText = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                                .format(Date())
                            XlsxExporter.export(file, dateText) { c, p, s ->
                                counts[key(c, p, s)] ?: 0
                            }
                            val uri = FileProvider.getUriForFile(
                                context, "com.stockcount.c3.fileprovider", file
                            )
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(intent, "Send Excel file")
                            )
                        } catch (e: Exception) {
                            scope.launch { snackbarHostState.showSnackbar("Excel export failed") }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.TableChart, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export to Excel (.xlsx)")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CounterButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    container: Color,
    content: Color,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .combinedClickable(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = content)
    }
}

@Composable
fun SizeRow(
    size: String,
    accent: Color,
    count: Int,
    onChange: (Int) -> Unit,
    onEdit: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(accent.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(size, fontWeight = FontWeight.ExtraBold, color = accent)
            }
            Spacer(Modifier.weight(1f))
            CounterButton(
                icon = Icons.Rounded.Remove,
                container = Color(0xFFC81E1E).copy(alpha = 0.12f),
                content = Color(0xFFD03A3A),
                contentDescription = "Decrease $size",
                onClick = { onChange(-1) },
                onLongClick = { onChange(-5) }
            )
            TextButton(onClick = onEdit, modifier = Modifier.width(84.dp)) {
                Text(
                    count.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().animateContentSize()
                )
            }
            CounterButton(
                icon = Icons.Rounded.Add,
                container = Color(0xFF057A55).copy(alpha = 0.12f),
                content = Color(0xFF0E9F6E),
                contentDescription = "Increase $size",
                onClick = { onChange(1) },
                onLongClick = { onChange(5) }
            )
        }
    }
}
