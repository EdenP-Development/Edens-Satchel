package com.playereden.edensatchel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.playereden.edensatchel.core.*

@Composable
internal fun InventoryScreen(inventory:TableInventory,active:Boolean,writable:Boolean,busy:Boolean,notice:String,
    onChange:(TableInventory)->Unit,onReload:()->Unit,onBack:()->Unit) {
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var quantity by rememberSaveable { mutableStateOf("1") }
    var category by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var pendingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var removeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var discard by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    val enabled=active&&writable&&!busy
    fun candidate(id:Long):InventoryItem?=runCatching {
        InventoryItem(id,name.trim(),quantity.toInt(),category.trim(),notes)
    }.getOrNull()
    LaunchedEffect(busy,inventory,pendingId,writable) {
        val id=pendingId
        if(!busy&&id!=null) {
            val expected=candidate(id)
            if(writable&&expected!=null&&inventory.entries.any { it==expected }) editing=false
            pendingId=null
        }
    }
    fun start(item:InventoryItem?) {
        selected=item?.id;name=item?.name.orEmpty();quantity=(item?.quantity?:1).toString()
        category=item?.category.orEmpty();notes=item?.notes.orEmpty();editing=true
    }
    fun back() { if(!busy) { if(editing) discard=true else onBack() } }
    BackHandler { back() }
    OutlinedButton(onClick={back()},enabled=!busy,modifier=Modifier.heightIn(min=48.dp)) { Text(if(editing) "Cancel editing" else "Back to Satchel") }
    Text("Inventory",style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics { heading() })
    Text(if(busy) "Loading or saving inventory…" else notice,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
    if(!writable&&!busy) OutlinedButton(onClick=onReload,enabled=active,modifier=Modifier.heightIn(min=48.dp)) { Text("Reload inventory") }
    if(discard) AlertDialog(onDismissRequest={discard=false},title={Text("Discard unsaved edits?")},
        text={Text("Saved inventory will not change.")},
        confirmButton={TextButton(onClick={discard=false;editing=false;pendingId=null}) { Text("Discard") }},
        dismissButton={TextButton(onClick={discard=false}) { Text("Keep editing") }})
    inventory.entries.firstOrNull { it.id==removeId }?.let { item ->
        AlertDialog(onDismissRequest={removeId=null},title={Text("Delete item?")},
            text={Text("Remove "+item.name+" from this device. This cannot be undone.")},
            confirmButton={TextButton(onClick={onChange(inventory.remove(item.id));removeId=null},enabled=enabled) { Text("Delete") }},
            dismissButton={TextButton(onClick={removeId=null}) { Text("Cancel") }})
    }
    if(editing) {
        Text(if(selected==null) "New item" else "Edit item",style=MaterialTheme.typography.titleLarge)
        OutlinedTextField(name,{name=it.take(80)},label={Text("Item name")},singleLine=true,enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("inventory-name"))
        OutlinedTextField(quantity,{quantity=it.take(6)},label={Text("Quantity")},singleLine=true,enabled=enabled,
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth().testTag("inventory-quantity"))
        OutlinedTextField(category,{category=it.take(48)},label={Text("Category (optional)")},singleLine=true,enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("inventory-category"))
        OutlinedTextField(notes,{notes=it.take(512)},label={Text("Notes")},enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("inventory-notes"))
        val item=candidate(selected?:inventory.nextId)
        val updated=item?.let { runCatching {
            if(selected==null) inventory.add(it.name,it.quantity,it.category,it.notes) else inventory.update(it)
        }.getOrNull() }
        if(updated==null) Text("Enter a valid item name and quantity from 0 to 999999.")
        Button(onClick={if(updated!=null&&item!=null) { pendingId=item.id;onChange(updated) }},
            enabled=enabled&&updated!=null&&pendingId==null,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("save-item")) { Text("Save item") }
    } else {
        Text("Track your own items. No character or campaign required.")
        Button(onClick={start(null)},enabled=enabled&&inventory.entries.size<128,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("new-item")) { Text("New item") }
        OutlinedTextField(search,{search=it.take(80)},label={Text("Find items or categories")},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("inventory-search"))
        val shown=inventory.entries.filter { search.isBlank()||it.name.contains(search.trim(),ignoreCase=true)||it.category.contains(search.trim(),ignoreCase=true) }
        if(shown.isEmpty()&&!busy&&writable) Text(if(inventory.entries.isEmpty()) "Your inventory is empty." else "No matching items.")
        shown.groupBy { it.category }.entries.sortedBy { it.key.lowercase(java.util.Locale.ROOT) }.forEach { (group,items) ->
            Text(group.ifBlank { "Uncategorized" },style=MaterialTheme.typography.titleMedium,modifier=Modifier.semantics { heading() })
            items.forEach { item ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text(item.name,style=MaterialTheme.typography.titleLarge)
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick={onChange(inventory.adjust(item.id,-1))},enabled=enabled&&item.quantity>0,modifier=Modifier.heightIn(min=48.dp).semantics { contentDescription="Decrease item "+item.id }) { Text("−") }
                            Text(item.quantity.toString(),modifier=Modifier.weight(1f).testTag("item-quantity-"+item.id))
                            OutlinedButton(onClick={onChange(inventory.adjust(item.id,1))},enabled=enabled&&item.quantity<999999,modifier=Modifier.heightIn(min=48.dp).semantics { contentDescription="Increase item "+item.id }) { Text("+") }
                        }
                        if(item.notes.isNotEmpty()) Text(item.notes)
                        OutlinedButton(onClick={start(item)},enabled=enabled,modifier=Modifier.heightIn(min=48.dp).testTag("edit-item-"+item.id)) { Text("Edit item") }
                        TextButton(onClick={removeId=item.id},enabled=enabled,modifier=Modifier.heightIn(min=48.dp).testTag("delete-item-"+item.id)) { Text("Delete item") }
                    }
                }
            }
        }
    }
}
