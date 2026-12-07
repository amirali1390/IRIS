package com.iris.assistant.agent

import com.iris.assistant.memory.ShortTermMemory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RuleBasedAIModelTest {
    private fun decide(text: String): Decision = runBlocking {
        RuleBasedAIModel().decide(text, emptyList(), ShortTermMemory())
    }

    @Test fun opensAppFromPersianWordOrder() {
        val result = decide("تلگرام رو باز کن")
        assertEquals("open_app", result.toolName)
        assertEquals("تلگرام", result.params["app"])
    }

    @Test fun timeQuestionDoesNotCreateAlarm() {
        assertNull(decide("ساعت چنده؟").toolName)
    }

    @Test fun parsesPersianAlarmTimeWithoutChangingMinutes() {
        val result = decide("آلارم ساعت ۷:۳۰")
        assertEquals("set_alarm", result.toolName)
        assertEquals("07:30", result.params["time"])
    }

    @Test fun extractsMultiWordContactForCall() {
        val result = decide("زنگ بزن به علی محمد")
        assertEquals("make_call", result.toolName)
        assertEquals("علی محمد", result.params["contact"])
    }

    @Test fun extractsMultiWordContactAndMessage() {
        val result = decide("به علی محمد بگو سلام")
        assertEquals("send_sms", result.toolName)
        assertEquals("علی محمد", result.params["contact"])
        assertEquals("سلام", result.params["message"])
    }

    @Test fun detectsScrollDirection() {
        val result = decide("اسکرول به بالا")
        assertEquals("accessibility_scroll", result.toolName)
        assertEquals("up", result.params["direction"])
    }

    @Test fun turnsFlashlightOffExplicitly() {
        val result = decide("چراغ قوه رو خاموش کن")
        assertEquals("control_flashlight", result.toolName)
        assertEquals("off", result.params["state"])
    }
}
