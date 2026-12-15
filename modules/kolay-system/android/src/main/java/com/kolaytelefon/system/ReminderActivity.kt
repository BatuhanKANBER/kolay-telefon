package com.kolaytelefon.system

import android.app.Activity
import android.content.Context
import android.content.Intent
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
import android.widget.TextView
import android.window.OnBackInvokedDispatcher

/**
 * Hatırlatıcı çalınca açılan büyük pencere: kilit ekranının üstünde görünür ve ekranı yakar.
 * TAMAM alarmı susturur; "10 DAKİKA SONRA" erteler. Geri tuşu yanlışlıkla kapatmasın diye
 * bir şey yapmaz.
 *
 * Uygulamanın JS tarafı kapalı olsa bile anında açılsın diye React Native değil, düz Android
 * görünümleriyle çizilir.
 */
class ReminderActivity : Activity() {

    private var reminderId: String = ""
    private lateinit var titleView: TextView
    private lateinit var timeView: TextView

    private val closeWhenStopped: (String) -> Unit = { id ->
        if (id == reminderId) runOnUiThread { finish() }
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
        show(intent)
        Reminders.onStopped = closeWhenStopped
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        show(intent)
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
        titleView.text = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Hatırlatma" }
        timeView.text = intent.getStringExtra(EXTRA_TIME).orEmpty()
    }

    private fun buildLayout(): View {
        // Dış çerçeve sistem çubuklarının altına girmez (fitsSystemWindows kendi dolgusunu ezer);
        // iç sütunun kendi kenar boşluğu korunur.
        val frame = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#FFF4CC"))
            fitsSystemWindows = true
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        frame.addView(column, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // Yazılar ortada: üstte beliren bildirim şeridinin altında kalmasın.
        column.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f))
        column.addView(text("⏰  HATIRLATMA", 24f, "#8A5A00", bold = true), wrap(top = 0))
        timeView = text("", 80f, "#111111", bold = true)
        column.addView(timeView, wrap(top = 8))
        titleView = text("", 40f, "#111111", bold = true)
        column.addView(titleView, wrap(top = 8))
        column.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f))

        column.addView(
            button("TAMAM", 34f, Color.WHITE, fill = Color.parseColor("#1B7F3B")) {
                Reminders.stop(this, reminderId)
                finish()
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(120)),
        )
        column.addView(
            button("10 DAKİKA SONRA", 24f, Color.parseColor("#111111"), stroke = Color.parseColor("#8A7A50")) {
                Reminders.snooze(this, reminderId)
                finish()
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(88)).apply { topMargin = dp(16) },
        )
        return frame
    }

    private fun text(value: String, sp: Float, color: String, bold: Boolean) = TextView(this).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(Color.parseColor(color))
        gravity = Gravity.CENTER
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun button(label: String, sp: Float, textColor: Int, fill: Int = Color.TRANSPARENT, stroke: Int? = null, onClick: () -> Unit) =
        Button(this).apply {
            text = label
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
            setTextColor(textColor)
            typeface = Typeface.DEFAULT_BOLD
            stateListAnimator = null
            background = GradientDrawable().apply {
                cornerRadius = dp(32).toFloat()
                setColor(fill)
                if (stroke != null) setStroke(dp(3), stroke)
            }
            setOnClickListener { onClick() }
        }

    private fun wrap(top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
    ).apply { topMargin = dp(top) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object {
        private const val EXTRA_ID = "id"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_TIME = "time"

        fun intent(context: Context, id: String, title: String, time: String): Intent =
            Intent(context, ReminderActivity::class.java)
                .putExtra(EXTRA_ID, id)
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_TIME, time)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
