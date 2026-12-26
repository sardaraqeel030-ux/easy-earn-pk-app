package com.easyearnpk.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.*

/** Offline daily content and prayer reminder scheduler. */
object DailyNotificationScheduler {
    const val ACTION = "com.easyearnpk.app.DAILY_LIFE_OS_NOTIFICATION"
    private const val PREFS = "life_os_notifications"
    private const val CHANNEL = "life_os_daily"
    private const val MORNING_ID = 6
    private const val REFRESH_ID = 7

    data class City(val name: String, val latitude: Double, val longitude: Double) {
        override fun toString(): String = name
    }

    val cities = listOf(
        City("Karachi", 24.8607, 67.0011),
        City("Lahore", 31.5204, 74.3587),
        City("Islamabad", 33.6844, 73.0479),
        City("Rawalpindi", 33.5651, 73.0169),
        City("Peshawar", 34.0151, 71.5249),
        City("Quetta", 30.1798, 66.9750),
        City("Multan", 30.1575, 71.5249),
        City("Faisalabad", 31.4504, 73.1350),
        City("Hyderabad", 25.3960, 68.3578),
        City("Sialkot", 32.4945, 74.5229)
    )

    fun enabled(context: Context, key: String): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(key, true)

    fun setEnabled(context: Context, key: String, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(key, value).apply()
        schedule(context)
    }

