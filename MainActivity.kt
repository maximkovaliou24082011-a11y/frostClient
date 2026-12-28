package com.frostclient.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.view.WindowManager
import kotlin.random.Random

class MainActivity : Activity() {
    private val mcPackage = "com.mojang.minecraftpe"
    private val prefs by lazy { getSharedPreferences("frost_settings", MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var profileInfo: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 17, 42)
        window.navigationBarColor = Color.rgb(5, 17, 42)
        buildScreen()
        refreshDeviceInfo()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(28), dp(24), dp(24))
            setBackgroundColor(Color.rgb(5, 17, 42))
        }
        val snow = SnowView(this)
        val frame = android.widget.FrameLayout(this)
        frame.addView(snow, android.widget.FrameLayout.LayoutParams(-1, -1))
        frame.addView(root, android.widget.FrameLayout.LayoutParams(-1, -1))

        root.addView(label("❄", 48, Color.rgb(139, 216, 255)))
        root.addView(label("FrostClient", 34, Color.WHITE, true))
        root.addView(label("BEDROCK LAUNCHER  •  WINTER EDITION", 11, Color.rgb(176, 211, 241)))
        root.addView(space(24))

        val launch = button("ЗАПУСТИТЬ MINECRAFT")
        launch.setOnClickListener { launchMinecraft() }
        root.addView(launch, matchWrap())

        root.addView(space(18))
        root.addView(label("ПРОФИЛЬ ПРОИЗВОДИТЕЛЬНОСТИ", 13, Color.rgb(139, 216, 255), true))
        root.addView(space(8))

        val profileRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf("Performance", "Balanced", "Quality").forEach { name ->
            val b = Button(this).apply {
                text = name
                textSize = 10f
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(177, 31, 57)))
                setOnClickListener {
                    prefs.edit().putString("profile", name).apply()
                    updateProfile()
                    Toast.makeText(this@MainActivity, "Профиль $name сохранён", Toast.LENGTH_SHORT).show()
                }
            }
            profileRow.addView(b, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                marginEnd = dp(4); marginStart = dp(4)
            })
        }
        root.addView(profileRow, matchWrap())
        root.addView(space(10))
        profileInfo = label("", 13, Color.WHITE)
        root.addView(profileInfo)
        root.addView(space(20))

        val infoButton = button("ИНФОРМАЦИЯ ОБ УСТРОЙСТВЕ")
        infoButton.setOnClickListener { showDeviceInfo() }
        root.addView(infoButton, matchWrap())

        root.addView(space(10))
        val tipsButton = button("РЕКОМЕНДАЦИИ ПО FPS")
        tipsButton.setOnClickListener { showOptimizationTips() }
        root.addView(tipsButton, matchWrap())

        root.addView(space(18))
        status = label("", 13, Color.rgb(189, 216, 242))
        root.addView(status)
        root.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))
        root.addView(label("Неофициальный лаунчер. Не изменяет файлы Minecraft.", 10, Color.rgb(150, 177, 205)))
        setContentView(frame)
        updateProfile()
    }

    private fun launchMinecraft() {
        val launchIntent = packageManager.getLaunchIntentForPackage(mcPackage)
        if (launchIntent == null) {
            AlertDialog.Builder(this)
                .setTitle("Minecraft не найден")
                .setMessage("Установи Minecraft Bedrock Edition отдельно. FrostClient не содержит игру.")
                .setPositiveButton("Открыть Google Play") { _, _ ->
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW,
                            android.net.Uri.parse("market://details?id=$mcPackage")))
                    } catch (_: Exception) {
                        startActivity(Intent(Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://play.google.com/store/apps/details?id=$mcPackage")))
                    }
                }
                .setNegativeButton("Закрыть", null)
                .show()
            return
        }
        try {
            startActivity(launchIntent)
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось запустить Minecraft: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun refreshDeviceInfo() {
        val installed = try {
            val p = packageManager.getPackageInfo(mcPackage, 0)
            val version = if (Build.VERSION.SDK_INT >= 28) p.longVersionCode.toString() else @Suppress("DEPRECATION") p.versionCode.toString()
            "Minecraft обнаружен • versionCode $version"
        } catch (_: Exception) { "Minecraft не обнаружен" }
        status.text = installed
    }

    private fun showDeviceInfo() {
        val dm = resources.displayMetrics
        val refresh = try {
            (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.refreshRate
        } catch (_: Exception) { 0f }
        val am = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val mem = android.app.ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        val totalRam = mem.totalMem / (1024L * 1024L)
        val availRam = mem.availMem / (1024L * 1024L)
        val text = "Устройство: ${Build.MANUFACTURER} ${Build.MODEL}\n" +
            "Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
            "Экран: ${dm.widthPixels} × ${dm.heightPixels}\n" +
            "Частота экрана: ${refresh.toInt()} Гц\n" +
            "ОЗУ: ${totalRam} МБ, свободно системе: ${availRam} МБ\n\n" +
            "Это характеристики устройства, а не измерение FPS Minecraft."
        AlertDialog.Builder(this).setTitle("Устройство").setMessage(text)
            .setPositiveButton("ОК", null).show()
    }

    private fun showOptimizationTips() {
        val profile = prefs.getString("profile", "Balanced") ?: "Balanced"
        val tips = when (profile) {
            "Performance" -> "• Уменьши дальность прорисовки.\n• Отключи красивые визуальные эффекты, если они доступны.\n• Закрой фоновые приложения.\n• Оставь свободное место во внутренней памяти."
            "Quality" -> "• Повышай дальность прорисовки постепенно.\n• Используй высокое качество графики, если устройство справляется.\n• Следи за нагревом и стабильностью кадров."
            else -> "• Начни со средних настроек графики.\n• Подбирай дальность прорисовки постепенно.\n• Закрой тяжёлые фоновые приложения.\n• При нагреве снизь графическую нагрузку."
        }
        AlertDialog.Builder(this).setTitle("Рекомендации • $profile")
            .setMessage("$tips\n\nПрофиль сохраняется в FrostClient. Изменения настроек Minecraft нужно применить вручную в самой игре.")
            .setPositiveButton("Понятно", null).show()
    }

    private fun updateProfile() {
        if (::profileInfo.isInitialized) {
            profileInfo.text = "Активный профиль: ${prefs.getString("profile", "Balanced")}"
        }
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size.toFloat()
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(4), dp(5), dp(4), dp(5))
        }

    private fun button(text: String) = Button(this).apply {
        this.text = text
        textSize = 14f
        isAllCaps = false
        setTextColor(Color.WHITE)
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(190, 28, 54)))
    }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, dp(54))
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

private class SnowView(context: Context) : View(context) {
    private data class Flake(var x: Float, var y: Float, val r: Float, val speed: Float, val drift: Float)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val flakes = MutableList(65) {
        Flake(Random.nextFloat(), Random.nextFloat(), Random.nextFloat() * 2.5f + 1f,
            Random.nextFloat() * 2.2f + 0.7f, Random.nextFloat() * 0.5f - 0.25f)
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        paint.color = Color.WHITE
        flakes.forEach {
            paint.alpha = 100 + (it.r * 45).toInt().coerceIn(0, 130)
            canvas.drawCircle(it.x * width, it.y * height, it.r, paint)
            it.y += it.speed / height.coerceAtLeast(1)
            it.x += it.drift / width.coerceAtLeast(1)
            if (it.y > 1f) { it.y = 0f; it.x = Random.nextFloat() }
            if (it.x < 0f) it.x = 1f
            if (it.x > 1f) it.x = 0f
        }
        postInvalidateOnAnimation()
    }
}
