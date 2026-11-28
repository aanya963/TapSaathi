package `in`.tapsaath.voice
import org.junit.Assert.*
import org.junit.Test
import `in`.tapsaath.domain.*
class VoiceCommandParserTest {
    @Test fun bilingualControls() {
        assertEquals(Command.PAUSE, VoiceCommandParser.command("रुको"))
        assertEquals(Command.NEXT, VoiceCommandParser.command("Ho gaya!"))
        assertEquals(Command.REPEAT, VoiceCommandParser.command("Repeat karo"))
        assertEquals(Command.STOP, VoiceCommandParser.command("बंद करो"))
        assertEquals(Command.RESUME, VoiceCommandParser.command("continue"))
        assertEquals(Command.PREVIOUS, VoiceCommandParser.command("पीछे"))
    }
    @Test fun recognizesNativeHindiSpellingsOfEnglishControls() {
        assertEquals(Command.NEXT,VoiceCommandParser.command("नेक्स्ट स्टेप"))
        assertEquals(Command.PREVIOUS,VoiceCommandParser.command("बैक"))
        assertEquals(Command.REPEAT,VoiceCommandParser.command("फिर से बताओ"))
        assertEquals(Command.STOP,VoiceCommandParser.command("स्टॉप"))
    }
    @Test fun clarificationQuestionsCannotAdvance() {
        for(question in listOf("What should I do next?", "क्या अगला कदम करना है?", "Where is the next button?"))
            assertNotEquals(Command.NEXT,VoiceCommandParser.command(question))
    }
    @Test fun questionsNeverImplyNext() {
        assertNull(VoiceCommandParser.command("Should I tap next?"))
        assertEquals(Command.CLARIFY, VoiceCommandParser.command("समझ नहीं आया"))
    }
    @Test fun selectsTasksAndRejectsUnknown() {
        assertEquals(WorkflowId.PHOTO, VoiceCommandParser.task("मुझे फोटो भेजनी है"))
        assertEquals(WorkflowId.TEXT_SIZE, VoiceCommandParser.task("font size badhao"))
        assertEquals(WorkflowId.UNDERSTAND, VoiceCommandParser.task("ye option kya karta hai"))
        assertNull(VoiceCommandParser.task("pay someone"))
    }
}
