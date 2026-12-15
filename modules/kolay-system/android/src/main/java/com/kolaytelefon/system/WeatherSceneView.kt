package com.kolaytelefon.system

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import expo.modules.kotlin.AppContext
import expo.modules.kotlin.views.ExpoView
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Ana ekranın arkasındaki hava sahnesi: güneşli havada güneş, gece ay ve yıldızlar, bulutlu havada
 * süzülen bulutlar, yağmurda damlalar, karda kar taneleri, siste kayan sis.
 *
 * Tek bir görünüm, tek bir Canvas çizimi: her karede onlarca ayrı görünümün özelliğini güncellemekten
 * çok daha ucuz. Yağmur saniyede 60, kar 30, yavaş sahneler (bulut, güneş, yıldız, sis) 15 kare çizilir.
 * Pencere görünmezken (ekran kapalı, üstte başka uygulama ya da ayarlar) Android çizim yapmaz, döngü
 * de kendiliğinden durur. Telefonda "animasyonları kaldır" açıksa sahne hareketsiz çizilir.
 */
class WeatherSceneView(context: Context, appContext: AppContext) : ExpoView(context, appContext) {
    var kind: String = "clear"
        set(value) {
            if (field != value) { field = value; changed() }
        }
    var heavy: Float = 0f
        set(value) {
            if (field != value) { field = value; changed() }
        }
    var isDay: Boolean = true
        set(value) {
            if (field != value) { field = value; changed() }
        }
    /** Durum çubuğunun yüksekliği (dp): bulutlar ve güneş / ay buna göre yerleşir. */
    var topInset: Float = 0f
        set(value) {
            if (field != value) { field = value; changed() }
        }

    private val dp = resources.displayMetrics.density
    private val start = SystemClock.uptimeMillis()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val rect = RectF()

    private class Star(val x: Float, val y: Float, val r: Float, val speed: Double, val phase: Double, val low: Float)
    private class Cloud(val path: Path, val w: Float, val y: Float, val speed: Double, val phase: Double)
    private class Band(val y: Float, val h: Float, val speed: Double, val phase: Double, val shift: Float)
    private class Drop(val x: Float, val len: Float, val thick: Float, val speed: Double, val phase: Double)
    private class Flake(
        val x: Float, val r: Float, val crystal: Boolean, val speed: Double, val phase: Double,
        val swaySpeed: Double, val swayPhase: Double, val sway: Float,
    )

    private var stars = emptyList<Star>()
    private var clouds = emptyList<Cloud>()
    private var bands = emptyList<Band>()
    private var drops = emptyList<Drop>()
    private var flakes = emptyList<Flake>()
    private var slant = 0f
    private var drift = 0f
    private var built = false
    private var moonPath = Path()
    /** Parçalı bulutlu: güneşin / ayın önündeki büyük bulut. */
    private var frontCloud: Path? = null

    private var motionCheckedAt = 0L
    private var motion = true

    init {
        setWillNotDraw(false)
    }

    private fun changed() {
        built = false
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        built = false
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        motionCheckedAt = 0L // geri dönüldüğünde "animasyonları kaldır" ayarına yeniden bak
        if (visibility == VISIBLE) invalidate()
    }

