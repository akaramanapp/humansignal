package io.humansignal.research

import android.content.Context

/**
 * Uygulama ayarları. Gerçek isim ve katılımcı kodu **yerelde tutulmaz** (§2, §8): kullanıcı ID'si her oturumdan önce
 * girilir, kodu sunucu atar ve yalnızca sunucuda durur.
 */
class AppPrefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("research_app", Context.MODE_PRIVATE)

    var apiUrl: String
        get() = p.getString("api_url", null) ?: BuildConfig.DEFAULT_API_URL
        set(v) = p.edit().putString("api_url", v.trim()).apply()

    var apiKey: String
        get() = p.getString("api_key", null) ?: BuildConfig.DEFAULT_API_KEY
        set(v) = p.edit().putString("api_key", v.trim()).apply()

    var wifiOnly: Boolean
        get() = p.getBoolean("wifi_only", false)
        set(v) = p.edit().putBoolean("wifi_only", v).apply()

    /** §4.2: varsayılan açık — uygulama yalnızca sahte PIN kullanır. */
    var recordKeyIdentity: Boolean
        get() = p.getBoolean("record_key_identity", true)
        set(v) = p.edit().putBoolean("record_key_identity", v).apply()

    var settingsDone: Boolean
        get() = p.getBoolean("settings_done", false)
        set(v) = p.edit().putBoolean("settings_done", v).apply()

    companion object {
        const val CONSENT_VERSION = "2026-11-v1"
        const val USERNAME_MAX = 20
        val USERNAME_RE = Regex("^[\\p{L}\\p{N}._-]{1,$USERNAME_MAX}$")
    }
}
