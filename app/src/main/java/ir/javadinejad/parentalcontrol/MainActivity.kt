package ir.javadinejad.parentalcontrol

import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.DateFormat
import java.util.Date
class MainActivity : Activity() {
    private lateinit var report: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            layoutDirection = ViewGroup.LAYOUT_DIRECTION_RTL
            gravity = Gravity.TOP
        }
        fun text(value: String, size: Float = 16f) = TextView(this).apply {
            this.text = value
            textSize = size
            setPadding(0, 0, 0, pad / 2)
        }
        layout.addView(text("نظارت والدین", 26f))
        layout.addView(text("نسخه آزمایشی شفاف و با اطلاع کاربر"))
        layout.addView(text("این نسخه فقط گزارش استفاده از برنامه‌ها را پس از فعال‌سازی دسترسی ویژه اندروید نمایش می‌دهد. هیچ فعالیت پنهانی، ضبط صدا یا تصویر انجام نمی‌دهد."))
        val permission = Button(this).apply {
            this.text = "فعال‌سازی دسترسی گزارش برنامه‌ها"
            setOnClickListener { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
        }
        layout.addView(permission)
        val refresh = Button(this).apply {
            this.text = "به‌روزرسانی گزارش"
            setOnClickListener { showUsage() }
        }
        layout.addView(refresh)
        report = text("برای مشاهده گزارش، دسترسی مربوطه را فعال کنید.")
        layout.addView(report)
        layout.addView(text("طراح: مهندس مرتضی صادق جوادی", 14f))
        val scroll = ScrollView(this).apply { addView(layout) }
        setContentView(scroll)
        showUsage()
    }

    override fun onResume() {
        super.onResume()
        if (::report.isInitialized) showUsage()
    }

    private fun hasUsageAccess(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        return appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            packageName
        ) == AppOpsManager.MODE_ALLOWED
    }

    private fun showUsage() {
        if (!hasUsageAccess()) {
            report.text = "دسترسی گزارش برنامه‌ها هنوز فعال نشده است."
            return
        }
        val manager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val start = end - 24L * 60L * 60L * 1000L
        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            .filter { it.totalTimeInForeground > 0 }
            .sortedByDescending { it.totalTimeInForeground }
            .take(20)
        if (stats.isEmpty()) {
            report.text = "برای بازه انتخاب‌شده گزارشی در دسترس نیست."
            return
        }
        val lines = stats.map {
            val mins = it.totalTimeInForeground / 60000
            "• ${it.packageName}\n   ${mins} دقیقه"
        }
        report.text = "گزارش تقریبی ۲۴ ساعت اخیر:\n\n" + lines.joinToString("\n\n") +
            "\n\nآخرین به‌روزرسانی: " + DateFormat.getDateTimeInstance().format(Date())
    }
}