package com.playereden.edensatchel

import android.os.Bundle
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.playereden.edensatchel.core.*
import java.io.File
import java.util.concurrent.Executors

// One process-wide owner and serial I/O queue for tool records and recovery.
// Activity recreation does not cancel an already accepted write.
private object ProgressOwner {
    val worker = Executors.newSingleThreadExecutor()
    // Main-thread-only operation state survives Activity recreation, not process death.
    var imageRequest by mutableStateOf<CreativeImageRequest<Uri>?>(null)
    var cameraFile:File?=null
    var cameraUri:Uri?=null
    var cameraInitialized=false
    private var store: LocalStore<Counter>? = null
    private var counters: LocalStore<CounterBoard>? = null
    fun board(directory: File): LocalStore<CounterBoard> = counters ?: LocalStore(AtomicRecordBackend(File(directory,"table-counters.record")),1,CounterBoardCodec,{CounterBoard()},{true}).also { counters=it }
    private var imageStore: CreativeImageStore? = null
    fun images(directory:File):CreativeImageStore = imageStore ?: CreativeImageStore(
        File(directory,"creative-images")).also { imageStore=it }
    private var presets: LocalStore<PlayerPresets>? = null
    fun presets(directory:File):LocalStore<PlayerPresets> = presets ?: LocalStore(
        AtomicRecordBackend(File(directory,"player-presets.record")),1,PlayerPresetsCodec,{PlayerPresets()},{true},262144).also { presets=it }
    private var creative: LocalStore<CreativeCollection>? = null
    fun creative(directory:File):LocalStore<CreativeCollection> = creative ?: LocalStore(
        AtomicRecordBackend(File(directory,"creative.record")),1,CreativeCollectionCodec,{CreativeCollection()},{true},1048576).also { creative=it }
    private var encounter: LocalStore<Encounter>? = null
    fun encounter(directory:File):LocalStore<Encounter> = encounter ?: LocalStore(
        AtomicRecordBackend(File(directory,"encounter.record")),1,EncounterCodec,{Encounter()},{true}).also { encounter=it }
    private var inventory: LocalStore<TableInventory>? = null
    fun inventory(directory: File): LocalStore<TableInventory> = inventory ?: LocalStore(
        AtomicRecordBackend(File(directory,"inventory.record")),1,TableInventoryCodec,{TableInventory()},{true},524288).also { inventory=it }
    private var characters: LocalStore<CharacterLibrary>? = null
    fun characters(directory: File): LocalStore<CharacterLibrary> = characters ?: LocalStore(
        AtomicRecordBackend(File(directory,"characters.record")),1,CharacterLibraryCodec,{CharacterLibrary()},{true},524288).also { characters=it }
    private var history: LocalStore<List<RollResult>>? = null
    fun history(directory: File): LocalStore<List<RollResult>> = history ?: LocalStore(
        AtomicRecordBackend(File(directory,"roll-history.record")),1,RollHistoryCodec,{emptyList()},{it.size<=RollHistory.LIMIT},8192).also { history=it }
    private var preferences: LocalStore<Preferences>? = null
    fun prefs(directory: File): LocalStore<Preferences> = preferences ?: LocalStore(
        AtomicRecordBackend(File(directory, "preferences.record")), 1, PreferencesCodec,
        { Preferences() }, { true }).also { preferences = it }
    private var registryOwner: AdventureRegistry? = null
    fun registry(directory:File):AdventureRegistry = registryOwner ?: AdventureRegistry(
        AtomicRecordBackend(File(directory,"adventure-definitions.record")),BuiltInAdventures.definitions).also { registryOwner=it }
    private var adventureOwner: AdventureCatalog? = null
    fun refreshAdventures(directory:File):AdventureCatalog {
        adventureOwner=null
        return adventure(directory)
    }
    fun adventure(directory: File): AdventureCatalog = adventureOwner ?: AdventureCatalog(BuiltInAdventures.definitions+registry(directory).read().value) { key,slot ->
        val filename=if(key==BuiltInAdventures.lanternKey) {
            if(slot==0) "adventure-preview.record" else "adventure-preview-slot-"+slot+".record"
        } else "adventure-"+key.id+"-"+key.revision+"-"+key.digest+"-"+slot+".record"
        AtomicRecordBackend(File(directory,filename))
    }.also { adventureOwner=it }
    private var restoreOwner: SatchelRestore? = null
    fun restore(directory: File): SatchelRestore = restoreOwner ?: SatchelRestore(
        board(directory), history(directory), prefs(directory),
        AtomicRecordBackend(File(directory,"restore-journal.record"))).also { restoreOwner=it }
    fun get(directory: File): LocalStore<Counter> {
        return store ?: LocalStore(AtomicRecordBackend(File(directory, "progress.record")),
            1, CounterCodec, { Counter() }, { it.value >= 0 }).also { store = it }
    }
}

