package com.playereden.edensatchel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.playereden.edensatchel.core.*

@Composable
internal fun EncounterScreen(encounter:Encounter,active:Boolean,writable:Boolean,busy:Boolean,notice:String,
    onChange:(Encounter)->Unit,onReload:()->Unit,onBack:()->Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var initiative by rememberSaveable { mutableStateOf("0") }
    var pendingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var removeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var stopConfirm by rememberSaveable { mutableStateOf(false) }
    var discard by rememberSaveable { mutableStateOf(false) }
    val enabled=active&&writable&&!busy
    val running=encounter.round>0
    fun candidate(id:Long):EncounterParticipant?=runCatching {
        EncounterParticipant(id,name.trim(),initiative.toInt())
    }.getOrNull()
    LaunchedEffect(busy,encounter,pendingId,writable) {
        val id=pendingId
        if(!busy&&id!=null) {
            if(writable&&encounter.participants.any { it==candidate(id) }) editing=false
            pendingId=null
        }
    }
    fun start(item:EncounterParticipant?) {
        selected=item?.id;name=item?.name.orEmpty();initiative=(item?.initiative?:0).toString();editing=true
    }
    fun back() { if(!busy) { if(editing) discard=true else onBack() } }
    BackHandler { back() }
    OutlinedButton(onClick={back()},enabled=!busy,modifier=Modifier.heightIn(min=48.dp)) { Text(if(editing) "Cancel editing" else "Back to Satchel") }
    Text("Initiative tracker",style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics { heading() })
    Text(if(busy) "Loading or saving encounter…" else notice,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
    if(!writable&&!busy) OutlinedButton(onClick=onReload,enabled=active,modifier=Modifier.heightIn(min=48.dp)) { Text("Reload encounter") }
    if(discard) AlertDialog(onDismissRequest={discard=false},title={Text("Discard unsaved edits?")},
        text={Text("Saved participants will not change.")},
        confirmButton={TextButton(onClick={discard=false;editing=false;pendingId=null}) { Text("Discard") }},
        dismissButton={TextButton(onClick={discard=false}) { Text("Keep editing") }})
    if(stopConfirm) AlertDialog(onDismissRequest={stopConfirm=false},title={Text("End encounter?")},
        text={Text("Reset the round and current turn. Keep all participants and initiative values.")},
        confirmButton={TextButton(onClick={onChange(encounter.stop());stopConfirm=false},enabled=enabled) { Text("End encounter") }},
        dismissButton={TextButton(onClick={stopConfirm=false}) { Text("Cancel") }})
    encounter.participants.firstOrNull { it.id==removeId }?.let { item ->
        AlertDialog(onDismissRequest={removeId=null},title={Text("Remove participant?")},text={Text(item.name)},
            confirmButton={TextButton(onClick={onChange(encounter.remove(item.id));removeId=null},enabled=enabled&&!running) { Text("Remove") }},
            dismissButton={TextButton(onClick={removeId=null}) { Text("Cancel") }})
    }
    if(editing) {
        Text(if(selected==null) "New participant" else "Edit participant",style=MaterialTheme.typography.titleLarge)
        OutlinedTextField(name,{name=it.take(80)},label={Text("Participant name")},singleLine=true,enabled=enabled&&!running,modifier=Modifier.fillMaxWidth().testTag("participant-name"))
        OutlinedTextField(initiative,{initiative=it.take(7)},label={Text("Initiative")},singleLine=true,enabled=enabled&&!running,
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Text),modifier=Modifier.fillMaxWidth().testTag("participant-initiative"))
        val item=candidate(selected?:encounter.nextId)
        val updated=item?.let { runCatching {
            if(selected==null) encounter.add(it.name,it.initiative) else encounter.update(it)
        }.getOrNull() }
        if(updated==null) Text("Enter a valid name and initiative from -999999 to 999999.")
        Button(onClick={if(updated!=null&&item!=null) { pendingId=item.id;onChange(updated) }},
            enabled=enabled&&!running&&updated!=null&&pendingId==null,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("save-participant")) { Text("Save participant") }
    } else {
        Text("Manage turns for any tabletop game. Roll your own dice or enter initiative manually.")
        val order=encounter.ordered()
        if(running) {
            Text("Round "+encounter.round,style=MaterialTheme.typography.headlineSmall,modifier=Modifier.testTag("encounter-round"))
            Text("Current turn: "+order.first { it.id==encounter.activeId }.name,
                modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite }.testTag("encounter-current"))
            val previous=runCatching { encounter.previous() }.getOrNull()
            val next=runCatching { encounter.advance() }.getOrNull()
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick={previous?.let(onChange)},enabled=enabled&&previous!=null&&previous!=encounter,modifier=Modifier.weight(1f).heightIn(min=48.dp).testTag("previous-turn")) { Text("Previous") }
                Button(onClick={next?.let(onChange)},enabled=enabled&&next!=null,modifier=Modifier.weight(1f).heightIn(min=48.dp).testTag("next-turn")) { Text("Next turn") }
            }
            OutlinedButton(onClick={stopConfirm=true},enabled=enabled,modifier=Modifier.heightIn(min=48.dp).testTag("stop-encounter")) { Text("End encounter") }
        } else {
            Button(onClick={start(null)},enabled=enabled&&encounter.participants.size<64,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("new-participant")) { Text("New participant") }
            Button(onClick={onChange(encounter.begin())},enabled=enabled&&order.isNotEmpty(),modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("begin-encounter")) { Text("Begin encounter") }
            if(order.isEmpty()&&!busy&&writable) Text("No participants yet.")
        }
        Text("Turn order",style=MaterialTheme.typography.titleMedium,modifier=Modifier.semantics { heading() })
        order.forEach { item ->
            val current=running&&item.id==encounter.activeId
            Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=if(current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(item.name,style=MaterialTheme.typography.titleLarge)
                    Text("Initiative: "+item.initiative)
                    if(current) Text("Current participant",modifier=Modifier.testTag("active-participant-"+item.id))
                    if(!running) {
                        OutlinedButton(onClick={start(item)},enabled=enabled,modifier=Modifier.heightIn(min=48.dp).testTag("edit-participant-"+item.id)) { Text("Edit participant") }
                        TextButton(onClick={removeId=item.id},enabled=enabled,modifier=Modifier.heightIn(min=48.dp).testTag("remove-participant-"+item.id)) { Text("Remove participant") }
                    }
                }
            }
        }
    }
}
