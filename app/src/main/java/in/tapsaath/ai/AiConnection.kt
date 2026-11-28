package `in`.tapsaath.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class AiConnection(val endpoint: String = "", val token: String = "", val freeTierVerified: Boolean = false) {
    val valid: Boolean get() = try {
        val uri=java.net.URI(endpoint)
        uri.scheme=="https" && !uri.host.isNullOrBlank() && uri.userInfo==null && uri.fragment==null && token.length in 32..512 && freeTierVerified
    } catch (_: Exception) { false }
}
class AiConnectionStore(private val context: Context) {
    private val prefs=context.getSharedPreferences("private_ai",Context.MODE_PRIVATE)
    private fun key(): SecretKey {
        val ks=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey("tapsaath-ai",null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder("tapsaath-ai",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    private fun importPairing() {
        if(!`in`.tapsaath.BuildConfig.DEBUG)return
        val file=java.io.File(context.filesDir,"pairing.json")
        if(!file.exists())return
        try {
            require(file.length()<4096)
            val data=org.json.JSONObject(file.readText())
            save(AiConnection(data.getString("endpoint"),data.getString("token"),data.getBoolean("freeTierVerified")))
        } finally { file.delete() }
    }
    fun load(): AiConnection = try {
        importPairing()
        val saved=prefs.getString("secret",null)
        val token=if(saved==null) "" else {
            val parts=saved.split(":")
            Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP))) }
                .doFinal(Base64.decode(parts[1],Base64.NO_WRAP)).toString(Charsets.UTF_8)
        }
        AiConnection(prefs.getString("endpoint","")?:"",token,prefs.getBoolean("verified",false))
    } catch (_: Exception) { AiConnection() }
    fun save(connection: AiConnection) {
        require(connection.valid)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE,key()) }
        val secret=Base64.encodeToString(cipher.iv,Base64.NO_WRAP)+":"+Base64.encodeToString(cipher.doFinal(connection.token.toByteArray()),Base64.NO_WRAP)
        prefs.edit().putString("endpoint",connection.endpoint.trimEnd('/')).putString("secret",secret).putBoolean("verified",connection.freeTierVerified).apply()
    }
}