class MainActivity : ComponentActivity() {
    private var count by mutableIntStateOf(0)
    private var busy by mutableStateOf(true)
    private var writable by mutableStateOf(false)
    private var message by mutableIntStateOf(R.string.loading)
    private val main = Handler(Looper.getMainLooper())
    private val foreground = ForegroundGate()
    private var active by mutableStateOf(false)
    // UI-thread observation of the real lifecycle gate, including while Compose is paused.
    internal fun foregroundLease(): Long? = foreground.current()
    internal fun acceptsForegroundLease(lease: Long): Boolean = foreground.accepts(lease)
    private var reduceMotion by mutableStateOf(false)
    private var rollSound by mutableStateOf(true)
    private var tactile by mutableStateOf(true)
    private var prefsBusy by mutableStateOf(true)
    private var prefsWritable by mutableStateOf(false)
    private var prefsMessage by mutableIntStateOf(R.string.prefs_loading)
    // Foreground resources use this lifecycle boundary, not the storage queue.
    override fun onResume() {
        super.onResume()
        active = foreground.enter() != null
    }
    override fun onPause() {
        foreground.leave()
        active = false
        super.onPause()
    }
    override fun onDestroy() {
        foreground.close()
        if(isFinishing&&creativeImageOperation!=null) {
            if(creativeImageOperation?.phase!=ImageRequestPhase.PROCESSING) discardCameraCapture()
            ProgressOwner.imageRequest=null
        }
        super.onDestroy()
    }
    private fun loadPreferences() {
        val directory = filesDir
        ProgressOwner.worker.execute {
            val result = ProgressOwner.prefs(directory).read()
            main.post {
                if (!isDestroyed) {
                    reduceMotion = result.value.reduceMotion
                    rollSound = result.value.rollSound
                    tactile = result.value.tactile
                    prefsWritable = result.status in setOf(ReadStatus.OK, ReadStatus.EMPTY)
                    prefsBusy = false
                    prefsMessage = if (prefsWritable) R.string.prefs_ready else R.string.prefs_blocked
                }
            }
        }
    }
    private fun changeMotion(value: Boolean) = changePreferences { it.copy(reduceMotion=value) }
    private fun changeSound(value: Boolean) = changePreferences { it.copy(rollSound=value) }
    private fun changeTactile(value: Boolean) = changePreferences { it.copy(tactile=value) }
    private fun changePreferences(transform: (Preferences)->Preferences) {
        if (!recoveryReady || prefsBusy || !prefsWritable || !active) return
        prefsBusy = true
        prefsMessage = R.string.saving
        val directory = filesDir
        ProgressOwner.worker.execute {
            val store = ProgressOwner.prefs(directory)
            val before=store.read()
            val result=if(before.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)) store.write(transform(before.value)) else WriteStatus.BLOCKED
            val after = store.read()
            main.post {
                if (!isDestroyed) {
                    reduceMotion = after.value.reduceMotion
                    rollSound = after.value.rollSound
                    tactile = after.value.tactile
                    prefsWritable = result == WriteStatus.OK && after.status == ReadStatus.OK
                    prefsBusy = false
                    prefsMessage = if (prefsWritable) R.string.prefs_saved else R.string.prefs_blocked
                }
            }
        }
    }
    private fun load() {
        val directory = filesDir
        ProgressOwner.worker.execute {
            val result = ProgressOwner.get(directory).read()
            main.post {
                if (!isDestroyed) {
                    count = result.value.value
                    writable = result.status in setOf(ReadStatus.EMPTY, ReadStatus.OK)
                    busy = false
                    message = if (writable) R.string.ready else R.string.blocked
                }
            }
        }
    }
    private fun increment() {
        if (!recoveryReady || busy || !writable || !active) return
        busy = true
        message = R.string.saving
        val directory = filesDir
        ProgressOwner.worker.execute {
            val store = ProgressOwner.get(directory)
            val before = store.read()
            val result = if (before.status in setOf(ReadStatus.EMPTY, ReadStatus.OK))
                store.write(before.value.increment()) else WriteStatus.BLOCKED
            val after = store.read()
            main.post {
                if (!isDestroyed) {
                    count = after.value.value
                    writable = result == WriteStatus.OK && after.status == ReadStatus.OK
                    busy = false
                    message = if (writable) R.string.saved else R.string.blocked
                }
            }
        }
    }
    private var board by mutableStateOf(CounterBoard())
    private var boardBusy by mutableStateOf(true)
    private var boardWritable by mutableStateOf(false)
    private fun loadBoard() {
        val directory=filesDir
        ProgressOwner.worker.execute {
            val result=ProgressOwner.board(directory).read()
            main.post { if(!isDestroyed) { board=result.value;boardWritable=result.status in setOf(ReadStatus.OK,ReadStatus.EMPTY);boardBusy=false } }
        }
    }
    private fun changeBoard(value: CounterBoard) {
        if(!recoveryReady||!active||boardBusy||!boardWritable) return
        boardBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val store=ProgressOwner.board(directory)
            val result=store.write(value)
            val after=store.read()
            main.post { if(!isDestroyed) { board=after.value;boardWritable=result==WriteStatus.OK&&after.status==ReadStatus.OK;boardBusy=false } }
        }
    }
    private var creativeImageId by mutableStateOf<String?>(null)
    private var creativeImageLastNotice by mutableStateOf("")
    private val creativeImageOperation get()=ProgressOwner.imageRequest?.takeIf { it.id==creativeImageId }
    private val creativeImageBusy get()=creativeImageOperation?.busy==true
    private val creativeImageNotice get()=creativeImageOperation?.notice?:creativeImageLastNotice
    private val creativeImageResult get()=if(recoveryReady&&creativeWritable&&!creativeBusy)
        creativeImageOperation?.attachment else null
    private val creativePicker=registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val operation=creativeImageOperation
        if(operation!=null) {
            ProgressOwner.imageRequest=operation.selected(operation.id,uri)
            drainCreativeImage()
        }
        // A result from a lost process or abandoned draft is deliberately ignored.
    }
    private val creativeCamera=registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val operation=creativeImageOperation
        val uri=ProgressOwner.cameraUri
        if(operation!=null&&uri!=null&&operation.phase==ImageRequestPhase.PICKING) {
            if(!success) discardCameraCapture()
            ProgressOwner.imageRequest=operation.selected(operation.id,if(success) uri else null)
            drainCreativeImage()
        }
    }
    private fun discardCameraCapture() {
        val file=ProgressOwner.cameraFile
        ProgressOwner.cameraFile=null
        ProgressOwner.cameraUri=null
        if(file!=null) CreativeCameraCapture(cacheDir).discard(file)
    }
    private fun captureCreativeImage(draftId:String) {
        if(draftId.isBlank()||!active||!recoveryReady||!creativeWritable||creativeBusy||creativeImageBusy)return
        val id=java.util.UUID.randomUUID().toString()
        creativeImageId=id
        creativeImageLastNotice=""
        ProgressOwner.imageRequest=CreativeImageRequest<Uri>(id,draftId)
        try {
            val (file,uri)=CreativeCameraCapture(cacheDir).prepare(this)
            ProgressOwner.cameraFile=file
            ProgressOwner.cameraUri=uri
            creativeCamera.launch(uri)
        } catch(_:Exception) {
            discardCameraCapture()
            ProgressOwner.imageRequest=creativeImageOperation?.rejected(id,"Camera unavailable. Choose an image instead.")
        }
    }
    private fun drainCreativeImage() {
        val operation=creativeImageOperation?:return
        if(isDestroyed||!recoveryReady||creativeBusy)return
        if(!creativeWritable) {
            discardCameraCapture()
            ProgressOwner.imageRequest=operation.rejected(operation.id,"Collection unavailable. Image not attached.")
            return
        }
        if(operation.phase!=ImageRequestPhase.SELECTED)return
        val uri=operation.source?:return
        val id=operation.id
        val directory=filesDir
        val resolver=applicationContext.contentResolver
        val callback=main
        val capture=ProgressOwner.cameraFile
        val captureStore=CreativeCameraCapture(cacheDir)
        ProgressOwner.cameraFile=null
        ProgressOwner.cameraUri=null
        ProgressOwner.imageRequest=operation.started(id)
        ProgressOwner.worker.execute {
            val ref=runCatching {
                val input=resolver.openInputStream(uri) ?: error("Image unavailable")
                ProgressOwner.images(directory).importImage(input)
            }.getOrNull()
            if(capture!=null) captureStore.discard(capture)
            callback.post {
                // No Activity reference or draft mutation on completion.
                // A superseded operation cannot publish into another request.
                ProgressOwner.imageRequest=ProgressOwner.imageRequest?.completed(id,ref)
            }
        }
    }
    private fun chooseCreativeImage(draftId:String) {
        if(draftId.isBlank()||!active||!recoveryReady||!creativeWritable||creativeBusy||creativeImageBusy)return
        val id=java.util.UUID.randomUUID().toString()
        creativeImageId=id
        creativeImageLastNotice=""
        ProgressOwner.imageRequest=CreativeImageRequest<Uri>(id,draftId)
        try { creativePicker.launch(arrayOf("image/jpeg","image/png","image/webp")) }
        catch(_:Exception) {
            ProgressOwner.imageRequest=creativeImageOperation?.rejected(id,"Image picker unavailable.")
        }
    }
    private fun consumeCreativeImage(requestId:String) {
        val operation=creativeImageOperation?:return
        if(operation.id!=requestId||operation.attachment==null)return
        creativeImageLastNotice=operation.notice
        ProgressOwner.imageRequest=null
        creativeImageId=null
    }
    private fun readCreativeThumbnail(ref:CreativeImageRef, callback:(android.graphics.Bitmap?)->Unit) {
        val directory=filesDir
        ProgressOwner.worker.execute {
            val bitmap=runCatching {
                val bytes=ProgressOwner.images(directory).read(ref)?:return@runCatching null
                val options=android.graphics.BitmapFactory.Options().apply { inSampleSize=4 }
                android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
            }.getOrNull()
            main.post { if(!isDestroyed) callback(bitmap) }
        }
    }
    private var playerPresets by mutableStateOf(PlayerPresets())
    private var presetsBusy by mutableStateOf(true)
    private var presetsWritable by mutableStateOf(false)
    private var presetsNotice by mutableStateOf("")
    private fun loadPresets() {
        presetsBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val result=ProgressOwner.presets(directory).read()
            main.post { if(!isDestroyed) {
                playerPresets=result.value
                presetsWritable=result.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                presetsBusy=false
                presetsNotice=if(presetsWritable) "Presets ready." else "Preset storage unavailable. Existing records protected."
            } }
        }
    }
    private fun changePresets(value:PlayerPresets) {
        if(!active||!recoveryReady||presetsBusy||!presetsWritable)return
        presetsBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val store=ProgressOwner.presets(directory)
            val result=store.write(value)
            val after=store.read()
            main.post { if(!isDestroyed) {
                playerPresets=after.value
                presetsWritable=after.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                presetsBusy=false
                presetsNotice=if(result==WriteStatus.OK&&after.status==ReadStatus.OK&&after.value==value)
                    "Preset saved locally." else "Preset save not confirmed. Review before retrying."
            } }
        }
    }
    private var creative by mutableStateOf(CreativeCollection())
    private var creativeBusy by mutableStateOf(true)
    private var creativeWritable by mutableStateOf(false)
    private var creativeNotice by mutableStateOf("")
    private fun loadCreative() {
        creativeBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val result=ProgressOwner.creative(directory).read()
            main.post { if(!isDestroyed) {
                creative=result.value
                creativeWritable=result.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                creativeBusy=false
                creativeNotice=if(creativeWritable) "Collection ready." else "Collection storage unavailable. Existing records protected."
            } }
        }
    }
    private fun changeCreative(value:CreativeCollection) {
        if(!recoveryReady||!active||creativeBusy||!creativeWritable)return
        creativeBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val store=ProgressOwner.creative(directory)
            val result=store.write(value)
            val after=store.read()
            main.post { if(!isDestroyed) {
                creative=after.value
                creativeWritable=after.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                creativeBusy=false
                creativeNotice=if(result==WriteStatus.OK&&after.status==ReadStatus.OK&&after.value==value)
                    "Collection saved locally." else "Collection save not confirmed. Review before retrying."
            } }
        }
    }
    private var encounter by mutableStateOf(Encounter())
    private var encounterBusy by mutableStateOf(true)
    private var encounterWritable by mutableStateOf(false)
    private var encounterNotice by mutableStateOf("")
    private fun loadEncounter() {
        encounterBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val result=ProgressOwner.encounter(directory).read()
            main.post { if(!isDestroyed) {
                encounter=result.value
                encounterWritable=result.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                encounterBusy=false
                encounterNotice=if(encounterWritable) "Encounter ready." else "Encounter storage unavailable. Existing records protected."
            } }
        }
    }
    private fun changeEncounter(value:Encounter) {
        if(!recoveryReady||!active||encounterBusy||!encounterWritable)return
        encounterBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val store=ProgressOwner.encounter(directory)
            val result=store.write(value)
            val after=store.read()
            main.post { if(!isDestroyed) {
                encounter=after.value
                encounterWritable=after.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                encounterBusy=false
                encounterNotice=if(result==WriteStatus.OK&&after.status==ReadStatus.OK&&after.value==value)
                    "Encounter saved locally." else "Encounter save not confirmed. Review before retrying."
            } }
        }
    }
    private var inventory by mutableStateOf(TableInventory())
    private var inventoryBusy by mutableStateOf(true)
    private var inventoryWritable by mutableStateOf(false)
    private var inventoryNotice by mutableStateOf("")
    private fun loadInventory() {
        inventoryBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val result=ProgressOwner.inventory(directory).read()
            main.post { if(!isDestroyed) {
                inventory=result.value
                inventoryWritable=result.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                inventoryBusy=false
                inventoryNotice=if(inventoryWritable) "Inventory ready." else "Inventory storage unavailable. Existing records protected."
            } }
        }
    }
    private fun changeInventory(value:TableInventory) {
        if(!recoveryReady||!active||inventoryBusy||!inventoryWritable)return
        inventoryBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val store=ProgressOwner.inventory(directory)
            val result=store.write(value)
            val after=store.read()
            main.post { if(!isDestroyed) {
                inventory=after.value
                inventoryWritable=after.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                inventoryBusy=false
                inventoryNotice=if(result==WriteStatus.OK&&after.status==ReadStatus.OK&&after.value==value)
                    "Inventory saved locally." else "Inventory save not confirmed. Review before retrying."
            } }
        }
    }
    private var characters by mutableStateOf(CharacterLibrary())
    private var charactersBusy by mutableStateOf(true)
    private var charactersWritable by mutableStateOf(false)
    private var characterNotice by mutableStateOf("")
    private fun loadCharacters() {
        charactersBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val result=ProgressOwner.characters(directory).read()
            main.post { if(!isDestroyed) {
                characters=result.value
                charactersWritable=result.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                charactersBusy=false
                characterNotice=if(charactersWritable) "Ready." else "Character storage unavailable. Existing records protected."
            } }
        }
    }
    private fun changeCharacters(value: CharacterLibrary) {
        if(!recoveryReady||!active||charactersBusy||!charactersWritable)return
        charactersBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val store=ProgressOwner.characters(directory)
            val result=store.write(value)
            val after=store.read()
            main.post { if(!isDestroyed) {
                characters=after.value
                charactersWritable=after.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                charactersBusy=false
                characterNotice=if(result==WriteStatus.OK&&after.status==ReadStatus.OK&&after.value==value)
                    "Character saved locally." else "Save not confirmed. Review the stored record before retrying."
            } }
        }
    }
    private var history by mutableStateOf<List<RollResult>>(emptyList())
    private var historyBusy by mutableStateOf(true)
    private var historyWritable by mutableStateOf(false)
    private fun loadHistory() {
        val directory=filesDir
        ProgressOwner.worker.execute {
            val result=ProgressOwner.history(directory).read()
            main.post { if(!isDestroyed) { history=result.value;historyWritable=result.status in setOf(ReadStatus.OK,ReadStatus.EMPTY);historyBusy=false } }
        }
    }
    private fun changeHistory(transform: (List<RollResult>)->List<RollResult>) {
        if(!recoveryReady||!active||historyBusy||!historyWritable) return
        historyBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val store=ProgressOwner.history(directory)
            val before=store.read()
            val result=if(before.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)) store.write(transform(before.value)) else WriteStatus.BLOCKED
            val after=store.read()
            main.post { if(!isDestroyed) { history=after.value;historyWritable=result==WriteStatus.OK&&after.status==ReadStatus.OK;historyBusy=false } }
        }
    }
    private var pendingAdventureExport:ValidatedAdventure?=null
    private val adventureExportPicker=registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val definition=pendingAdventureExport
        pendingAdventureExport=null
        if(uri==null||definition==null) {
            adventureBusy=false
            importNotice="Adventure export cancelled. No records changed."
        } else {
            val resolver=applicationContext.contentResolver
            ProgressOwner.worker.execute {
                val verified=AdventureDocument.writeAndVerify(definition,
                    {resolver.openOutputStream(uri,"wt")},{resolver.openInputStream(uri)})
                main.post { if(!isDestroyed) {
                    adventureBusy=false
                    importNotice=if(verified) "Adventure definition exported and verified." else "Adventure export could not be verified. Do not rely on this file."
                } }
            }
        }
    }
    private fun chooseAdventureExport(key:AdventureKey) {
        if(!active||!recoveryReady||adventureBusy||importPreview!=null)return
        val definition=adventureDefinitions.firstOrNull { AdventureKey.of(it)==key }?:return
        pendingAdventureExport=definition
        adventureBusy=true
        importNotice="Exporting definition only. Saved journeys are not included."
        try { adventureExportPicker.launch(key.id+"-r"+key.revision+".json") }
        catch(_:Exception) {
            pendingAdventureExport=null;adventureBusy=false;importNotice="Unable to open export destination."
        }
    }
    private var registryReadable by mutableStateOf(false)
    private fun cancelAdventurePreview() {
        importPreview=null;importWarnings=emptyList();importNotice="Import cancelled. No records changed."
    }
    private fun chooseAdventureImport() {
        if(!active||!recoveryReady||adventureBusy||!registryReadable||importPreview!=null)return
        try { adventurePicker.launch(arrayOf("application/json","text/plain","application/octet-stream")) }
        catch(_:Exception) { importNotice="Unable to open file selection." }
    }
    private var adventureDefinitions by mutableStateOf(BuiltInAdventures.definitions)
    private var importPreview by mutableStateOf<AdventurePreview?>(null)
    private var importNotice by mutableStateOf("")
    private var importWarnings by mutableStateOf<List<AdventureDiagnostic>>(emptyList())
    private var restoreAdventureDigest:String?=null
    private var restoreAdventureSlot=-1
    private val adventurePicker=registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) previewAdventure(uri) else importNotice="Import cancelled. No records changed."
    }
    private fun previewAdventure(uri:Uri) {
        if(adventureBusy||!recoveryReady||!registryReadable)return
        adventureBusy=true;importPreview=null;importNotice="Reading adventure…";importWarnings=emptyList()
        val directory=filesDir
        ProgressOwner.worker.execute {
            val result=runCatching {
                val bytes=contentResolver.openInputStream(uri)?.use { input ->
                    val out=java.io.ByteArrayOutputStream()
                    val buffer=ByteArray(8192)
                    while(true) {
                        val count=input.read(buffer)
                        if(count<0)break
                        if(count==0)error("File read made no progress")
                        if(out.size()+count>AdventureImport.MAX_BYTES) error("File too large")
                        out.write(buffer,0,count)
                    }
                    out.toByteArray()
                }?:error("Unavailable file")
                ProgressOwner.registry(directory).preview(bytes)
            }.getOrNull()
            main.post { if(!isDestroyed) {
                adventureBusy=false
                importPreview=result?.preview
                importWarnings=result?.diagnostics?:emptyList()
                importNotice=when {
                    result==null -> "File unavailable or too large."
                    result.preview==null -> "Adventure rejected."
                    else -> "Review before installing. No records changed."
                }
            } }
        }
    }
    private fun installAdventure() {
        val preview=importPreview?:return
        if(adventureBusy||!active||!recoveryReady||!registryReadable)return
        adventureBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val result=ProgressOwner.registry(directory).install(preview)
            val catalog=ProgressOwner.refreshAdventures(directory)
            val readable=ProgressOwner.registry(directory).read().status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
            val definitions=catalog.definitions().map { it.definition }
            val entries=catalog.journeys()
            main.post { if(!isDestroyed) {
                registryReadable=readable
                adventureDefinitions=definitions
                publishAdventures(entries,null)
                importPreview=null;importWarnings=emptyList()
                importNotice=when(result.status) {
                    InstallStatus.INSTALLED -> "Adventure installed."
                    InstallStatus.EXISTING -> "Adventure already installed."
                    InstallStatus.CONFLICT -> "Conflicting revision. Existing content protected."
                    InstallStatus.FULL -> "Adventure registry capacity reached."
                    InstallStatus.INVALID -> "Adventure rejected."
                    InstallStatus.BLOCKED -> "Registry unavailable. Existing content protected."
                    InstallStatus.UNCERTAIN -> "Installation could not be confirmed. Reload to check."
                }
            } }
        }
    }
    private var adventureRun by mutableStateOf<AdventureRun?>(null)
    private var adventureEntries by mutableStateOf<List<CatalogJourney>>(emptyList())
    private var adventureLocation by mutableStateOf<AdventureLocation?>(null)
    private var adventureBusy by mutableStateOf(true)
    private var adventureStatus by mutableStateOf(ReadStatus.UNAVAILABLE)
    private var adventureMessage by mutableStateOf("")
    private fun publishAdventures(entries:List<CatalogJourney>,location:AdventureLocation?) {
        adventureEntries=entries
        val selected=entries.firstOrNull { it.location==location }
        adventureLocation=selected?.location
        adventureRun=selected?.run
        adventureStatus=selected?.status ?: if(location==null) ReadStatus.EMPTY else ReadStatus.UNAVAILABLE
        adventureBusy=false
        adventureMessage=when(adventureStatus) {
            ReadStatus.EMPTY -> "Ready to begin."
            ReadStatus.OK -> "Adventure saved locally."
            else -> "Adventure unavailable. Existing save protected."
        }
    }
    private fun loadAdventure(location:AdventureLocation?=adventureLocation) {
        adventureBusy=true
        val directory=filesDir
        ProgressOwner.worker.execute {
            val catalog=ProgressOwner.refreshAdventures(directory)
            val readable=ProgressOwner.registry(directory).read().status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
            val definitions=catalog.definitions().map { it.definition }
            val entries=catalog.journeys()
            main.post { if(!isDestroyed) {
                registryReadable=readable
                adventureDefinitions=definitions
                val restored=restoreAdventureDigest?.let { digest ->
                    definitions.map(AdventureKey::of).firstOrNull { it.digest==digest }?.let { key ->
                        if(restoreAdventureSlot in 0 until AdventureLibrary.SLOT_COUNT) AdventureLocation(key,restoreAdventureSlot) else null
                    }
                }
                val missing=restoreAdventureDigest!=null&&restored==null
                restoreAdventureDigest=null
                publishAdventures(entries,restored?:location)
                if(missing) adventureMessage="Saved adventure unavailable. Existing records protected."
            } }
        }
    }
    private fun adventureCommand(choice: AdventureChoice?,key:AdventureKey=BuiltInAdventures.lanternKey) {
        if(!active||!recoveryReady||adventureBusy||importPreview!=null) return
        val current=adventureRun
        val location=adventureLocation
        if(choice==null&&location!=null) return
        if(choice!=null&&(current==null||adventureStatus!=ReadStatus.OK||location==null)) return
        val action=if(choice!=null&&current!=null) AdventureAction(
            java.util.UUID.randomUUID().toString(),current.revision,current.sceneId,choice.id) else null
        adventureBusy=true
        adventureMessage="Saving adventure…"
        val directory=filesDir
        ProgressOwner.worker.execute {
            val library=ProgressOwner.adventure(directory)
            val (target,result)=if(action==null) library.begin(key,java.util.UUID.randomUUID().toString())
                else location to library.apply(location!!,current!!.id,action)
            val entries=library.journeys()
            main.post { if(!isDestroyed) {
                publishAdventures(entries,target)
                if(result.status==AdventureCommitStatus.UNCERTAIN) adventureStatus=ReadStatus.UNAVAILABLE
                adventureMessage=when(result.status) {
                    AdventureCommitStatus.SAVED, AdventureCommitStatus.EXISTING -> if(adventureStatus==ReadStatus.OK) "Adventure saved locally." else "Save unavailable. Reload to check progress."
                    AdventureCommitStatus.REJECTED -> "Choice not available. No changes applied."
                    AdventureCommitStatus.BLOCKED -> "Adventure unavailable. Existing saves protected."
                    AdventureCommitStatus.UNCERTAIN -> "Save could not be confirmed. Reload to check progress."
                }
            } }
        }
    }
    private var backupBusy by mutableStateOf(false)
    private var backupMessage by mutableStateOf("")
    private var pendingImport by mutableStateOf<ValidatedBackup?>(null)
    private val importPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri==null) backupMessage="Import cancelled."
        else readImport(uri)
    }
    private fun chooseImport() {
        if(!active||!recoveryReady||backupBusy||pendingImport!=null||boardBusy||historyBusy||prefsBusy) return
        backupMessage=""
        try { importPicker.launch(arrayOf("*/*")) }
        catch(_:Exception) { backupMessage="Unable to open file selection." }
    }
    private fun readImport(uri: Uri) {
        if(backupBusy) return
        backupBusy=true
        pendingImport=null
        backupMessage="Checking backup…"
        val resolver=applicationContext.contentResolver
        ProgressOwner.worker.execute {
            val candidate=try {
                resolver.openInputStream(uri)?.use(BackupDocument::readValidated)
            } catch(_:Exception) { null }
            main.post {
                if(!isDestroyed) {
                    backupBusy=false
                    pendingImport=candidate
                    backupMessage=if(candidate==null) "Backup invalid, unsupported or unreadable. No data changed." else "Backup validated. Review before replacing data."
                }
            }
        }
    }
    private var confirmRestore by mutableStateOf(false)
    private fun applyImport() {
        val candidate=pendingImport ?: return
        if(!active||!recoveryReady||backupBusy||boardBusy||historyBusy||prefsBusy||!boardWritable||!historyWritable||!prefsWritable||!confirmRestore) return
        val bytes=candidate.confirmedBytes()
        confirmRestore=false
        pendingImport=null
        backupBusy=true
        recoveryReady=false
        recoveryBusy=true
        backupMessage="Restoring backup…"
        val directory=filesDir
        ProgressOwner.worker.execute {
            val owner=ProgressOwner.restore(directory)
            val status=owner.restore(bytes)
            val recovery=owner.recover()
            val c=if(recovery!=RestoreStatus.RECOVERY_REQUIRED) ProgressOwner.board(directory).read() else null
            val h=if(recovery!=RestoreStatus.RECOVERY_REQUIRED) ProgressOwner.history(directory).read() else null
            val p=if(recovery!=RestoreStatus.RECOVERY_REQUIRED) ProgressOwner.prefs(directory).read() else null
            main.post {
                if(!isDestroyed) {
                    backupBusy=false
                    recoveryBusy=false
                    if(c!=null&&h!=null&&p!=null) {
                        board=c.value;history=h.value;reduceMotion=p.value.reduceMotion;rollSound=p.value.rollSound;tactile=p.value.tactile
                        boardWritable=c.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                        historyWritable=h.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                        prefsWritable=p.status in setOf(ReadStatus.OK,ReadStatus.EMPTY)
                        boardBusy=false;historyBusy=false;prefsBusy=false
                        prefsMessage=if(prefsWritable) R.string.prefs_ready else R.string.prefs_blocked
                        recoveryReady=true
                    }
                    backupMessage=when {
                        !recoveryReady -> "Restore interrupted. Recovery required."
                        status==RestoreStatus.APPLIED&&c?.status==ReadStatus.OK&&h?.status==ReadStatus.OK&&p?.status==ReadStatus.OK&&recovery==RestoreStatus.NO_PENDING -> "Backup restored and verified."
                        status==RestoreStatus.RECOVERED||recovery==RestoreStatus.RECOVERED -> "Restore did not complete. Previous data recovered."
                        status==RestoreStatus.INVALID||status==RestoreStatus.BLOCKED -> "Restore rejected. Existing records protected."
                        else -> "Restore result could not be confirmed. Check your records."
                    }
                }
            }
        }
    }
    private fun cancelImport() {
        pendingImport=null
        confirmRestore=false
        backupMessage="Import cancelled. No data changed."
    }
    private val exportPicker=registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if(uri==null) backupMessage="Export cancelled."
        else exportTo(uri)
    }
    private fun chooseExport() {
        if(!active||!recoveryReady||backupBusy||pendingImport!=null||boardBusy||historyBusy||prefsBusy) return
        backupMessage=""
        try { exportPicker.launch("Eden-Satchel.satchel") }
        catch(_:Exception) { backupMessage="Unable to open file selection." }
    }
    private fun exportTo(uri: Uri) {
        if(backupBusy) return
        backupBusy=true
        backupMessage="Saving backup…"
        val directory=filesDir
        val resolver=applicationContext.contentResolver
        ProgressOwner.worker.execute {
            val result=try {
                val bytes=ProgressOwner.restore(directory).export()
                if(bytes==null) "Backup unavailable. Existing records protected."
                else if(BackupDocument.writeAndVerify(bytes,
                    { resolver.openOutputStream(uri,"wt") },
                    { resolver.openInputStream(uri) })) "Backup saved and verified."
                else "Backup could not be verified. Do not rely on this file."
            } catch(_:Exception) { "Backup could not be saved or verified. Do not rely on this file." }
            main.post { if(!isDestroyed) { backupBusy=false;backupMessage=result } }
        }
    }
    private var recoveryBusy by mutableStateOf(true)
    private var recoveryReady by mutableStateOf(false)
    private fun recoverAndLoad() {
        recoveryBusy=true
        recoveryReady=false
        val directory=filesDir
        ProgressOwner.worker.execute {
            val status=ProgressOwner.restore(directory).recover()
            main.post {
                if(!isDestroyed) {
                    recoveryReady=status==RestoreStatus.NO_PENDING || status==RestoreStatus.RECOVERED
                    recoveryBusy=false
                    if(recoveryReady) {
                        load()
                        loadPreferences()
                        loadBoard()
                        loadCharacters()
                        loadInventory()
                        loadEncounter()
                        loadCreative()
                        loadPresets()
                        loadHistory()
                        loadAdventure()
                    }
                }
            }
        }
    }
    override fun onSaveInstanceState(outState:Bundle) {
        creativeImageId?.let { outState.putString("creative-image-request",it) }
        adventureLocation?.let { location ->
            outState.putInt("adventure-slot",location.slot)
            outState.putString("adventure-key",location.key.digest)
        }
        super.onSaveInstanceState(outState)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
        if(!ProgressOwner.cameraInitialized) {
            CreativeCameraCapture(cacheDir).cleanOrphans()
            ProgressOwner.cameraInitialized=true
        }
        val imageId=savedInstanceState?.getString("creative-image-request")
        if(imageId!=null) {
            if(ProgressOwner.imageRequest?.id==imageId) creativeImageId=imageId
            else creativeImageLastNotice="Image selection interrupted. Choose image again."
        }
        val savedSlot=savedInstanceState?.getInt("adventure-slot",-1) ?: -1
        val savedKey=savedInstanceState?.getString("adventure-key")
        restoreAdventureDigest=savedKey
        restoreAdventureSlot=savedSlot
        enableEdgeToEdge()
        recoverAndLoad()
        setContent {
            LaunchedEffect(creativeImageOperation,recoveryReady,creativeBusy,creativeWritable) {
                drainCreativeImage()
            }
            MaterialTheme(colorScheme = SatchelColors) {
                var brandingVisible by remember { mutableStateOf(savedInstanceState == null && android.animation.ValueAnimator.areAnimatorsEnabled()) }
                // The app uses its own dark palette; system theme alone cannot select legible icons.
                // Branding is deliberately light, so switch the icon appearance with the actual surface.
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = brandingVisible
                        isAppearanceLightNavigationBars = brandingVisible
                    }
                }
                if (brandingVisible) {
                    SatchelStartupBranding { brandingVisible = false }
                } else Scaffold { padding ->
                    var trayOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    var creativeOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    var encounterOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    var inventoryOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    var charactersOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    var countersOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    var backupOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    var adventureOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    var authoringOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    var diagnosticsOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    // A fresh destination must not inherit the previous tool's scroll offset.
                    val destination=when {
                        !recoveryReady -> "recovery"
                        backupOpen -> "backup"
                        adventureOpen && authoringOpen -> "authoring"
                        adventureOpen -> adventureLocation?.let { location ->
                            "adventure:${location.key.digest}:${location.slot}:${adventureRun?.sceneId.orEmpty()}"
                        } ?: "adventure-library"
                        creativeOpen -> "creative"
                        encounterOpen -> "encounter"
                        inventoryOpen -> "inventory"
                        charactersOpen -> "characters"
                        countersOpen -> "counters"
                        trayOpen -> "dice"
                        else -> "home"
                    }
                    val destinationScroll=rememberDestinationScrollState(destination)
                    ResponsiveContent(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),destinationScroll) {
                        if (!recoveryReady) {
                            Text("Eden's Satchel",style=MaterialTheme.typography.headlineMedium)
                            Text(if(recoveryBusy) (if(backupBusy) "Restoring backup…" else "Checking saved data…") else "Recovery required. Your existing records are protected.",
                                modifier=Modifier.testTag("recovery-status").semantics { liveRegion=LiveRegionMode.Polite })
                            if(!recoveryBusy) Button(onClick=::recoverAndLoad,enabled=active,
                                modifier=Modifier.heightIn(min=48.dp).testTag("retry-recovery")) { Text("Retry recovery") }
                        } else if (backupOpen) {
                            BackHandler { if(!backupBusy) { if(pendingImport!=null) cancelImport() else backupOpen=false } }
                            OutlinedButton(onClick={cancelImport();backupOpen=false},enabled=!backupBusy,
                                modifier=Modifier.heightIn(min=48.dp)) { Text("Back to Satchel") }
                            Text("Satchel backup",style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics { heading() })
                            Text("Keep a portable copy of your tabletop data.")
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                    Text("Included in this backup",style=MaterialTheme.typography.titleMedium)
                                    Text("Tabletop counters: "+board.entries.size)
                                    Text("Dice roll history: "+history.size)
                                    Text("Feedback preferences: 3")
                                    Text("Format version 1")
                                }
                            }
                            Text("Backups are not encrypted. Choose a location you trust. The starter demonstration record, adventures, characters, inventory, encounters, creative collection and player presets are not included.")
                            Button(onClick=::chooseExport,enabled=active&&!backupBusy&&pendingImport==null&&!boardBusy&&!historyBusy&&!prefsBusy&&boardWritable&&historyWritable&&prefsWritable,
                                modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("export-backup")) { Text("Export Satchel") }
                            OutlinedButton(onClick=::chooseImport,enabled=active&&!backupBusy&&pendingImport==null&&!boardBusy&&!historyBusy&&!prefsBusy,
                                modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("import-backup")) { Text("Preview backup") }
                            pendingImport?.let { candidate ->
                                val preview=candidate.preview
                                Card(Modifier.fillMaxWidth().testTag("backup-preview")) {
                                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                        Text("Validated backup preview",style=MaterialTheme.typography.titleLarge)
                                        Text("Counters: "+board.entries.size+" → "+preview.counterCount)
                                        Text("Roll history: "+history.size+" → "+preview.rollCount)
                                        Text("Reduce motion: "+if(preview.preferences.reduceMotion) "On" else "Off")
                                        Text("Roll sound: "+if(preview.preferences.rollSound) "On" else "Off")
                                        Text("Tactile feedback: "+if(preview.preferences.tactile) "On" else "Off")
                                        Text("Restoring replaces all three supported records, not merges them. Export your current Satchel first if you want to keep a portable copy. No data has changed.")
                                        Button(onClick={confirmRestore=true},enabled=active&&!backupBusy&&boardWritable&&historyWritable&&prefsWritable,
                                            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("request-restore")) { Text("Restore backup") }
                                        OutlinedButton(onClick=::cancelImport,modifier=Modifier.heightIn(min=48.dp).testTag("cancel-preview")) { Text("Close preview") }
                                    }
                                }
                            }
                            if(confirmRestore&&pendingImport!=null) AlertDialog(onDismissRequest={confirmRestore=false},
                                title={Text("Replace current Satchel data?")},
                                text={Text("Replace all tabletop counters, roll history and feedback preferences with this validated backup. This does not merge records.")},
                                confirmButton={TextButton(onClick=::applyImport,enabled=active&&!backupBusy,modifier=Modifier.testTag("confirm-restore")) { Text("Replace data") }},
                                dismissButton={TextButton(onClick={confirmRestore=false}) { Text("Cancel") }})
                            if(backupMessage.isNotEmpty()) Text(backupMessage,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
                        } else if (adventureOpen && authoringOpen) {
                            BackHandler { authoringOpen=false }
                            AuthoringScreen(onBack={authoringOpen=false})
                        } else if (adventureOpen) {
                            BackHandler { if(!adventureBusy) { if(importPreview!=null) cancelAdventurePreview() else if(adventureLocation!=null) loadAdventure(null) else adventureOpen=false } }
                            if(adventureLocation==null) {
                                if(importPreview==null) AdventureLibraryScreen(adventureDefinitions,adventureEntries,adventureBusy,active,adventureMessage,
                                    onBegin={adventureCommand(null,it)},onSelect={loadAdventure(it)},onExport=::chooseAdventureExport,onReload={loadAdventure(null)},onBack={adventureOpen=false})
                                if(!registryReadable&&!adventureBusy) Text("Imported adventure registry unavailable. Existing records protected. Reload journeys to retry.")
                                if(importPreview==null) OutlinedButton(onClick=::chooseAdventureImport,
                                    enabled=active&&!adventureBusy&&registryReadable,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("import-adventure")) { Text("Import adventure") }
                                if(importPreview==null) OutlinedButton(onClick={authoringOpen=true},enabled=!adventureBusy,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("open-authoring-kit")) { Text("Adventure authoring kit") }
                                if(importNotice.isNotEmpty()) Text(importNotice,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
                                importWarnings.forEach { Text(it.code+" "+it.path) }
                                importPreview?.let { preview ->
                                    val d=preview.definition.definition
                                    Card(Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                            Text("Adventure preview",style=MaterialTheme.typography.titleLarge)
                                            Text(d.title);Text("Revision "+d.revision)
                                            Text("Scenes: "+d.scenes.size)
                                            Text("Choices: "+d.scenes.sumOf { it.choices.size })
                                            Text("Item types: "+d.items.size+" · Flags: "+d.flags.size)
                                            Text("Structure validated. Story quality and playability are not guaranteed.")
                                            Button(onClick=::installAdventure,enabled=active&&!adventureBusy,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("confirm-adventure-import")) { Text("Add to my adventures") }
                                            OutlinedButton(onClick=::cancelAdventurePreview,enabled=!adventureBusy,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("cancel-adventure-import")) { Text("Cancel import") }
                                        }
                                    }
                                }
                            } else AdventureScreen(adventureDefinitions.first { AdventureKey.of(it)==adventureLocation!!.key },adventureRun,adventureStatus,adventureBusy,active,adventureMessage,
                                onStart={},onChoice={adventureCommand(it)},onReload={loadAdventure()},
                                onBack={loadAdventure(null)})
                        } else if (creativeOpen) {
                            CreativeCollectionScreen(creative,active,creativeWritable,creativeBusy,creativeNotice,::changeCreative,::loadCreative,
                                creativeImageBusy,creativeImageNotice,creativeImageResult,::chooseCreativeImage,::captureCreativeImage,::consumeCreativeImage,::readCreativeThumbnail,
                                playerPresets,presetsBusy,presetsWritable,presetsNotice,::changePresets,::loadPresets) { creativeOpen=false }
                        } else if (encounterOpen) {
                            EncounterScreen(encounter,active,encounterWritable,encounterBusy,encounterNotice,::changeEncounter,::loadEncounter) { encounterOpen=false }
                        } else if (inventoryOpen) {
                            InventoryScreen(inventory,active,inventoryWritable,inventoryBusy,inventoryNotice,::changeInventory,::loadInventory) { inventoryOpen=false }
                        } else if (charactersOpen) {
                            CharacterLibraryScreen(characters,active,charactersWritable,charactersBusy,characterNotice,::changeCharacters,::loadCharacters) { charactersOpen=false }
                        } else if (countersOpen) {
                            CounterScreen(board,active,boardWritable,boardBusy,::changeBoard) { countersOpen=false }
                        } else if (trayOpen) {
                            DiceTray(active = active, reduceMotion = reduceMotion || prefsBusy || !prefsWritable,
                                sound = rollSound && prefsWritable && !prefsBusy, tactile = tactile && prefsWritable && !prefsBusy,
                                preferencesReady = prefsWritable && !prefsBusy, onSound = ::changeSound, onTactile = ::changeTactile,
                                history=history, historyBusy=historyBusy, historyWritable=historyWritable,
                                onRecord={ result -> changeHistory { RollHistory.append(it,result) } },
                                onClearHistory={ changeHistory { emptyList() } },
                                onBack = { trayOpen = false })
                        } else {
                        SatchelHomeMenu(enabled = active,
                            onDice = { trayOpen = true }, onCounters = { countersOpen = true },
                            onCreative = { creativeOpen = true }, onEncounter = { encounterOpen = true },
                            onInventory = { inventoryOpen = true }, onCharacters = { charactersOpen = true },
                            onBackup = { backupOpen = true }, onAdventure = { adventureOpen = true })
                        Text("Accessibility", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        val motionLabel = stringResource(R.string.reduce_motion)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.reduce_motion), Modifier.weight(1f))
                            Switch(checked = reduceMotion, onCheckedChange = ::changeMotion,
                                enabled = active && !prefsBusy && prefsWritable,
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).semantics { contentDescription = motionLabel })
                        }
                        Text(stringResource(prefsMessage), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        OutlinedButton(onClick={ diagnosticsOpen = !diagnosticsOpen }, enabled=active,
                            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("toggle-diagnostics")) {
                            Text(if(diagnosticsOpen) "Hide diagnostics" else "Diagnostics")
                        }
                        if(diagnosticsOpen) {
                            Text(stringResource(R.string.title), modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                            if (!busy || writable) Text(stringResource(R.string.count, count))
                            Button(onClick = ::increment, enabled = active && !busy && writable,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("progress-action")) {
                                Text(stringResource(R.string.increment))
                            }
                            Text(stringResource(message), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            Text(stringResource(if (active) R.string.foreground_active else R.string.foreground_paused))
                        }
                        }
                    }
                }
            }
        }
    }
}
