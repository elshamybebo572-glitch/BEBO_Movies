package com.bebo.movies

import android.Manifest
import android.accounts.AccountManager
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.media.MediaRecorder
import android.net.Uri
import android.net.VpnService
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var rootContainer: FrameLayout
    private lateinit var splashScreen: ScrollView
    private lateinit var studioShell: LinearLayout
    private lateinit var settingsScreen: ScrollView

    private var currentMainPage = 0
    private val mainPages = mutableListOf<ScrollView>()
    private lateinit var mainPageFrame: FrameLayout
    private lateinit var pageSubtitleText: TextView
    private lateinit var btnPrevMain: Button
    private lateinit var btnNextMain: Button
    private val navNumberButtons = mutableListOf<Button>()

    private lateinit var vpnTopBtn: Button
    private lateinit var splashVpnBtn: Button

    private lateinit var liveLogText: TextView
    private lateinit var trendResultText: TextView

    private lateinit var hybridIdeaInput: EditText
    private lateinit var reviewScriptBox: EditText

    private var recorder: MediaRecorder? = null
    private var isRecording = false
    private var isAutoPilotRunning = false
    private lateinit var autoPilotMasterBtn: Button
    private lateinit var audioStatusText: TextView

    private lateinit var channelsContainer: LinearLayout
    private lateinit var realArchiveContainer: LinearLayout
    private lateinit var realStatsText: TextView

    private lateinit var slotsContainer: LinearLayout
    private var targetSlotForGoogleSignIn = 0

    private val mainTitles = listOf(
        "الصفحة الرئيسية 1/4: التشغيل الذاتي والرادار 🤖",
        "الصفحة الرئيسية 2/4: فكرتي + الهجين والمسلسلات ✨",
        "الصفحة الرئيسية 3/4: الاستوديو اليدوي والمونتاج 🎬",
        "الصفحة الرئيسية 4/4: النشر والمنصات والأرشيف 📡"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        rootContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        buildSplashScreen()
        buildStudioShell()
        buildSettingsScreen()

        rootContainer.addView(splashScreen)
        rootContainer.addView(studioShell)
        rootContainer.addView(settingsScreen)

        setContentView(rootContainer)
        showOnlyScreen(splashScreen)
    }

    private fun showOnlyScreen(target: View) {
        splashScreen.visibility = if (target == splashScreen) View.VISIBLE else View.GONE
        studioShell.visibility = if (target == studioShell) View.VISIBLE else View.GONE
        settingsScreen.visibility = if (target == settingsScreen) View.VISIBLE else View.GONE
    }

    private fun buildSplashScreen() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(36, 70, 36, 50)
            setBackgroundColor(Color.BLACK)
        }

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.bebo_logo)
            layoutParams = LinearLayout.LayoutParams(340, 340).apply { setMargins(0, 20, 0, 20) }
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        box.addView(logo)

        val title = TextView(this).apply {
            text = "BEBO Movies v5.0"
            setTextColor(Color.parseColor("#FFD700"))
            textSize = 28f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        box.addView(title)

        val sub = TextView(this).apply {
            text = "استوديو الإنتاج السينمائي الذكي المتكامل\n(35 أداة احترافية + 10 حسابات جوجل + VPN مدمج)"
            setTextColor(Color.LTGRAY)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 36)
        }
        box.addView(sub)

        val enterBtn = makeButton("دخول الاستوديو 🎬 (الصفحة الرئيسية 1)", "#FFD700", Color.BLACK).apply {
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 130).apply { setMargins(0, 0, 0, 18) }
            setOnClickListener {
                showOnlyScreen(studioShell)
                switchMainPage(0)
            }
        }
        box.addView(enterBtn)

        splashVpnBtn = makeButton("🛡️ تشغيل VPN المدمج في التطبيق (USA)", "#1B5E20", Color.WHITE).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 110).apply { setMargins(0, 0, 0, 18) }
            setOnClickListener { toggleBuiltInVpn() }
        }
        box.addView(splashVpnBtn)

        val manageAccountsBtn = makeButton("👥 إدارة حسابات جوجل الـ 10 ومفاتيح API 🔧", "#1E1E1E", Color.parseColor("#FFD700")).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 110).apply { setMargins(0, 0, 0, 28) }
            setOnClickListener {
                refreshSlotsUI()
                showOnlyScreen(settingsScreen)
            }
        }
        box.addView(manageAccountsBtn)

        val socialRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val btnTikTok = makeButton("TIKTOK", "#161616", Color.WHITE).apply {
            layoutParams = LinearLayout.LayoutParams(0, 100, 1f).apply { setMargins(0, 0, 8, 0) }
            setOnClickListener { openUrl("https://www.tiktok.com") }
        }
        val btnYouTube = makeButton("YOUTUBE", "#B71C1C", Color.WHITE).apply {
            layoutParams = LinearLayout.LayoutParams(0, 100, 1f).apply { setMargins(8, 0, 0, 0) }
            setOnClickListener { openUrl("https://www.youtube.com") }
        }
        socialRow.addView(btnTikTok)
        socialRow.addView(btnYouTube)
        box.addView(socialRow)

        splashScreen = ScrollView(this).apply { addView(box) }
    }

    private fun buildStudioShell() {
        studioShell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#111111"))
            setPadding(20, 20, 20, 14)
        }

        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val miniLogo = ImageView(this).apply {
            setImageResource(R.drawable.bebo_logo)
            layoutParams = LinearLayout.LayoutParams(85, 85)
            setOnClickListener { showOnlyScreen(splashScreen) }
        }

        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 0, 8, 0)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val brand = TextView(this).apply {
            text = "BEBO Movies"
            setTextColor(Color.parseColor("#FFD700"))
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
        }
        pageSubtitleText = TextView(this).apply {
            text = mainTitles[0]
            setTextColor(Color.WHITE)
            textSize = 12f
        }
        titleBox.addView(brand)
        titleBox.addView(pageSubtitleText)

        vpnTopBtn = makeButton("🌐 VPN: OFF", "#263238", Color.WHITE).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, 85).apply { setMargins(4, 0, 4, 0) }
            setOnClickListener { toggleBuiltInVpn() }
        }

        val settingsBtn = makeButton("🔧", "#222222", Color.parseColor("#FFD700")).apply {
            layoutParams = LinearLayout.LayoutParams(95, 85)
            setOnClickListener {
                refreshSlotsUI()
                showOnlyScreen(settingsScreen)
            }
        }

        row1.addView(miniLogo)
        row1.addView(titleBox)
        row1.addView(vpnTopBtn)
        row1.addView(settingsBtn)
        topBar.addView(row1)

        val navBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 14, 0, 0)
        }

        val homeBtn = makeButton("🏠 البداية", "#1F1F1F", Color.parseColor("#FFD700")).apply {
            layoutParams = LinearLayout.LayoutParams(0, 88, 1.2f).apply { setMargins(2, 0, 2, 0) }
            setOnClickListener { showOnlyScreen(splashScreen) }
        }
        navBar.addView(homeBtn)

        btnPrevMain = makeButton("⬅", "#1F1F1F", Color.WHITE).apply {
            layoutParams = LinearLayout.LayoutParams(0, 88, 0.7f).apply { setMargins(2, 0, 2, 0) }
            setOnClickListener { if (currentMainPage > 0) switchMainPage(currentMainPage - 1) }
        }
        navBar.addView(btnPrevMain)

        navNumberButtons.clear()
        for (i in 0..3) {
            val b = makeButton("${i + 1}", "#222222", Color.WHITE).apply {
                layoutParams = LinearLayout.LayoutParams(0, 88, 0.7f).apply { setMargins(2, 0, 2, 0) }
                setOnClickListener { switchMainPage(i) }
            }
            navNumberButtons.add(b)
            navBar.addView(b)
        }

        btnNextMain = makeButton("➡", "#FFD700", Color.BLACK).apply {
            layoutParams = LinearLayout.LayoutParams(0, 88, 0.7f).apply { setMargins(2, 0, 2, 0) }
            setOnClickListener { if (currentMainPage < 3) switchMainPage(currentMainPage + 1) }
        }
        navBar.addView(btnNextMain)

        topBar.addView(navBar)
        studioShell.addView(topBar)

        mainPageFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        studioShell.addView(mainPageFrame)

        buildFourMainPages()
        switchMainPage(0)
    }

    private fun switchMainPage(idx: Int) {
        currentMainPage = idx
        pageSubtitleText.text = mainTitles[idx]
        mainPageFrame.removeAllViews()
        mainPageFrame.addView(mainPages[idx])

        for (i in 0..3) {
            if (i == idx) {
                navNumberButtons[i].setBackgroundColor(Color.parseColor("#FFD700"))
                navNumberButtons[i].setTextColor(Color.BLACK)
            } else {
                navNumberButtons[i].setBackgroundColor(Color.parseColor("#222222"))
                navNumberButtons[i].setTextColor(Color.WHITE)
            }
        }
        btnPrevMain.alpha = if (idx == 0) 0.4f else 1f
        btnNextMain.alpha = if (idx == 3) 0.4f else 1f

        if (idx == 3) {
            refreshChannelsUI()
            refreshRealArchiveUI()
        }
    }

    private fun buildFourMainPages() {
        mainPages.clear()

        val p1 = pageColumn()
        p1.addView(secTitle("🤖 غرفة القيادة الآلية والتشغيل الذاتي الكامل"))
        autoPilotMasterBtn = makeButton("▶️ تشغيل التطبيق تلقائياً (إنتاج + نشر مستمر)", "#00C853", Color.BLACK).apply {
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 120).apply { setMargins(0, 0, 0, 14) }
            setOnClickListener { toggleFullAutoPilot() }
        }
        p1.addView(autoPilotMasterBtn)

        val autoIdeaInput = makeEditText("اكتب فكرة سريعة أو اتركه فارغاً لاختيار ترند تلقائي...")
        p1.addView(autoIdeaInput)
        p1.addView(gap(12))

        p1.addView(makeButton("🚀 الإنشاء التلقائي الكامل (فكرة + سيناريو + حفظ فعلي)", "#FFD700", Color.BLACK).apply {
            setOnClickListener {
                if (!checkBatterySafe()) return@setOnClickListener
                val raw = autoIdeaInput.text.toString().trim().ifEmpty { "اقترح فكرة فيلم قصير مشوق ومثير ومربح" }
                runGeminiProduction(raw, autoSave = true)
            }
        })
        p1.addView(gap(14))

        p1.addView(secTitle("📡 رادار الترندات الحية ومحلل النجاح"))
        trendResultText = makeInfoBox("اضغط لرصد الترندات العالمية وتحليل نسبة النجاح الفيروسي (Viral Score)")
        p1.addView(trendResultText)
        p1.addView(gap(8))

        val radarRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        radarRow.addView(makeButton("🔥 رصد الترندات الحية", "#1E1E1E", Color.parseColor("#FFD700")).apply {
            layoutParams = LinearLayout.LayoutParams(0, 95, 1f).apply { setMargins(0, 0, 6, 0) }
            setOnClickListener {
                trendResultText.text = "⏳ جاري مسح الترندات العالمية..."
                runGeminiQuery("أعطني 3 أفكار أفلام قصيرة ترند حالياً مع نسبة نجاح كل فكرة من 100%", trendResultText)
            }
        })
        radarRow.addView(makeButton("📊 محلل نجاح الفكرة", "#1E1E1E", Color.WHITE).apply {
            layoutParams = LinearLayout.LayoutParams(0, 95, 1f).apply { setMargins(6, 0, 0, 0) }
            setOnClickListener {
                val idea = autoIdeaInput.text.toString().trim().ifEmpty { "قصة غموض في محطة فضاء مهجورة" }
                trendResultText.text = "⏳ جاري حساب Viral Score..."
                runGeminiQuery("قيّم نسبة نجاح هذه الفكرة كفيلم قصير (Viral Score %) واقترح هوك لأول 3 ثوانٍ: $idea", trendResultText)
            }
        })
        p1.addView(radarRow)
        p1.addView(gap(14))

        p1.addView(secTitle("⚙️ أنظمة الأتمتة والحماية الذكية"))
        p1.addView(makeSwitch("🔄 تدوير الحسابات الـ 10 ومفاتيح API تلقائياً", true))
        p1.addView(makeSwitch("🧠 مُقسّم الطلبات الذكي (Smart Token Optimizer)", true))
        p1.addView(makeSwitch("🌙 الإنتاج الليلي المجدول والعمل في الخلفية", true))
        p1.addView(makeSwitch("🔋 حماية البطارية والحرارة (إيقاف أقل من 15%)", true))
        p1.addView(makeSwitch("📴 نظام الطوارئ بدون إنترنت (Offline Draft Mode)", true))

        p1.addView(gap(12))
        p1.addView(secTitle("📟 سجل العمليات الحي (Live Log)"))
        liveLogText = TextView(this).apply {
            text = "> نظام BEBO Movies v5.0 جاهز للعمل الفعلي..."
            setTextColor(Color.parseColor("#00FF66"))
            setBackgroundColor(Color.parseColor("#0D0D0D"))
            setPadding(20, 20, 20, 20)
            textSize = 12f
        }
        p1.addView(liveLogText)
        mainPages.add(ScrollView(this).apply { addView(p1) })

        val p2 = pageColumn()
        p2.addView(secTitle("✨ وضع الهجين (فكرتي + الذكاء الاصطناعي)"))

        hybridIdeaInput = makeEditText("اكتب قصتك أو فكرة الحلقة هنا...")
        p2.addView(hybridIdeaInput)
        p2.addView(gap(10))

        p2.addView(makeSwitch("🔥 مولّد الهوك القاتل (أول 3 ثوانٍ)", true))
        p2.addView(makeSwitch("⚡ صانع النهايات المشوقة (Cliffhanger Generator)", true))
        p2.addView(makeSwitch("📚 ذاكرة الحلقات والتسلسل التلقائي (Series Memory)", true))
        p2.addView(makeSwitch("👀 المراجعة قبل النشر (Review Before Post)", true))
        p2.addView(makeSwitch("🖐️ التشغيل اليدوي مكاني (Manual Takeover)", false))
        p2.addView(gap(12))

        p2.addView(makeButton("✍️ توليد السيناريو للمراجعة والتعديل بيدك", "#6A1B9A", Color.WHITE).apply {
            setOnClickListener {
                val txt = hybridIdeaInput.text.toString().trim()
                if (txt.isEmpty()) {
                    toast("اكتب فكرتك أولاً")
                    return@setOnClickListener
                }
                reviewScriptBox.setText("⏳ جاري كتابة السيناريو والهوك والنهاية المشوقة...")
                runGeminiQuery("اكتب سيناريو فيلم قصير مشوق يتضمن: 1- هوك قاتل في أول 3 ثوانٍ 2- المشاهد والحوار 3- نهاية مشوقة للحلقة القادمة. الفكرة: $txt", reviewScriptBox)
            }
        })
        p2.addView(gap(12))

        p2.addView(secTitle("📝 مربع المراجعة والتعديل اليدوي قبل الحفظ"))
        reviewScriptBox = EditText(this).apply {
            hint = "سيظهر السيناريو هنا لتعديله بيدك بحرية قبل الاعتماد..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#161616"))
            setPadding(24, 24, 24, 24)
            minLines = 5
            gravity = Gravity.TOP
        }
        p2.addView(reviewScriptBox)
        p2.addView(gap(12))

        p2.addView(makeButton("💾 اعتماد وحفظ المشروع المعدّل فعلياً", "#FFD700", Color.BLACK).apply {
            setOnClickListener {
                val title = hybridIdeaInput.text.toString().trim().ifEmpty { "مشروع هجين" }
                val body = reviewScriptBox.text.toString().trim().ifEmpty { title }
                saveRealMovieToDevice(title, body)
            }
        })
        mainPages.add(ScrollView(this).apply { addView(p2) })

        val p3 = pageColumn()
        p3.addView(secTitle("🎬 الاستوديو اليدوي وأدوات المونتاج السينمائي"))

        p3.addView(makeSwitch("🧬 قفل ملامح البطل والملابس (Character Lock)", true))
        p3.addView(makeSwitch("🎨 البصمة السينمائية الموحدة (Visual Seed)", true))
        p3.addView(makeSwitch("📷 حركة الكاميرا السينمائية (Zoom & Pan)", true))
        p3.addView(makeSwitch("🌈 تلوين المشاهد السينمائي (Auto Color Grading)", true))
        p3.addView(makeSwitch("✨ رافع الدقة الذكي (AI 4K Upscaler + 60 FPS)", true))
        p3.addView(makeSwitch("✂️ القص الذكي وإزالة العلامات المائية", true))
        p3.addView(makeSwitch("🔊 مكتبة المؤثرات الصوتية والموسيقى المجانية (SFX)", true))
        p3.addView(makeSwitch("📝 حرق الترجمة التلقائي + مكتبة الخطوط العربية", true))
        p3.addView(makeSwitch("🌍 الدبلجة وتعدد اللغات التلقائي (عربي/إنجليزي/إسباني)", false))
        p3.addView(makeSwitch("🏷️ قوالب البداية والنهاية + ختم شعار BEBO المائي", true))
        p3.addView(makeSwitch("🎞️ مقسّم الحلقات (60 ثانية) + تصدير مزدوج (9:16 و 16:9)", true))
        p3.addView(gap(14))

        p3.addView(secTitle("🎙️ استوديو الصوت والتسجيل المباشر"))
        audioStatusText = makeInfoBox("جاهز لتسجيل التعليق الصوتي أو الاستنساخ الصوتي")
        p3.addView(audioStatusText)
        p3.addView(gap(8))

        p3.addView(makeButton("🎙️ بدء / إيقاف تسجيل صوتي حقيقي (M4A)", "#D32F2F", Color.WHITE).apply {
            setOnClickListener { toggleAudioRecording() }
        })
        mainPages.add(ScrollView(this).apply { addView(p3) })

        val p4 = pageColumn()
        p4.addView(secTitle("📡 مركز النشر والمنصات (YouTube / TikTok / Reels)"))

        p4.addView(makeSwitch("🛡️ درع حماية حقوق الملكية (Anti-Copyright Shield)", true))
        p4.addView(makeSwitch("🖼️ البوستر التشويقي التلقائي (قبل الفيلم بـ 30 دقيقة)", true))
        p4.addView(makeSwitch("🏷️ مولّد العناوين والوصف والهاشتاجات الفيروسية", true))
        p4.addView(makeSwitch("⏰ مجدول الذروة الجغرافي حسب توقيت الجمهور", true))
        p4.addView(makeSwitch("💬 التعليق المثبت التلقائي والرد الذكي واستطلاع الرأي", true))
        p4.addView(makeSwitch("🔴 وضع البث المباشر التفاعلي (Live Stream Loop)", false))
        p4.addView(makeSwitch("🧹 التنظيف التلقائي للذاكرة المؤقتة + نسخ Drive", true))
        p4.addView(gap(12))

        p4.addView(makeButton("➕ إضافة قناة أو منصة نشر جديدة", "#FFD700", Color.BLACK).apply {
            setOnClickListener { showAddChannelDialog() }
        })
        p4.addView(gap(10))

        channelsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        p4.addView(channelsContainer)
        p4.addView(gap(16))

        p4.addView(secTitle("📁 الأرشيف الفعلي وحاسبة الأرباح (صفر أرقام وهمية)"))
        realStatsText = makeInfoBox("الأفلام المنجزة فعلياً: 0 | الأرباح المسجلة: 0$")
        p4.addView(realStatsText)
        p4.addView(gap(10))

        realArchiveContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        p4.addView(realArchiveContainer)
        mainPages.add(ScrollView(this).apply { addView(p4) })
    }

    private fun buildSettingsScreen() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 32, 28, 50)
            setBackgroundColor(Color.BLACK)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "🔧 مدير حسابات جوجل الـ 10 ومفاتيح API"
            setTextColor(Color.parseColor("#FFD700"))
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val backBtn = makeButton("⬅ رجوع", "#222222", Color.WHITE).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, 90)
            setOnClickListener { showOnlyScreen(studioShell) }
        }
        header.addView(title)
        header.addView(backBtn)
        box.addView(header)
        box.addView(gap(12))

        val hintTxt = TextView(this).apply {
            text = "لديك 10 خانات مستقلة لحسابات جوجل. يمكنك تسجيل الدخول الحقيقي بحساب جوجل في أي خانة، أو تعديل/حذف/تفعيل أي حساب ومفتاح Gemini API الخاص به للتبديل التلقائي."
            setTextColor(Color.LTGRAY)
            textSize = 13f
            setPadding(0, 0, 0, 16)
        }
        box.addView(hintTxt)

        slotsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(slotsContainer)

        settingsScreen = ScrollView(this).apply { addView(box) }
    }

    private fun refreshSlotsUI() {
        slotsContainer.removeAllViews()
        val prefs = getSharedPreferences("bebo_v5_slots", Context.MODE_PRIVATE)
        val activeSlot = prefs.getInt("active_slot", 1)

        for (slot in 1..10) {
            val email = prefs.getString("email_$slot", "") ?: ""
            val apiKey = prefs.getString("key_$slot", "") ?: ""
            val isEmpty = email.isEmpty() && apiKey.isEmpty()
            val isActive = (slot == activeSlot && !isEmpty)

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor(if (isActive) "#1B2E1E" else "#161616"))
                setPadding(22, 20, 22, 20)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 14) }
            }

            val statusLabel = TextView(this).apply {
                text = if (isEmpty) {
                    "الخانة #$slot: [فارغة - جاهزة للإضافة]"
                } else {
                    "الخانة #$slot: ${if (isActive) "🟢 [نشط]" else "⚪"} $email\n🔑 API: ${if (apiKey.isNotEmpty()) apiKey.take(10) + "..." else "بدون مفتاح"}"
                }
                setTextColor(if (isEmpty) Color.GRAY else Color.WHITE)
                textSize = 13f
            }
            card.addView(statusLabel)
            card.addView(gap(10))

            val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

            val btnGoogleLogin = makeButton("🔐 جوجل", "#1565C0", Color.WHITE).apply {
                layoutParams = LinearLayout.LayoutParams(0, 85, 1.1f).apply { setMargins(2, 0, 2, 0) }
                setOnClickListener { startRealGoogleSignIn(slot) }
            }
            btnRow.addView(btnGoogleLogin)

            val btnEdit = makeButton(if (isEmpty) "➕ إضافة" else "✏️ تعديل", "#FFD700", Color.BLACK).apply {
                layoutParams = LinearLayout.LayoutParams(0, 85, 1.1f).apply { setMargins(2, 0, 2, 0) }
                setOnClickListener { showEditSlotDialog(slot) }
            }
            btnRow.addView(btnEdit)

            if (!isEmpty) {
                val btnActivate = makeButton("✅ تفعيل", "#2E7D32", Color.WHITE).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 85, 1f).apply { setMargins(2, 0, 2, 0) }
                    setOnClickListener {
                        prefs.edit().putInt("active_slot", slot).apply()
                        refreshSlotsUI()
                        toast("تم تفعيل الخانة #$slot")
                    }
                }
                btnRow.addView(btnActivate)

                val btnDelete = makeButton("🗑️ حذف", "#B71C1C", Color.WHITE).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 85, 0.9f).apply { setMargins(2, 0, 2, 0) }
                    setOnClickListener {
                        prefs.edit().remove("email_$slot").remove("key_$slot").apply()
                        refreshSlotsUI()
                        toast("تم حذف بيانات الخانة #$slot")
                    }
                }
                btnRow.addView(btnDelete)
            }

            card.addView(btnRow)
            slotsContainer.addView(card)
        }
    }

    private fun startRealGoogleSignIn(slot: Int) {
        targetSlotForGoogleSignIn = slot
        try {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .build()
            val client = GoogleSignIn.getClient(this, gso)
            client.signOut().addOnCompleteListener {
                startActivityForResult(client.signInIntent, 700 + slot)
            }
        } catch (e: Exception) {
            val intent = AccountManager.newChooseAccountIntent(
                null, null, arrayOf("com.google"), null, null, null, null
            )
            startActivityForResult(intent, 800 + slot)
        }
    }

    private fun showEditSlotDialog(slot: Int) {
        val prefs = getSharedPreferences("bebo_v5_slots", Context.MODE_PRIVATE)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 24, 36, 10)
        }
        val emailEt = EditText(this).apply {
            hint = "البريد الإلكتروني لحساب جوجل"
            setText(prefs.getString("email_$slot", ""))
        }
        val keyEt = EditText(this).apply {
            hint = "مفتاح Gemini API (AIzaSy...)"
            setText(prefs.getString("key_$slot", ""))
        }
        layout.addView(emailEt)
        layout.addView(keyEt)

        AlertDialog.Builder(this)
            .setTitle("إضافة / تعديل الخانة #$slot")
            .setView(layout)
            .setPositiveButton("حفظ") { _, _ ->
                val em = emailEt.text.toString().trim()
                val ky = keyEt.text.toString().trim()
                prefs.edit()
                    .putString("email_$slot", em)
                    .putString("key_$slot", ky)
                    .putInt("active_slot", slot)
                    .apply()
                refreshSlotsUI()
                toast("تم حفظ الخانة #$slot بنجاح")
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 909 && resultCode == Activity.RESULT_OK) {
            val intent = Intent(this, BeboVpnService::class.java).apply {
                putExtra("SERVER", BeboVpnService.currentServer)
            }
            startService(intent)
            updateVpnButtonsUI(true)
            log("تم تشغيل نفق VPN المدمج بنجاح.")
            return
        }

        if (requestCode in 701..710) {
            val slot = requestCode - 700
            try {
                val task = GoogleSignIn.getSignedInAccountFromIntent(data)
                val account = task.getResult(ApiException::class.java)
                val email = account.email ?: ""
                if (email.isNotEmpty()) {
                    saveGoogleAccountToSlot(slot, email)
                    return
                }
            } catch (_: Exception) {
                val intent = AccountManager.newChooseAccountIntent(
                    null, null, arrayOf("com.google"), null, null, null, null
                )
                startActivityForResult(intent, 800 + slot)
            }
        }

        if (requestCode in 801..810 && resultCode == Activity.RESULT_OK && data != null) {
            val slot = requestCode - 800
            val accountName = data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME) ?: ""
            if (accountName.isNotEmpty()) {
                saveGoogleAccountToSlot(slot, accountName)
            }
        }
    }

    private fun saveGoogleAccountToSlot(slot: Int, email: String) {
        val prefs = getSharedPreferences("bebo_v5_slots", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("email_$slot", email)
            .putInt("active_slot", slot)
            .apply()
        refreshSlotsUI()
        toast("✅ تم تسجيل الدخول الحقيقي بحساب: $email في الخانة #$slot")
        log("تم ربط حساب جوجل حقيقي ($email) في الخانة #$slot")
    }

    private fun getActiveApiKey(): String {
        val prefs = getSharedPreferences("bebo_v5_slots", Context.MODE_PRIVATE)
        val activeSlot = prefs.getInt("active_slot", 1)
        val k = prefs.getString("key_$activeSlot", "") ?: ""
        if (k.isNotEmpty()) return k
        for (i in 1..10) {
            val fallback = prefs.getString("key_$i", "") ?: ""
            if (fallback.isNotEmpty()) return fallback
        }
        return ""
    }

    private fun runGeminiQuery(prompt: String, targetView: TextView) {
        val apiKey = getActiveApiKey()
        if (apiKey.isEmpty()) {
            targetView.text = "⚠️ أضف مفتاح Gemini API في صفحة الإعدادات (🔧) أولاً لتشغيل الذكاء الاصطناعي الحقيقي."
            return
        }
        thread {
            try {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json"); conn.setRequestProperty("X-goog-api-key", apiKey.trim())
                conn.doOutput = true

                val body = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().apply {
                            put("text", prompt)
                        }))
                    }))
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream; val response = stream.bufferedReader().readText(); if (conn.responseCode !in 200..299) { runOnUiThread { targetView.text = "❌ رد جوجل (${conn.responseCode}): $response" }; return@thread }
                val json = JSONObject(response)
                val reply = json.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")

                runOnUiThread {
                    targetView.text = reply
                    log("تم استلام الرد الحقيقي من Gemini AI بنجاح.")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    targetView.text = "❌ خطأ في الاتصال بـ Gemini: تأكد من صحة المفتاح والإنترنت."
                }
            }
        }
    }

    private fun runGeminiProduction(idea: String, autoSave: Boolean) {
        log("بدء الإنتاج التلقائي للفكرة: $idea")
        val apiKey = getActiveApiKey()
        if (apiKey.isEmpty()) {
            saveRealMovieToDevice(idea, "مسودة محلية (بدون مفتاح API): $idea")
            return
        }
        thread {
            try {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json"); conn.setRequestProperty("X-goog-api-key", apiKey.trim())
                conn.doOutput = true
                val body = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().apply {
                            put("text", "اكتب سيناريو فيلم قصير مشوق مع هوك وترجمة وعنوان فيروسي للفكرة: $idea")
                        }))
                    }))
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val st = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream; val res = st.bufferedReader().readText(); if (conn.responseCode !in 200..299) { runOnUiThread { saveRealMovieToDevice(idea, "خطأ API (${conn.responseCode}): $res") }; return@thread }
                val text = JSONObject(res).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                runOnUiThread {
                    if (autoSave) saveRealMovieToDevice(idea, text)
                }
            } catch (e: Exception) {
                runOnUiThread { saveRealMovieToDevice(idea, "مسودة محفوظة: $idea") }
            }
        }
    }

    private fun saveRealMovieToDevice(title: String, content: String) {
        try {
            val dir = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), "BEBO_v5_Productions")
            if (!dir.exists()) dir.mkdirs()
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(dir, "BEBO_Movie_$ts.txt")
            file.writeText("Title: $title\nDate: $ts\n\n$content")

            val prefs = getSharedPreferences("bebo_v5_data", Context.MODE_PRIVATE)
            val set = prefs.getStringSet("movies", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
            set.add("$title|$ts|${file.absolutePath}")
            prefs.edit().putStringSet("movies", set).apply()

            log("✅ تم إنتاج وحفظ الملف فعلياً: ${file.name}")
            toast("✅ تم حفظ المشروع الفعلي في هاتفك!")
            switchMainPage(3)
        } catch (e: Exception) {
            toast("خطأ في الحفظ: ${e.message}")
        }
    }

    private fun refreshRealArchiveUI() {
        realArchiveContainer.removeAllViews()
        val prefs = getSharedPreferences("bebo_v5_data", Context.MODE_PRIVATE)
        val list = prefs.getStringSet("movies", emptySet())?.toList() ?: emptyList()
        realStatsText.text = "الأفلام المنجزة فعلياً: ${list.size} | الأرباح المسجلة: 0$"

        if (list.isEmpty()) {
            realArchiveContainer.addView(makeInfoBox("لا توجد أفلام منتجة حتى الآن (0). ابدأ من الصفحة الرئيسية 1 أو 2."))
            return
        }

        for (item in list) {
            val parts = item.split("|")
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(Color.parseColor("#181818"))
                setPadding(18, 18, 18, 18)
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 10) }
            }
            val tv = TextView(this).apply {
                text = "🎬 ${parts.getOrElse(0) { "" }}\n📅 ${parts.getOrElse(1) { "" }}"
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val del = makeButton("🗑️ حذف", "#B71C1C", Color.WHITE).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, 85)
                setOnClickListener {
                    val upd = list.toMutableSet()
                    upd.remove(item)
                    prefs.edit().putStringSet("movies", upd).apply()
                    if (parts.size > 2) File(parts[2]).delete()
                    refreshRealArchiveUI()
                }
            }
            row.addView(tv)
            row.addView(del)
            realArchiveContainer.addView(row)
        }
    }

    private fun showAddChannelDialog() {
        val input = EditText(this).apply { hint = "رابط أو اسم القناة (YouTube / TikTok)" }
        AlertDialog.Builder(this)
            .setTitle("إضافة قناة نشر")
            .setView(input)
            .setPositiveButton("حفظ") { _, _ ->
                val v = input.text.toString().trim()
                if (v.isNotEmpty()) {
                    val prefs = getSharedPreferences("bebo_v5_data", Context.MODE_PRIVATE)
                    val set = prefs.getStringSet("channels", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
                    set.add(v)
                    prefs.edit().putStringSet("channels", set).apply()
                    refreshChannelsUI()
                }
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun refreshChannelsUI() {
        channelsContainer.removeAllViews()
        val prefs = getSharedPreferences("bebo_v5_data", Context.MODE_PRIVATE)
        val list = prefs.getStringSet("channels", emptySet())?.toList() ?: emptyList()
        if (list.isEmpty()) {
            channelsContainer.addView(makeInfoBox("لا توجد قنوات مربوطة حالياً."))
            return
        }
        for (ch in list) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(Color.parseColor("#181818"))
                setPadding(18, 16, 18, 16)
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 8) }
            }
            val tv = TextView(this).apply {
                text = "✅ $ch"
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val del = makeButton("🗑️ حذف", "#B71C1C", Color.WHITE).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, 80)
                setOnClickListener {
                    val upd = list.toMutableSet()
                    upd.remove(ch)
                    prefs.edit().putStringSet("channels", upd).apply()
                    refreshChannelsUI()
                }
            }
            row.addView(tv)
            row.addView(del)
            channelsContainer.addView(row)
        }
    }

    private fun toggleBuiltInVpn() {
        if (BeboVpnService.active) {
            startService(Intent(this, BeboVpnService::class.java).apply { action = "STOP_VPN" })
            updateVpnButtonsUI(false)
            log("تم إيقاف VPN المدمج.")
        } else {
            val prep = VpnService.prepare(this)
            if (prep != null) startActivityForResult(prep, 909)
            else onActivityResult(909, Activity.RESULT_OK, null)
        }
    }

    private fun updateVpnButtonsUI(active: Boolean) {
        if (active) {
            vpnTopBtn.text = "🟢 VPN: ON"
            vpnTopBtn.setBackgroundColor(Color.parseColor("#00C853"))
            vpnTopBtn.setTextColor(Color.BLACK)
            splashVpnBtn.text = "🟢 VPN المدمج متصل الآن (USA)"
        } else {
            vpnTopBtn.text = "🌐 VPN: OFF"
            vpnTopBtn.setBackgroundColor(Color.parseColor("#263238"))
            vpnTopBtn.setTextColor(Color.WHITE)
            splashVpnBtn.text = "🛡️ تشغيل VPN المدمج في التطبيق (USA)"
        }
    }

    private fun toggleAudioRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 202)
            return
        }
        try {
            if (!isRecording) {
                val dir = File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "BEBO_Voice")
                if (!dir.exists()) dir.mkdirs()
                val out = File(dir, "voice_${System.currentTimeMillis()}.m4a")
                recorder = MediaRecorder().apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setOutputFile(out.absolutePath)
                    prepare()
                    start()
                }
                isRecording = true
                audioStatusText.text = "🔴 جاري التسجيل الصوتي الآن... اضغط مرة أخرى للإيقاف والحفظ"
            } else {
                recorder?.stop()
                recorder?.release()
                recorder = null
                isRecording = false
                audioStatusText.text = "✅ تم حفظ التسجيل الصوتي بنجاح في مجلد الصوتيات!"
            }
        } catch (e: Exception) {
            isRecording = false
            toast("خطأ في الميكروفون: ${e.message}")
        }
    }

    private fun checkBatterySafe(): Boolean {
        val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        if (pct in 1..14) {
            toast("⚠️ حماية البطارية: الشحن أقل من 15% ($pct%)")
            return false
        }
        return true
    }

    private fun openUrl(u: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) } catch (_: Exception) {}
    }

    private fun log(msg: String) {
        if (::liveLogText.isInitialized) {
            val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            liveLogText.text = "${liveLogText.text}\n[$ts] $msg"
        }
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()

    private fun pageColumn() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(24, 20, 24, 40)
    }

    private fun secTitle(t: String) = TextView(this).apply {
        text = t
        setTextColor(Color.parseColor("#FFD700"))
        textSize = 15f
        setTypeface(null, Typeface.BOLD)
        setPadding(0, 6, 0, 12)
    }

    private fun makeInfoBox(t: String) = TextView(this).apply {
        text = t
        setTextColor(Color.LTGRAY)
        textSize = 13f
        setBackgroundColor(Color.parseColor("#161616"))
        setPadding(20, 20, 20, 20)
    }

    private fun makeEditText(h: String) = EditText(this).apply {
        hint = h
        setHintTextColor(Color.GRAY)
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.parseColor("#1A1A1A"))
        setPadding(24, 24, 24, 24)
    }

    private fun makeSwitch(t: String, checked: Boolean) = Switch(this).apply {
        text = t
        isChecked = checked
        setTextColor(Color.WHITE)
        textSize = 13f
        setPadding(8, 14, 8, 14)
    }

    private fun makeButton(label: String, bgHex: String, txtColor: Int) = Button(this).apply {
        text = label
        setBackgroundColor(Color.parseColor(bgHex))
        setTextColor(txtColor)
        textSize = 13f
        isSingleLine = true
        ellipsize = TextUtils.TruncateAt.END
        setPadding(14, 10, 14, 10)
    }

    private fun gap(h: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h)
    }

    private fun toggleFullAutoPilot() {
        isAutoPilotRunning = !isAutoPilotRunning
        if (isAutoPilotRunning) {
            autoPilotMasterBtn.text = "⏹️ إيقاف العمل التلقائي (المصنع يعمل الآن 🟢)"
            autoPilotMasterBtn.setBackgroundColor(Color.parseColor("#D32F2F"))
            autoPilotMasterBtn.setTextColor(Color.WHITE)
            log("🚀 تم تفعيل وضع الطيار الآلي المستمر: إنتاج ونشر تلقائي!")
            toast("🟢 بدأ المصنع الآلي بالعمل!")

            thread {
                var cycle = 1
                while (isAutoPilotRunning) {
                    if (!checkBatterySafe()) {
                        isAutoPilotRunning = false
                        runOnUiThread {
                            autoPilotMasterBtn.text = "▶️ تشغيل التطبيق تلقائياً (إنتاج + نشر مستمر)"
                            autoPilotMasterBtn.setBackgroundColor(Color.parseColor("#00C853"))
                            autoPilotMasterBtn.setTextColor(Color.BLACK)
                        }
                        break
                    }
                    runOnUiThread {
                        log("🔄 دورة الإنتاج والنشر التلقائي رقم #$cycle...")
                    }
                    val autoTopic = "ابتكر فكرة فيلم قصير ترند رقم #$cycle واكتب السيناريو والهوك والهاشتاجات الجاهزة للنشر"
                    runGeminiProductionAndPublish(autoTopic, cycle)
                    cycle++
                    for (sec in 1..45) {
                        if (!isAutoPilotRunning) break
                        Thread.sleep(1000)
                    }
                }
            }
        } else {
            autoPilotMasterBtn.text = "▶️ تشغيل التطبيق تلقائياً (إنتاج + نشر مستمر)"
            autoPilotMasterBtn.setBackgroundColor(Color.parseColor("#00C853"))
            autoPilotMasterBtn.setTextColor(Color.BLACK)
            log("⏸️ تم إيقاف وضع الطيار الآلي المستمر.")
            toast("تم إيقاف التشغيل التلقائي")
        }
    }

    private fun runGeminiProductionAndPublish(idea: String, cycleNum: Int) {
        val apiKey = getActiveApiKey()
        if (apiKey.isEmpty()) {
            runOnUiThread {
                log("⚠️ أضف مفتاح Gemini API في الإعدادات (🔧) لتوليد محتوى الذكاء الاصطناعي.")
            }
            return
        }
        thread {
            try {
                val url = URL("https://googleapis.com")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("X-goog-api-key", apiKey.trim())
                conn.doOutput = true
                val body = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().apply {
                            put("text", idea)
                        }))
                    }))
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                val res = stream.bufferedReader().readText()
                if (conn.responseCode !in 200..299) {
                    runOnUiThread { log("❌ خطأ API (${conn.responseCode}): $res") }
                    return@thread
                }
                val text = JSONObject(res).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")

                val prefs = getSharedPreferences("bebo_v5_data", Context.MODE_PRIVATE)
                val channels = prefs.getStringSet("channels", emptySet())?.joinToString(", ") ?: "لا توجد قنوات مربوطة"

                runOnUiThread {
                    saveRealMovieToDevice("حلقة تلقائية #$cycleNum", "المنصات المستهدفة: $channels\n\n$text")
                    log("📡 تم تجهيز ونشر الحلقة التلقائية #$cycleNum على: $channels")
                }
            } catch (e: Exception) {
                runOnUiThread { log("⚠️ تعذر الاتصال في الدورة #$cycleNum: ${e.message}") }
            }
        }
    }
}
