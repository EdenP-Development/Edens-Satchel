package com.playereden.edensatchel

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.playereden.edensatchel.core.*

/** Neutral original engineering fixture. Not the final starter adventure. */
internal object PreviewAdventure {
    val definition=ValidatedAdventure.validate(AdventureDefinition(
        "lantern-road",1,"The Lantern Road","crossroads",
        listOf(AdventureItem("lantern","Lantern")),listOf("helped"),listOf(
            AdventureScene("crossroads","The Crossroads","Dusk settles over the road. A traveler offers a lantern in exchange for help gathering scattered supplies.",false,listOf(
                AdventureChoice("help","Help the traveler","bridge",effects=listOf(AdventureEffect.AdjustItem("lantern",1),AdventureEffect.SetFlag("helped",true))),
                AdventureChoice("walk","Continue alone","bridge"))),
            AdventureScene("bridge","The Old Bridge","A dark passage runs beneath the bridge. The main road remains open.",false,listOf(
                AdventureChoice("passage","Light the lantern and explore","sanctuary",conditions=listOf(AdventureCondition.HasItem("lantern",1))),
                AdventureChoice("road","Follow the main road","village"))),
            AdventureScene("sanctuary","The Hidden Sanctuary","Your lantern reveals a quiet shelter carved into the stone. Your journey ends in safety.",true),
            AdventureScene("village","Journey's End","You arrive at a welcoming village as the evening bells ring.",true)
        ))).definition!!
    val engine=AdventureEngine(definition)
}

/** Optional decorative artwork for the exact built-in definition; never match imported titles. */
internal fun builtInSceneArt(key:AdventureKey,sceneId:String):Int? {
    if(key!=BuiltInAdventures.lanternKey) return null
    return when(sceneId) {
        "crossroads" -> R.drawable.lantern_road_crossroads
        "bridge" -> R.drawable.lantern_road_bridge
        else -> null
    }
}

@Composable
internal fun AdventureScreen(adventure:ValidatedAdventure,run:AdventureRun?,status:ReadStatus,busy:Boolean,active:Boolean,message:String,
    onStart:()->Unit,onChoice:(AdventureChoice)->Unit,onReload:()->Unit,onBack:()->Unit) {
    OutlinedButton(onClick=onBack,enabled=!busy,modifier=Modifier.heightIn(min=48.dp)) { Text("Back to adventures") }
    Text(adventure.definition.title,style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics { heading() })
    Text("Adventure preview",color=MaterialTheme.colorScheme.primary)
    if(busy) LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
    Text(message,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite }.testTag("adventure-status"))
    if(status !in setOf(ReadStatus.OK,ReadStatus.EMPTY)) {
        OutlinedButton(onClick=onReload,enabled=active&&!busy,modifier=Modifier.heightIn(min=48.dp)) { Text("Reload adventure") }
        return
    }
    if(run==null) {
        Text("A short original adventure to test choices and saved progress.")
        Button(onClick=onStart,enabled=active&&!busy,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("start-adventure")) { Text("Begin adventure") }
        return
    }
    val scene=adventure.definition.scenes.first { it.id==run.sceneId }
    val sceneArt=remember(adventure,scene.id) { builtInSceneArt(AdventureKey.of(adventure),scene.id) }
    Card(Modifier.fillMaxWidth()) {
        sceneArt?.let { art ->
            Image(painter=painterResource(art),contentDescription=null,contentScale=ContentScale.Crop,
                modifier=Modifier.fillMaxWidth().height(156.dp).testTag("adventure-scene-art"))
        }
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(scene.title,style=MaterialTheme.typography.headlineSmall,modifier=Modifier.semantics { heading() }.testTag("adventure-scene"))
            Text(scene.narrative,style=MaterialTheme.typography.bodyLarge)
        }
    }
    Text("Inventory",style=MaterialTheme.typography.titleMedium)
    if(run.inventory.isEmpty()) Text("Empty") else adventure.definition.items.forEach { item ->
        run.inventory[item.id]?.let { Text(item.title+": "+it) }
    }
    if(scene.ending) {
        Text("Adventure complete",style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary)
        Text("Your completed journey is saved.")
    } else {
        val choices=remember(adventure) { AdventureEngine(adventure) }.choices(run)
        choices.forEach { choice ->
            Button(onClick={onChoice(choice)},enabled=active&&!busy,
                modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("adventure-choice-"+choice.id)) { Text(choice.label) }
        }
        if(choices.isEmpty()) Text("No choices currently available.")
    }
}

@Composable
internal fun AdventureLibraryScreen(definitions:List<ValidatedAdventure>,entries:List<CatalogJourney>,busy:Boolean,active:Boolean,message:String,
    onBegin:(AdventureKey)->Unit,onSelect:(AdventureLocation)->Unit,onExport:(AdventureKey)->Unit,onReload:()->Unit,onBack:()->Unit) {
    OutlinedButton(onClick=onBack,enabled=!busy,modifier=Modifier.heightIn(min=48.dp)) { Text("Back to Satchel") }
    Text("My Adventures",style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics { heading() })
    if(busy) LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
    Text(message,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
    definitions.forEach { adventure ->
        val key=AdventureKey.of(adventure)
        val group=entries.filter { it.location.key==key }
        val lantern=key==BuiltInAdventures.lanternKey
        val breakfast=key==AdventureKey.of(BuiltInAdventures.breakfast)
        Text(adventure.definition.title,style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary)
        if(!lantern&&!breakfast) Text("Revision "+key.revision+" · "+key.id)
        group.filter { it.status!=ReadStatus.EMPTY }.forEach { entry ->
            val run=entry.run
            val slot=entry.location.slot
            val scene=run?.let { saved -> adventure.definition.scenes.firstOrNull { it.id==saved.sceneId } }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("Journey "+(slot+1),style=MaterialTheme.typography.titleMedium)
                    if(run!=null&&scene!=null&&entry.status==ReadStatus.OK) {
                        Text(scene.title)
                        Text(if(scene.ending) "Completed" else "In progress",color=MaterialTheme.colorScheme.primary)
                        OutlinedButton(onClick={onSelect(entry.location)},enabled=active&&!busy,
                            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag(if(lantern) "resume-adventure-"+slot else if(breakfast) "resume-breakfast-"+slot else "resume-"+key.digest+"-"+slot)) {
                            Text(if(lantern) "Open journey "+(slot+1) else "Open "+adventure.definition.title.removePrefix("The ")+" journey "+(slot+1)+(if(breakfast) "" else " · revision "+key.revision))
                        }
                    } else Text("Unavailable. Existing save protected.")
                }
            }
        }
        if(group.any { it.status==ReadStatus.EMPTY }) {
            Button(onClick={onBegin(key)},enabled=active&&!busy,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)
                .testTag(if(lantern) "start-adventure" else if(key.id=="breakfast-war") "start-breakfast" else "start-"+key.digest)) {
                Text(if(!lantern) "Begin "+adventure.definition.title.removePrefix("The ")+(if(breakfast) "" else " · revision "+key.revision) else if(group.all { it.status==ReadStatus.EMPTY }) "Begin adventure" else "Begin another journey")
            }
        } else if(!busy) Text("No empty journey slots available.")
        OutlinedButton(onClick={onExport(key)},enabled=active&&!busy,
            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("export-definition-"+key.digest)) {
            Text("Export "+adventure.definition.title+" · revision "+key.revision)
        }
        HorizontalDivider()
    }
    OutlinedButton(onClick=onReload,enabled=active&&!busy,modifier=Modifier.heightIn(min=48.dp)) { Text("Reload journeys") }
}
