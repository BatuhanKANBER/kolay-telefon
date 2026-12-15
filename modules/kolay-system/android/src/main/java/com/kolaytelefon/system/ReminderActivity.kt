package com.kolaytelefon.system

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.window.OnBackInvokedDispatcher

/**
 * Hatırlatıcı çalınca açılan büyük pencere: kilit ekranının üstünde görünür ve ekranı yakar.
 * TAMAM alarmı susturur; "10 DAKİKA SONRA" erteler. Geri tuşu yanlışlıkla kapatmasın diye
 * bir şey yapmaz.
 *
 * Uygulamanın JS tarafı kapalı olsa bile anında açılsın diye React Native değil, düz Android
 * görünümleriyle çizilir.
 *
 * Yazılar zaten çok büyük olduğundan telefonun yazı boyutu bu ekranda en fazla [MAX_FONT_SCALE]
 * kat uygulanır; saat, başlık ve düğme yazıları yine de ekrana sığmazsa küçültülür (dar ekran,
 * büyütülmüş "Ekran boyutu", Android 13 ve öncesindeki doğrusal yazı büyütme).
 */
class ReminderActivity : Activity() {

    private var reminderId: String = ""
    private var reminderTitle: String = ""
    private var reminderTime: String = ""
    private lateinit var headerView: TextView
    private lateinit var titleView: TextView
    private lateinit var timeView: TextView
    private lateinit var okButton: Button
    private lateinit var snoozeButton: Button

    private val closeWhenStopped: (String) -> Unit = { id ->
        if (id == reminderId) runOnUiThread { finish() }
    }

