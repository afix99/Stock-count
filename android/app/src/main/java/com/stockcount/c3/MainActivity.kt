package com.stockcount.c3

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val PRICES = listOf("RM25", "RM35", "RM45", "RM55")
val SIZES = listOf("XS", "S", "M", "L", "XL")

private const val PREFS_NAME = "c3_stock_count"

private fun key(price: String, size: String) = "$price-$size"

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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = LightColors) {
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
            PRICES.forEach { p ->
                SIZES.forEach { s -> put(key(p, s), prefs.getInt(key(p, s), 0)) }
            }
        }
    }

    fun setCount(price: String, size: String, value: Int) {
        val v = value.coerceAtLeast(0)
        counts[key(price, size)] = v
        prefs.edit().putInt(key(price, size), v).apply()
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showSummary by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    val grandTotal = counts.values.sum()
    fun subtotal(price: String) = SIZES.sumOf { counts[key(price, it)] ?: 0 }

    fun buildSummary(): String = buildString {
        appendLine("C3 Stock Count")
        appendLine("Date: " + SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date()))
        appendLine()
        PRICES.forEach { p ->
            appendLine(p)
            SIZES.forEach { s -> appendLine("$s : ${counts[key(p, s)] ?: 0} pcs") }
            appendLine("Subtotal : ${subtotal(p)} pcs")
            appendLine()
        }
        append("GRAND TOTAL : $grandTotal pcs")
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
                            "Count by price & size · auto-saved",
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
                            "Total counted",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            "$grandTotal pcs",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.animateContentSize()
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
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Summary")
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                PRICES.forEachIndexed { i, price ->
                    Tab(
                        selected = selectedTab == i,
                        onClick = { selectedTab = i },
                        text = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(price, fontWeight = FontWeight.Bold)
                                Text(
                                    "${subtotal(price)} pcs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedTab == i)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                    )
                }
            }

            val price = PRICES[selectedTab]
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(SIZES.size) { idx ->
                    val size = SIZES[idx]
                    SizeRow(
                        size = size,
                        count = counts[key(price, size)] ?: 0,
                        onMinus = { setCount(price, size, (counts[key(price, size)] ?: 0) - 1) },
                        onPlus = { setCount(price, size, (counts[key(price, size)] ?: 0) + 1) },
                        onEdit = { editTarget = price to size }
                    )
                }
            }
        }
    }

    // Direct-entry dialog
    editTarget?.let { (price, size) ->
        var text by remember(editTarget) {
            mutableStateOf((counts[key(price, size)] ?: 0).toString())
        }
        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("$price · $size") },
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
                    setCount(price, size, text.toIntOrNull() ?: 0)
                    editTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Reset confirmation
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset all counts?") },
            text = { Text("All quantities will be set back to 0. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    PRICES.forEach { p -> SIZES.forEach { s -> setCount(p, s, 0) } }
                    showResetDialog = false
                    scope.launch { snackbarHostState.showSnackbar("All counts reset") }
                }) { Text("Reset", color = MaterialTheme.colorScheme.error) }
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
        val context2 = LocalContext.current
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
                            context2.startActivity(Intent.createChooser(intent, "Share stock count"))
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }
        }
    }
}

@Composable
fun SizeRow(
    size: String,
    count: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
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
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    size,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.weight(1f))
            FilledIconButton(
                onClick = onMinus,
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color(0xFFFDE8E8),
                    contentColor = Color(0xFFC81E1E)
                )
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $size")
            }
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
            FilledIconButton(
                onClick = onPlus,
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color(0xFFDEF7EC),
                    contentColor = Color(0xFF057A55)
                )
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $size")
            }
        }
    }
}
