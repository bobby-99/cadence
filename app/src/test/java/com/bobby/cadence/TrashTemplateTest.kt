package com.bobby.cadence

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bobby.cadence.data.TemplateStore
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.TrashStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TrashTemplateTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private fun task(id: Long, title: String) = Task(id = id, title = title)

    @Before fun clean() {
        TrashStore.clear(ctx)
        TemplateStore.list(ctx).forEach { TemplateStore.remove(ctx, it.id) }
    }

    @Test fun trashKeepsAndRestoresEntry() {
        TrashStore.add(ctx, task(1, "Buy milk"), now = 1_000L)
        TrashStore.add(ctx, task(2, "Call mom"), now = 2_000L)
        assertEquals(listOf("Call mom", "Buy milk"), TrashStore.list(ctx).map { it.task.title })
        TrashStore.remove(ctx, 1)
        assertEquals(listOf("Call mom"), TrashStore.list(ctx).map { it.task.title })
    }

    @Test fun deletingSameTaskTwiceKeepsOneEntry() {
        TrashStore.add(ctx, task(1, "A"), now = 1L)
        TrashStore.add(ctx, task(1, "A"), now = 2L)
        assertEquals(1, TrashStore.list(ctx).size)
    }

    @Test fun purgeDropsOnlyOldEntries() {
        val day = 86_400_000L
        TrashStore.add(ctx, task(1, "old"), now = 0L)
        TrashStore.add(ctx, task(2, "new"), now = 20 * day)
        assertEquals(1, TrashStore.purge(ctx, now = 31 * day))
        assertEquals(listOf("new"), TrashStore.list(ctx).map { it.task.title })
    }

    @Test fun templateRoundTripAndReplaceByTitle() {
        TemplateStore.add(ctx, TemplateStore.Template("a", "Weekly review", priority = 2, durationMin = 30, reminders = listOf(0, 10), timeMin = 540))
        TemplateStore.add(ctx, TemplateStore.Template("b", "weekly review", priority = 1))
        val l = TemplateStore.list(ctx)
        assertEquals(1, l.size)
        assertEquals(1, l[0].priority)
        TemplateStore.add(ctx, TemplateStore.Template("c", "Pack bag", reminders = listOf(60, 5), timeMin = 480, durationMin = 15))
        val c = TemplateStore.list(ctx).first { it.id == "c" }
        assertEquals(listOf(60, 5), c.reminders)
        assertEquals(480, c.timeMin)
        assertEquals(15, c.durationMin)
        assertTrue(TemplateStore.list(ctx).none { it.title.isBlank() })
    }

    @Test fun blankTemplateTitleIgnored() {
        TemplateStore.add(ctx, TemplateStore.Template("x", "  "))
        assertTrue(TemplateStore.list(ctx).isEmpty())
    }

    @Test fun trashKeepsStepsOfTheTask() {
        val step = com.bobby.cadence.data.Subtask(uuid = "s1", parentUuid = "t1", title = "Pack", position = 0)
        TrashStore.add(ctx, task(1, "Trip"), listOf(step), now = 1L)
        val e = TrashStore.list(ctx).single()
        assertEquals(listOf("Pack"), e.steps.map { it.title })
        assertEquals("t1", e.steps[0].parentUuid)
    }

    @Test fun templateKeepsStepsInOrder() {
        TemplateStore.add(ctx, TemplateStore.Template("s", "Trip", steps = listOf("Pack", "Tickets", "Charge phone")))
        assertEquals(listOf("Pack", "Tickets", "Charge phone"), TemplateStore.list(ctx).single().steps)
    }
}
