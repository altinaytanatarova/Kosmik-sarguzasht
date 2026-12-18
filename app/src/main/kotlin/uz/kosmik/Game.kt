package uz.kosmik

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.hypot
import kotlin.random.Random

enum class GameState { MENU, PLAY, OVER }
enum class Kind { METEOR, STAR, SHIELD }

class Item(val kind: Kind, var x: Float, var y: Float, val r: Float, val vy: Float) {
    var rot = 0f
    var dead = false
}

class BgStar(var x: Float, var y: Float, val size: Float, val v: Float)

/** O'yin mantig'i. Koordinatalar piksellarda; o'lcham setSize() bilan beriladi. */
class Game(private val rnd: Random = Random.Default) {
    var state by mutableStateOf(GameState.MENU)
    var score by mutableIntStateOf(0)
    var best by mutableIntStateOf(0)
    var hp by mutableIntStateOf(3)

    var width = 0f
    var height = 0f
    var shipX = 0f
    var targetX: Float? = null
    var shieldTime = 0f
    val hasShield: Boolean get() = shieldTime > 0f

    val items = mutableListOf<Item>()
    val bg = mutableListOf<BgStar>()
    private var spawnTimer = 0f
    private var time = 0f

    val shipY: Float get() = height * 0.86f
    val shipR: Float get() = width * 0.05f

    fun setSize(w: Float, h: Float) {
        if (w == width && h == height) return
        width = w; height = h
        if (shipX == 0f) shipX = w / 2
        bg.clear()
        repeat(60) {
            bg.add(BgStar(rnd.nextFloat() * w, rnd.nextFloat() * h, rnd.nextFloat() * 2f + 1f, rnd.nextFloat() * 30f + 10f))
        }
    }

    fun start() {
        items.clear()
        score = 0; hp = 3; shieldTime = 0f
        spawnTimer = 0f; time = 0f
        shipX = width / 2; targetX = null
        state = GameState.PLAY
    }

    fun update(dt: Float) {
        if (width == 0f) return
        for (s in bg) {
            s.y += s.v * dt
            if (s.y > height) { s.y = 0f; s.x = rnd.nextFloat() * width }
        }
        if (state != GameState.PLAY) return

        time += dt
        val speed = 1f + (time / 60f).coerceAtMost(1.5f)
        val unit = height / 800f

        targetX?.let {
            val d = it - shipX
            val step = width * 1.6f * dt
            shipX += if (kotlin.math.abs(d) <= step) d else step * kotlin.math.sign(d)
        }
        shipX = shipX.coerceIn(shipR, width - shipR)
        if (shieldTime > 0f) shieldTime -= dt

        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            spawn(speed, unit)
            spawnTimer = (0.9f / speed).coerceAtLeast(0.35f)
        }

        for (it in items) {
            it.y += it.vy * dt
            it.rot += dt * 2f
            if (hypot(it.x - shipX, it.y - shipY) < it.r + shipR * 0.9f) {
                it.dead = true
                when (it.kind) {
                    Kind.STAR -> score += 10
                    Kind.SHIELD -> shieldTime = 6f
                    Kind.METEOR -> if (hasShield) shieldTime = 0f else hp--
                }
            }
        }
        items.removeAll { it.dead || it.y > height + 60f }

        if (hp <= 0) {
            if (score > best) best = score
            state = GameState.OVER
        }
    }

    private fun spawn(speed: Float, unit: Float) {
        val roll = rnd.nextFloat()
        val kind = when {
            roll < 0.55f -> Kind.METEOR
            roll < 0.90f -> Kind.STAR
            else -> Kind.SHIELD
        }
        val r = if (kind == Kind.METEOR) width * (0.03f + rnd.nextFloat() * 0.03f) else width * 0.035f
        val x = r + rnd.nextFloat() * (width - 2 * r)
        val vy = (110f + rnd.nextFloat() * 100f) * unit * speed
        items.add(Item(kind, x, -r, r, vy))
    }
}
