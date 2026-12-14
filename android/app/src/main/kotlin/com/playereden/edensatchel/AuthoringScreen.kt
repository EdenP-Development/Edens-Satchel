package com.playereden.edensatchel

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp

internal object AuthoringKit {
    val files=linkedMapOf(
        "Authoring guide" to "authoring/README.md",
        "Generation instructions" to "authoring/GENERATE.md",
        "Repair instructions" to "authoring/REPAIR.md",
        "Exchange contract" to "docs/ADVENTURE_EXCHANGE_V1.md",
        "JSON schema" to "authoring/adventure-v1.schema.json",
        "The Lost Coin example" to "examples/adventures/lost-coin.json",
        "The Bridge Bell example" to "examples/adventures/bridge-bell.json"
    )
    fun read(context:Context,path:String):String {
        require(path in files.values)
        return context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
    fun bundle(context:Context):ByteArray {
        val text=buildString {
            append("Eden's Satchel — Adventure Authoring Kit v1\n")
            append("Reference resources follow. Use the generation or repair instructions as appropriate. Return only the adventure JSON, not this bundle. No player data is included.\n")
            files.forEach { (_,path) ->
                append("\n===== BEGIN ");append(path);append(" =====\n")
                append(read(context,path))
                append("\n===== END ");append(path);append(" =====\n")
            }
        }
        val bytes=text.toByteArray(Charsets.UTF_8)
        require(bytes.size<=262144)
        return bytes
    }
    fun writeVerified(context:Context,uri:android.net.Uri):Boolean = try {
        val bytes=bundle(context)
        val resolver=context.contentResolver
        val output=resolver.openOutputStream(uri,"wt") ?: error("No output")
        output.use { it.write(bytes);it.flush() }
        val readback=resolver.openInputStream(uri)?.use { input ->
            val buffer=ByteArray(bytes.size+1)
            var total=0
            while(total<buffer.size) {
                val count=input.read(buffer,total,buffer.size-total)
                if(count<0)break
                require(count>0)
                total+=count
            }
            buffer.copyOf(total)
        }
        readback!=null&&readback.contentEquals(bytes)
    }catch(_:Exception){false}
}
@Composable
internal fun AuthoringScreen(onBack:()->Unit) {
    val context=LocalContext.current
    val clipboard=LocalClipboardManager.current
    val scope=rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if(uri==null) {
            exporting=false
            notice="Authoring kit export cancelled."
        } else {
            exporting=true
            scope.launch {
                val verified=withContext(Dispatchers.IO) { AuthoringKit.writeVerified(context.applicationContext,uri) }
                exporting=false
                notice=if(verified) "Authoring kit exported and verified." else "Export could not be verified. Do not rely on this file."
            }
        }
    }
    androidx.activity.compose.BackHandler(enabled=exporting) { }
    var selected by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Generation instructions") }
    val content=remember(selected,context) { runCatching { AuthoringKit.read(context,AuthoringKit.files.getValue(selected)) }.getOrNull() }
    OutlinedButton(onClick=onBack,enabled=!exporting,modifier=Modifier.heightIn(min=48.dp)) { Text("Back to adventures") }
    Text("Adventure authoring kit",style=MaterialTheme.typography.headlineMedium)
    Text("Create adventures with your own tools. These resources work offline. Satchel does not send your content to an AI service.")
    Button(onClick={
        exporting=true
        notice=""
        try { picker.launch("Eden-Satchel-Authoring-v1.txt") }
        catch(_:Exception) { exporting=false;notice="Unable to open export destination." }
    },enabled=!exporting,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("export-authoring-kit")) { Text("Export complete authoring kit") }
    Text("Includes reference documents and examples only. No personal records.")
    if(exporting) LinearProgressIndicator(Modifier.fillMaxWidth())
    if(notice.isNotEmpty()) Text(notice)
    AuthoringKit.files.keys.forEach { name ->
        OutlinedButton(onClick={selected=name},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("authoring-"+name)) {
            Text(if(selected==name) "Selected: "+name else name)
        }
    }
    Text(selected,style=MaterialTheme.typography.titleLarge)
    if(content==null) Text("Resource unavailable.")
    else {
        Button(onClick={clipboard.setText(AnnotatedString(content))},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("copy-authoring-resource")) { Text("Copy selected resource") }
        Text(content,style=MaterialTheme.typography.bodyMedium)
    }
}