    override fun attachBaseContext(newBase: Context) {
        val config = newBase.resources.configuration
        if (config.fontScale <= MAX_FONT_SCALE) return super.attachBaseContext(newBase)
        val capped = Configuration(config).apply { fontScale = MAX_FONT_SCALE }
        super.attachBaseContext(newBase.createConfigurationContext(capped))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { }
        }
        setContentView(buildLayout())
        SystemBars.useDarkIcons(this) // açık sarı zemin: durum çubuğu simgeleri koyu olsun
        show(intent)
        Reminders.onStopped = closeWhenStopped
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        show(intent)
    }

    override fun onResume() {
        super.onResume()
        Reminders.onScreenShown(this, reminderId, reminderTitle, reminderTime)
    }

    override fun onDestroy() {
        if (Reminders.onStopped === closeWhenStopped) Reminders.onStopped = null
        super.onDestroy()
    }

    @Deprecated("Android 13 öncesi geri tuşu")
    @Suppress("DEPRECATION")
    override fun onBackPressed() = Unit

    private fun show(intent: Intent) {
        reminderId = intent.getStringExtra(EXTRA_ID).orEmpty()
        reminderTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Hatırlatma" }
        reminderTime = intent.getStringExtra(EXTRA_TIME).orEmpty()
        titleView.text = reminderTitle
        timeView.text = reminderTime
        fitTexts()
    }

    /** Her yazıyı kendi boyutuna döndürür; sığmayanları sütun genişliğine göre küçültür. */
    private fun fitTexts() {
        val column = resources.displayMetrics.widthPixels - 2 * PADDING.dp
        val inButton = column - 2 * BUTTON_PADDING.dp
        fit(headerView, HEADER_SP, column)
        fit(timeView, TIME_SP, column)
        // Başlık birkaç satıra bölünebilir; yalnızca en uzun kelime tek satıra sığmalı.
        fit(titleView, TITLE_SP, column, wordByWord = true)
        fit(okButton, OK_SP, inButton)
        fit(snoozeButton, SNOOZE_SP, inButton)
    }

    private fun fit(view: TextView, sp: Float, maxWidth: Int, wordByWord: Boolean = false) {
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        val text = view.text.toString()
        val parts = if (wordByWord) text.split(Regex("\\s+")) else listOf(text)
        val widest = parts.maxOfOrNull { view.paint.measureText(it) } ?: return
        if (widest > maxWidth) {
            // %5 pay: ölçüm ile çizim arasındaki küçük farklar satırı kaydırmasın.
            view.setTextSize(TypedValue.COMPLEX_UNIT_PX, view.textSize * maxWidth / widest * 0.95f)
        }
    }

    private fun buildLayout(): View {
        // Dış çerçeve sistem çubuklarının altına girmez (fitsSystemWindows kendi dolgusunu ezer);
        // iç sütunun kendi kenar boşluğu korunur.
        val frame = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#FFF4CC"))
            fitsSystemWindows = true
        }
        // Çok küçük ekranlarda düğmeler dışarıda kalmasın diye kaydırılabilir; sığarsa tüm
        // yüksekliği kaplar ve yazılar ortada durur.
        val scroll = ScrollView(this).apply { isFillViewport = true }
        frame.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(PADDING.dp, PADDING.dp, PADDING.dp, PADDING.dp)
        }
        scroll.addView(column, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))

        // Yazılar ortada: üstte beliren bildirim şeridinin altında kalmasın.
        column.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f))
        headerView = text("⏰  HATIRLATMA", "#8A5A00")
        column.addView(headerView, wrap(top = 0))
        timeView = text("", "#111111").apply { maxLines = 1 }
        column.addView(timeView, wrap(top = 8))
        titleView = text("", "#111111")
        column.addView(titleView, wrap(top = 8))
        column.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f).apply { topMargin = 24.dp })

        okButton = button("TAMAM", Color.WHITE, minHeight = 120, fill = Color.parseColor("#1B7F3B")) {
            Reminders.stop(this, reminderId)
            finish()
        }
        column.addView(okButton, wrap(top = 0))
        snoozeButton = button("10 DAKİKA SONRA", Color.parseColor("#111111"), minHeight = 88, stroke = Color.parseColor("#8A7A50")) {
            Reminders.snooze(this, reminderId)
            finish()
        }
        column.addView(snoozeButton, wrap(top = 16))
        return frame
    }

    private fun text(value: String, color: String) = TextView(this).apply {
        text = value
        setTextColor(Color.parseColor(color))
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    /** Düğme en az [minHeight] dp yüksekliğinde; yazı büyükse kendisi uzar. */
    private fun button(
        label: String,
        textColor: Int,
        minHeight: Int,
        fill: Int = Color.TRANSPARENT,
        stroke: Int? = null,
        onClick: () -> Unit,
    ) = Button(this).apply {
        text = label
        isAllCaps = false
        maxLines = 1
        setTextColor(textColor)
        typeface = Typeface.DEFAULT_BOLD
        stateListAnimator = null
        this.minHeight = minHeight.dp
        minimumHeight = minHeight.dp
        setPadding(BUTTON_PADDING.dp, 8.dp, BUTTON_PADDING.dp, 8.dp)
        background = GradientDrawable().apply {
            cornerRadius = 32.dp.toFloat()
            setColor(fill)
            if (stroke != null) setStroke(3.dp, stroke)
        }
        setOnClickListener { onClick() }
    }

    private fun wrap(top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
    ).apply { topMargin = top.dp }

    private val Int.dp: Int get() = (this * resources.displayMetrics.density).toInt()

    companion object {
        private const val EXTRA_ID = "id"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_TIME = "time"

        private const val MAX_FONT_SCALE = 1.5f
        private const val PADDING = 24
        private const val BUTTON_PADDING = 16
        private const val HEADER_SP = 24f
        private const val TIME_SP = 80f
        private const val TITLE_SP = 40f
        private const val OK_SP = 34f
        private const val SNOOZE_SP = 24f

        fun intent(context: Context, id: String, title: String, time: String): Intent =
            Intent(context, ReminderActivity::class.java)
                .putExtra(EXTRA_ID, id)
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_TIME, time)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
