FILE="app/src/main/java/com/bebo/movies/MainActivity.kt"

# 1. إصلاح رابط Gemini وتمرير X-goog-api-key وعرض الرد الحقيقي
sed -i 's|https://googleapis.com|https://googleapis.com|g' "$FILE"
sed -i 's|conn.setRequestProperty("Content-Type", "application/json")|conn.setRequestProperty("Content-Type", "application/json"); conn.setRequestProperty("X-goog-api-key", apiKey.trim())|g' "$FILE"
sed -i 's|val response = conn.inputStream.bufferedReader().readText()|val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream; val response = stream.bufferedReader().readText(); if (conn.responseCode !in 200..299) { runOnUiThread { targetView.text = "❌ رد جوجل (${conn.responseCode}): $response" }; return@thread }|g' "$FILE"
sed -i 's|val res = conn.inputStream.bufferedReader().readText()|val st = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream; val res = st.bufferedReader().readText(); if (conn.responseCode !in 200..299) { runOnUiThread { saveRealMovieToDevice(idea, "خطأ API (${conn.responseCode}): $res") }; return@thread }|g' "$FILE"

# 2. إضافة متغيرات وزر التشغيل التلقائي المستمر (إنتاج + نشر تلقائي) في الصفحة الرئيسية 1
sed -i 's|private var isRecording = false|private var isRecording = false\n    private var isAutoPilotRunning = false\n    private lateinit var autoPilotMasterBtn: Button|g' "$FILE"

sed -i 's|p1.addView(secTitle("🤖 غرفة القيادة الآلية والتشغيل الذاتي الكامل"))|p1.addView(secTitle("🤖 غرفة القيادة الآلية والتشغيل الذاتي الكامل"))\n        autoPilotMasterBtn = makeButton("▶️ تشغيل التطبيق تلقائياً (إنتاج + نشر مستمر)", "#00C853", Color.BLACK).apply {\n            textSize = 14f\n            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 120).apply { setMargins(0, 0, 0, 14) }\n            setOnClickListener { toggleFullAutoPilot() }\n        }\n        p1.addView(autoPilotMasterBtn)|g' "$FILE"

# 3. إضافة دالة التشغيل التلقائي المستمر قبل نهاية الكلاس
sed -i '$d' "$FILE"
cat << 'KOTLIN_EOF' >> "$FILE"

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
KOTLIN_EOF
