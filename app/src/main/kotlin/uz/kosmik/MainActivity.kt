package uz.kosmik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val BgColor = Color(0xFF05070F)
private val PanelColor = Color(0xFF0E1426)
private val Cyan = Color(0xFF3FD0FF)
private val Gold = Color(0xFFFFD23F)
private val Muted = Color(0xFF8E9AC4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GameScreen() }
    }
}

@Composable
fun GameScreen() {
    val game = remember { Game() }
    var tick by remember { mutableLongStateOf(0L) }

    // Har kadrda o'yinni yangilaydi
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now
                game.update(dt)
                tick = now
            }
        }
    }

    Column(Modifier.fillMaxSize().background(BgColor).systemBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Hud("BALL", game.score.toString())
            Hud("REKORD", game.best.toString())
            Hud("JONLAR", "♥".repeat(game.hp.coerceAtLeast(0)).ifEmpty { "–" })
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            Canvas(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull()
                            if (change != null && change.pressed) game.targetX = change.position.x
                        }
                    }
                }
            ) {
                @Suppress("UNUSED_VARIABLE") val frame = tick   // har kadrda qayta chizish uchun
                game.setSize(size.width, size.height)
                drawGame(game)
            }

            when (game.state) {
                GameState.MENU -> Overlay(
                    title = "KOSMIK\nSARGUZASHT",
                    text = "Yulduzlarni yig'ing, meteoritlardan qoching!\n⭐ +10 ball    🛡️ Qalqon    ☄️ Qoching!",
                    button = "O'YINNI BOSHLASH",
                    onClick = { game.start() }
                )
                GameState.OVER -> Overlay(
                    title = "O'YIN TUGADI",
                    text = "Ball: ${game.score}\nRekord: ${game.best}",
                    button = "QAYTA O'YNASH",
                    onClick = { game.start() }
                )
                GameState.PLAY -> {}
            }
        }
    }
}

@Composable
private fun Hud(label: String, value: String) {
    Column {
        Text(label, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = if (label == "JONLAR") Color(0xFFFF5D7A) else Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Overlay(title: String, text: String, button: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xB805070F)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(24.dp).clip(RoundedCornerShape(22.dp)).background(PanelColor).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(text, color = Muted, fontSize = 15.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = BgColor)
            ) { Text(button, fontWeight = FontWeight.ExtraBold) }
        }
    }
}

private fun DrawScope.drawGame(game: Game) {
    for (s in game.bg) {
        drawCircle(Color(0x66C8D7FF), radius = s.size, center = Offset(s.x, s.y))
    }

    for (it in game.items) {
        val c = Offset(it.x, it.y)
        when (it.kind) {
            Kind.METEOR -> {
                drawCircle(Color(0xFF7A5A4A), it.r, c)
                drawCircle(Color(0xFF5A3F33), it.r * 0.22f, Offset(c.x - it.r * 0.25f, c.y - it.r * 0.2f))
                drawCircle(Color(0xFF5A3F33), it.r * 0.15f, Offset(c.x + it.r * 0.3f, c.y + it.r * 0.25f))
            }
            Kind.STAR -> drawStar(c, it.r, it.rot * 0.5f)
            Kind.SHIELD -> {
                drawCircle(Color(0x333FD0FF), it.r, c)
                drawCircle(Cyan, it.r, c, style = Stroke(width = 5f))
            }
        }
    }

    // Kema
    val s = game.shipR / 18f
    val x = game.shipX
    val y = game.shipY
    val flame = 8f + (game.items.size % 3) * 4f
    drawPath(Path().apply {
        moveTo(x - 6 * s, y + 14 * s); lineTo(x, y + (14 + flame) * s); lineTo(x + 6 * s, y + 14 * s); close()
    }, Color(0xFFFF9F43))
    drawPath(Path().apply {
        moveTo(x, y - 22 * s); lineTo(x + 16 * s, y + 16 * s); lineTo(x, y + 10 * s); lineTo(x - 16 * s, y + 16 * s); close()
    }, Color(0xFFE8ECFF))
    drawPath(Path().apply {
        moveTo(x, y - 8 * s); lineTo(x + 5 * s, y + 6 * s); lineTo(x - 5 * s, y + 6 * s); close()
    }, Color(0xFF8A63FF))
    if (game.hasShield) {
        drawCircle(Cyan, radius = game.shipR * 1.7f, center = Offset(x, y), style = Stroke(width = 6f))
    }
}

private fun DrawScope.drawStar(c: Offset, r: Float, rot: Float) {
    val p = Path()
    for (i in 0 until 10) {
        val a = i * PI.toFloat() / 5f - PI.toFloat() / 2f + rot
        val rr = if (i % 2 == 0) r * 1.1f else r * 0.45f
        val px = c.x + cos(a) * rr
        val py = c.y + sin(a) * rr
        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
    }
    p.close()
    drawPath(p, Gold)
}