    fun cityName(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("city", "Karachi") ?: "Karachi"

    fun setEidDate(context: Context, key: String, year: Int, month: Int, day: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key, String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)).apply()
        schedule(context)
    }

    fun funEidDate(context: Context, key: String): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, "") ?: ""

    fun setCity(context: Context, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("city", name).apply()
        schedule(context)
    }

    fun schedule(context: Context) {
        createChannel(context)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (id in 1..REFRESH_ID) {
            val old = PendingIntent.getBroadcast(context, id, Intent(context, DailyNotificationReceiver::class.java).setAction(ACTION), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            if (old != null) alarm.cancel(old)
        }

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val city = cities.firstOrNull { it.name == cityName(context) } ?: cities[0]
        val prayerTimes = PrayerTimeCalculator.forDate(cal, city.latitude, city.longitude)
        if (enabled(context, "prayers")) {
            val labels = listOf("فجر", "ظہر", "عصر", "مغرب", "عشاء")
            prayerTimes.forEachIndexed { index, minutes ->
                val trigger = nextOccurrence(cal, minutes)
                if (trigger > now) scheduleOne(context, index + 1, trigger, "PRAYER", labels[index])
            }
        }
        if (enabled(context, "morning")) {
            val morning = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 8); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
            }
            scheduleOne(context, MORNING_ID, morning.timeInMillis, "MORNING", "")
        }
        val refresh = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 5); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        scheduleOne(context, REFRESH_ID, refresh.timeInMillis, "REFRESH", "")
    }

    private fun nextOccurrence(base: Calendar, minutes: Double): Long {
        val c = base.clone() as Calendar
        val hour = floor(minutes / 60.0).toInt().coerceIn(0, 23)
        val minute = (minutes - hour * 60).roundToInt().coerceIn(0, 59)
        c.set(Calendar.HOUR_OF_DAY, hour); c.set(Calendar.MINUTE, minute); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    private fun scheduleOne(context: Context, id: Int, time: Long, kind: String, prayer: String) {
        val intent = Intent(context, DailyNotificationReceiver::class.java).setAction(ACTION)
            .putExtra("kind", kind).putExtra("prayer", prayer)
        val pending = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
        else alarm.set(AlarmManager.RTC_WAKEUP, time, pending)
    }

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Daily Islamic reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Daily reminders, Islamic reflections and prayer notifications"
            })
        }
    }

    fun showWelcome(context: Context, name: String): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false

        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = context.getSystemService(NotificationManager::class.java)
                .getNotificationChannel(CHANNEL)
            if (channel == null || channel.importance == NotificationManager.IMPORTANCE_NONE) return false
        }

        val displayName = name.trim().ifBlank { "دوست" }
        val body = "$displayName، Life OS Family میں خوش آمدید! 🎉 اللہ تعالیٰ آپ کے دن میں برکت عطا فرمائے۔"
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.life_os_icon)
            .setContentTitle("Life OS Family 🌿")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify(1001, notification)
        return true
    }

    fun show(context: Context, kind: String, prayer: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val name = context.getSharedPreferences("life_os_profile", Context.MODE_PRIVATE).getString("name", "")?.substringBefore(" ")?.ifBlank { "" } ?: ""
        val title: String
        val body: String
        if (kind == "PRAYER") {
            title = if (name.isBlank()) prayer + " کا وقت ہوگیا ہے" else "$name، $prayer کا وقت ہوگیا ہے"
            body = if (name.isBlank()) "اب نماز ادا کر لیجیے۔ اللہ تعالیٰ آپ کی عبادت قبول فرمائے۔" else "$name، اب نماز ادا کر لیجیے۔ اللہ تعالیٰ آپ کی عبادت قبول فرمائے۔"
        } else {
            val today = Calendar.getInstance()
            val dateToken = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(today.time)
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val message = when (dateToken) {
                prefs.getString("eid_fitr", "") -> Pair("عید الفطر مبارک 🌙", "اللہ تعالیٰ آپ کی عبادات، روزوں اور نیکیوں کو قبول فرمائے۔ اپنے گھر والوں اور ضرورت مندوں کو خوشیوں میں شامل کریں۔")
                prefs.getString("eid_adha", "") -> Pair("عید الاضحیٰ مبارک 🐑", "اللہ تعالیٰ آپ کی قربانی اور نیک اعمال قبول فرمائے۔ عید کی خوشیاں دوسروں کے ساتھ بانٹیں۔")
                else -> dailyMessage(today, name)
            }
            title = if (name.isBlank()) message.first else "$name، " + message.first
            body = if (name.isBlank()) message.second else "$name، " + message.second
        }
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.life_os_icon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }

    private fun dailyMessage(date: Calendar, name: String): Pair<String, String> {
        val month = date.get(Calendar.MONTH) + 1
        val day = date.get(Calendar.DAY_OF_MONTH)
        if (month == 12 && day == 25) return Pair("آج 25 دسمبر ہے 🇵🇰", "آج قائداعظم ڈے ہے۔ دیانت داری، محنت اور نظم و ضبط کو اپنی زندگی کا حصہ بنائیں۔")
        if (month == 3 && day == 23) return Pair("یومِ پاکستان مبارک 🇵🇰", "آج کے دن اتحاد، امید اور ذمہ داری کا پیغام یاد رکھیں۔")
        val pool = listOf(
            Pair("آج کی خوبصورت یاددہانی 🌿", "مسکرانا بھی صدقہ ہے۔ آج کسی ایک شخص کے ساتھ نرمی اور اچھے اخلاق سے پیش آئیں۔"),
            Pair("ایک چھوٹی سی نیکی ❤️", "کسی کی مدد کریں، چاہے وہ صرف اچھا لفظ ہی کیوں نہ ہو۔ نیکی کبھی چھوٹی نہیں ہوتی۔"),
            Pair("آج کی اسلامی بات ☾", "نماز کو اپنے دن کا مرکز بنائیں؛ باقی کام اس کے اردگرد ترتیب دیں۔"),
            Pair("دل کو سکون دیں", "چند لمحے اللہ کا ذکر کریں اور دل سے شکر ادا کریں۔"),
            Pair("سردیوں کی نرم یاددہانی 💧", "سردی میں بھی پانی پینا نہ بھولیں۔ دن بھر وقفے وقفے سے پانی پیتے رہیں، اپنی پیاس اور موسم کے مطابق۔"),
            Pair("آج کا اچھا کام", "والدین اور گھر والوں سے محبت اور احترام سے بات کریں۔"),
            Pair("قرآن سے تعلق 📖", "آج قرآنِ پاک کی چند آیات ترجمے کے ساتھ پڑھنے کے لیے وقت نکالیں۔"),
            Pair("غصے پر قابو", "جواب دینے سے پہلے ایک لمحہ رکیں۔ نرم لہجہ بہت سے مسائل آسان کر دیتا ہے۔"),
            Pair("شکر کی عادت", "آج اپنی زندگی کی تین نعمتیں یاد کریں اور الحمدللہ کہیں۔"),
            Pair("وقت کی قدر ⏳", "آج کا ایک ضروری کام ابھی مکمل کریں؛ چھوٹے قدم بڑی کامیابی بناتے ہیں۔"),
            Pair("صفائی نصف ایمان", "اپنے کمرے، میز یا بیگ کی تھوڑی سی صفائی کر لیں۔"),
            Pair("آج کی دعا", "اللہ تعالیٰ سے علمِ نافع، اچھے اخلاق اور حلال و پاکیزہ رزق کی دعا کریں۔"),
            Pair("اچھی صحبت", "ایسے دوستوں کے ساتھ وقت گزاریں جو آپ کو اچھائی اور علم کی طرف بڑھائیں۔"),
            Pair("سونے سے پہلے", "آج کی غلطیوں سے سبق لیں، دل صاف رکھیں اور کل کے لیے اچھی نیت کریں۔")
        )
        val index = (date.get(Calendar.DAY_OF_YEAR) - 1) % pool.size
        val item = pool[index]
        return Pair(if (name.isBlank()) item.first else "السلام علیکم، " + name + "!", item.second)
    }
}

class DailyNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra("kind") ?: "REFRESH"
        if (kind != "REFRESH") DailyNotificationScheduler.show(context, kind, intent.getStringExtra("prayer") ?: "")
        DailyNotificationScheduler.schedule(context)
    }
}

object PrayerTimeCalculator {
    // Offline Karachi-method approximation: Fajr 18°, Isha 18°, Hanafi Asr shadow factor 2.
    fun forDate(date: Calendar, latitude: Double, longitude: Double): List<Double> {
        val day = date.get(Calendar.DAY_OF_YEAR).toDouble()
        val gamma = 2.0 * Math.PI / 365.0 * (day - 1.0)
        val eq = 229.18 * (0.000075 + 0.001868 * cos(gamma) - 0.032077 * sin(gamma) - 0.014615 * cos(2 * gamma) - 0.040849 * sin(2 * gamma))
        val decl = 0.006918 - 0.399912 * cos(gamma) + 0.070257 * sin(gamma) - 0.006758 * cos(2 * gamma) + 0.000907 * sin(2 * gamma) - 0.002697 * cos(3 * gamma) + 0.00148 * sin(3 * gamma)
        val tz = date.getTimeZone().rawOffset / 3600000.0
        val noon = 12.0 + tz - longitude / 15.0 - eq / 60.0
        fun angleTime(angle: Double): Double {
            val lat = Math.toRadians(latitude)
            val a = Math.toRadians(angle)
            val c = (sin(a) - sin(lat) * sin(decl)) / (cos(lat) * cos(decl))
            return if (c < -1.0 || c > 1.0) Double.NaN else Math.toDegrees(acos(c)) / 15.0
        }
        val fajr = noon - angleTime(-18.0)
        val sunrise = noon - angleTime(-0.833)
        val sunset = noon + angleTime(-0.833)
        val isha = noon + angleTime(-18.0)
        val lat = Math.toRadians(latitude)
        val asrAltitude = -Math.toDegrees(atan(1.0 / (2.0 + tan(abs(lat - decl)))))
        val asr = noon + angleTime(asrAltitude)
        return listOf(fajr, noon + 2.0 / 60.0, asr, sunset + 2.0 / 60.0, isha).map { value ->
            if (value.isNaN()) 12.0 * 60.0 else ((value % 24.0 + 24.0) % 24.0) * 60.0
        }
    }
}
