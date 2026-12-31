package `in`.bibipet.history

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File
import android.hardware.ConsumerIrManager
import android.os.Bundle
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject


private fun Context.findBibipetActivity(): MainActivity? {
    var current: Context = this
    val visited = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Context, Boolean>())
    while (visited.add(current)) {
        if (current is MainActivity) return current
        current = (current as? ContextWrapper)?.baseContext ?: return null
    }
    return null
}

private const val ANDROID_MENU_FALLBACK_JS = """(function(){try{if(window.__bibipetAndroidMenuFallback)return 'already-installed';var nav=document.getElementById('nav'),btn=document.getElementById('navbtn');if(!nav||!btn)return 'menu-not-found';window.__bibipetAndroidMenuFallback=true;function close(){nav.classList.remove('open');nav.style.removeProperty('display');nav.style.removeProperty('position');nav.style.removeProperty('top');nav.style.removeProperty('left');nav.style.removeProperty('right');nav.style.removeProperty('z-index');nav.style.removeProperty('max-height');nav.style.removeProperty('overflow-y');btn.setAttribute('aria-expanded','false');btn.setAttribute('aria-label','Open menu');btn.textContent='☰';}function open(){var r=btn.getBoundingClientRect();nav.classList.add('open');nav.style.setProperty('display','flex','important');nav.style.setProperty('position','fixed','important');nav.style.setProperty('top',Math.max(0,r.bottom)+'px','important');nav.style.setProperty('left','0','important');nav.style.setProperty('right','0','important');nav.style.setProperty('z-index','2147483000','important');nav.style.setProperty('max-height',Math.max(120,innerHeight-r.bottom-8)+'px','important');nav.style.setProperty('overflow-y','auto','important');btn.setAttribute('aria-expanded','true');btn.setAttribute('aria-label','Close menu');btn.textContent='✕';}btn.addEventListener('click',function(e){e.preventDefault();e.stopImmediatePropagation();if(nav.classList.contains('open'))close();else open();},true);nav.addEventListener('click',function(e){if(e.target&&e.target.closest&&e.target.closest('a'))close();},true);document.addEventListener('keydown',function(e){if(e.key==='Escape')close();});window.addEventListener('resize',function(){if(nav.classList.contains('open'))open();},{passive:true});return 'installed';}catch(e){return 'menu-fallback-error';}})();"""

private const val BIBIPET_WEBSITE_URL = "https://bibipet-history-live.vercel.app/"
private const val BIBIPET_ORIGIN = "https://bibipet-history-live.vercel.app"
private const val VERSION_URL = "https://aqvnqdziuojbsczthtnn.supabase.co/functions/v1/bibipet-visitor-api?mode=version"

private const val SAVE_PAGE_STATE_JS = """(function(){var key="__bibipet_sync_snapshot",backup="__bibipet_sync_snapshot_backup";function valid(raw){try{if(typeof raw!=="string"||raw.length>2097152)return false;var p=JSON.parse(raw);return !!(p&&p.schema===1&&(!p.snapshotId||(typeof p.snapshotId==="string"&&p.snapshotId.length>=8&&p.snapshotId.length<=128))&&Array.isArray(p.fields)&&p.fields.length<=5000&&new Set(p.fields.filter(function(f){return f!==null;}).map(function(f){return f.i;})).size===p.fields.filter(function(f){return f!==null;}).length&&typeof p.savedAt==="number"&&Number.isFinite(p.savedAt)&&Number.isFinite(p.x)&&Number.isFinite(p.y)&&p.fields.every(function(f){return f===null||(f&&typeof f==="object"&&Number.isInteger(f.i)&&f.i>=0&&f.i<5000&&typeof f.tag==="string"&&/^[A-Z][A-Z0-9]*$/.test(f.tag)&&typeof f.type==="string"&&typeof f.id==="string"&&typeof f.name==="string"&&(f.value===null||typeof f.value==="string"||typeof f.value==="number"||(Array.isArray(f.value)&&f.value.every(function(v){return typeof v==="string";})) )&&(f.checked===null||typeof f.checked==="boolean")&&(f.html===null||typeof f.html==="string");}));}catch(e){return false;}}var old=localStorage.getItem(key),oldBackup=localStorage.getItem(backup);var primaryValid=old!==null&&valid(old),backupValid=oldBackup!==null&&valid(oldBackup);if(old!==null&&!primaryValid&&!backupValid)return "integrity-error";if(old===null&&oldBackup!==null){if(backupValid)return "snapshot-pending";return "integrity-error";}if(old!==null&&!primaryValid&&backupValid){try{localStorage.setItem(key,oldBackup);if(localStorage.getItem(key)!==oldBackup)return "conflict-repair-failed";}catch(repairError){return "conflict-repair-failed";}return "snapshot-pending";}if(old!==null&&primaryValid){var newest=old;if(backupValid){try{var p=JSON.parse(old),b=JSON.parse(oldBackup);if((p.savedAt===b.savedAt&&old!==oldBackup)||(p.snapshotId&&b.snapshotId&&p.snapshotId===b.snapshotId&&old!==oldBackup))return "snapshot-conflict";newest=(b.savedAt>p.savedAt)?oldBackup:old;}catch(parseError){return "integrity-error";}}try{localStorage.setItem(backup,newest);if(localStorage.getItem(backup)!==newest)return "backup-verification-failed";}catch(backupError){return "backup-verification-failed";}}else if(old===null&&oldBackup===null){}var previousPrimary=old;try{var markerKey="__bibipet_sync_restore_complete";try{localStorage.removeItem(markerKey);if(localStorage.getItem(markerKey)!==null)return "completion-marker-clear-failed";}catch(markerError){return "completion-marker-clear-failed";}var es=Array.from(document.querySelectorAll('input,textarea,select,[contenteditable="true"]'));var fields=es.map(function(e,i){var t=(e.type||"").toLowerCase();if(t==="password"||t==="file")return null;return {i:i,tag:e.tagName,type:t,id:e.id||"",name:e.name||"",value:e.tagName==="SELECT"&&e.multiple?Array.from(e.selectedOptions).map(function(o){return o.value;}):(("value" in e)?e.value:null),checked:("checked" in e)?e.checked:null,html:e.isContentEditable?(e.textContent||""):null};});var snapshot=JSON.stringify({schema:1,snapshotId:(function(){try{return "snap-"+crypto.randomUUID();}catch(e){return "snap-"+Date.now()+"-"+Math.random().toString(36).slice(2);}})(),fields:fields,x:window.scrollX,y:window.scrollY,savedAt:Date.now()});if(!valid(snapshot))return "save-error";localStorage.setItem(key,snapshot);if(localStorage.getItem(key)!==snapshot)throw new Error("snapshot verification failed");return "saved";}catch(e){try{if(typeof previousPrimary!=="undefined"&&previousPrimary!==null){localStorage.setItem(key,previousPrimary);if(localStorage.getItem(key)!==previousPrimary)return "save-rollback-failed";}else if(localStorage.getItem(key)!==null){localStorage.removeItem(key);if(localStorage.getItem(key)!==null)return "save-rollback-failed";}}catch(rollbackError){return "save-rollback-failed";}return "save-error";}})();"""

