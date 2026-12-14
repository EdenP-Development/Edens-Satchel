package com.playereden.edensatchel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.playereden.edensatchel.core.*

private fun CreativeKind.label():String=when(this) {
    CreativeKind.CHARACTER->"Characters"
    CreativeKind.CREATURE->"Miniatures and creatures"
    CreativeKind.PROP->"Items and props"
    CreativeKind.TOKEN->"Tokens and markers"
    CreativeKind.OTHER->"Other creations"
}

@Composable
internal fun CreativeCollectionScreen(collection:CreativeCollection,active:Boolean,writable:Boolean,busy:Boolean,notice:String,
    onChange:(CreativeCollection)->Unit,onReload:()->Unit,
    imageBusy:Boolean,imageNotice:String,imageResult:CreativeImageRef?,
    onChooseImage:()->Unit,onConsumeImage:()->Unit,
    onThumbnail:(CreativeImageRef,(android.graphics.Bitmap?)->Unit)->Unit,onBack:()->Unit) {
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var kindName by rememberSaveable { mutableStateOf(CreativeKind.OTHER.name) }
    var notes by rememberSaveable { mutableStateOf("") }
    var imageDigest by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var removeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var discard by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val enabled=active&&writable&&!busy&&!imageBusy
    LaunchedEffect(imageResult,editing) {
        if(imageResult!=null) {
            if(editing) imageDigest=imageResult.sha256
            onConsumeImage()
        }
    }
    fun candidate(id:Long):CreativeAsset?=runCatching {
        CreativeAsset(id,name.trim(),CreativeKind.valueOf(kindName),notes,imageDigest?.let(::CreativeImageRef),collection.entries.firstOrNull { it.id==id }?.properties.orEmpty())
    }.getOrNull()
    LaunchedEffect(busy,collection,pendingId,writable) {
        val id=pendingId
        if(!busy&&id!=null) {
            if(writable&&collection.entries.any { it==candidate(id) }) editing=false
            pendingId=null
        }
    }
    fun start(asset:CreativeAsset?) {
        selected=asset?.id;name=asset?.name.orEmpty();kindName=(asset?.kind?:CreativeKind.OTHER).name
        notes=asset?.notes.orEmpty();imageDigest=asset?.image?.sha256;editing=true
    }
    fun back() { if(!busy&&!imageBusy) { if(editing) discard=true else onBack() } }
    BackHandler { back() }
    OutlinedButton(onClick={back()},enabled=!busy&&!imageBusy,modifier=Modifier.heightIn(min=48.dp)) { Text(if(editing) "Cancel editing" else "Back to Satchel") }
    Text("Creative collection",style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics { heading() })
    Text(if(busy) "Loading or saving collection…" else notice,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
    if(!writable&&!busy) OutlinedButton(onClick=onReload,enabled=active,modifier=Modifier.heightIn(min=48.dp)) { Text("Reload collection") }
    if(discard) AlertDialog(onDismissRequest={discard=false},title={Text("Discard unsaved edits?")},
        text={Text("Saved collection entries will not change.")},
        confirmButton={TextButton(onClick={discard=false;editing=false;pendingId=null}) { Text("Discard") }},
        dismissButton={TextButton(onClick={discard=false}) { Text("Keep editing") }})
    collection.entries.firstOrNull { it.id==removeId }?.let { asset ->
        AlertDialog(onDismissRequest={removeId=null},title={Text("Remove collection entry?")},
            text={Text("Remove "+asset.name+" from the collection. Shared image content will not be deleted.")},
            confirmButton={TextButton(onClick={onChange(collection.remove(asset.id));removeId=null},enabled=enabled) { Text("Remove") }},
            dismissButton={TextButton(onClick={removeId=null}) { Text("Cancel") }})
    }
    if(editing) {
        Text(if(selected==null) "New creation" else "Edit creation",style=MaterialTheme.typography.titleLarge)
        OutlinedTextField(name,{name=it.take(80)},label={Text("Name")},singleLine=true,enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("creation-name"))
        Box {
            OutlinedButton(onClick={expanded=true},enabled=enabled,modifier=Modifier.heightIn(min=48.dp).testTag("creation-kind")) { Text(CreativeKind.valueOf(kindName).label()) }
            DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
                CreativeKind.values().forEach { kind -> DropdownMenuItem(text={Text(kind.label())},onClick={kindName=kind.name;expanded=false}) }
            }
        }
        OutlinedTextField(notes,{notes=it.take(512)},label={Text("Notes")},enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("creation-notes"))
        imageDigest?.let { CreativeThumbnail(CreativeImageRef(it),onThumbnail) }
        OutlinedButton(onClick=onChooseImage,enabled=enabled,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("choose-creation-image")) {
            Text(if(imageDigest==null) "Choose image" else "Replace image")
        }
        if(imageDigest!=null) TextButton(onClick={imageDigest=null},enabled=enabled,modifier=Modifier.heightIn(min=48.dp)) { Text("Detach image") }
        if(imageNotice.isNotEmpty()) Text(imageNotice,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
        Text("Images are copied locally. Save creation to attach; unused copies are retained for now.")
        val asset=candidate(selected?:collection.nextId)
        val updated=asset?.let { runCatching {
            if(selected==null) collection.add(it.name,it.kind,it.notes,it.image,it.properties) else collection.update(it)
        }.getOrNull() }
        if(updated==null) Text("Enter a valid creation name.")
        Button(onClick={if(updated!=null&&asset!=null) { pendingId=asset.id;onChange(updated) }},
            enabled=enabled&&updated!=null&&pendingId==null,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("save-creation")) { Text("Save creation") }
    } else {
        Text("Keep your personal characters, miniatures, props and markers together.")
        Button(onClick={start(null)},enabled=enabled&&collection.entries.size<128,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("new-creation")) { Text("New creation") }
        OutlinedTextField(search,{search=it.take(80)},label={Text("Find creations")},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("creation-search"))
        val shown=collection.entries.filter { search.isBlank()||it.name.contains(search.trim(),ignoreCase=true)||it.kind.label().contains(search.trim(),ignoreCase=true) }
        if(shown.isEmpty()&&!busy&&writable) Text(if(collection.entries.isEmpty()) "Your collection is empty." else "No matching creations.")
        CreativeKind.values().forEach { kind ->
            val items=shown.filter { it.kind==kind }
            if(items.isNotEmpty()) Text(kind.label(),style=MaterialTheme.typography.titleMedium,modifier=Modifier.semantics { heading() })
            items.forEach { asset ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text(asset.name,style=MaterialTheme.typography.titleLarge)
                        if(asset.notes.isNotEmpty()) Text(asset.notes)
                        asset.image?.let { CreativeThumbnail(it,onThumbnail) } ?: Text("No image attached")
                        OutlinedButton(onClick={start(asset)},enabled=enabled,modifier=Modifier.heightIn(min=48.dp).testTag("edit-creation-"+asset.id)) { Text("Edit creation") }
                        TextButton(onClick={removeId=asset.id},enabled=enabled,modifier=Modifier.heightIn(min=48.dp).testTag("remove-creation-"+asset.id)) { Text("Remove creation") }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreativeThumbnail(ref:CreativeImageRef,load:(CreativeImageRef,(android.graphics.Bitmap?)->Unit)->Unit) {
    var bitmap by remember(ref) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var finished by remember(ref) { mutableStateOf(false) }
    DisposableEffect(ref) {
        var disposed=false
        load(ref) { value -> if(!disposed) { bitmap=value;finished=true } }
        onDispose { disposed=true }
    }
    val current=bitmap
    if(current!=null) Image(current.asImageBitmap(),contentDescription="Creation image",
        contentScale=ContentScale.Fit,modifier=Modifier.fillMaxWidth().height(144.dp).testTag("creation-image-preview"))
    else Text(if(finished) "Image unavailable. Reference retained." else "Loading image…")
}
