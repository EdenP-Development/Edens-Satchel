package com.playereden.edensatchel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import android.animation.ValueAnimator
import kotlin.math.sin
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.playereden.edensatchel.core.*

private val Gold = Color(0xFFD7BD8A)
private val Cream = Color(0xFFE6D4AE)
// Explicit role colors keep default lavender accents out of the grounded Satchel palette.
internal val SatchelColors = darkColorScheme(
    primary = Gold,
    onPrimary = Color(0xFF24251E),
    primaryContainer = Color(0xFF635230),
    onPrimaryContainer = Color(0xFFFFF0CA),
    secondary = Color(0xFFB9C4A0),
    onSecondary = Color(0xFF25301F),
    secondaryContainer = Color(0xFF43513B),
    onSecondaryContainer = Color(0xFFE0E8CF),
    tertiary = Color(0xFFD6A77D),
    onTertiary = Color(0xFF362318),
    tertiaryContainer = Color(0xFF63422D),
    onTertiaryContainer = Color(0xFFFFE0C4),
    background = Color(0xFF24251E),
    onBackground = Cream,
    surface = Color(0xFF34382D),
    onSurface = Cream,
    surfaceVariant = Color(0xFF414034),
    onSurfaceVariant = Color(0xFFC6C3AE),
    surfaceDim = Color(0xFF24251E),
    surfaceBright = Color(0xFF4C5041),
    surfaceContainerLowest = Color(0xFF1B1D16),
    surfaceContainerLow = Color(0xFF2D3025),
    surfaceContainer = Color(0xFF34382D),
    surfaceContainerHigh = Color(0xFF3C4033),
    surfaceContainerHighest = Color(0xFF484B3D),
    outline = Color(0xFF9B906E),
    outlineVariant = Color(0xFF6D705C),
    inverseSurface = Color(0xFFE6D4AE),
    inverseOnSurface = Color(0xFF292C22),
    inversePrimary = Color(0xFF67532D),
    error = Color(0xFFF3B5A7),
    onError = Color(0xFF4C1F19),
    errorContainer = Color(0xFF71372D),
    onErrorContainer = Color(0xFFFFE1D9),
    surfaceTint = Gold,
    scrim = Color(0xFF000000)
)

@Composable
private fun DieGlyph(die: Die, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val vertices = when (die) {
            Die.D4 -> listOf(.5f to .06f,.94f to .88f,.06f to .88f)
            Die.D6 -> listOf(.5f to .05f,.92f to .26f,.92f to .74f,.5f to .95f,.08f to .74f,.08f to .26f)
            Die.D8 -> listOf(.5f to .03f,.96f to .5f,.5f to .97f,.04f to .5f)
            Die.D10, Die.D100 -> listOf(.5f to .03f,.88f to .3f,.79f to .7f,.5f to .97f,.21f to .7f,.12f to .3f)
            Die.D12 -> listOf(.5f to .03f,.86f to .19f,.96f to .55f,.72f to .9f,.3f to .94f,.04f to .58f,.13f to .2f)
            Die.D20 -> listOf(.5f to .03f,.91f to .24f,.96f to .72f,.5f to .97f,.04f to .72f,.09f to .24f)
        }
        fun point(p: Pair<Float,Float>) = Offset(p.first * size.width,p.second * size.height)
        val path = Path().apply {
            val first = point(vertices.first()); moveTo(first.x,first.y)
            vertices.drop(1).forEach { val p = point(it); lineTo(p.x,p.y) }
            close()
        }
        drawOval(Color.Black.copy(alpha=.24f), topLeft=Offset(size.width*.14f,size.height*.84f), size=androidx.compose.ui.geometry.Size(size.width*.72f,size.height*.14f))
        drawPath(path, Brush.linearGradient(listOf(Color(0xFF748263),Color(0xFF40543D),Color(0xFF26362B)), start=Offset.Zero,end=Offset(size.width,size.height)))
        val center = Offset(size.width * .5f,size.height * .5f)
        vertices.forEachIndexed { i,v ->
            val a=point(v)
            val b=point(vertices[(i+1)%vertices.size])
            val facet=Path().apply { moveTo(center.x,center.y); lineTo(a.x,a.y); lineTo(b.x,b.y); close() }
            drawPath(facet, if(i%3==0) Color.White.copy(alpha=.10f) else if(i%3==2) Color.Black.copy(alpha=.15f) else Color.Transparent)
            if(i%2==0) drawLine(Gold.copy(alpha=.40f),a,center,.8.dp.toPx())
        }
        drawPath(path,Gold,style=Stroke(1.5.dp.toPx()))
    }
}

