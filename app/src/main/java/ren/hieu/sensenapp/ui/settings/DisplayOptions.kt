package ren.hieu.sensenapp.ui.settings

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import ren.hieu.sensenapp.domain.*
import ren.hieu.sensenapp.ui.theme.LocalAppearanceColors
import kotlin.math.*

@Composable
internal fun ToggleLine(label: String, checked: Boolean, update: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, update)
    }
}

@Composable
internal fun DisplayOptions(a: Appearance, change: (Appearance) -> Unit) {
    val context = LocalContext.current
    var error by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            error = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                change(a.copy(image = uri.toString()))
            }.isFailure
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton({ picker.launch(arrayOf("image/*")) }) { Text(if (a.image.isBlank()) "选择背景图片" else "更换背景图片") }
        if (a.image.isNotBlank()) TextButton({ change(a.copy(image = "")) }) { Text("移除图片") }
    }
    if (error) Text("无法保留图片访问权限，请选择本机图片")
    if (a.image.isNotBlank()) Scale("高斯模糊", a.blur, 0..30, "") { change(a.copy(blur = it)) }
    Scale("卡片不透明度", a.opacity, 30..100, "%") { change(a.copy(opacity = it)) }
    Scale("卡片圆角", a.radius, 0..22, " dp") { change(a.copy(radius = it)) }
    Scale("课程字号", a.font, 9..20, " sp") { change(a.copy(font = it)) }
    ToggleLine("显示网格线", a.grid) { change(a.copy(grid = it)) }
    ToggleLine("显示教师", a.teacher) { change(a.copy(teacher = it)) }
    ToggleLine("显示教室", a.room) { change(a.copy(room = it)) }
    ToggleLine("显示节次", a.period) { change(a.copy(period = it)) }
    ToggleLine("隐藏周末（含周末课程）", a.hideWeekend) { change(a.copy(hideWeekend = it)) }
    ToggleLine("隐藏无课日期", a.hideEmpty) { change(a.copy(hideEmpty = it)) }
    ToggleLine("隐藏晚间空余节次", a.hideNight) { change(a.copy(hideNight = it)) }
}

@Composable
private fun Scale(label: String, value: Int, range: IntRange, unit: String, change: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(label, Modifier.weight(1f))
        Text("$value$unit", color = LocalAppearanceColors.current.accent)
    }
    Slider(value.toFloat(), { change(it.roundToInt()) }, valueRange = range.first.toFloat()..range.last.toFloat())
}

@Composable
internal fun ScheduleBackdrop(modifier: Modifier) {
    val colors = LocalAppearanceColors.current
    val a = colors.appearance
    val resolver = LocalContext.current.contentResolver
    var failed by remember(a.image) { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(null, a.image, a.blur) {
        if (a.image.isBlank()) { value = null; return@produceState }
        delay(130)
        value = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(a.image)
                require(uri.scheme == "content")
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true; inSampleSize = 1 }
                fun decode() = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                decode()
                val bound = if (a.blur == 0) 1920 else 480
                while (max(opts.outWidth, opts.outHeight) / opts.inSampleSize > bound) opts.inSampleSize *= 2
                opts.inJustDecodeBounds = false
                decode()?.let { if (a.blur > 0) gaussian(it, a.blur) else it }
            }.getOrNull()
        }
        failed = value == null
    }
    Box(modifier.background(colors.background)) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            when (a.preset) {
                AppearancePreset.Glass -> {
                    drawRect(Brush.linearGradient(listOf(colors.highlight, colors.background, colors.highlight)))
                    for ((x,y,c) in listOf(Triple(.2f,.2f,0xFF45CDEF),Triple(.8f,.55f,0xFF986EFF),Triple(.3f,.9f,0xFF41E2BF))) {
                        val center = Offset(x*w,y*h)
                        drawRect(Brush.radialGradient(listOf(Color(c).copy(alpha=.55f),Color.Transparent),center,w*.65f))
                    }
                }
                AppearancePreset.Stars -> {
                    drawRect(Brush.verticalGradient(listOf(colors.background, colors.highlight, colors.background)))
                    val rnd = kotlin.random.Random(32)
                    repeat(160) { drawCircle(colors.primary.copy(alpha = .15f + rnd.nextFloat()*.55f),
                        (.45f+rnd.nextFloat()).dp.toPx(),Offset(w*rnd.nextFloat(),h*rnd.nextFloat())) }
                }
                AppearancePreset.Diary -> {
                    val color = colors.accent.copy(alpha=.22f)
                    val spacing = 22.dp.toPx()
                    for (i in 0..(h/spacing).toInt()) {
                        val y = spacing*i
                        drawLine(color, Offset(0f,y),Offset(w,y+sin(i.toFloat())*2),1.dp.toPx())
                        drawCircle(color,2.dp.toPx(),Offset(9.dp.toPx(),y+spacing/2))
                    }
                    repeat(4) { i ->
                        val path = Path()
                        for (j in 0..80) {
                            val x = w * (.1f + .2f*i) + j.dp.toPx()
                            val y = h * (.17f + .21f*i) + 4.dp.toPx()*sin(j*.22f)
                            if (j == 0) path.moveTo(x,y) else path.lineTo(x,y)
                        }
                        drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                    }
                }
                else -> Unit
            }
        }
        if (failed) Text("无法读取背景，请重新选择图片", Modifier.align(Alignment.BottomCenter))
        if (a.image.isNotBlank()) bitmap?.let {
            Image(it.asImageBitmap(), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(colors.background.copy(alpha = .22f)))
        }
    }
}

// 在降采样图片上分两次做一维高斯卷积，旧版 Android 也能使用。
private suspend fun gaussian(source: Bitmap, amount: Int): Bitmap {
    val w = source.width
    val h = source.height
    val sigma = max(.5f, amount * max(w,h) / 1200f)
    val r = ceil(3*sigma).toInt()
    val kernel = FloatArray(2*r+1) { exp(-((it-r)*(it-r))/(2*sigma*sigma)) }
    val sum = kernel.sum()
    val pixels = IntArray(w*h)
    val tmp = IntArray(w*h)
    source.getPixels(pixels,0,w,0,0,w,h)
    for (horizontal in listOf(true,false)) {
        val input = if (horizontal) pixels else tmp
        val output = if (horizontal) tmp else pixels
        for (y in 0 until h) {
            currentCoroutineContext().ensureActive()
            for (x in 0 until w) {
                var red=0f; var green=0f; var blue=0f
                for (k in -r..r) {
                    val p = input[if (horizontal) y*w+(x+k).coerceIn(0,w-1) else (y+k).coerceIn(0,h-1)*w+x]
                    val weight = kernel[k+r]
                    red += (p shr 16 and 255)*weight
                    green += (p shr 8 and 255)*weight
                    blue += (p and 255)*weight
                }
                output[y*w+x] = android.graphics.Color.rgb((red/sum).roundToInt(),(green/sum).roundToInt(),(blue/sum).roundToInt())
            }
        }
    }
    return Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888)
}
