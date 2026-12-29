package id.ciacleaner.tiktok

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences(TikTokCleanerAccessibilityService.PREFS, MODE_PRIVATE) }
    private lateinit var statusText: TextView
    private lateinit var counterText: TextView
    private val modes = linkedMapOf("UNFOLLOW" to "Unfollow akun", "UNLIKE" to "Unlike video/postingan", "UNSAVE" to "Hapus Favorit/Disimpan")
    private var selectedMode = "UNFOLLOW"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28,28,28,28); setBackgroundColor(0xFF101319.toInt()) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        scroll.addView(content)
        content.addView(TextView(this).apply { text="TIKTOK CLEANER V2"; textSize=24f; setTextColor(-1); gravity=Gravity.CENTER }, match())
        content.addView(TextView(this).apply { text="Vivo V20 • Android 13\nSatu tindakan per konfirmasi. Periksa item dan hasilnya sendiri."; textSize=14f; setTextColor(0xFFB8C0CC.toInt()); gravity=Gravity.CENTER; setPadding(0,12,0,20) }, match())
        content.addView(TextView(this).apply { text="PILIH KATEGORI"; setTextColor(0xFF63C7FF.toInt()) }, match())
        val group = RadioGroup(this).apply { orientation=RadioGroup.VERTICAL }
        modes.forEach { (key,value) ->
            group.addView(RadioButton(this).apply { text=value; textSize=16f; setTextColor(-1); id=ViewGroup.generateViewId(); isChecked=key==selectedMode; setOnClickListener { selectedMode=key } })
        }
        content.addView(group, match())
        content.addView(makeButton("1. AKTIFKAN ACCESSIBILITY") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, match())
        content.addView(makeButton("2. SIAPKAN 1 TINDAKAN") {
            prefs.edit().putString(TikTokCleanerAccessibilityService.KEY_MODE,selectedMode).putBoolean(TikTokCleanerAccessibilityService.KEY_PENDING,true).putString(TikTokCleanerAccessibilityService.KEY_STATUS,"Siap. Buka TikTok dan pastikan item yang benar terlihat.").apply()
            refreshStatus()
        }, match())
        content.addView(makeButton("PAUSE / BATALKAN") {
            prefs.edit().putBoolean(TikTokCleanerAccessibilityService.KEY_PENDING,false).putString(TikTokCleanerAccessibilityService.KEY_STATUS,"Dijeda. Tidak ada tindakan menunggu.").apply()
            refreshStatus()
        }, match())
        statusText=TextView(this).apply { textSize=14f; setTextColor(-1); setPadding(0,20,0,8) }
        counterText=TextView(this).apply { textSize=13f; setTextColor(0xFFB8C0CC.toInt()) }
        content.addView(statusText,match()); content.addView(counterText,match())
        content.addView(TextView(this).apply {
            text="CARA PAKAI\n• Aktifkan Accessibility aplikasi ini.\n• Navigasikan sendiri ke daftar Following, satu video disukai, atau Favorit.\n• Pilih kategori, tekan SIAPKAN 1 TINDAKAN, lalu kembali ke TikTok.\n• Service hanya mencoba satu tombol yang cocok.\n• Konfirmasi dialog Unfollow sendiri setelah memeriksa akun.\n• Periksa hasil dan gulir manual sebelum tindakan berikutnya.\n• Penghitung mencatat klik yang dikirim, bukan bukti perubahan tersimpan."
            textSize=13f; setTextColor(0xFFB8C0CC.toInt()); setPadding(0,14,0,24)
        },match())
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f)); setContentView(root); refreshStatus()
    }
    override fun onResume() { super.onResume(); if (::statusText.isInitialized) refreshStatus() }
    private fun refreshStatus() {
        val status=prefs.getString(TikTokCleanerAccessibilityService.KEY_STATUS,"Belum ada tindakan.")
        val pending=prefs.getBoolean(TikTokCleanerAccessibilityService.KEY_PENDING,false)
        statusText.text="STATUS: " + (if(pending) "MENUNGGU" else "SIAP / JEDA") + "\n" + status
        counterText.text="Klik dikirim sesi ini: " + prefs.getInt(TikTokCleanerAccessibilityService.KEY_COUNT,0) + "\nPeriksa hasil langsung di TikTok."
    }
    private fun makeButton(label:String, action:()->Unit)=Button(this).apply { text=label; isAllCaps=false; setOnClickListener { action() } }
    private fun match()=LinearLayout.LayoutParams(-1,ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin=10 }
}
