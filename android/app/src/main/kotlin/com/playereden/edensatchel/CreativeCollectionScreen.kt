package com.playereden.edensatchel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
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
    imageBusy:Boolean,imageNotice:String,imageResult:CreativeImageAttachment?,
    onChooseImage:(String)->Unit,onCaptureImage:(String)->Unit,onConsumeImage:(String)->Unit,
    onThumbnail:(CreativeImageRef,(android.graphics.Bitmap?)->Unit)->Unit,
    playerPresets:PlayerPresets,presetsBusy:Boolean,presetsWritable:Boolean,presetsNotice:String,
    onPresetsChange:(PlayerPresets)->Unit,onPresetsReload:()->Unit,onBack:()->Unit) {
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var draftId by rememberSaveable { mutableStateOf(java.util.UUID.randomUUID().toString()) }
    var name by rememberSaveable { mutableStateOf("") }
    var kindName by rememberSaveable { mutableStateOf(CreativeKind.OTHER.name) }
    var notes by rememberSaveable { mutableStateOf("") }
    var imageDigest by rememberSaveable { mutableStateOf<String?>(null) }
    var properties by rememberSaveable(stateSaver=listSaver<List<Pair<String,String>>,String>(
        save={ list->list.flatMap { listOf(it.first,it.second) } },
        restore={ list->list.chunked(2).map { it[0] to it[1] } }
    )) { mutableStateOf(emptyList<Pair<String,String>>()) }
    var presetOpen by remember { mutableStateOf(false) }
    var savePresetOpen by rememberSaveable { mutableStateOf(false) }
    var presetName by rememberSaveable { mutableStateOf("") }
    var pendingPresetName by rememberSaveable { mutableStateOf<String?>(null) }
    var removePresetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var managePresets by rememberSaveable { mutableStateOf(false) }
    val canWritePresets=active&&presetsWritable&&!presetsBusy&&!busy&&!imageBusy
    LaunchedEffect(presetsBusy,presetsNotice,playerPresets,pendingPresetName) {
        if(!presetsBusy&&pendingPresetName!=null) {
            if(presetsNotice=="Preset saved locally."&&playerPresets.entries.any { it.name==pendingPresetName }) savePresetOpen=false
            pendingPresetName=null
        }
    }
    var pendingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var removeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var discard by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val enabled=active&&writable&&!busy&&!imageBusy
    LaunchedEffect(imageResult,editing,draftId) {
        if(imageResult!=null) {
            if(editing&&draftId==imageResult.draftId) imageDigest=imageResult.ref.sha256
            onConsumeImage(imageResult.requestId)
        }
    }
    fun candidate(id:Long):CreativeAsset?=runCatching {
        CreativeAsset(id,name.trim(),CreativeKind.valueOf(kindName),notes,imageDigest?.let(::CreativeImageRef),properties.map { CreativeProperty(it.first.trim(),it.second) })
    }.getOrNull()
    LaunchedEffect(busy,collection,pendingId,writable) {
        val id=pendingId
        if(!busy&&id!=null) {
            if(writable&&collection.entries.any { it==candidate(id) }) editing=false
            pendingId=null
        }
    }
    fun start(asset:CreativeAsset?) {
        draftId=java.util.UUID.randomUUID().toString()
        selected=asset?.id;name=asset?.name.orEmpty();kindName=(asset?.kind?:CreativeKind.OTHER).name
        notes=asset?.notes.orEmpty();imageDigest=asset?.image?.sha256
        properties=asset?.properties.orEmpty().map { it.label to it.value };editing=true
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
    if(savePresetOpen) {
        val proposed=runCatching { playerPresets.add(presetName,properties.map { CreativeProperty(it.first.trim(),it.second) }) }.getOrNull()
        AlertDialog(onDismissRequest={if(!presetsBusy)savePresetOpen=false},title={Text("Save reusable preset")},
            text={Column {
                Text("Copy these property names and current values. Existing creations will not change.")
                OutlinedTextField(presetName,{presetName=it.take(80)},label={Text("Preset name")},singleLine=true,enabled=!presetsBusy,modifier=Modifier.testTag("custom-preset-name"))
                if(proposed==null) Text("Use a unique name and valid properties.")
                Text(presetsNotice)
            }},
            confirmButton={TextButton(onClick={if(proposed!=null) { pendingPresetName=presetName.trim();onPresetsChange(proposed) }},
                enabled=canWritePresets&&proposed!=null&&pendingPresetName==null,modifier=Modifier.testTag("confirm-save-preset")) { Text("Save preset") }},
            dismissButton={TextButton(onClick={savePresetOpen=false},enabled=!presetsBusy) { Text("Cancel") }})
    }
    playerPresets.entries.firstOrNull { it.id==removePresetId }?.let { preset ->
        AlertDialog(onDismissRequest={removePresetId=null},title={Text("Remove preset?")},
            text={Text("Existing creations keep their copied properties.")},
            confirmButton={TextButton(onClick={onPresetsChange(playerPresets.remove(preset.id));removePresetId=null},enabled=canWritePresets) { Text("Remove preset") }},
            dismissButton={TextButton(onClick={removePresetId=null}) { Text("Cancel") }})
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
        OutlinedButton(onClick={onChooseImage(draftId)},enabled=enabled,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("choose-creation-image")) {
            Text(if(imageDigest==null) "Choose image" else "Replace image")
        }
        OutlinedButton(onClick={onCaptureImage(draftId)},enabled=enabled,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("capture-creation-image")) {
            Text("Take photo")
        }
        if(imageDigest!=null) TextButton(onClick={imageDigest=null},enabled=enabled,modifier=Modifier.heightIn(min=48.dp)) { Text("Detach image") }
        if(imageNotice.isNotEmpty()) Text(imageNotice,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
        Text("Images are copied locally. Save creation to attach; unused copies are retained for now.")
        Text("Properties and statistics",style=MaterialTheme.typography.titleMedium,modifier=Modifier.semantics { heading() })
        Text("Optional. Add your own values or use a preset. Satchel does not enforce game rules.")
        Box {
            OutlinedButton(onClick={presetOpen=true},enabled=enabled&&properties.size<12,
                modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("creation-preset")) { Text("Apply property preset") }
            DropdownMenu(expanded=presetOpen,onDismissRequest={presetOpen=false}) {
                CreativePreset.values().forEach { preset ->
                    DropdownMenuItem(text={Text(preset.name.lowercase().replaceFirstChar { it.uppercase() })},onClick={
                        val labels=properties.map { it.first.trim().lowercase(java.util.Locale.ROOT) }.toSet()
                        properties=properties+preset.labels.filter { it.lowercase(java.util.Locale.ROOT) !in labels }
                            .take((12-properties.size).coerceAtLeast(0)).map { it to "" }
                        presetOpen=false
                    },modifier=Modifier.testTag("preset-"+preset.name))
                }
            }
        }
        if(playerPresets.entries.isNotEmpty()) {
            Text("Your saved presets",style=MaterialTheme.typography.titleSmall)
            playerPresets.entries.forEach { preset ->
                OutlinedButton(onClick={
                    val used=properties.map { it.first.trim().lowercase(java.util.Locale.ROOT) }.toSet()
                    properties=properties+preset.properties.filter { it.label.trim().lowercase(java.util.Locale.ROOT) !in used }
                        .take((12-properties.size).coerceAtLeast(0)).map { it.label to it.value }
                },enabled=enabled&&properties.size<12,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("apply-player-preset-"+preset.id)) { Text("Apply "+preset.name) }
            }
        }
        properties.forEachIndexed { index,field ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(field.first,{ v->properties=properties.mapIndexed { i,p->if(i==index) v.take(40) to p.second else p } },
                        label={Text("Property name")},enabled=enabled,singleLine=true,modifier=Modifier.fillMaxWidth().testTag("property-label-"+index))
                    OutlinedTextField(field.second,{ v->properties=properties.mapIndexed { i,p->if(i==index) p.first to v.take(80) else p } },
                        label={Text("Value (optional)")},enabled=enabled,singleLine=true,modifier=Modifier.fillMaxWidth().testTag("property-value-"+index))
                    TextButton(onClick={properties=properties.filterIndexed { i,_->i!=index }},enabled=enabled,
                        modifier=Modifier.heightIn(min=48.dp).testTag("remove-property-"+index)) { Text("Remove property") }
                }
            }
        }
        OutlinedButton(onClick={properties=properties+("" to "")},enabled=enabled&&properties.size<12,
            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("add-property")) { Text("Add custom property") }
        Text("${properties.size}/12 properties")
        OutlinedButton(onClick={presetName="";savePresetOpen=true},enabled=canWritePresets&&properties.isNotEmpty()&&playerPresets.entries.size<32,
            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("save-player-preset")) { Text("Save properties as preset") }
        Text(presetsNotice,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
        if(!presetsWritable&&!presetsBusy) OutlinedButton(onClick=onPresetsReload,enabled=active) { Text("Reload presets") }
        val asset=candidate(selected?:collection.nextId)
        val updated=asset?.let { runCatching {
            if(selected==null) collection.add(it.name,it.kind,it.notes,it.image,it.properties) else collection.update(it)
        }.getOrNull() }
        if(updated==null) Text("Enter a valid creation name and unique, nonblank property names. Values may be blank.")
        Button(onClick={if(updated!=null&&asset!=null) { pendingId=asset.id;onChange(updated) }},
            enabled=enabled&&updated!=null&&pendingId==null,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("save-creation")) { Text("Save creation") }
    } else {
        Text("Keep your personal characters, miniatures, props and markers together.")
        OutlinedButton(onClick={managePresets=!managePresets},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("manage-player-presets")) { Text(if(managePresets) "Hide saved presets" else "Manage saved presets") }
        if(managePresets) {
            Text(presetsNotice)
            if(!presetsWritable&&!presetsBusy) OutlinedButton(onClick=onPresetsReload,enabled=active) { Text("Reload presets") }
            if(playerPresets.entries.isEmpty()&&!presetsBusy&&presetsWritable) Text("Save a property configuration while editing a creation.")
            playerPresets.entries.forEach { preset ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(preset.name,style=MaterialTheme.typography.titleMedium)
                        preset.properties.forEach { Text(it.label+": "+it.value.ifEmpty { "Not set" }) }
                        TextButton(onClick={removePresetId=preset.id},enabled=canWritePresets,modifier=Modifier.heightIn(min=48.dp)) { Text("Remove "+preset.name) }
                    }
                }
            }
        }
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
                        asset.properties.forEach { property -> Text(property.label+": "+property.value.ifEmpty { "Not set" }) }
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
