package com.gangasfun

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.net.URLEncoder
import java.util.Locale

private val ComponentActivity.dataStore by preferencesDataStore(name = "gangasfun")
private val SEARCHES_KEY = stringPreferencesKey("saved_searches")

data class SavedSearch(val query: String, val category: String, val maxPrice: String, val area: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GangasFunApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GangasFunApp() {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val scope = rememberCoroutineScope()
    val savedJson by activity.dataStore.data.map { it[SEARCHES_KEY] ?: "[]" }.collectAsState(initial = "[]")
    val savedSearches = remember(savedJson) {
        runCatching {
            val arr = JSONArray(savedJson)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SavedSearch(o.optString("query"), o.optString("category"), o.optString("maxPrice"), o.optString("area"))
            }
        }.getOrDefault(emptyList())
    }

    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("Super Smash Bros") }
    var category by remember { mutableStateOf("Videojuegos") }
    var maxPrice by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("Galicia") }
    var buyPrice by remember { mutableStateOf("10") }
    var resalePrice by remember { mutableStateOf("30") }
    var costs by remember { mutableStateOf("3") }
    var feePercent by remember { mutableStateOf("0") }
    var message by remember { mutableStateOf<String?>(null) }

    fun persistSearches(list: List<SavedSearch>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(org.json.JSONObject().put("query", s.query).put("category", s.category)
                .put("maxPrice", s.maxPrice).put("area", s.area))
        }
        scope.launch { activity.dataStore.edit { it[SEARCHES_KEY] = arr.toString() } }
    }

    fun encoded(value: String) = URLEncoder.encode(value, "UTF-8")
    fun openSearch(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { message = "No se pudo abrir el navegador." }
    }
    fun searchText(s: SavedSearch) = listOf(s.query, s.category, s.area, if (s.maxPrice.isNotBlank()) "hasta ${s.maxPrice} euros" else "").filter { it.isNotBlank() }.joinToString(" ")

    val buy = buyPrice.toDoubleOrNull() ?: 0.0
    val resale = resalePrice.toDoubleOrNull() ?: 0.0
    val extra = costs.toDoubleOrNull() ?: 0.0
    val fee = feePercent.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
    val profit = resale * (1 - fee / 100) - buy - extra

    MaterialTheme(colorScheme = darkColorScheme(
        primary = androidx.compose.ui.graphics.Color(0xFFB69CFF),
        secondary = androidx.compose.ui.graphics.Color(0xFF80CBC4),
        background = androidx.compose.ui.graphics.Color(0xFF101018),
        surface = androidx.compose.ui.graphics.Color(0xFF1B1B27)
    )) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Column { Text("GangasFun", fontWeight = FontWeight.Bold); Text("Encuentra oportunidades reales", style = MaterialTheme.typography.labelSmall) } },
                    actions = { Icon(Icons.Default.SportsEsports, contentDescription = "Videojuegos", modifier = Modifier.padding(end = 16.dp)) }
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Search, null) }, label = { Text("Buscar") })
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.Bookmarks, null) }, label = { Text("Guardadas") })
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.Calculate, null) }, label = { Text("Beneficio") })
                }
            }
        ) { padding ->
            when (tab) {
                0 -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text("Buscador de gangas", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Escribe una palabra clave (por ejemplo: Game Boy, Smash Bros o Nintendo 3DS) y abre búsquedas con anuncios actuales en varias plataformas.", style = MaterialTheme.typography.bodyMedium)
                    }
                    item { OutlinedTextField(query, { query = it }, label = { Text("Palabra clave") }, placeholder = { Text("Ej. Game Boy, amiibo, Nintendo 3DS...") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
                    item {
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                            OutlinedTextField(category, {}, readOnly = true, label = { Text("Categoría") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                listOf("Videojuegos", "Consolas originales", "Amiibos y Smash", "Mandos y accesorios", "Lotes retro", "Informática", "Otros").forEach { option ->
                                    DropdownMenuItem(text = { Text(option) }, onClick = { category = option; expanded = false })
                                }
                            }
                        }
                    }
                    item { OutlinedTextField(maxPrice, { maxPrice = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, label = { Text("Precio máximo (€), opcional") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true) }
                    item { OutlinedTextField(area, { area = it }, label = { Text("Zona") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
                    item {
                        Button(onClick = {
                            if (query.isBlank()) message = "Escribe qué quieres buscar."
                            else {
                                val s = SavedSearch(query.trim(), category, maxPrice, area.trim())
                                val list = (listOf(s) + savedSearches.filterNot { it == s }).take(30)
                                persistSearches(list)
                                message = "Búsqueda guardada. Elige una plataforma."
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.BookmarkAdd, null); Spacer(Modifier.width(8.dp)); Text("Guardar búsqueda") }
                    }
                    item { Text("Buscar ahora en", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                    item {
                        val q = searchText(SavedSearch(query, category, maxPrice, area))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { openSearch("https://es.wallapop.com/app/search?keywords=${encoded(q)}") }, modifier = Modifier.fillMaxWidth()) { Text("Wallapop") }
                            OutlinedButton(onClick = { openSearch("https://www.ebay.es/sch/i.html?_nkw=${encoded(q)}") }, modifier = Modifier.fillMaxWidth()) { Text("eBay España") }
                            OutlinedButton(onClick = { openSearch("https://www.google.com/search?tbm=shop&q=${encoded(q)}") }, modifier = Modifier.fillMaxWidth()) { Text("Google Shopping") }
                            OutlinedButton(onClick = { openSearch("https://www.google.com/search?q=${encoded("$q (ganga OR barato OR chollo OR lote)")}") }, modifier = Modifier.fillMaxWidth()) { Text("Buscar gangas en toda la web") }
                            OutlinedButton(onClick = { openSearch("https://www.google.com/search?q=${encoded(q)}+site%3Aes.wallapop.com") }, modifier = Modifier.fillMaxWidth()) { Text("Más resultados web") }
                        }
                    }
                    item { Text("La palabra clave se combina con categoría, zona y precio máximo. Los resultados se consultan en directo en cada plataforma; GangasFun no inventa anuncios ni marca como comprobado algo que no ha verificado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                1 -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { Text("Búsquedas guardadas", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
                    if (savedSearches.isEmpty()) item { Text("Todavía no has guardado ninguna búsqueda.") }
                    items(savedSearches) { s ->
                        Card {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(s.query, fontWeight = FontWeight.Bold)
                                Text("${s.category} · ${s.area} · Máx. ${s.maxPrice.ifBlank { "Sin límite" }} €", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { openSearch("https://es.wallapop.com/app/search?keywords=${encoded(searchText(s))}") }) { Text("Buscar") }
                                    OutlinedButton(onClick = { persistSearches(savedSearches.filterNot { it == s }) }) { Text("Eliminar") }
                                }
                            }
                        }
                    }
                }
                else -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { Text("Calculadora de beneficio", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
                    item { Text("Calcula el margen real descontando gastos y comisiones.") }
                    item { MoneyField("Precio de compra (€)", buyPrice) { buyPrice = it } }
                    item { MoneyField("Precio de reventa (€)", resalePrice) { resalePrice = it } }
                    item { MoneyField("Gastos extra (€)", costs) { costs = it } }
                    item { MoneyField("Comisión (%)", feePercent) { feePercent = it } }
                    item {
                        Card {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text("Beneficio estimado", style = MaterialTheme.typography.titleMedium)
                                Text(String.format(Locale.getDefault(), "%.2f €", profit), style = MaterialTheme.typography.headlineLarge, color = if (profit >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                Text("Después de compra, gastos y comisión sobre la reventa.", style = MaterialTheme.typography.bodySmall)
                                Text(if (profit > 5) "Margen positivo: comprueba demanda y ventas cerradas." else "Margen pequeño o negativo: quizá no compense.", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
        message?.let { msg ->
            AlertDialog(onDismissRequest = { message = null }, confirmButton = { TextButton(onClick = { message = null }) { Text("Aceptar") } }, title = { Text("GangasFun") }, text = { Text(msg) })
        }
    }
}

@Composable
private fun MoneyField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(value, { onChange(it.filter { c -> c.isDigit() || c == '.' || c == ',' }) }, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
}
