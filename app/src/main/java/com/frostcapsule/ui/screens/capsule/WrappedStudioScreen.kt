package com.frostcapsule.ui.screens.capsule

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.frostcapsule.data.model.BackdropTheme
import com.frostcapsule.ui.CapsuleUiState
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.glass.ThemePresetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object WrappedCardBitmapExporter {

    fun renderToCachePng(
        context: Context,
        state: CapsuleUiState,
        displayName: String,
        theme: BackdropTheme,
        cardIndex: Int
    ): File {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val preset = ThemePresetRepository.presetFor(theme)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    preset.paletteStops[0].toArgb(),
                    preset.paletteStops[1].toArgb(),
                    preset.paletteStops[2].toArgb()
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Crystal glass card frame
        val cardRect = RectF(80f, 140f, width - 80f, height - 140f)
        val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x3314060A }
        val glassStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = 0x99FFFFFF.toInt()
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, glassFill)
        canvas.drawRoundRect(cardRect, 56f, 56f, glassStroke)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFB4C4.toInt()
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 112f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE6FFFFFF.toInt()
            textSize = 38f
        }

        canvas.drawText("FROSTCAPSULE · ${state.timeframe.label.uppercase()}", 140f, 250f, labelPaint)
        canvas.drawText("$displayName's Sound DNA", 140f, 325f, titlePaint)

        when {
            state.totalPlays == 0 && state.totalMinutes == 0L -> {
                canvas.drawText("0 min", 140f, 560f, heroPaint)
                canvas.drawText("No listening logged yet.", 140f, 650f, bodyPaint)
                canvas.drawText("Play tracks on Phone or KDE Connect", 140f, 710f, bodyPaint)
                canvas.drawText("to generate your live Sound Capsule.", 140f, 765f, bodyPaint)
            }
            cardIndex == 1 -> {
                val topSong = state.topSongs.firstOrNull()
                val topArtist = state.topArtists.firstOrNull()
                canvas.drawText("TOP TRACK & ARTIST", 140f, 470f, labelPaint)
                canvas.drawText(topSong?.trackTitle?.take(22) ?: "—", 140f, 570f, heroPaint)
                canvas.drawText(topSong?.artistName ?: "", 140f, 640f, bodyPaint)
                canvas.drawText("${topSong?.playCount ?: 0} plays · ${(topSong?.totalListenedMs ?: 0L) / 60_000L} min", 140f, 705f, bodyPaint)
                canvas.drawText("#1 Artist: ${topArtist?.artistName ?: "—"}", 140f, 840f, titlePaint)
            }
            else -> {
                canvas.drawText("${state.totalMinutes} min", 140f, 560f, heroPaint)
                canvas.drawText("${state.totalPlays} plays · ${state.uniqueTracks} tracks", 140f, 645f, bodyPaint)
                canvas.drawText("Streak: ${state.currentStreakDays} days", 140f, 715f, bodyPaint)
                canvas.drawText("Phone ${state.phoneMinutes}m · Laptop (KDE) ${state.kdeMinutes}m", 140f, 820f, bodyPaint)
            }
        }

        canvas.drawText("frostcapsule · local-first audio identity", 140f, height - 200f, labelPaint)

        val outDir = File(context.cacheDir, "shared_wrapped").apply { mkdirs() }
        val outFile = File(outDir, "frost_wrapped_${cardIndex}.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        bitmap.recycle()
        return outFile
    }
}

@Composable
fun WrappedStudioScreen(
    state: CapsuleUiState,
    displayName: String,
    theme: BackdropTheme,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 3 })

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { page ->
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "FROSTCAPSULE WRAPPED · ${state.timeframe.label.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFF8BA7)
                    )
                    when {
                        state.totalPlays == 0 && state.totalMinutes == 0L -> Column {
                            Text("0 min", style = MaterialTheme.typography.displayLarge, color = Color.White)
                            Text("Listen on Phone or KDE Connect first to fill your shareable Sound DNA card.", color = Color(0xFFD9C5CC))
                        }
                        page == 0 -> Column {
                            Text("${state.totalMinutes} min", style = MaterialTheme.typography.displayLarge, color = Color.White)
                            Text("${state.totalPlays} plays · ${state.uniqueArtists} artists", color = Color(0xFFEBD9DF))
                        }
                        page == 1 -> {
                            val top = state.topSongs.firstOrNull()
                            Column {
                                Text("Top Track", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFF8BA7))
                                Text(top?.trackTitle ?: "—", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                Text(top?.artistName ?: "", color = Color(0xFFEBD9DF))
                                Spacer(Modifier.height(8.dp))
                                Text("${top?.playCount ?: 0} plays logged", color = Color.White)
                            }
                        }
                        else -> Column {
                            Text("Device Split", style = MaterialTheme.typography.labelMedium, color = Color(0xFF79C0FF))
                            Text("Phone ${state.phoneMinutes}m", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text("Laptop · KDE ${state.kdeMinutes}m", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF79C0FF))
                        }
                    }
                    Text("$displayName · Local Sound Capsule", style = MaterialTheme.typography.labelMedium, color = Color(0xB3FFFFFF))
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                val page = pagerState.currentPage
                scope.launch {
                    val file = withContext(Dispatchers.IO) {
                        WrappedCardBitmapExporter.renderToCachePng(context, state, displayName, theme, page)
                    }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share FrostCapsule Card"))
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4D6D))
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White)
                Text("Export & Share PNG Card", color = Color.White)
            }
        }
    }
}