@Composable
private fun SettledDie(die: Die, face: Int, index: Int) {
    Box(Modifier.size(64.dp).testTag("settled-die-$index"),contentAlignment=Alignment.Center) {
        DieGlyph(die,Modifier.fillMaxSize())
        Text(face.toString(),color=Cream,fontWeight=FontWeight.Bold,fontSize=if(face>=100) 16.sp else 20.sp,
            modifier=Modifier.testTag("settled-face-$index"))
    }
}

@Composable
internal fun DiceTray(active: Boolean, reduceMotion: Boolean, sound: Boolean, tactile: Boolean,
    preferencesReady: Boolean, onSound: (Boolean)->Unit, onTactile: (Boolean)->Unit, history: List<RollResult>, historyBusy: Boolean, historyWritable: Boolean,
    onRecord: (RollResult)->Unit, onClearHistory: ()->Unit, onBack: () -> Unit) {
    var sides by rememberSaveable { mutableIntStateOf(20) }
    var quantity by rememberSaveable { mutableIntStateOf(1) }
    var modifier by rememberSaveable { mutableIntStateOf(0) }
    var faces by rememberSaveable { mutableStateOf(intArrayOf()) }
    var lastSides by rememberSaveable { mutableIntStateOf(20) }
    var lastModifier by rememberSaveable { mutableIntStateOf(0) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val roller = remember { DiceRoller() }
    val view = LocalView.current
    val feedback = remember(view) { DiceFeedback(view) }
    DisposableEffect(feedback, active, sound) {
        if (active && sound) feedback.prepare()
        onDispose { feedback.release() }
    }
    val progress = remember { Animatable(1f) }
    var rolling by remember { mutableStateOf(false) }
    var animationTicket by remember { mutableIntStateOf(0) }
    val animate = !reduceMotion && ValueAnimator.areAnimatorsEnabled()
    LaunchedEffect(animationTicket, active, animate) {
        if (!rolling) return@LaunchedEffect
        if (!active || !animate) {
            rolling = false
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        rolling = false
        if (active) feedback.settled(tactile)
    }
    val controlsEnabled = active && !rolling
    val die = Die.entries.first { it.sides == sides }
    BackHandler { if (showHistory) showHistory=false else { feedback.release(); onBack() } }
    if (showHistory) {
        OutlinedButton(onClick={showHistory=false},modifier=Modifier.heightIn(min=48.dp)) { Text("Back to dice") }
        Text("Roll history",style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics { heading() })
        Text("Recent rolls saved on this device. Newest first.",color=MaterialTheme.colorScheme.onSurfaceVariant)
        if(historyBusy) Text("Saving or loading history…") else if(!historyWritable) Text("History unavailable. Existing records protected.")
        if (history.isEmpty() && !historyBusy && historyWritable) Text("No rolls recorded.")
        history.forEachIndexed { index, item ->
            Card(Modifier.fillMaxWidth().testTag("history-entry-$index")) {
                Column(Modifier.padding(12.dp)) {
                    Text("${item.request.count}${item.request.die.name} • Modifier: ${item.request.modifier}")
                    Text("Total: ${item.total}",style=MaterialTheme.typography.titleLarge,modifier=Modifier.testTag("history-total-$index"))
                    Text("Faces: "+item.faces.joinToString(", "))
                }
            }
        }
        if (history.isNotEmpty()) OutlinedButton(onClick={confirmClear=true},enabled=active&&historyWritable&&!historyBusy,modifier=Modifier.heightIn(min=48.dp)) { Text("Clear history") }
        if (confirmClear) AlertDialog(onDismissRequest={confirmClear=false},
            title={Text("Clear roll history?")},text={Text("This removes the recent roll list, not the current result.")},
            confirmButton={TextButton(enabled=active&&historyWritable&&!historyBusy,onClick={onClearHistory();confirmClear=false}) { Text("Clear") }},
            dismissButton={TextButton(onClick={confirmClear=false}) { Text("Cancel") }})
        return
    }
    OutlinedButton(onClick={ feedback.release(); onBack() },modifier=Modifier.heightIn(min=48.dp)) { Text("Back to Satchel") }
    Text("Dice tray",style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics { heading() })
    Text("Choose your dice. Make your roll.",color=MaterialTheme.colorScheme.onSurfaceVariant)
    OutlinedButton(onClick={showHistory=true},enabled=controlsEnabled,modifier=Modifier.heightIn(min=48.dp).testTag("open-history")) { Text("Roll history (${history.size})") }
    if(historyBusy) Text("Saving or loading history…") else if(!historyWritable) Text("Rolls available, but history cannot be saved.")
    Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),border=BorderStroke(1.dp,MaterialTheme.colorScheme.outline)) {
        Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Die.entries.toList().chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    row.forEach { item ->
                        FilterChip(selected=die==item,onClick={sides=item.sides},enabled=controlsEnabled,
                            modifier=Modifier.weight(1f).heightIn(min=60.dp).testTag("die-"+item.sides),
                            label={ Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally) {
                                DieGlyph(item,Modifier.size(32.dp))
                                Text(item.name)
                            } })
                    }
                    repeat(3-row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Stepper("Quantity",quantity,1,20,controlsEnabled) { quantity=it }
            Stepper("Modifier",modifier,-999,999,controlsEnabled) { modifier=it }
            Button(onClick={
                if (!active || rolling || historyBusy) return@Button
                val resolved=roller.roll(RollRequest(die,quantity,modifier))
                lastSides=resolved.request.die.sides
                lastModifier=resolved.request.modifier
                faces=resolved.faces.toIntArray()
                onRecord(resolved)
                feedback.accepted(sound,tactile,quantity)
                if (animate) { rolling=true; animationTicket++ }
            },enabled=controlsEnabled&&!historyBusy,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("roll-dice")) {
                Text(if (rolling) "Rolling…" else "Roll ${quantity}D$sides"+when {modifier>0->" + $modifier";modifier<0->" − ${-modifier}";else->""})
            }
            if(faces.isNotEmpty()) {
                Surface(color=MaterialTheme.colorScheme.background,shape=MaterialTheme.shapes.medium,
                    border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant),modifier=Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp).semantics { liveRegion=LiveRegionMode.Polite },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        if (rolling) {
                            val p = progress.value
                            Row(Modifier.fillMaxWidth().height(92.dp), horizontalArrangement=Arrangement.Center, verticalAlignment=Alignment.CenterVertically) {
                                repeat(minOf(faces.size,3)) { index ->
                                    DieGlyph(Die.entries.first { it.sides==lastSides }, Modifier.size(64.dp).graphicsLayer {
                                        rotationZ = (if(index%2==0) 1 else -1) * (1f-p)*360f
                                        translationY = -sin(p * Math.PI).toFloat()*18.dp.toPx()
                                        scaleX = .85f + .15f*p
                                        scaleY = scaleX
                                    })
                                }
                            }
                            Text("Rolling dice…")
                        } else {
                            Text("${faces.size}D$lastSides result",style=MaterialTheme.typography.labelLarge,
                                color=MaterialTheme.colorScheme.onSurfaceVariant)
                            // Resolve once, and keep the most important result above the entire dice grid.
                            Text("Total: ${faces.sum()+lastModifier}",style=MaterialTheme.typography.headlineLarge,
                                color=Gold,fontWeight=FontWeight.Bold,modifier=Modifier.testTag("dice-total"))
                            Text("Subtotal: ${faces.sum()} • Modifier: $lastModifier",
                                color=MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider(Modifier.padding(vertical=4.dp),color=MaterialTheme.colorScheme.outlineVariant)
                            val settledDie=Die.entries.first { it.sides==lastSides }
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val columns=(maxWidth/64.dp).toInt().coerceIn(1,5)
                                Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                    faces.toList().chunked(columns).forEachIndexed { rowIndex, row ->
                                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                                            row.forEachIndexed { column, face -> SettledDie(settledDie,face,rowIndex*columns+column) }
                                        }
                                    }
                                }
                            }
                            Text("Faces: "+faces.joinToString(", "),modifier=Modifier.testTag("dice-faces"))
                        }
                    }
                }
            }
            if (!preferencesReady) Text("Feedback settings loading or unavailable.")
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("Roll sound",Modifier.weight(1f))
                Switch(checked=sound,onCheckedChange=onSound,enabled=controlsEnabled&&preferencesReady,modifier=Modifier.semantics { contentDescription="Roll sound" })
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("Tactile feedback",Modifier.weight(1f))
                Switch(checked=tactile,onCheckedChange=onTactile,enabled=controlsEnabled&&preferencesReady,modifier=Modifier.semantics { contentDescription="Tactile feedback" })
            }

        }
    }
}

@Composable
private fun Stepper(label:String,value:Int,min:Int,max:Int,active:Boolean,onChange:(Int)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Text(label,Modifier.weight(1f))
        OutlinedButton(onClick={onChange(value-1)},enabled=active&&value>min,modifier=Modifier.sizeIn(minWidth=48.dp,minHeight=48.dp).semantics { contentDescription="Decrease $label" },contentPadding=PaddingValues(8.dp)) { Text("−") }
        Text(value.toString(),modifier=Modifier.testTag("value-"+label.lowercase()))
        OutlinedButton(onClick={onChange(value+1)},enabled=active&&value<max,modifier=Modifier.sizeIn(minWidth=48.dp,minHeight=48.dp).semantics { contentDescription="Increase $label" },contentPadding=PaddingValues(8.dp)) { Text("+") }
    }
}
