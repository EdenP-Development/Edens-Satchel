package com.playereden.edensatchel

import android.content.Context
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
}
@Composable
internal fun AuthoringScreen(onBack:()->Unit) {
    val context=LocalContext.current
    val clipboard=LocalClipboardManager.current
    var selected by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Generation instructions") }
    val content=remember(selected,context) { runCatching { AuthoringKit.read(context,AuthoringKit.files.getValue(selected)) }.getOrNull() }
    OutlinedButton(onClick=onBack,modifier=Modifier.heightIn(min=48.dp)) { Text("Back to adventures") }
    Text("Adventure authoring kit",style=MaterialTheme.typography.headlineMedium)
    Text("Create adventures with your own tools. These resources work offline. Satchel does not send your content to an AI service.")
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
