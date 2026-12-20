package local.rumbletv.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

@Suppress("unused")
val autoplayOffByDefault = patch(
    name = "Disable autoplay by default",
    description = "Defaults next-video autoplay to off. The player's existing Autoplay setting and any " +
        "previously saved choice still take precedence.",
) {
    compatibleWith(rumbleTv)
    execute {
        val reader = target("Lsc/b;", "emit", OBJECT, OBJECT, "LIe/a;")
        val key = reader.referenceIndices {
            it is FieldReference && it.definingClass == "Lcom/rumble/domain/settings/model/a;" && it.name == "i"
        }.single()
        val box = reader.referenceIndices {
            it is MethodReference && it.definingClass == "Ljava/lang/Boolean;" && it.name == "valueOf"
        }.first { it > key }
        // Only change the missing-preference branch. Keep labels on the replaced
        // instruction so the coroutine's branch still reaches this default.
        check(reader.implementation!!.instructions[box - 1].opcode == Opcode.MOVE)
        val register = (reader.implementation!!.instructions[box - 1] as OneRegisterInstruction).registerA
        reader.replaceInstruction(box - 1, "const/4 v$register, 0x0")

        val fallback = target(
            "Lcom/rumble/domain/settings/model/UserPreferenceManager\$autoplayFlow\$2;",
            "invokeSuspend", OBJECT, OBJECT,
        )
        val trueRead = fallback.referenceIndices {
            it is FieldReference && it.definingClass == "Ljava/lang/Boolean;" && it.name == "TRUE"
        }.single()
        val result = (fallback.implementation!!.instructions[trueRead] as OneRegisterInstruction).registerA
        fallback.replaceInstruction(trueRead, "sget-object v$result, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;")
    }
}

@Suppress("unused")
val remoteSkipInterval = patch(
    name = "Remote skip interval",
    description = "Changes how far TV remote left/right and rewind/fast-forward keys seek. " +
        "Applies only where the original player allows seeking.",
) {
    compatibleWith(rumbleTv)
    dependsOn(extensionPatch)
    val seconds by stringOption(
        key = "seconds", default = "30", title = "Seconds per press", required = true,
        description = "The original TV remote skips 10 seconds.",
        values = mapOf("5 seconds" to "5", "10 seconds" to "10", "15 seconds" to "15",
            "30 seconds" to "30", "60 seconds" to "60"),
    ) { it in setOf("5", "10", "15", "30", "60") }
    execute {
        target(RUNTIME, "skipAvailable", "Z").returnEarly(true)
        target(RUNTIME, "defaultSkipSeconds", "I").returnEarly(seconds!!.toInt())
        val handler = target("Lcom/rumble/videoplayer/presentation/internal/controlViews/d;", "invoke", OBJECT, OBJECT)
        val skips = handler.implementation!!.instructions.mapIndexedNotNull { index, instruction ->
            if ((instruction as? NarrowLiteralInstruction)?.narrowLiteral == 10000) index else null
        }
        check(skips.size == 1) { "Expected one shared TV remote seek interval" }
        val register = (handler.implementation!!.instructions[skips.single()] as OneRegisterInstruction).registerA
        handler.replaceInstruction(skips.single(), "invoke-static {}, $RUNTIME->skipMillis()I")
        handler.addInstructions(skips.single() + 1, "move-result v$register")
    }
}

@Suppress("unused")
val dontSaveSearches = patch(
    name = "Don't save search history",
    description = "Stops storing local search queries and hides earlier local queries. " +
        "Search results and server-provided suggestions still work; existing history is not deleted.",
) {
    compatibleWith(rumbleTv)
    execute {
        val repository = "Lcom/rumble/domain/search/model/repository/b;"
        target(repository, "e", OBJECT, "Lnc/b;", "LIe/a;").returnSingleton(UNIT)
        listOf(
            target(repository, "b", "Ljava/io/Serializable;", "Ljava/lang/String;",
                "Lkotlin/coroutines/jvm/internal/ContinuationImpl;"),
            target(repository, "c", "Ljava/io/Serializable;", "Lkotlin/coroutines/jvm/internal/ContinuationImpl;"),
        ).forEach { method ->
            method.addInstructions(0, """
                invoke-static {}, Ljava/util/Collections;->emptyList()Ljava/util/List;
                move-result-object v0
                check-cast v0, Ljava/io/Serializable;
                return-object v0
            """)
        }
    }
}
