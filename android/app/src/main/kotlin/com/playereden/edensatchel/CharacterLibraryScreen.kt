package com.playereden.edensatchel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.playereden.edensatchel.core.*

@Composable
internal fun CharacterLibraryScreen(library:CharacterLibrary,active:Boolean,writable:Boolean,busy:Boolean,notice:String,
    onChange:(CharacterLibrary)->Unit,onReload:()->Unit,onBack:()->Unit) {
    var selected by remember { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var attributes by remember { mutableStateOf<List<Pair<String,String>>>(emptyList()) }
    val enabled=active&&writable&&!busy
    fun start(sheet:CharacterSheet?) {
        selected=sheet?.id
        name=sheet?.name.orEmpty()
        description=sheet?.description.orEmpty()
        notes=sheet?.notes.orEmpty()
        attributes=sheet?.attributes?.map { it.label to it.value }?:emptyList()
        editing=true
    }
    fun back() { if(!busy) { if(editing) editing=false else onBack() } }
    BackHandler { back() }
    OutlinedButton(onClick={back()},enabled=!busy,modifier=Modifier.heightIn(min=48.dp)) { Text(if(editing) "Cancel editing" else "Back to Satchel") }
    Text("Character library",style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics { heading() })
    Text(if(busy) "Loading or saving characters…" else notice,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
    if(!writable&&!busy) OutlinedButton(onClick=onReload,enabled=active,modifier=Modifier.heightIn(min=48.dp)) { Text("Reload characters") }
    if(editing) {
        Text(if(selected==null) "New character" else "Edit character",style=MaterialTheme.typography.titleLarge)
        OutlinedTextField(name,{name=it.take(80)},label={Text("Name")},singleLine=true,enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("character-name"))
        OutlinedTextField(description,{description=it.take(512)},label={Text("Description")},enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("character-description"))
        OutlinedTextField(notes,{notes=it.take(2048)},label={Text("Notes")},enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("character-notes"))
        attributes.forEachIndexed { i,pair ->
            OutlinedTextField(pair.first,{v->attributes=attributes.mapIndexed { j,p->if(i==j) v.take(48) to p.second else p }},label={Text("Attribute "+(i+1))},singleLine=true,enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("attribute-label-$i"))
            OutlinedTextField(pair.second,{v->attributes=attributes.mapIndexed { j,p->if(i==j) p.first to v.take(120) else p }},label={Text("Value")},singleLine=true,enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("attribute-value-$i"))
            TextButton(onClick={attributes=attributes.filterIndexed { j,_->i!=j }},enabled=enabled,modifier=Modifier.heightIn(min=48.dp)) { Text("Remove attribute "+(i+1)) }
        }
        OutlinedButton(onClick={attributes=attributes+("" to "")},enabled=enabled&&attributes.size<16,modifier=Modifier.heightIn(min=48.dp).testTag("add-attribute")) { Text("Add attribute") }
        val candidate=runCatching {
            CharacterSheet(selected?:library.nextId,name.trim(),description,notes,attributes.map { CharacterAttribute(it.first.trim(),it.second) })
        }.getOrNull()
        val updated= candidate?.let { sheet -> runCatching {
            if(selected==null) library.add(sheet.name).update(sheet) else library.update(sheet)
        }.getOrNull() }
        if(updated==null) Text("Enter a valid name and unique attribute labels.")
        Button(onClick={updated?.let(onChange);editing=false},enabled=enabled&&updated!=null,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("save-character")) { Text("Save character") }
    } else {
        Text("Create your own sheets. No ruleset or campaign required.")
        Button(onClick={start(null)},enabled=enabled&&library.entries.size<32,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("new-character")) { Text("New character") }
        if(library.entries.isEmpty()&&!busy&&writable) Text("No characters yet.")
        library.entries.forEach { sheet ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(sheet.name,style=MaterialTheme.typography.titleLarge)
                    if(sheet.description.isNotEmpty()) Text(sheet.description)
                    sheet.attributes.forEach { Text(it.label+": "+it.value) }
                    if(sheet.notes.isNotEmpty()) Text(sheet.notes)
                    OutlinedButton(onClick={start(sheet)},enabled=enabled,modifier=Modifier.heightIn(min=48.dp).testTag("edit-character-"+sheet.id)) { Text("Edit character") }
                }
            }
        }
    }
}
