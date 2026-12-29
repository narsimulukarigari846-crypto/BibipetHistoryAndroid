package `in`.bibipet.history

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val Umber = Color(0xFF1B120D)
private val Panel = Color(0xFF302017)
private val PanelLight = Color(0xFF422D20)
private val Gold = Color(0xFFD7B56D)
private val Cream = Color(0xFFF4E8D2)
private val Muted = Color(0xFFC5B397)
private const val API = "https://aqvnqdziuojbsczthtnn.supabase.co/functions/v1/bibipet-visitor-api"
private const val KEY = "sb_publishable_PTJx0a4tRfnzoAHdJieaGw_UNw2aQvj"
private const val SITE = "https://bibipet-history-live.vercel.app/"
private val http = OkHttpClient.Builder().connectTimeout(12, TimeUnit.SECONDS).readTimeout(18, TimeUnit.SECONDS).build()

private data class MediaItem(val id: String, val title: String, val channel: String, val thumbnail: String)
private data class Feature(val title: String, val subtitle: String, val icon: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UpdateSync.schedule(this)
        lifecycleScope.launch { runCatching { UpdateSync.refresh(applicationContext) } }
        setContent { BibipetApp() }
    }
}

@Composable
private fun BibipetApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf("Home") }
    var visitorCount by remember { mutableStateOf("—") }
    var liveCount by remember { mutableStateOf("—") }
    var syncLabel by remember { mutableStateOf("లైవ్ కనెక్షన్ సిద్ధంగా ఉంది") }
    var query by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("te") }
    var category by remember { mutableStateOf("movies") }
    var searchBusy by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<MediaItem>()) }
    var playing by remember { mutableStateOf<MediaItem?>(null) }

    val mediaLanguages = listOf(
        "te" to "తెలుగు", "en" to "English", "hi" to "हिन्दी", "ta" to "தமிழ்", "kn" to "ಕನ್ನಡ", "ml" to "മലയാളം",
        "bn" to "বাংলা", "mr" to "मराठी", "gu" to "ગુજરાતી", "pa" to "ਪੰਜਾਬੀ", "ur" to "اردو", "or" to "ଓଡ଼ିଆ",
        "as" to "অসমীয়া", "ne" to "नेपाली", "fr" to "Français", "de" to "Deutsch", "es" to "Español", "ar" to "العربية",
        "zh-CN" to "中文", "ja" to "日本語", "ko" to "한국어", "ru" to "Русский"
    )
    val features = listOf(
        Feature("History Books", "గ్రామ చరిత్ర, పరిశోధన, పుస్తకాలు", "📚"),
        Feature("Historical Places", "కాలం మిగిల్చిన ఆనవాళ్లు", "🏛️"),
        Feature("Gallery & Timeline", "ఫోటోలు, పత్రాలు, చారిత్రక కాలక్రమం", "🖼️"),
        Feature("Research & Submit", "మీ దగ్గరున్న ఆధారాలు, జ్ఞాపకాలు పంచుకోండి", "📜"),
        Feature("Music Player", "పాటలు మరియు ఆడియో మాత్రమే", "🎧"),
        Feature("Video Songs Player", "పాటల వీడియోలు మాత్రమే", "🎼"),
        Feature("Video Player", "సినిమాలు, కథలు, డాక్యుమెంటరీలు — పాటలు కాదు", "🎬"),
        Feature("App Store", "Google Play మరియు ధృవీకరించిన APKలు", "▦"),
        Feature("About Bibipet", "బీబీపేట్ పరిచయం మరియు లక్ష్యం", "✦")
    )

    LaunchedEffect(Unit) {
        runCatching {
            val feed = api(JSONObject().put("action", "public-feed"))
            visitorCount = feed.opt("count")?.toString() ?: "—"
            liveCount = feed.opt("liveCount")?.toString() ?: "—"
        }.onFailure { syncLabel = "ఇంటర్నెట్ అందుబాటులో ఉన్నప్పుడు మళ్లీ సింక్ అవుతుంది" }
    }

    BackHandler(enabled = selected != "Home") { selected = "Home" }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Umber, surface = Panel, primary = Gold, onPrimary = Umber,
        onBackground = Cream, onSurface = Cream, secondary = Gold,
        surfaceVariant = PanelLight, onSurfaceVariant = Muted
    )) {
        Scaffold(containerColor = Umber, topBar = {
            Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(PanelLight, Panel))).padding(horizontal = 18.dp, vertical = 15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("BIBIPET HISTORY", color = Gold, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                        Text("కాలం మిగిల్చిన ఆనవాళ్లు", color = Cream, fontSize = 13.sp)
                    }
                    IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SITE))) }) {
                        Icon(Icons.Default.Language, contentDescription = "Website", tint = Gold)
                    }
                }
                Text(syncLabel, color = Muted, fontSize = 10.sp)
            }
        }, bottomBar = {
            NavigationBar(containerColor = Panel) {
                listOf("Home" to Icons.Default.Home, "History Books" to Icons.Default.MenuBook, "Search" to Icons.Default.Search, "Menu" to Icons.Default.GridView).forEach { (name, icon) ->
                    NavigationBarItem(selected == name, { selected = name }, icon = { Icon(icon, null) }, label = { Text(name, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, indicatorColor = PanelLight, unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
        }) { padding ->
            AnimatedContent(targetState = selected, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen") { screen ->
                LazyColumn(Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    when (screen) {
                        "Home" -> {
                            item { HeroCard(visitorCount, liveCount) }
                            item { Text("వారసత్వాన్ని అన్వేషించండి", color = Gold, fontSize = 19.sp, fontWeight = FontWeight.Bold) }
                            items(features) { feature -> FeatureCard(feature) { selected = feature.title } }
                        }
                        "Search" -> {
                            item { ScreenHeading("శోధించండి", "బీబీపేట్ చరిత్రలో మీకు కావలసిన అంశాన్ని వెతకండి") }
                            item { OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text("పుస్తకాలు, ప్రదేశాలు, వ్యక్తులు...") }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SITE + "?q=" + Uri.encode(query)))) }), trailingIcon = { IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SITE + "?q=" + Uri.encode(query)))) }) { Icon(Icons.Default.Search, null, tint = Gold) } }) }
                            item { FeatureCard(Feature("Website full search", "ప్రస్తుత వెబ్‌సైట్ శోధన తెరవండి", "🌐")) { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SITE))) } }
                        }
                        "History Books" -> {
                            item { ScreenHeading("చరిత్ర పుస్తకాలు", "పుస్తకాలు, అధ్యాయాలు, ఆధారాలు — లైవ్ కంటెంట్") }
                            item { FeatureCard(Feature("పుస్తకాల లైవ్ లైబ్రరీ", "ప్రస్తుత పుస్తక కంటెంట్‌ను వెబ్‌సైట్‌లో తెరవండి", "📖")) { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SITE + "#bookshelf"))) } }
                            item { Text("గమనిక: పుస్తకాల పూర్తి native catalogue, chapter sync, bookmarks మరియు search అనుసంధానం తదుపరి దశలో చేయాలి. ప్రస్తుతం వెబ్‌సైట్‌లోని అసలు పుస్తకాలను తెరవగల లింక్ అందుబాటులో ఉంది.", color = Muted, fontSize = 12.sp, lineHeight = 19.sp) }
                        }
                        "Music Player", "Video Songs Player", "Video Player" -> {
                            val isNonMusicVideo = screen == "Video Player"
                            val isVideoSong = screen == "Video Songs Player"
                            val title = when(screen) { "Music Player" -> "Music Player"; "Video Songs Player" -> "Video Songs Player"; else -> "Video Player" }
                            item { ScreenHeading(title, when(screen) { "Music Player" -> "పాటలు మరియు ఆడియో కోసం ప్రత్యేక ప్లేయర్"; "Video Songs Player" -> "పాటల వీడియోల కోసం ప్రత్యేక ప్లేయర్"; else -> "సినిమాలు, అడ్వెంచర్, కథలు, కామెడీ, డాక్యుమెంటరీలు. పాటలు లేవు." }) }
                            item {
                                OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text(if (isNonMusicVideo) "వీడియో పేరు వెతకండి" else "పాట పేరు వెతకండి") }, singleLine = true)
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("భాష", color = Muted, fontSize = 12.sp)
                                    var expanded by remember { mutableStateOf(false) }
                                    Box {
                                        OutlinedButton(onClick = { expanded = true }) { Text(mediaLanguages.firstOrNull { it.first == language }?.second ?: "తెలుగు", color = Gold) }
                                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                            mediaLanguages.forEach { (code, label) -> DropdownMenuItem(text = { Text(label) }, onClick = { language = code; expanded = false }) }
                                        }
                                    }
                                }
                            }
                            if (isNonMusicVideo) {
                                item {
                                    val categories = listOf("movies" to "సినిమాలు", "adventure" to "అడ్వెంచర్", "stories" to "కథలు", "comedy" to "కామెడీ", "documentary" to "డాక్యుమెంటరీ", "history" to "చరిత్ర", "travel" to "ప్రయాణం", "nature" to "ప్రకృతి", "education" to "విద్య", "animation" to "యానిమేషన్")
                                    var expanded by remember { mutableStateOf(false) }
                                    Box {
                                        OutlinedButton(onClick = { expanded = true }) { Text(categories.first { it.first == category }.second, color = Gold); Icon(Icons.Default.ExpandMore, null, tint = Gold) }
                                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { categories.forEach { (key, label) -> DropdownMenuItem(text = { Text(label) }, onClick = { category = key; expanded = false; results = emptyList() }) } }
                                    }
                                }
                            }
                            item {
                                Button(onClick = {
                                    searchBusy = true; searchError = ""; results = emptyList()
                                    scope.launch {
                                        runCatching {
                                            val action = if (isNonMusicVideo) "video-search" else "youtube-search"
                                            val payload = JSONObject().put("action", action).put("query", query).put("language", language)
                                            if (isNonMusicVideo) payload.put("category", category)
                                            val data = api(payload)
                                            val arr = data.optJSONArray("items") ?: JSONArray()
                                            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { MediaItem(it.optString("videoId"), it.optString("title"), it.optString("channel"), it.optString("thumbnail")) } }
                                        }.onSuccess { results = it; if (it.isEmpty()) searchError = "ఫలితాలు లభించలేదు. మరో పదంతో ప్రయత్నించండి." }.onFailure { searchError = it.message ?: "శోధన విఫలమైంది" }
                                        searchBusy = false
                                    }
                                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Umber), shape = RoundedCornerShape(12.dp)) {
                                    if (searchBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Umber) else Icon(Icons.Default.Search, null)
                                    Spacer(Modifier.width(8.dp)); Text("వెతకండి")
                                }
                            }
                            if (searchError.isNotBlank()) item { Text(searchError, color = Muted, fontSize = 12.sp) }
                            if (playing != null) item { NowPlayingCard(playing!!) }
                            items(results) { result -> MediaResultCard(result) { playing = result } }
                            if (!isVideoSong && !isNonMusicVideo) item { Text("గమనిక: పాటల శోధన ప్రస్తుతం వెబ్‌సైట్‌లో ఉపయోగిస్తున్న YouTube Search APIని ఉపయోగిస్తుంది. ప్లే చేయడం YouTube అధికారిక వీడియో ప్లేయర్‌లో జరుగుతుంది.", color = Muted, fontSize = 11.sp, lineHeight = 17.sp) }
                        }
                        "Research & Submit" -> {
                            item { ScreenHeading("చరిత్రను పంచుకోండి", "ఫోటోలు, పాత పత్రాలు, వార్తాపత్రిక కత్తిరింపులు, ఆధారాలు") }
                            item { Text("మీరు పంపిన ఆధారాలను పరిశీలించి సరైన చరిత్ర పుస్తకం లేదా కొత్త పరిశోధన విభాగానికి చేర్చే విధానం వెబ్‌సైట్‌లో ఉంది. అసలు సమర్పణ ఫారమ్‌ను తెరవండి.", color = Cream, fontSize = 14.sp, lineHeight = 22.sp) }
                            item { GoldButton("చరిత్రను సమర్పించండి") { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SITE + "#share-history"))) } }
                        }
                        "App Store" -> {
                            item { ScreenHeading("App Store", "యాప్‌లను వెతకండి, ఎంపిక చేసుకోండి") }
                            item { Text("మీకు నచ్చిన యాప్‌లను Google Play Store లేదా Bibipet APK Store ద్వారా చూడండి.", color = Cream, fontSize = 14.sp) }
                            item { GoldButton("Google Play Store") { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store"))) } }
                            item { GoldButton("Bibipet Website App Store") { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SITE + "#app-store"))) } }
                        }
                        else -> {
                            item { ScreenHeading(screen, "ఈ విభాగం యొక్క పూర్తి live-data అనుసంధానం తదుపరి అభివృద్ధి దశలో ఉంది.") }
                            item { GoldButton("వెబ్‌సైట్‌లో తెరవండి") { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SITE))) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun HeroCard(count: String, live: String) {
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF533823), Panel, Color(0xFF20150F)))).padding(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("తెలంగాణ చరిత్రకు ఒక డిజిటల్ నిలయం", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("బీబీపేట్ మహోన్నత చరిత్ర", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 32.sp)
                Text("మన నేల కథలు • మన ప్రజల జ్ఞాపకాలు • మన వారసత్వం", color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    StatPill("మొత్తం సందర్శకులు", count)
                    StatPill("ప్రస్తుతం ఆన్‌లైన్", live)
                }
            }
        }
    }
}
@Composable private fun StatPill(label: String, value: String) { Column { Text(value, color = Gold, fontSize = 19.sp, fontWeight = FontWeight.Bold); Text(label, color = Muted, fontSize = 10.sp) } }
@Composable private fun ScreenHeading(title: String, subtitle: String) { Column(verticalArrangement = Arrangement.spacedBy(5.dp)) { Text(title, color = Gold, fontSize = 23.sp, fontWeight = FontWeight.Bold); Text(subtitle, color = Muted, fontSize = 12.sp, lineHeight = 19.sp) } }
@Composable private fun FeatureCard(feature: Feature, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).background(PanelLight, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { Text(feature.icon, fontSize = 22.sp) }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) { Text(feature.title, color = Cream, fontWeight = FontWeight.SemiBold, fontSize = 14.sp); Text(feature.subtitle, color = Muted, fontSize = 11.sp, lineHeight = 16.sp) }
            Icon(Icons.Default.ChevronRight, null, tint = Gold)
        }
    }
}
@Composable private fun GoldButton(label: String, onClick: () -> Unit) { Button(onClick = onClick, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Umber), shape = RoundedCornerShape(12.dp)) { Text(label, fontWeight = FontWeight.Bold) } }
@Composable private fun MediaResultCard(item: MediaItem, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(13.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 96.dp, height = 64.dp).background(PanelLight, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.PlayCircle, null, tint = Gold, modifier = Modifier.size(34.dp)) }
            Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(item.title, color = Cream, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2); Text(item.channel, color = Muted, fontSize = 10.sp) }
            Icon(Icons.Default.PlayArrow, null, tint = Gold)
        }
    }
}
@Composable private fun NowPlayingCard(item: MediaItem) {
    Card(colors = CardDefaults.cardColors(containerColor = PanelLight), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GraphicEq, null, tint = Gold, modifier = Modifier.size(26.dp)); Spacer(Modifier.width(9.dp))
                Column { Text("ఇప్పుడు ప్లే అవుతోంది", color = Gold, fontSize = 10.sp); Text(item.title, color = Cream, fontSize = 12.sp, maxLines = 2) }
            }
            YoutubeEmbed(item.id)
        }
    }
}
@Composable private fun YoutubeEmbed(id: String) {
    if (id.isBlank()) return
    AndroidView(
        modifier = Modifier.fillMaxWidth().height(210.dp),
        factory = { context -> WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = true
            webViewClient = WebViewClient()
            setBackgroundColor(android.graphics.Color.BLACK)
        } },
        update = { view ->
            val html = """<!doctype html><html><head><meta name=viewport content="width=device-width,initial-scale=1"><style>html,body{margin:0;background:#000;width:100%;height:100%;overflow:hidden}iframe{width:100%;height:100%;border:0}</style></head><body><iframe src="https://www.youtube-nocookie.com/embed/${id}?autoplay=0&rel=0" title="Bibipet media" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" allowfullscreen></iframe></body></html>"""
            if (view.tag != id) { view.tag = id; view.loadDataWithBaseURL("https://www.youtube-nocookie.com", html, "text/html", "UTF-8", null) }
        }
    )
}

internal suspend fun api(payload: JSONObject): JSONObject = withContext(Dispatchers.IO) {
    val body = payload.toString().toRequestBody("application/json".toMediaType())
    val request = Request.Builder().url(API).post(body).header("apikey", KEY).header("Content-Type", "application/json").build()
    http.newCall(request).execute().use { response ->
        val raw = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
            val message = runCatching { JSONObject(raw).optString("error") }.getOrNull().orEmpty()
            error(message.ifBlank { "Server response ${response.code}" })
        }
        JSONObject(raw)
    }
}