    /** "Animasyonları kaldır" kapalı mı? (Birkaç saniyede bir bakılır.) */
    private fun motionAllowed(now: Long): Boolean {
        if (now - motionCheckedAt > 3000) {
            motionCheckedAt = now
            val transition = runCatching {
                Settings.Global.getFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)
            }.getOrDefault(1f)
            val animators = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled()
            motion = transition != 0f && animators
        }
        return motion
    }

    // ------------------------------------------------------------------------------------------
    // Sahneyi kur (yalnızca hava ya da boyut değişince)
    // ------------------------------------------------------------------------------------------

    private fun build(w: Float, h: Float) {
        val rnd = Random(kind.hashCode() * 31L + (heavy * 10).toInt())
        fun r() = rnd.nextFloat()
        fun rd() = rnd.nextDouble()
        val top = topInset * dp

        val starCount = if (isDay) 0 else when (kind) { "clear" -> 50; "partly" -> 20; else -> 0 }
        stars = List(starCount) {
            Star(r() * w, 8 * dp + r() * h * 0.7f, (0.75f + r() * 1.25f) * dp, 1.0 / (3 + rd() * 4), rd(), 0.25f + r() * 0.3f)
        }

        val cloudCount = when (kind) {
            "clear" -> if (heavy > 0f) 1 else 0 // az bulutlu: tek küçük bulut
            "partly" -> 4; "cloudy" -> 6; "drizzle" -> 4; "rain" -> 5; "snow" -> 3; "storm" -> 6
            else -> 0
        }
        clouds = List(cloudCount) { i ->
            val cw = when (kind) {
                "clear" -> 110 * dp
                "partly" -> (150 + r() * 130) * dp
                else -> (130 + r() * 120) * dp
            }
            Cloud(cloudPath(cw), cw, top + i.toFloat() / cloudCount * h * 0.55f + r() * 40 * dp, 1.0 / (60 + rd() * 60), (i + rd() * 0.6) / cloudCount)
        }

        bands = if (kind == "fog") {
            List(6) { i -> Band(h * (0.08f + i * 0.15f) + r() * 30 * dp, (70 + r() * 60) * dp, 1.0 / (15 + rd() * 15), rd(), (30 + r() * 40) * dp) }
        } else emptyList()

        val dropCount = when (kind) { "drizzle" -> 26; "rain" -> 36 + (heavy * 30).toInt(); "storm" -> 70; else -> 0 }
        val fast = when (kind) { "storm" -> 1.35; "drizzle" -> 0.7; else -> 1.0 }
        val long = when (kind) { "storm" -> 1.3f; "drizzle" -> 0.6f; else -> 1f }
        slant = when (kind) { "storm" -> 16f; "drizzle" -> 4f; else -> 9f }
        drift = tan(Math.toRadians(slant.toDouble())).toFloat() * (h + 120 * dp)
        drops = List(dropCount) {
            Drop(r() * (w + drift), (18 + r() * 16) * long * dp, (2.4f + r() * 1.2f) * dp, (0.75 + rd() * 0.33) * fast, rd())
        }

        val flakeCount = if (kind == "snow") 40 + (heavy * 30).toInt() else 0
        flakes = List(flakeCount) { i ->
            Flake(
                r() * w, (2.5f + r() * 3f) * dp, i % 5 == 0, 1.0 / (7 + rd() * 5), rd(),
                1.0 / (2.4 + rd() * 1.6), rd(), (8 + r() * 16) * dp,
            )
        }
        frontCloud = if (kind == "partly") cloudPath(170 * dp) else null
        val r = 38 * dp
        val cx = w - 64 * dp
        val cy = (topInset + 250) * dp
        moonPath = Path().apply {
            addCircle(cx, cy, r, Path.Direction.CW)
            op(Path().apply { addCircle(cx + r * 0.5f, cy - r * 0.32f, r * 0.86f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
        }
        built = true
    }

    /** Üst üste binen yuvarlaklardan tek parça bulut (tek seferde boyanır: üst üste binen yerler koyulaşmaz). */
    private fun cloudPath(w: Float): Path {
        val h = w * 0.58f
        return Path().apply {
            fillType = Path.FillType.WINDING
            addRoundRect(RectF(w * 0.05f, h - w * 0.26f, w * 0.95f, h), w * 0.13f, w * 0.13f, Path.Direction.CW)
            fun part(left: Float, bottom: Float, size: Float) {
                addCircle((left + size / 2) * w, h - (bottom + size / 2) * w, size / 2 * w, Path.Direction.CW)
            }
            part(0.14f, 0.06f, 0.32f)
            part(0.36f, 0.08f, 0.46f)
            part(0.6f, 0.06f, 0.28f)
        }
    }

    // ------------------------------------------------------------------------------------------
    // Çizim
    // ------------------------------------------------------------------------------------------

    private fun frac(x: Double) = (x - floor(x)).toFloat()

    private fun color(c: Int, alpha: Float): Int = Color.argb((alpha * 255).toInt().coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (!built) build(w, h)

        val now = SystemClock.uptimeMillis()
        val moving = motionAllowed(now)
        val t = if (moving) (now - start) / 1000.0 else 0.0

        val storm = kind == "storm"
        val grey = kind == "rain" || kind == "drizzle" || kind == "snow"
        val cloudColor = when {
            storm -> color(0xFF8E86A8.toInt(), 0.35f)
            !isDay -> color(0xFFAFC0D4.toInt(), 0.16f)
            else -> color(if (grey) 0xFFEEF2F6.toInt() else Color.WHITE, if (kind == "cloudy" || grey) 0.75f else 0.9f)
        }
        val dropColor = when {
            storm -> Color.argb(140, 210, 214, 240)
            !isDay -> Color.argb(128, 190, 215, 240)
            else -> Color.argb(128, 30, 60, 100)
        }
        val fogColor = if (isDay) Color.argb(102, 255, 255, 255) else Color.argb(26, 200, 215, 230)
        val flakeColor = if (isDay) Color.WHITE else Color.argb(230, 255, 255, 255)

        // Güneş / ay saatin sağında: kartların arkasında kalmaz, durum çubuğu simgelerini örtmez.
        val orbX = w - 64 * dp
        val orbY = (topInset + 250) * dp

        // Yıldızlar
        for (s in stars) {
            val p = frac(s.phase + t * s.speed)
            val a = s.low + (1f - s.low) * (0.5f - 0.5f * cos(2 * PI * p).toFloat())
            fill.color = color(Color.WHITE, a)
            canvas.drawCircle(s.x, s.y, s.r, fill)
        }

        if (kind == "clear" || kind == "partly") {
            if (isDay) drawSun(canvas, orbX, orbY, t, partly = kind == "partly") else drawMoon(canvas, orbX, orbY)
        }
        // Parçalı bulutlu: güneş / ay büyük bir bulutun arkasında yarı saklı, bulut hafifçe salınır.
        frontCloud?.let { path ->
            val sway = sin(2 * PI * t / 10).toFloat() * 8 * dp
            fill.color = if (isDay) Color.argb(245, 255, 255, 255) else Color.argb(235, 0x46, 0x56, 0x6C)
            canvas.save()
            canvas.translate(orbX - 125 * dp + sway, orbY - 15 * dp)
            canvas.drawPath(path, fill)
            canvas.restore()
        }

        // Sis
        fill.color = fogColor
        for (b in bands) {
            val off = sin(2 * PI * (b.phase + t * b.speed)).toFloat() * b.shift
            rect.set(-80 * dp + off, b.y, w + 80 * dp + off, b.y + b.h)
            canvas.drawRoundRect(rect, b.h / 2, b.h / 2, fill)
        }

        // Bulutlar soldan sağa süzülür
        fill.color = cloudColor
        for (c in clouds) {
            val x = -c.w + frac(c.phase + t * c.speed) * (w + c.w)
            canvas.save()
            canvas.translate(x, c.y)
            canvas.drawPath(c.path, fill)
            canvas.restore()
        }

        // Yağmur damlaları: eğik düşer
        if (drops.isNotEmpty()) {
            line.color = dropColor
            val rad = Math.toRadians(slant.toDouble())
            val sx = sin(rad).toFloat()
            val cy = cos(rad).toFloat()
            for (d in drops) {
                val p = frac(d.phase + t * d.speed)
                val y = -60 * dp + p * (h + 120 * dp)
                val x = d.x - p * drift
                line.strokeWidth = d.thick
                canvas.drawLine(x, y, x + sx * d.len, y - cy * d.len, line)
            }
        }

        // Kar taneleri: salınarak yavaşça düşer; beşte biri altı kollu kar kristali
        if (flakes.isNotEmpty()) {
            fill.color = flakeColor
            line.color = flakeColor
            line.strokeWidth = 1.8f * dp
            for (f in flakes) {
                val y = -30 * dp + frac(f.phase + t * f.speed) * (h + 60 * dp)
                val x = f.x + sin(2 * PI * (f.swayPhase + t * f.swaySpeed)).toFloat() * f.sway
                if (f.crystal) {
                    val arm = f.r * 2.2f
                    for (k in 0 until 3) {
                        val a = PI / 3 * k + PI / 2
                        val ax = cos(a).toFloat() * arm
                        val ay = sin(a).toFloat() * arm
                        canvas.drawLine(x - ax, y - ay, x + ax, y + ay, line)
                    }
                } else {
                    canvas.drawCircle(x, y, f.r, fill)
                }
            }
        }

        // Sonraki kare: yağmur hızlı düştüğü için her ekran karesinde, kar saniyede ~30, yavaş
        // süzülen bulut / sis / güneş / yıldız ~15 kare (fark görünmez, pil korunur). Hareket kapalıysa
        // yalnızca ara sıra (ayar açılırsa sahne yeniden kıpırdasın diye).
        when {
            !moving -> postInvalidateDelayed(3000)
            drops.isNotEmpty() -> postInvalidateOnAnimation()
            flakes.isNotEmpty() -> postInvalidateDelayed(33)
            else -> postInvalidateDelayed(66)
        }
    }

    /**
     * Güneşli: büyük, parlak, ışıltısı nabız gibi atan güneş. Parçalı bulutlu: daha küçük ve soluk
     * (önündeki bulutla birlikte çizilir).
     */
    private fun drawSun(canvas: Canvas, cx: Float, cy: Float, t: Double, partly: Boolean) {
        val size = (if (partly) 70 else 96) * dp
        if (partly) {
            fill.color = Color.argb(45, 255, 236, 150)
            canvas.drawCircle(cx, cy, size * 1.2f, fill)
        } else {
            val pulse = 1f + 0.07f * (1f - cos(2 * PI * t / 6).toFloat())
            fill.color = Color.argb(40, 255, 240, 170)
            canvas.drawCircle(cx, cy, size * 1.9f * pulse, fill)
            fill.color = Color.argb(90, 255, 236, 150)
            canvas.drawCircle(cx, cy, size * 1.35f * pulse, fill)
            fill.color = Color.argb(115, 255, 224, 110)
            canvas.drawCircle(cx, cy, size * 0.9f, fill)
        }

        line.color = if (partly) Color.argb(190, 255, 201, 60) else 0xFFFFC93C.toInt()
        line.strokeWidth = (if (partly) 6 else 8) * dp
        val turn = Math.toRadians(t % 360)
        val inner = size * 0.66f + 4 * dp
        val outer = size * 1.06f - 4 * dp
        for (i in 0 until 12) {
            val a = turn + PI / 6 * i
            val dx = cos(a).toFloat()
            val dy = sin(a).toFloat()
            canvas.drawLine(cx + dx * inner, cy + dy * inner, cx + dx * outer, cy + dy * outer, line)
        }

        fill.color = 0xFFFFD23F.toInt()
        canvas.drawCircle(cx, cy, size / 2, fill)
        line.color = 0xFFFFE47A.toInt()
        line.strokeWidth = 4 * dp
        canvas.drawCircle(cx, cy, size / 2 - 2 * dp, line)
    }

    private fun drawMoon(canvas: Canvas, cx: Float, cy: Float) {
        fill.color = Color.argb(18, 245, 235, 200)
        canvas.drawCircle(cx, cy, 92 * dp, fill)
        fill.color = Color.argb(26, 245, 235, 200)
        canvas.drawCircle(cx, cy, 64 * dp, fill)
        fill.color = 0xFFF4E8C1.toInt()
        canvas.drawPath(moonPath, fill)
    }
}