private const val CLEAR_RECOVERY_STATE_JS = """(function(){try{["__bibipet_sync_snapshot","__bibipet_sync_snapshot_backup","__bibipet_sync_restore_complete"].forEach(function(k){localStorage.removeItem(k);});return ["__bibipet_sync_snapshot","__bibipet_sync_snapshot_backup","__bibipet_sync_restore_complete"].every(function(k){return localStorage.getItem(k)===null;})?"cleared":"clear-verification-failed";}catch(e){return "clear-error";}})();"""

private const val RESTORE_PAGE_STATE_JS = """(function(){try{var key="__bibipet_sync_snapshot",backup="__bibipet_sync_snapshot_backup";function readValidSnapshot(storageKey){try{var raw=localStorage.getItem(storageKey);if(!raw||raw.length>2097152)return null;var parsed=JSON.parse(raw);if(!parsed||parsed.schema!==1||(parsed.snapshotId!==undefined&&(typeof parsed.snapshotId!=="string"||parsed.snapshotId.length<8||parsed.snapshotId.length>128))||!Array.isArray(parsed.fields)||parsed.fields.length>5000||new Set(parsed.fields.filter(function(f){return f!==null;}).map(function(f){return f.i;})).size!==parsed.fields.filter(function(f){return f!==null;}).length||typeof parsed.savedAt!=="number"||!Number.isFinite(parsed.savedAt)||parsed.fields.length>5000||!Number.isFinite(parsed.x)||!Number.isFinite(parsed.y)||!parsed.fields.every(function(f){return f===null||(f&&typeof f==="object"&&Number.isInteger(f.i)&&f.i>=0&&f.i<5000&&typeof f.tag==="string"&&/^[A-Z][A-Z0-9]*$/.test(f.tag)&&typeof f.type==="string"&&typeof f.id==="string"&&typeof f.name==="string"&&(f.value===null||typeof f.value==="string"||typeof f.value==="number"||(Array.isArray(f.value)&&f.value.every(function(v){return typeof v==="string";})))&&(f.checked===null||typeof f.checked==="boolean")&&(f.html===null||typeof f.html==="string");}))return null;return parsed;}catch(e){return null;}}var primary=readValidSnapshot(key),secondary=readValidSnapshot(backup),s=null;if(primary&&secondary){if((primary.savedAt===secondary.savedAt&&localStorage.getItem(key)!==localStorage.getItem(backup))||(primary.snapshotId&&secondary.snapshotId&&primary.snapshotId===secondary.snapshotId&&localStorage.getItem(key)!==localStorage.getItem(backup)))return {status:"snapshot-conflict",missing:0,restored:0};s=primary.savedAt>=secondary.savedAt?primary:secondary;}else s=primary||secondary;if(!s){if(localStorage.getItem(key)===null&&localStorage.getItem(backup)===null){try{var done=JSON.parse(localStorage.getItem("__bibipet_sync_restore_complete")||"null");if(done&&done.schema===2&&done.path===location.pathname&&typeof done.savedAt==="number"&&Number.isFinite(done.savedAt)&&typeof done.restoreId==="string"&&done.restoreId.length>=8)return {status:"no-snapshot-complete",missing:0,restored:0};}catch(e){}return {status:"no-snapshot-unverified",missing:0,restored:0};}return {status:"restore-error",missing:0,restored:0};}var es=Array.from(document.querySelectorAll('input,textarea,select,[contenteditable="true"]'));var missing=0,restored=0;(s.fields||[]).forEach(function(f){if(!f)return;var e=null;if(f.id)e=es.find(function(x){return x.id===f.id&&x.tagName===f.tag;});if(!e&&f.name)e=es.find(function(x){return x.name===f.name&&x.tagName===f.tag&&((f.type!=="radio"&&f.type!=="checkbox")||(x.type===f.type&&x.value===f.value));});if(!e&&!f.id&&!f.name)e=es[f.i];if(!e){missing++;return;}var fieldPending=false;if(f.html!==null&&e.isContentEditable){e.textContent=f.html;}else if(e.tagName==="SELECT"&&e.multiple&&Array.isArray(f.value)){var wanted=f.value;Array.from(e.options).forEach(function(o){o.selected=wanted.indexOf(o.value)!==-1;});if(wanted.some(function(v){return !Array.from(e.options).some(function(o){return o.value===v;});}))fieldPending=true;}else{if(f.value!==null&&"value" in e){if(e.tagName==="SELECT"&&!Array.from(e.options).some(function(o){return o.value===String(f.value);}))fieldPending=true;var p=e.tagName==="TEXTAREA"?HTMLTextAreaElement.prototype:e.tagName==="SELECT"?HTMLSelectElement.prototype:HTMLInputElement.prototype;var d=Object.getOwnPropertyDescriptor(p,"value");if(d&&d.set)d.set.call(e,f.value);else e.value=f.value;}if(f.checked!==null&&"checked" in e){var c=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,"checked");if(c&&c.set)c.set.call(e,f.checked);else e.checked=f.checked;}}e.dispatchEvent(new Event("input",{bubbles:true}));e.dispatchEvent(new Event("change",{bubbles:true}));restored++;if(fieldPending)missing++;});window.scrollTo(s.x||0,s.y||0);if(missing===0){try{var restoreId=s.snapshotId||("legacy-"+String(s.savedAt)+"-"+String(s.fields.length)+"-"+String(s.x)+"-"+String(s.y));var completion=JSON.stringify({schema:2,restoreId:restoreId,savedAt:s.savedAt,path:location.pathname});localStorage.setItem("__bibipet_sync_restore_complete",completion);if(localStorage.getItem("__bibipet_sync_restore_complete")!==completion)return {status:"cleanup-pending",missing:0,restored:restored};localStorage.removeItem(backup);if(localStorage.getItem(backup)!==null)return {status:"cleanup-pending",missing:0,restored:restored};localStorage.removeItem(key);if(localStorage.getItem(key)!==null)return {status:"cleanup-pending",missing:0,restored:restored};}catch(cleanupError){return {status:"cleanup-pending",missing:0,restored:restored};}}return {status:missing===0?"restored":"partial",missing:missing,restored:restored};}catch(e){return {status:"restore-error",missing:0,restored:0};}})();"""

