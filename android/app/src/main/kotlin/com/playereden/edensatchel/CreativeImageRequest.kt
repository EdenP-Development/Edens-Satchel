package com.playereden.edensatchel

import com.playereden.edensatchel.core.CreativeImageRef

internal enum class ImageRequestPhase { PICKING, SELECTED, PROCESSING, FINISHED }
internal data class CreativeImageAttachment(val requestId:String,val draftId:String,val ref:CreativeImageRef)

/** Immutable transitions published by the process owner on the main thread.
 * Provider input is temporary and never serialized into a saved record or Bundle. */
internal data class CreativeImageRequest<T:Any>(
    val id:String,val draftId:String,
    val phase:ImageRequestPhase=ImageRequestPhase.PICKING,
    val source:T?=null,val result:CreativeImageRef?=null,
    val notice:String="Choose an image."
) {
    val busy:Boolean get()=phase!=ImageRequestPhase.FINISHED||result!=null
    val attachment:CreativeImageAttachment? get()=result?.let { CreativeImageAttachment(id,draftId,it) }

    fun selected(requestId:String,input:T?):CreativeImageRequest<T> {
        if(id!=requestId||phase!=ImageRequestPhase.PICKING)return this
        return if(input==null) copy(phase=ImageRequestPhase.FINISHED,notice="Image selection cancelled.")
        else copy(phase=ImageRequestPhase.SELECTED,source=input,notice="Waiting for collection readiness…")
    }
    fun started(requestId:String):CreativeImageRequest<T> =
        if(id==requestId&&phase==ImageRequestPhase.SELECTED&&source!=null)
            copy(phase=ImageRequestPhase.PROCESSING,source=null,notice="Processing image locally…")
        else this

    fun completed(requestId:String,ref:CreativeImageRef?):CreativeImageRequest<T> =
        if(id==requestId&&phase==ImageRequestPhase.PROCESSING)
            copy(phase=ImageRequestPhase.FINISHED,result=ref,
                notice=if(ref==null) "Image could not be imported. Check format, size or available storage." else "Image ready. Save creation to attach it.")
        else this

    fun rejected(requestId:String,message:String):CreativeImageRequest<T> =
        if(id==requestId&&phase!=ImageRequestPhase.PROCESSING)
            copy(phase=ImageRequestPhase.FINISHED,source=null,result=null,notice=message)
        else this
}
