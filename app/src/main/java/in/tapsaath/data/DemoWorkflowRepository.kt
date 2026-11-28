package `in`.tapsaath.data

import `in`.tapsaath.domain.*

object DemoWorkflowRepository {
    private fun step(key: String) = Step("${key}_instruction", "${key}_screen", "${key}_help")
    val workflows = listOf(
        Workflow(WorkflowId.PHOTO, "photo_title", (1..6).map { step("photo_$it") }),
        Workflow(WorkflowId.TEXT_SIZE, "size_title", (1..4).map { step("size_$it") }),
        Workflow(WorkflowId.UNDERSTAND, "understand_title", (1..2).map { step("understand_$it") }),
    )
    fun get(id: WorkflowId) = workflows.first { it.id == id }
}
