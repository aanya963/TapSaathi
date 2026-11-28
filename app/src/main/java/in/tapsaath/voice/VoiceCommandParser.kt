package `in`.tapsaath.voice

import `in`.tapsaath.domain.*
import java.util.Locale

object VoiceCommandParser {
    fun command(text: String): Command? {
        val s = text.lowercase(Locale.ROOT).replace(Regex("[.!?,।]"), "").trim()
        return when (s) {
            "repeat", "repeat that", "say it again", "रिपीट", "दोहराओ", "फिर से बताओ", "repeat karo", "phir batao", "ek baar phir batao", "दोबारा बताओ", "फिर बताओ", "रिपीट करो", "ab kya karun", "अब क्या करूं" -> Command.REPEAT
            "pause", "pause guidance", "पॉज", "रुक जाओ", "ruko", "रुको", "रुकिए" -> Command.PAUSE
            "resume", "resume guidance", "रिज्यूम", "जारी करो", "continue", "jaari rakho", "जारी रखो", "जारी रखें" -> Command.RESUME
            "next", "next step", "अगला स्टेप", "नेक्स्ट", "नेक्स्ट स्टेप", "आगे", "agla", "ho gaya", "हो गया", "अगला", "अगला कदम" -> Command.NEXT
            "back", "previous", "go back", "बैक", "वापस", "पिछला स्टेप", "pichla", "पीछे", "पिछला", "पिछला कदम" -> Command.PREVIOUS
            "task complete", "i finished the task", "काम पूरा हो गया", "कार्य पूरा हुआ" -> Command.COMPLETE
            "stop", "stop guidance", "स्टॉप", "सत्र बंद करो", "band karo", "बंद करो", "बंद करें" -> Command.STOP
            "samajh nahi aaya", "समझ नहीं आया", "explain", "help", "ye button kahan hai", "ये बटन कहाँ है" -> Command.CLARIFY
            else -> null
        }
    }
    fun task(text: String): WorkflowId? {
        val s = text.lowercase(Locale.ROOT)
        return when {
            listOf("photo", "फोटो", "फ़ोटो", "तस्वीर").any(s::contains) -> WorkflowId.PHOTO
            listOf("font", "text size", "letters", "अक्षर", "फॉन्ट", "बड़े").any(s::contains) -> WorkflowId.TEXT_SIZE
            listOf("screen", "option", "स्क्रीन", "ऑप्शन", "विकल्प").any(s::contains) -> WorkflowId.UNDERSTAND
            else -> null
        }
    }
}