class MainActivity : ComponentActivity() {
    internal var activeWebView: WebView? = null
    private var pendingFileCallback: ValueCallback<Array<Uri>>? = null
    private var pendingCameraUri: Uri? = null
    private var pendingCameraFile: File? = null
    private val photoPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        val selected = if (result.resultCode == Activity.RESULT_OK) {
            result.data?.clipData?.let { clip -> Array(clip.itemCount) { index -> clip.getItemAt(index).uri } }
                ?: result.data?.data?.let { arrayOf(it) } ?: pendingCameraUri?.let { arrayOf(it) }
        } else null
        val cameraWasSelected = selected?.any { it == pendingCameraUri } == true
        callback?.onReceiveValue(selected)
        if (!cameraWasSelected) pendingCameraFile?.delete()
        pendingCameraUri = null
        pendingCameraFile = null
    }
    fun openPhotoChooser(callback: ValueCallback<Array<Uri>>, fileChooserParams: WebChromeClient.FileChooserParams?): Boolean {
        pendingFileCallback?.onReceiveValue(null)
        pendingFileCallback = callback
        return try {
            val imagesDir = File(cacheDir, "images").apply { mkdirs() }
            val staleBefore = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
            imagesDir.listFiles()?.filter { it.name.startsWith("bibipet-camera-") && it.lastModified() < staleBefore }?.forEach { it.delete() }
            val photoFile = File.createTempFile("bibipet-camera-", ".jpg", imagesDir)
            pendingCameraFile = photoFile
            val cameraUri = FileProvider.getUriForFile(this, "in.bibipet.history.fileprovider", photoFile)
            pendingCameraUri = cameraUri
            val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, cameraUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
            val galleryIntent = (fileChooserParams?.createIntent()
                ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "image/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                }).apply {
                // Use the Android document/photo picker, not a fake text field inside the WebView.
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/jpeg", "image/png", "image/webp"))
                putExtra(
                    Intent.EXTRA_ALLOW_MULTIPLE,
                    fileChooserParams?.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(galleryIntent, "ఫోటో ఎంచుకోండి లేదా కెమెరాతో తీయండి")
            chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(cameraIntent))
            photoPickerLauncher.launch(chooser)
            true
        } catch (_: Exception) {
            pendingCameraFile?.delete()
            pendingFileCallback = null; pendingCameraUri = null; pendingCameraFile = null
            callback.onReceiveValue(null); false
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scheduleUpdateSync(applicationContext)
        setContent { BibipetHistoryApp(savedInstanceState) }
    }

    override fun onResume() {
        super.onResume()
        activeWebView?.onResume()
    }

    override fun onPause() {
        // Pause WebView timers and rendering while the Activity is not foregrounded.
        activeWebView?.onPause()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        activeWebView?.saveState(outState)
    }

    internal fun releaseWebView(webView: WebView) {
        if (activeWebView === webView) {
            activeWebView = null
            webView.stopLoading()
            webView.destroy()
        }
    }

    override fun onDestroy() {
        // A chooser callback belongs to this Activity/WebView instance and must not
        // remain retained after destruction. Any unfinished camera capture is private
        // temporary data; remove it rather than leaving an orphaned cache file.
        pendingFileCallback?.onReceiveValue(null)
        pendingFileCallback = null
        pendingCameraFile?.delete()
        pendingCameraFile = null
        pendingCameraUri = null
        activeWebView?.let { releaseWebView(it) }
        super.onDestroy()
    }
}

private class BibipetNativeBridge(context: Context) {
    private val appContext = context.applicationContext
    private val ir = appContext.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun irAvailable(): Boolean = ir?.hasIrEmitter() == true

    fun handleMessage(rawMessage: String?): String {
        val request = try {
            if (rawMessage.isNullOrBlank() || rawMessage.length > 4096) JSONObject() else JSONObject(rawMessage)
        } catch (_: Exception) { JSONObject() }
        val id = request.optString("id").takeIf { it.length in 1..128 }.orEmpty()
        val result: Any = when (request.optString("action")) {
            "irAvailable" -> irAvailable()
            "send" -> send(request.optString("device"), request.optString("brand"), request.optString("key"))
            else -> "తెలియని IR అభ్యర్థన."
        }
        return JSONObject().put("id", id).put("result", result).toString()
    }

    fun send(device: String, brand: String, key: String): String {
        if (ir?.hasIrEmitter() != true) return "ఈ ఫోన్‌లో Android IR transmitter అందుబాటులో లేదు."
        if (!device.equals("tv", true) || !brand.contains("skyworth", true)) {
            return "ఈ పరికరం/బ్రాండ్ కోసం ధృవీకరించిన IR profile ఇంకా అందుబాటులో లేదు."
        }
        val command = when (key.uppercase()) {
            "POWER" -> 0x0C
            "MUTE" -> 0x0D
            "VOL_UP" -> 0x14
            "VOL_DOWN" -> 0x15
            else -> return "ఈ Skyworth profile‌లో ఈ బటన్‌కు ధృవీకరించిన కోడ్ లేదు."
        }
        return try {
            ir.transmit(38000, samsung32(0x0E, command))
            "IR సిగ్నల్ పంపబడింది. పరికరంలో స్పందన ఉందా పరీక్షించండి."
        } catch (e: Exception) {
            "IR పంపడంలో లోపం: ${e.message ?: "తెలియని లోపం"}"
        }
    }

    private fun samsung32(address: Int, command: Int): IntArray {
        val bits = (address and 0xFF) or
            ((address xor 0xFF and 0xFF) shl 8) or
            ((command and 0xFF) shl 16) or
            ((command xor 0xFF and 0xFF) shl 24)
        val out = ArrayList<Int>(68)
        out.add(4500); out.add(4500)
        for (i in 0 until 32) {
            out.add(560)
            out.add(if (((bits ushr i) and 1) == 1) 1690 else 560)
        }
        out.add(560)
        return out.toIntArray()
    }
}

@Composable
fun BibipetHistoryApp(savedInstanceState: Bundle? = null) {
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findBibipetActivity() }
    var status by remember { mutableStateOf("వెబ్‌సైట్‌తో కనెక్ట్ అవుతోంది…") }
    val syncPrefs = remember { context.getSharedPreferences("bibipet_sync_state", Context.MODE_PRIVATE) }
    var latestVersion by remember { mutableStateOf(syncPrefs.getString("latest_site_version", "తెలియదు").orEmpty().ifBlank { "తెలియదు" }) }
    var installedVersion by remember { mutableStateOf(syncPrefs.getString("loaded_site_version", "").orEmpty()) }
    var pendingApply by remember { mutableStateOf(false) }
    var restoreInProgress by remember { mutableStateOf(false) }
    var lastSyncTime by remember {
        mutableStateOf(
            syncPrefs.getLong("last_version_check_ms", 0L).takeIf { it > 0L }?.let {
                java.text.SimpleDateFormat("dd-MM-yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(it))
            } ?: "ఇంకా లేదు"
        )
    }
    var syncBusy by remember { mutableStateOf(false) }
    var updateReady by remember { mutableStateOf(false) }
    var liveVersionVerified by remember { mutableStateOf(false) }
    var pageFullyLoaded by remember { mutableStateOf(false) }
    var autoApplyAttemptedVersion by remember { mutableStateOf("") }
    var showClearRecoveryDialog by remember { mutableStateOf(false) }
    var showRemote by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var cancelPendingWebViewCallbacks by remember { mutableStateOf<(() -> Unit)?>(null) }
    var webViewGeneration by remember { mutableStateOf(0) }
    var savedUrl by remember { mutableStateOf(context.getSharedPreferences("bibipet_sync_state", Context.MODE_PRIVATE).getString("sync_restore_url", BIBIPET_WEBSITE_URL) ?: BIBIPET_WEBSITE_URL) }

    LaunchedEffect(Unit) {
        try {
            val result = withContext(Dispatchers.IO) {
                VersionSyncHttp.client.newCall(Request.Builder().url(VERSION_URL)
                    .header("Cache-Control", "no-cache").build()).execute().use { response ->
                    parseSiteVersion(readVersionResponse(response))
                        ?: error("Version API response invalid or unavailable (HTTP ${response.code})")
                }
            }
            latestVersion = result.ifBlank { "తెలియదు" }
            liveVersionVerified = result.isNotBlank()
            val startupPrefs = context.getSharedPreferences("bibipet_sync_state", Context.MODE_PRIVATE)
            val startupRecoveryPending = startupPrefs.getBoolean("sync_restore_pending", false)
            if (installedVersion.isBlank() && result.isNotBlank() && !startupRecoveryPending) {
                val versionSaved = startupPrefs.edit().putString("loaded_site_version", result).commit()
                if (versionSaved) installedVersion = result
                updateReady = !versionSaved
            } else {
                // Never mark the new site version as installed while an earlier recovery is pending.
                updateReady = startupRecoveryPending || (result.isNotBlank() && result != installedVersion)
            }
            lastSyncTime = java.text.SimpleDateFormat("dd-MM-yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            status = if (updateReady) "కొత్త వెర్షన్ సిద్ధంగా ఉంది. Sync నొక్కి నిర్ధారించండి." else "తాజా వెర్షన్ చెక్ పూర్తయింది"
        } catch (_: Exception) {
            liveVersionVerified = false
            status = "Sync విఫలమైంది. Internet కనెక్షన్ తనిఖీ చేసి మళ్లీ ప్రయత్నించండి."
        }
    }

    fun startSafeApply(automatic: Boolean) {
        val w = webViewRef ?: return
        val hasPendingRecovery = syncPrefs.getBoolean("sync_restore_pending", false)
        if (automatic && !shouldAutoApplyUpdate(
                isOfficialPage = isOfficialHttpsOrigin(w.url, BIBIPET_WEBSITE_URL),
                pageFullyLoaded = pageFullyLoaded && w.progress == 100,
                liveVersionVerified = liveVersionVerified,
                hasPendingRecovery = hasPendingRecovery,
                busy = syncBusy || pendingApply,
                restoreInProgress = restoreInProgress,
                latestVersion = latestVersion,
                installedVersion = installedVersion
            )) return
        if (hasPendingRecovery) {
            if (automatic) return
            pendingApply = true
            restoreInProgress = false
            status = "మునుపటి Recovery ఇంకా Pending‌లో ఉంది. పాత Snapshot‌ను అలాగే ఉంచి Restore‌ను మళ్లీ ప్రారంభిస్తున్నాం…"
            val recoveryUrl = syncPrefs.getString("sync_restore_url", BIBIPET_WEBSITE_URL).orEmpty()
            if (isOfficialHttpsOrigin(recoveryUrl, BIBIPET_WEBSITE_URL)) {
                savedUrl = recoveryUrl
                w.loadUrl(recoveryUrl)
            } else {
                status = "Pending Snapshot భద్రంగా ఉంది; Recovery URL చెల్లుబాటు కాలేదు. Snapshot‌ను మార్చలేదు."
            }
            return
        }
        val currentPageUrl = w.url ?: return
        if (!isOfficialHttpsOrigin(currentPageUrl, BIBIPET_WEBSITE_URL) || w.progress != 100) {
            if (!automatic) status = "భద్రత కోసం పూర్తిగా లోడ్ అయిన అధికారిక Bibipet History పేజీలో మాత్రమే Apply చేయగలం."
            return
        }
        if (syncPrefs.getBoolean("sync_restore_pending", false)) return
        savedUrl = currentPageUrl
        w.evaluateJavascript(SAVE_PAGE_STATE_JS) { saveResult ->
            val activityDestroyed = hostActivity?.isDestroyed == true
            if (!shouldAcceptWebViewCallback(webViewRef === w, activityDestroyed)) return@evaluateJavascript
            if (saveResult == "\"saved\"") {
                if (syncPrefs.getBoolean("sync_restore_pending", false)) {
                    pendingApply = true
                    restoreInProgress = false
                    status = "ఇప్పటికే ఉన్న Pending Snapshot‌ను మార్చలేదు. దానినే Restore చేయడానికి మళ్లీ ప్రయత్నించండి."
                    return@evaluateJavascript
                }
                val pendingSaved = syncPrefs.edit()
                    .putString("sync_restore_url", savedUrl)
                    .putString("sync_restore_target_version", latestVersion)
                    .putBoolean("sync_restore_pending", true)
                    .commit()
                if (pendingSaved) {
                    pendingApply = true
                    status = if (automatic) "కొత్త వెర్షన్ స్వయంచాలకంగా వర్తిస్తోంది. Recovery వివరాలు భద్రపరిచాం…" else "ఫారమ్ వివరాలు, Pending Recovery సమాచారం భద్రంగా సేవ్ అయ్యాయి. తాజా పేజీ తెరుస్తోంది…"
                    w.reload()
                } else {
                    pendingApply = false
                    status = "Snapshot సేవ్ అయింది కానీ Pending Recovery సమాచారం నిల్వ కాలేదు. పేజీ రీలోడ్ చేయలేదు; Snapshot అలాగే ఉంది."
                }
            } else {
                pendingApply = false
                status = if (saveResult == "\"snapshot-conflict\"") "Primary, Backup Snapshot‌లలో విభేదం ఉంది. ఏ కాపీని తొలగించలేదు; Recovery‌ను పరిశీలించండి." else "ఫారమ్ వివరాలను భద్రపరచలేకపోయాం. పేజీ రీలోడ్ చేయలేదు; మళ్లీ ప్రయత్నించండి."
            }
        }
    }

    LaunchedEffect(latestVersion, installedVersion, liveVersionVerified, pageFullyLoaded, updateReady, webViewRef) {
        val w = webViewRef ?: return@LaunchedEffect
        if (autoApplyAttemptedVersion != latestVersion &&
            shouldAutoApplyUpdate(
                isOfficialPage = isOfficialHttpsOrigin(w.url, BIBIPET_WEBSITE_URL),
                pageFullyLoaded = pageFullyLoaded && w.progress == 100,
                liveVersionVerified = liveVersionVerified,
                hasPendingRecovery = syncPrefs.getBoolean("sync_restore_pending", false),
                busy = syncBusy || pendingApply,
                restoreInProgress = restoreInProgress,
                latestVersion = latestVersion,
                installedVersion = installedVersion
            )) {
            autoApplyAttemptedVersion = latestVersion
            startSafeApply(automatic = true)
        }
    }

    DisposableEffect(syncPrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == "latest_site_version" || key == "last_version_check_ms" || key == "last_check_ok" || key == "sync_restore_pending") {
                val workerVersion = prefs.getString("latest_site_version", "").orEmpty()
                val hasPendingRecovery = prefs.getBoolean("sync_restore_pending", false)
                if (workerVersion.isNotBlank()) {
                    latestVersion = workerVersion
                    liveVersionVerified = prefs.getBoolean("last_check_ok", false)
                    updateReady = hasPendingRecovery || workerVersion != installedVersion
                } else if (hasPendingRecovery) {
                    updateReady = true
                }
                val checkedAt = prefs.getLong("last_version_check_ms", 0L)
                if (checkedAt > 0L) {
                    lastSyncTime = java.text.SimpleDateFormat("dd-MM-yyyy HH:mm", java.util.Locale.getDefault())
                        .format(java.util.Date(checkedAt))
                }
                if (!prefs.getBoolean("last_check_ok", true) && !syncBusy && !pendingApply && !restoreInProgress) {
                    status = "బ్యాక్‌గ్రౌండ్ Sync‌లో నెట్‌వర్క్ సమస్య వచ్చింది. మళ్లీ ప్రయత్నిస్తుంది."
                } else if (prefs.getBoolean("last_check_ok", true) && workerVersion.isNotBlank() &&
                    !syncBusy && !pendingApply && !restoreInProgress && !hasPendingRecovery) {
                    status = if (workerVersion != installedVersion) {
                        "బ్యాక్‌గ్రౌండ్‌లో కొత్త వెర్షన్ గుర్తించబడింది. Apply నొక్కి నిర్ధారించండి."
                    } else {
                        "బ్యాక్‌గ్రౌండ్ వెర్షన్ చెక్ పూర్తయింది."
                    }
                }
            }
        }
        syncPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { syncPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    BackHandler(enabled = true) {
        val currentWebView = webViewRef
        if (currentWebView?.canGoBack() == true) {
            currentWebView.goBack()
        } else {
            hostActivity?.finish()
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFFF4EFE5))) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(Color(0xFF26372F))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = webViewRef != null,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE6C58B)),
                    onClick = {
                        val page = webViewRef
                        if (page?.canGoBack() == true) page.goBack()
                        else hostActivity?.finish()
                    }
                ) { Text("← Back", maxLines = 1) }
                Column(Modifier.weight(1f)) {
                    Text("వెర్షన్: $latestVersion", color = Color(0xFFF1DFBD), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    Text("చివరి Sync: $lastSyncTime", color = Color(0xFFD0C7B7), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                TextButton(
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE6C58B)),
                    enabled = !syncBusy, onClick = {
                        syncBusy = true
                        status = "తాజా వెర్షన్ పరిశీలిస్తోంది…"
                    }
                ) { Text(if (syncBusy) "Checking…" else "Sync", maxLines = 1) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                TextButton(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE6C58B)),
                    onClick = { showRemote = true }
                ) { Text("Remote", maxLines = 1) }
                if (updateReady) {
                    TextButton(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE6C58B)),
                        onClick = { startSafeApply(automatic = false) }
                    ) { Text("Apply", maxLines = 1) }
                }
                TextButton(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE6C58B)),
                    enabled = webViewRef != null,
                    onClick = { showClearRecoveryDialog = true }
                ) { Text("Recovery Clear", maxLines = 1) }
            }
        }
        if (showClearRecoveryDialog) {
            AlertDialog(
                onDismissRequest = { showClearRecoveryDialog = false },
                title = { Text("Saved Recovery వివరాలు తొలగించాలా?") },
                text = { Text("Apply ద్వారా సేవ్ చేసిన form snapshot, దాని backup మరియు recovery marker మాత్రమే తొలగుతాయి. వెబ్‌సైట్ visitor వివరాలు లేదా ఇతర website data తొలగవు. ఈ చర్యను తిరిగి పొందలేరు.") },
                confirmButton = {
                    TextButton(onClick = {
                        showClearRecoveryDialog = false
                        val w = webViewRef ?: return@TextButton
                        if (!isOfficialHttpsOrigin(w.url ?: "", BIBIPET_WEBSITE_URL)) {
                            status = "భద్రత కోసం అధికారిక Bibipet History పేజీలో మాత్రమే Recovery data తొలగించవచ్చు."
                            return@TextButton
                        }
                        // Invalidate any delayed/in-flight restore callback before clearing its data.
                        cancelPendingWebViewCallbacks?.invoke()
                        pendingApply = false
                        restoreInProgress = false
                        w.evaluateJavascript(CLEAR_RECOVERY_STATE_JS) { clearResult ->
                            val activityDestroyed = hostActivity?.isDestroyed == true
                            if (!shouldAcceptWebViewCallback(webViewRef === w, activityDestroyed)) return@evaluateJavascript
                            if (clearResult == "\"cleared\"") {
                                val cleared = syncPrefs.edit()
                                    .remove("sync_restore_pending")
                                    .remove("sync_restore_url")
                                    .remove("sync_restore_target_version")
                                    .commit()
                                if (cleared) {
                                    pendingApply = false
                                    restoreInProgress = false
                                    updateReady = latestVersion.isNotBlank() && latestVersion != installedVersion
                                    status = "Saved Recovery snapshot, backup, marker మరియు Pending వివరాలు తొలగించబడ్డాయి."
                                } else {
                                    updateReady = true
                                    status = "Snapshot తొలగింది; కానీ Pending metadata తొలగింపు నిర్ధారించబడలేదు. Recovery status పరిశీలించండి."
                                }
                            } else {
                                status = "Recovery వివరాలు పూర్తిగా తొలగినట్లు నిర్ధారించలేకపోయాం. మళ్లీ ప్రయత్నించండి."
                            }
                        }
                    }) { Text("తొలగించు") }
                },
                dismissButton = {
                    TextButton(onClick = { showClearRecoveryDialog = false }) { Text("రద్దు") }
                }
            )
        }
        Text(
            status,
            color = Color(0xFF34483D),
            modifier = Modifier.fillMaxWidth().background(Color(0xFFE9DFCE)).padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelSmall
        )
        if (showRemote) {
            RemoteControlScreen(onBack = { showRemote = false })
        } else {
        androidx.compose.runtime.key(webViewGeneration) {
        AndroidView(
            factory = {
                WebView(it).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    // The app never loads local file URLs; selected content:// images still use the chooser.
                    settings.allowFileAccess = false
                    settings.allowFileAccessFromFileURLs = false
                    settings.allowUniversalAccessFromFileURLs = false
                    settings.allowContentAccess = true
                    settings.safeBrowsingEnabled = true
                    settings.loadsImagesAutomatically = true
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    val nativeBridge = BibipetNativeBridge(context)
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                        WebViewCompat.addWebMessageListener(
                            this,
                            "BibipetNative",
                            setOf(BIBIPET_ORIGIN)
                        ) { _, message, sourceOrigin, isMainFrame, replyProxy ->
                            if (shouldAcceptNativeBridgeMessage(
                                    isMainFrame,
                                    sourceOrigin.toString(),
                                    BIBIPET_WEBSITE_URL
                                )
                            ) {
                                replyProxy.postMessage(nativeBridge.handleMessage(message.data))
                            }
                        }
                    } else {
                        status = "ఈ Android System WebView‌లో భద్రమైన Native bridge అందుబాటులో లేదు. IR Remote‌ను సురక్షితంగా ప్రారంభించలేం."
                    }
                    webViewClient = object : WebViewClient() {
                        private var restoreRunId = 0
                        private var pendingRestoreRunnable: Runnable? = null
                        init {
                            cancelPendingWebViewCallbacks = {
                                pendingRestoreRunnable?.let { callback -> webViewRef?.removeCallbacks(callback) }
                                pendingRestoreRunnable = null
                                restoreRunId++
                            }
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: android.webkit.WebResourceRequest
                        ): Boolean {
                            val destination = request.url.toString()
                            if (isOfficialHttpsOrigin(destination, BIBIPET_WEBSITE_URL)) return false

                            // Never let an embedded frame navigate to an untrusted origin.
                            if (!request.isForMainFrame) {
                                status = "భద్రత కోసం బాహ్య ఫ్రేమ్ నావిగేషన్ నిరోధించబడింది."
                                return true
                            }

                            // Hand ordinary web, email, and phone links to the user's external apps.
                            // Dangerous schemes (intent:, javascript:, file:, content:, data:, blob:) stay blocked.
                            if (isSafeExternalNavigation(destination)) {
                                return try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, request.url))
                                    status = "బాహ్య లింక్‌ను సంబంధిత యాప్‌లో తెరిచాం."
                                    true
                                } catch (_: Exception) {
                                    status = "ఈ బాహ్య లింక్‌ను తెరవడానికి సరైన యాప్ అందుబాటులో లేదు."
                                    true
                                }
                            }

                            status = "భద్రత కోసం ఈ రకమైన బాహ్య లింక్ నిరోధించబడింది."
                            return true
                        }

                        override fun onRenderProcessGone(
                            view: WebView,
                            detail: android.webkit.RenderProcessGoneDetail
                        ): Boolean {
                            // A renderer-dead WebView cannot be reused. Remove it and let Compose
                            // create a fresh instance; persisted recovery state remains untouched.
                            pendingRestoreRunnable?.let(view::removeCallbacks)
                            pendingRestoreRunnable = null
                            restoreRunId++
                            restoreInProgress = false
                            if (webViewRef === view) webViewRef = null
                            val activity = context as? MainActivity
                            if (activity?.activeWebView === view) activity.activeWebView = null
                            (view.parent as? android.view.ViewGroup)?.removeView(view)
                            view.destroy()
                            status = if (detail.didCrash()) {
                                "వెబ్ పేజీ ప్రాసెస్ ఆగిపోయింది. కొత్త పేజీని మళ్లీ ప్రారంభిస్తున్నాం; Pending Recovery భద్రంగా ఉంటుంది."
                            } else {
                                "వెబ్ పేజీ ప్రాసెస్ సిస్టమ్ ద్వారా ముగిసింది. కొత్త పేజీని ప్రారంభిస్తున్నాం; Pending Recovery భద్రంగా ఉంటుంది."
                            }
                            webViewGeneration++
                            return true
                        }

                        override fun onReceivedSslError(
                            view: WebView,
                            handler: android.webkit.SslErrorHandler,
                            error: android.net.http.SslError
                        ) {
                            handler.cancel()
                            status = "భద్రత కోసం SSL సర్టిఫికేట్ లోపం ఉన్న పేజీని తెరవలేదు."
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: android.webkit.WebResourceRequest,
                            error: android.webkit.WebResourceError
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request.isForMainFrame) {
                                status = "వెబ్‌సైట్ లోడ్ కాలేదు. Internet కనెక్షన్ తనిఖీ చేసి మళ్లీ ప్రయత్నించండి."
                            }
                        }

                        override fun onReceivedHttpError(
                            view: WebView,
                            request: android.webkit.WebResourceRequest,
                            response: android.webkit.WebResourceResponse
                        ) {
                            super.onReceivedHttpError(view, request, response)
                            if (request.isForMainFrame) {
                                status = "వెబ్‌సైట్ స్పందనలో HTTP లోపం (${response.statusCode}). కొద్దిసేపటి తర్వాత మళ్లీ ప్రయత్నించండి."
                            }
                        }

                        override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            pageFullyLoaded = false
                            // Defense in depth for redirects or form navigations not surfaced to shouldOverrideUrlLoading.
                            if (!isOfficialHttpsOrigin(url, BIBIPET_WEBSITE_URL)) {
                                view.stopLoading()
                                if (isSafeExternalNavigation(url)) {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        status = "బాహ్య లింక్‌ను సంబంధిత యాప్‌లో తెరిచాం."
                                    } catch (_: Exception) {
                                        status = "ఈ బాహ్య లింక్‌ను తెరవడానికి సరైన యాప్ అందుబాటులో లేదు."
                                    }
                                } else {
                                    status = "భద్రత కోసం అనధికారిక లేదా ప్రమాదకర నావిగేషన్ నిరోధించబడింది."
                                }
                                return
                            }
                            // Every navigation invalidates callbacks and delayed retries from the prior page load,
                            // even when the destination has the same normalized path.
                            pendingRestoreRunnable?.let(view::removeCallbacks)
                            pendingRestoreRunnable = null
                            restoreRunId++
                            restoreInProgress = false
                        }

                        override fun onPageFinished(view: WebView, url: String) {
                            pageFullyLoaded = isOfficialHttpsOrigin(url, BIBIPET_WEBSITE_URL) && isOfficialHttpsOrigin(view.url, BIBIPET_WEBSITE_URL)
                            if (isOfficialHttpsOrigin(url, BIBIPET_WEBSITE_URL)) {
                                // Android WebView fallback: keep the site menu operable even if the
                                // page's own menu listener failed to attach during startup.
                                view.evaluateJavascript(ANDROID_MENU_FALLBACK_JS, null)
                            }
                            if (isSameOfficialRestorePage(url, savedUrl, BIBIPET_WEBSITE_URL) && isSameOfficialRestorePage(view.url, url, BIBIPET_WEBSITE_URL) && !restoreInProgress && (pendingApply || context.getSharedPreferences("bibipet_sync_state", Context.MODE_PRIVATE).getBoolean("sync_restore_pending", false))) {
                                savedUrl = url
                                val recoveryPrefs = context.getSharedPreferences("bibipet_sync_state", Context.MODE_PRIVATE)
                                if (recoveryPrefs.getBoolean("sync_restore_pending", false)) {
                                    recoveryPrefs.edit().putString("sync_restore_url", url).commit()
                                }
                                restoreInProgress = true
                                val activeRestoreRun = ++restoreRunId
                                fun restoreWithRetry(attempt: Int) {
                                    if (activeRestoreRun != restoreRunId || !isSameOfficialRestorePage(view.url, savedUrl, BIBIPET_WEBSITE_URL)) return
                                    view.evaluateJavascript(RESTORE_PAGE_STATE_JS) { restoreResult ->
                                        val activityDestroyed = hostActivity?.isDestroyed == true
                                        if (!shouldAcceptWebViewCallback(webViewRef === view, activityDestroyed) || activeRestoreRun != restoreRunId || !isSameOfficialRestorePage(view.url, savedUrl, BIBIPET_WEBSITE_URL)) return@evaluateJavascript
                                        val result = try { JSONObject(restoreResult ?: "{}") } catch (_: Exception) { JSONObject() }
                                        val restoreStatus = result.optString("status", "restore-error")
                                        val missing = result.optInt("missing", 0)
                                        if (shouldRetryRestore(restoreStatus, attempt, 6)) {
                                            val retryDelay = 500L * attempt
                                            val retry = Runnable {
                                                pendingRestoreRunnable = null
                                                restoreWithRetry(attempt + 1)
                                            }
                                            pendingRestoreRunnable?.let(view::removeCallbacks)
                                            pendingRestoreRunnable = retry
                                            view.postDelayed(retry, retryDelay)
                                        } else {
                                            if (restoreStatus == "restored" || restoreStatus == "no-snapshot-complete") {
                                                val syncPrefs = context.getSharedPreferences("bibipet_sync_state", Context.MODE_PRIVATE)
                                                val completedVersion = syncPrefs.getString("sync_restore_target_version", "").orEmpty().ifBlank { latestVersion }
                                                if (shouldPersistInstalledVersion(restoreStatus, completedVersion)) {
                                                    // Commit installed version and pending-state cleanup as one durable transaction.
                                                    val completionSaved = syncPrefs.edit()
                                                        .putString("loaded_site_version", completedVersion)
                                                        .remove("sync_restore_pending")
                                                        .remove("sync_restore_url")
                                                        .remove("sync_restore_target_version")
                                                        .commit()
                                                    if (completionSaved) {
                                                        installedVersion = completedVersion
                                                        updateReady = false
                                                        status = if (restoreStatus == "restored") "తాజా వెర్షన్ వర్తింపజేసింది; ఫారమ్ వివరాలు, స్క్రోల్ స్థానం తిరిగి పొందబడ్డాయి." else "మునుపటి Restore పూర్తయినట్లు భద్రపరిచిన నిర్ధారణ లభించింది; Pending Sync స్థితిని సరిచేశాం."
                                                    } else {
                                                        updateReady = true
                                                        status = "Restore పూర్తయింది; కానీ Version/ Pending స్థితి నిల్వ కాలేదు. Recovery సమాచారం అలాగే ఉంచాం."
                                                    }
                                                } else {
                                                    updateReady = true
                                                    status = "Restore పూర్తయింది; Version నిర్ధారణ అందలేదు. Pending Recovery‌ను అలాగే ఉంచాం."
                                                }
                                            } else if (restoreStatus == "snapshot-conflict") {
                                                updateReady = true
                                                status = "Primary, Backup Snapshot‌ల మధ్య Conflict ఉంది. ఏ కాపీని తొలగించలేదు; Pending Recovery అలాగే ఉంచాం. పరిశీలించి మళ్లీ ప్రయత్నించండి."
                                            } else if (restoreStatus == "no-snapshot-unverified") {
                                                updateReady = true
                                                status = "Pending Recovery ఉంది కానీ Snapshot లేదా Restore పూర్తి నిర్ధారణ లేదు. Pending స్థితిని తొలగించలేదు; వివరాలు భద్రంగా ఉంచాం."
                                            } else if (restoreStatus == "cleanup-pending") {
                                                updateReady = true
                                                status = "ఫారమ్ వివరాలు తిరిగి వచ్చాయి; Snapshot cleanup నిర్ధారణ కాలేదు. Recovery స్థితి అలాగే ఉంచాం."
                                            } else if (restoreStatus == "partial") {
                                                updateReady = true
                                                status = "కొత్త వెర్షన్ పేజీ తెరచింది; $missing ఫీల్డ్‌లు ఇంకా సిద్ధంగా లేవు. సేవ్ చేసిన వివరాలు అలాగే ఉన్నాయి. మళ్లీ Apply ప్రయత్నించండి."
                                            } else {
                                                updateReady = true
                                                status = "పునరుద్ధరణ స్థితి ($restoreStatus) నిర్ధారించబడలేదు. సేవ్ చేసిన వివరాలు అలాగే ఉన్నాయి. మళ్లీ Apply ప్రయత్నించండి."
                                            }
                                            pendingApply = false
                                            restoreInProgress = restoreStatus == "cleanup-pending"
                                            pendingRestoreRunnable = null
                                        }
                                    }
                                }
                                val initialRetry = Runnable {
                                    pendingRestoreRunnable = null
                                    restoreWithRetry(1)
                                }
                                pendingRestoreRunnable?.let(view::removeCallbacks)
                                pendingRestoreRunnable = initialRetry
                                view.postDelayed(initialRetry, 1000L)
                            }
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onShowFileChooser(webView: WebView?, filePathCallback: ValueCallback<Array<Uri>>?, fileChooserParams: FileChooserParams?): Boolean {
                            if (filePathCallback == null) return false
                            return hostActivity?.openPhotoChooser(filePathCallback, fileChooserParams) ?: run { filePathCallback.onReceiveValue(null); true }
                        }
                    }
                    webViewRef = this
                    hostActivity?.activeWebView = this
                    val syncPrefs = context.getSharedPreferences("bibipet_sync_state", Context.MODE_PRIVATE)
                    val hasPendingRestore = syncPrefs.getBoolean("sync_restore_pending", false)
                    val recoveryUrl = syncPrefs.getString("sync_restore_url", BIBIPET_WEBSITE_URL).orEmpty()
                    val safeRecoveryUrl = isOfficialHttpsOrigin(recoveryUrl, BIBIPET_WEBSITE_URL)
                    val restoredHistory = savedInstanceState?.let { restoreState(it) }
                    if (restoredHistory == null) {
                        loadUrl(if (hasPendingRestore && safeRecoveryUrl) recoveryUrl else BIBIPET_WEBSITE_URL)
                    }
                }
            },
            onRelease = { released ->
                cancelPendingWebViewCallbacks?.invoke()
                cancelPendingWebViewCallbacks = null
                if (webViewRef === released) webViewRef = null
                hostActivity?.releaseWebView(released)
            },
            modifier = Modifier.fillMaxSize()
        )
        }
        }
    }

    LaunchedEffect(syncBusy) {
        if (syncBusy) {
            try {
                val result = withContext(Dispatchers.IO) {
                    VersionSyncHttp.client.newCall(Request.Builder().url(VERSION_URL)
                        .header("Cache-Control", "no-cache").build()).execute().use { response ->
                        parseSiteVersion(readVersionResponse(response))
                            ?: error("Version API response invalid or unavailable (HTTP ${response.code})")
                    }
                }
                val hasPendingRecovery = context.getSharedPreferences("bibipet_sync_state", Context.MODE_PRIVATE).getBoolean("sync_restore_pending", false)
                latestVersion = result.ifBlank { latestVersion }
                updateReady = hasPendingRecovery || (result.isNotBlank() && result != installedVersion)
                lastSyncTime = java.text.SimpleDateFormat("dd-MM-yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                status = if (hasPendingRecovery) "మునుపటి Recovery Pending‌లో ఉంది. Apply నొక్కితే అదే Recovery కొనసాగుతుంది." else if (updateReady) "కొత్త వెర్షన్ సిద్ధంగా ఉంది. Apply నొక్కితే పేజీ తాజా అవుతుంది." else "మీరు తాజా వెర్షన్‌లో ఉన్నారు."
            } catch (_: Exception) {
                status = "Sync విఫలమైంది. Internet కనెక్షన్ తనిఖీ చేసి మళ్లీ ప్రయత్నించండి."
            } finally {
                syncBusy = false
            }
        }
    }
}
