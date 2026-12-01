package cn.edu.sicnu.cs.hln.jingshiai

import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSave
import cn.edu.sicnu.cs.hln.jingshiai.data.save.PendingSaveStore
import cn.edu.sicnu.cs.hln.jingshiai.data.save.RecognitionResult
import org.junit.Test

import org.junit.Assert.*


class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun pendingRecognitionIsConsumedOnlyOnce() {
        PendingSaveStore.clear()
        val save = PendingSave.Recognition(
            RecognitionResult(
                token = "recognition-token",
                objectName = "塑料瓶",
                category = "可回收物",
                confidence = 0.9f
            )
        )

        PendingSaveStore.stage(save)
        assertEquals(save, PendingSaveStore.take())
        assertNull(PendingSaveStore.take())
    }

    @Test
    fun pendingRecognitionCanBeRestoredAfterSaveFailure() {
        PendingSaveStore.clear()
        val save = PendingSave.Recognition(
            RecognitionResult(
                token = "restore-token",
                objectName = "牛奶盒",
                category = "可回收物",
                confidence = 0.8f
            )
        )

        PendingSaveStore.stage(save)
        assertEquals(save, PendingSaveStore.take())
        PendingSaveStore.restoreIfEmpty(save)
        assertEquals(save, PendingSaveStore.peek())
        PendingSaveStore.clear()
    }
}
