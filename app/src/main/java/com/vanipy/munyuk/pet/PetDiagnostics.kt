package com.vanipy.munyuk.pet

/** What the pet's last attempt did, step by step, so the screen can say it. */
object PetDiagnostics {
    data class Step(val name: String, val ok: Boolean, val detail: String)

    private val steps = mutableListOf<Step>()

    @Synchronized
    fun clear() {
        steps.clear()
    }

    @Synchronized
    fun record(name: String, ok: Boolean, detail: String) {
        steps.add(Step(name, ok, detail))
    }

    @Synchronized
    fun snapshot(): List<Step> = steps.toList()

    @Synchronized
    fun summary(): String =
        if (steps.isEmpty()) "nothing tried yet" else steps.joinToString("\n") { step ->
            "${if (step.ok) "ok" else "failed"} · ${step.name}: ${step.detail}"
        }
}
