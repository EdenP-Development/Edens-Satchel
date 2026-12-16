package com.playereden.edensatchel.core

import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets

/** Strict bounded JSON subset for declarative adventure definitions. No I/O or installation. */
object AdventureImport {
    const val MAX_BYTES=524288
    private const val MAX_DEPTH=16
    private const val MAX_NODES=50000
    private class Invalid(val code:String,val path:String):RuntimeException()
    private fun fail(code:String,path:String):Nothing=throw Invalid(code,path)
    fun validate(bytes:ByteArray):AdventureValidation {
        if(bytes.isEmpty()||bytes.size>MAX_BYTES) return rejected("E_IMPORT_SIZE","/")
        return try {
            val text=try { StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString() }
                catch(_:java.nio.charset.CharacterCodingException) { fail("E_IMPORT_UTF8","/") }
            val value=Parser(text).parse()
            ValidatedAdventure.validate(definition(value))
        } catch(e:Invalid) { rejected(e.code,e.path) }
    }
    private fun rejected(code:String,path:String)=AdventureValidation(null,listOf(AdventureDiagnostic(code,path)))

    private class Parser(private val source:String) {
        private var pos=0
        private var nodes=0
        private fun bad():Nothing=fail("E_JSON","/")
        private fun ws() { while(pos<source.length&&source[pos] in " \t\r\n") pos++ }
        private fun take(c:Char):Boolean { ws();if(pos<source.length&&source[pos]==c){pos++;return true};return false }
        private fun need(c:Char) { if(!take(c)) bad() }
        fun parse():Any? { val v=value(0);ws();if(pos!=source.length)bad();return v }
        private fun value(depth:Int):Any? {
            if(depth>MAX_DEPTH||++nodes>MAX_NODES) fail("E_JSON_LIMIT","/")
            ws();if(pos>=source.length)bad()
            return when(source[pos]) {
                '{' -> {
                    pos++;val map=linkedMapOf<String,Any?>()
                    if(!take('}')) {
                        do {
                            ws();val k=string()
                            if(map.containsKey(k)) fail("E_JSON_DUPLICATE","/")
                            need(':');map[k]=value(depth+1)
                        } while(take(','))
                        need('}')
                    };map
                }
                '[' -> {
                    pos++;val list=mutableListOf<Any?>()
                    if(!take(']')) { do { list.add(value(depth+1)) } while(take(','));need(']') };list
                }
                '"' -> string()
                't' -> literal("true",true)
                'f' -> literal("false",false)
                'n' -> literal("null",null)
                '-', in '0'..'9' -> integer()
                else -> bad()
            }
        }
        private fun literal(word:String,v:Any?):Any? {
            if(!source.startsWith(word,pos))bad();pos+=word.length;return v
        }
        private fun integer():Int {
            val start=pos
            if(source[pos]=='-')pos++
            if(pos>=source.length)bad()
            if(source[pos]=='0')pos++ else {
                if(source[pos] !in '1'..'9')bad()
                while(pos<source.length&&source[pos] in '0'..'9')pos++
            }
            return source.substring(start,pos).toIntOrNull()?:fail("E_JSON_INTEGER","/")
        }
        private fun string():String {
            if(pos>=source.length||source[pos++]!='"')bad()
            val out=StringBuilder()
            while(pos<source.length) {
                val c=source[pos++]
                if(c=='"') {
                    val result=out.toString()
                    if(!StandardCharsets.UTF_8.newEncoder().canEncode(result)) fail("E_JSON_UNICODE","/")
                    return result
                }
                if(c<' ')bad()
                if(c!='\\')out.append(c) else {
                    if(pos>=source.length)bad()
                    when(val e=source[pos++]) {
                        '"','\\','/' -> out.append(e)
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000c')
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        't' -> out.append('\t')
                        'u' -> {
                            if(pos+4>source.length)bad()
                            val hex=source.substring(pos,pos+4)
                            if(hex.any { it !in "0123456789abcdefABCDEF" })bad()
                            out.append(hex.toInt(16).toChar());pos+=4
                        }
                        else -> bad()
                    }
                }
                if(out.length>8000)fail("E_JSON_LIMIT","/")
            }
            bad()
        }
    }

    private class Obj(value:Any?,val path:String,fields:Set<String>) {
        private val map=value as? Map<*,*> ?: fail("E_IMPORT_TYPE",path)
        init {
            if(map.keys.any { it !in fields })fail("E_IMPORT_FIELD",path)
            if(fields.any { !map.containsKey(it) })fail("E_IMPORT_REQUIRED",path)
        }
        fun raw(k:String)=map[k]
        fun str(k:String)=raw(k) as? String ?: fail("E_IMPORT_TYPE","$path/$k")
        fun int(k:String)=raw(k) as? Int ?: fail("E_IMPORT_TYPE","$path/$k")
        fun bool(k:String)=raw(k) as? Boolean ?: fail("E_IMPORT_TYPE","$path/$k")
        fun <T> list(k:String,max:Int,convert:(Any?,String)->T):List<T> {
            val values=raw(k) as? List<*> ?: fail("E_IMPORT_TYPE","$path/$k")
            if(values.size>max)fail("E_IMPORT_LIMIT","$path/$k")
            return values.mapIndexed { i,v -> convert(v,"$path/$k/$i") }
        }
    }
    private fun kind(v:Any?,p:String):String =
        (v as? Map<*,*>)?.get("type") as? String ?: fail("E_IMPORT_TYPE",p)
    private fun condition(v:Any?,p:String):AdventureCondition=when(kind(v,p)) {
        "hasItem" -> Obj(v,p,setOf("type","itemId","minimum")).let { AdventureCondition.HasItem(it.str("itemId"),it.int("minimum")) }
        "flagEquals" -> Obj(v,p,setOf("type","flagId","value")).let { AdventureCondition.FlagEquals(it.str("flagId"),it.bool("value")) }
        else -> fail("E_IMPORT_OPERATION",p)
    }
    private fun effect(v:Any?,p:String):AdventureEffect=when(kind(v,p)) {
        "adjustItem" -> Obj(v,p,setOf("type","itemId","delta")).let { AdventureEffect.AdjustItem(it.str("itemId"),it.int("delta")) }
        "setFlag" -> Obj(v,p,setOf("type","flagId","value")).let { AdventureEffect.SetFlag(it.str("flagId"),it.bool("value")) }
        else -> fail("E_IMPORT_OPERATION",p)
    }
    private fun choice(v:Any?,p:String)=Obj(v,p,setOf("id","label","target","conditions","effects")).let {
        AdventureChoice(it.str("id"),it.str("label"),it.str("target"),it.list("conditions",8,::condition),it.list("effects",8,::effect))
    }
    private fun scene(v:Any?,p:String)=Obj(v,p,setOf("id","title","narrative","ending","choices")).let {
        AdventureScene(it.str("id"),it.str("title"),it.str("narrative"),it.bool("ending"),it.list("choices",12,::choice))
    }
    private fun definition(v:Any?)=Obj(v,"",setOf("format","id","revision","title","entry","items","flags","scenes")).let {
        AdventureDefinition(it.str("id"),it.int("revision"),it.str("title"),it.str("entry"),
            it.list("items",64) { item,p -> Obj(item,p,setOf("id","title")).let { x -> AdventureItem(x.str("id"),x.str("title")) } },
            it.list("flags",64) { flag,p -> flag as? String ?: fail("E_IMPORT_TYPE",p) },
            it.list("scenes",128,::scene),it.int("format"))
    }
}
