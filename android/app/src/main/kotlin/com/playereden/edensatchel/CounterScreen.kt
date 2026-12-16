package com.playereden.edensatchel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.playereden.edensatchel.core.*

@Composable
internal fun CounterScreen(board: CounterBoard, active: Boolean, writable: Boolean, busy: Boolean,
    onChange: (CounterBoard)->Unit, onBack: ()->Unit) {
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var initial by remember { mutableStateOf("0") }
    var remove by remember { mutableStateOf<TableCounter?>(null) }
    val enabled=active && writable && !busy
    BackHandler(onBack=onBack)
    OutlinedButton(onClick=onBack,modifier=Modifier.heightIn(min=48.dp)) { Text("Back to Satchel") }
    Text("Tabletop counters",style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics { heading() })
    Text("Track anything. No campaign required.")
    Text(if(busy) "Saving or loading counters…" else if(!writable) "Counter storage unavailable. Existing data protected." else "Saved locally.",modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
    Button(onClick={name="";initial="0";adding=true},enabled=enabled&&board.entries.size<24,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("add-counter")) { Text("New counter") }
    if(board.entries.isEmpty()) Text("No counters yet. Add health, gold, turns or your own tracker.")
    board.entries.forEach { item ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(item.name,style=MaterialTheme.typography.titleLarge)
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick={onChange(board.adjust(item.id,-1))},enabled=enabled&&item.value> -999999,modifier=Modifier.heightIn(min=48.dp).semantics { contentDescription="Decrease counter ${item.id}" }) { Text("−") }
                    Text(item.value.toString(),style=MaterialTheme.typography.headlineMedium,modifier=Modifier.weight(1f).testTag("counter-value-${item.id}"))
                    OutlinedButton(onClick={onChange(board.adjust(item.id,1))},enabled=enabled&&item.value<999999,modifier=Modifier.heightIn(min=48.dp).semantics { contentDescription="Increase counter ${item.id}" }) { Text("+") }
                }
                TextButton(onClick={remove=item},enabled=enabled,modifier=Modifier.heightIn(min=48.dp)) { Text("Remove ${item.name}") }
            }
        }
    }
    if(adding) AlertDialog(onDismissRequest={adding=false},title={Text("New counter")},text={
        Column {
            OutlinedTextField(value=name,onValueChange={name=it.take(48)},label={Text("Name")},singleLine=true,modifier=Modifier.testTag("counter-name"))
            OutlinedTextField(value=initial,onValueChange={initial=it.take(8)},label={Text("Starting value")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.testTag("counter-initial"))
        }
    },confirmButton={TextButton(enabled=enabled&&name.isNotBlank()&&name.none{it.isISOControl()}&&initial.toIntOrNull()?.let{it in -999999..999999}==true,onClick={onChange(board.add(name,initial.toInt()));adding=false}) { Text("Create") }},dismissButton={TextButton(onClick={adding=false}) { Text("Cancel") }})
    remove?.let { item ->
        AlertDialog(onDismissRequest={remove=null},title={Text("Remove counter?")},text={Text(item.name)},confirmButton={TextButton(enabled=enabled,onClick={onChange(board.remove(item.id));remove=null}) { Text("Remove") }},dismissButton={TextButton(onClick={remove=null}) { Text("Cancel") }})
    }
}
