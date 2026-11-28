package `in`.tapsaath.ai

import android.graphics.Bitmap
import android.util.Base64
import org.json.JSONObject
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class VisibleElement(val label: String, val bounds: List<Float>?)
data class VisionGuide(val description: String,val instruction: String,val spoken: String,val confidence: Double,val stepCompleted: Boolean,val completed: Boolean,val clarification: Boolean,val sensitive: Boolean,val elements: List<VisibleElement>)

class GuidanceApiClient(private val connection: AiConnection) {
    @Volatile private var activeRequest:HttpURLConnection?=null
    @Volatile private var cancelled=false
    fun cancel(){cancelled=true;activeRequest?.disconnect()}
    fun check(): String {
        val response=request("/api/status",null)
        require(response.optBoolean("ready",false)) { "SETUP_REQUIRED" }
        return response.getString("model")
    }
    fun analyze(bitmap: Bitmap,task: String,instruction: String,language: String,question: String?): VisionGuide {
        val output=ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG,65,output)
        require(output.size()<=480000) { "IMAGE_TOO_LARGE" }
        val payload=JSONObject().put("task",task.take(600)).put("current_instruction",instruction.take(1000))
            .put("language",language).put("safe_test_context",true).put("width",bitmap.width).put("height",bitmap.height)
            .put("question",question?.take(600)?:JSONObject.NULL).put("screenshot",Base64.encodeToString(output.toByteArray(),Base64.NO_WRAP))
        return parse(request("/api/guide",payload))
    }
    private fun request(path: String,payload: JSONObject?): JSONObject {
        check(!cancelled){"REQUEST_CANCELLED"}
        require(connection.valid) { "SETUP_REQUIRED" }
        val url=URL(connection.endpoint.trimEnd('/')+path)
        val http=url.openConnection() as HttpURLConnection
        activeRequest=http
        try {
            check(!cancelled){"REQUEST_CANCELLED"}
            http.instanceFollowRedirects=false;http.connectTimeout=10000;http.readTimeout=45000
            http.setRequestProperty("Authorization","Bearer ${connection.token}")
            http.setRequestProperty("Accept","application/json")
            http.setRequestProperty("User-Agent","TapSaath/0.2 Android")
            if(payload!=null) {
                http.requestMethod="POST";http.doOutput=true;http.setRequestProperty("Content-Type","application/json")
                http.outputStream.use { it.write(payload.toString().toByteArray()) }
            }
            val ok=http.responseCode in 200..299
            val stream=if(ok) http.inputStream else http.errorStream
            val bytes=stream?.use { input ->
                val output=ByteArrayOutputStream();val buffer=ByteArray(4096)
                while(output.size()<=32768){val count=input.read(buffer,0,minOf(buffer.size,32769-output.size()));if(count<0)break;output.write(buffer,0,count)}
                output.toByteArray()
            } ?: byteArrayOf()
            require(bytes.size<=32768) { "INVALID_RESPONSE" }
            val result=try { JSONObject(bytes.toString(Charsets.UTF_8)) } catch (_:Exception) { throw IllegalStateException("INVALID_RESPONSE") }
            if(!ok)throw IllegalStateException(result.optString("error","CONNECTION_FAILED"))
            return result
        }finally{http.disconnect();activeRequest=null}
    }
    companion object {
        fun parse(json: JSONObject): VisionGuide {
            fun bounded(key: String,max: Int): String {
                val raw=json.get(key);require(raw is String && raw.isNotBlank() && raw.length<=max) { "INVALID_RESPONSE" };return raw
            }
            fun bool(key: String): Boolean { val raw=json.get(key);require(raw is Boolean);return raw }
            val confidence=json.getDouble("confidence");require(confidence.isFinite() && confidence in 0.0..1.0)
            val array=json.getJSONArray("observed_ui_elements");require(array.length()<=12)
            val elements=(0 until array.length()).map { i ->
                val item=array.getJSONObject(i);val label=item.getString("label");require(label.isNotBlank()&&label.length<=100)
                val rect=if(item.isNull("bounds")) null else item.getJSONArray("bounds").let { a ->
                    require(a.length()==4)
                    (0..3).map { a.getDouble(it).toFloat() }.also { b ->
                        require(b.all { it.isFinite() && it in 0f..1f } && b[2]>0 && b[3]>0 && b[0]+b[2]<=1.001f && b[1]+b[3]<=1.001f)
                    }
                }
                VisibleElement(label,rect)
            }
            return VisionGuide(bounded("screen_description",1500),bounded("next_instruction",600),bounded("spoken_instruction",600),confidence,
                bool("current_step_completed"),bool("task_completed"),bool("clarification_required"),bool("sensitive_screen"),elements)
        }
    }
}
