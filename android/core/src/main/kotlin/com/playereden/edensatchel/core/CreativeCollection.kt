package com.playereden.edensatchel.core

import java.util.Base64
import java.nio.ByteBuffer
import java.nio.CharBuffer

enum class CreativeKind { CHARACTER, CREATURE, PROP, TOKEN, OTHER }

private fun creativeText(value:String,max:Int,multiline:Boolean=false):Boolean =
    value.length<=max && value.none { it.isISOControl() && !(multiline&&it=='\n') } &&
        Charsets.UTF_8.newEncoder().canEncode(CharBuffer.wrap(value))

// A content digest is an identifier, never a provider URI or a filesystem path.
data class CreativeImageRef(val sha256:String) {
    init { require(sha256.matches(Regex("[0-9a-f]{64}"))) }
}
data class CreativeProperty(val label:String,val value:String="") {
    init {
        require(label.isNotBlank()&&creativeText(label,40))
        require(creativeText(value,80))
    }
}
enum class CreativePreset(val kind:CreativeKind,val labels:List<String>) {
    CHARACTER(CreativeKind.CHARACTER,listOf("Health","Strength","Defense","Speed","Level")),
    CREATURE(CreativeKind.CREATURE,listOf("Health","Attack","Defense","Movement","Abilities")),
    WEAPON(CreativeKind.PROP,listOf("Damage","Range","Durability","Weight")),
    ARMOR(CreativeKind.PROP,listOf("Defense","Durability","Weight")),
    CONSUMABLE(CreativeKind.PROP,listOf("Quantity","Effect","Duration","Uses")),
    CONTAINER(CreativeKind.PROP,listOf("Capacity","Contents","Locked")),
    SCENERY(CreativeKind.PROP,listOf("Size","Durability","Obstruction")),
    TRAP(CreativeKind.PROP,listOf("Damage","Trigger","Detection")),
    TOKEN(CreativeKind.TOKEN,listOf("Size","Label","Status")),
    CUSTOM(CreativeKind.OTHER,emptyList());
    fun applyTo(properties:List<CreativeProperty>):List<CreativeProperty> {
        val used=properties.map { it.label.trim().lowercase(java.util.Locale.ROOT) }.toSet()
        return properties+labels.filter { it.lowercase(java.util.Locale.ROOT) !in used }
            .take((12-properties.size).coerceAtLeast(0)).map { CreativeProperty(it) }
    }
}
data class CreativeAsset(val id:Long,val name:String,val kind:CreativeKind=CreativeKind.OTHER,
    val notes:String="",val image:CreativeImageRef?=null,val properties:List<CreativeProperty> = emptyList()) {
    init {
        require(id>0 && name.isNotBlank() && creativeText(name,80))
        require(creativeText(notes,512,true))
        require(properties.size<=12 && properties.map { it.label.trim().lowercase(java.util.Locale.ROOT) }.distinct().size==properties.size)
    }
}
data class CreativeCollection(val nextId:Long=1,val entries:List<CreativeAsset> = emptyList()) {
    init {
        require(nextId>0 && entries.size<=128)
        require(entries.map { it.id }.distinct().size==entries.size && entries.all { it.id<nextId })
    }
    fun add(name:String,kind:CreativeKind=CreativeKind.OTHER,notes:String="",image:CreativeImageRef?=null,properties:List<CreativeProperty> = emptyList()):CreativeCollection {
        require(entries.size<128 && nextId<Long.MAX_VALUE)
        return copy(nextId=nextId+1,entries=entries+CreativeAsset(nextId,name.trim(),kind,notes,image,properties))
    }
    fun update(asset:CreativeAsset):CreativeCollection {
        require(entries.any { it.id==asset.id })
        return copy(entries=entries.map { if(it.id==asset.id) asset else it })
    }
    // Removing metadata never authorizes deletion of shared image bytes.
    fun remove(id:Long):CreativeCollection {
        require(entries.any { it.id==id })
        return copy(entries=entries.filterNot { it.id==id })
    }
    fun imageReferences():Set<CreativeImageRef> = entries.mapNotNull { it.image }.toSet()
}
object CreativeCollectionCodec:ValueCodec<CreativeCollection> {
    private fun encodeText(value:String)=Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))
    private fun decodeText(value:String)=Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(Base64.getDecoder().decode(value))).toString()
    override fun encode(value:CreativeCollection):String =
        (listOf(value.nextId.toString())+value.entries.map {
            (listOf(it.id.toString(),it.kind.name,encodeText(it.name),encodeText(it.notes),it.image?.sha256.orEmpty())+it.properties.flatMap { p->listOf(encodeText(p.label),encodeText(p.value)) }).joinToString(":")
        }).joinToString("\n")
    override fun decode(text:String):CreativeCollection {
        require(text.length<=1048576)
        val lines=text.split("\n")
        require(lines.size in 1..129)
        return CreativeCollection(lines.first().toLong(),lines.drop(1).map {
            val fields=it.split(":")
            require(fields.size in 5..29 && (fields.size-5)%2==0)
            CreativeAsset(fields[0].toLong(),decodeText(fields[2]),CreativeKind.valueOf(fields[1]),decodeText(fields[3]),
                fields[4].takeIf { digest->digest.isNotEmpty() }?.let(::CreativeImageRef),
                fields.drop(5).chunked(2).map { p->CreativeProperty(decodeText(p[0]),decodeText(p[1])) })
        })
    }
}
