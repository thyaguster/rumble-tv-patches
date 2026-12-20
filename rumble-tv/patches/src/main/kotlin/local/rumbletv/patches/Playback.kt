package local.rumbletv.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly
import app.morphe.patcher.util.addInstructionsAtControlFlowLabel
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

@Suppress("unused")
val defaultVideoQuality = patch(
    name = "Default video quality",
    description = "Starts videos and live streams at the quality nearest your chosen height. " +
        "Manual quality changes still work. Choose Auto to keep adaptive selection.",
) {
    compatibleWith(rumbleTv)
    dependsOn(extensionPatch)
    val height by stringOption(
        key = "height", default = "1080", title = "Starting quality",
        description = "Video height in pixels; 0 keeps the app's Auto selection.", required = true,
        values = mapOf("Auto" to "0", "2160p" to "2160", "1440p" to "1440", "1080p" to "1080",
            "720p" to "720", "480p" to "480", "360p" to "360"),
    ) { it in setOf("0", "2160", "1440", "1080", "720", "480", "360") }
    execute {
        val method = target(PLAYER, "A", "V", VIDEO)
        target(RUNTIME, "qualityAvailable", "Z").returnEarly(true)
        target(RUNTIME, "defaultQualityHeight", "I").returnEarly(height!!.toInt())
            val resolution = method.referenceIndices {
                it is FieldReference && it.definingClass == VIDEO && it.name == "X" && it.type == "I"
            }.single()
            val adaptive = method.referenceIndices {
                it is FieldReference && it.definingClass == VIDEO && it.name == "j0" && it.type == "Z"
            }.single()
            listOf(resolution to "startingHeight(I)I", adaptive to "adaptiveQuality(Z)Z")
                .sortedByDescending { it.first }.forEach { (index, hook) ->
                val register = (method.implementation!!.instructions[index] as OneRegisterInstruction).registerA
                method.addInstructionsAtControlFlowLabel(index + 1, """
                    invoke-static/range { v$register .. v$register }, $RUNTIME->$hook
                    move-result v$register
                """)
            }
    }
}

@Suppress("unused")
val rememberSpeed = patch(
    name = "Remember playback speed",
    description = "Keeps the speed selected in the TV player's speed menu across app restarts. " +
        "Live streams without rewind retain the app's normal-speed rule.",
) {
    compatibleWith(rumbleTv)
    dependsOn(extensionPatch)
    val initialSpeed by stringOption(
        key = "initialSpeed", default = "NORMAL", title = "Initial playback speed",
        description = "Used until you select a speed in the player.", required = true,
        values = mapOf("1x" to "NORMAL", "0.5x" to "SPEED_0_5", "0.75x" to "SPEED_0_75",
            "1.25x" to "SPEED_1_25", "1.5x" to "SPEED_1_5", "1.75x" to "SPEED_1_75", "2x" to "SPEED_2"),
    ) { it in setOf("NORMAL", "SPEED_0_5", "SPEED_0_75", "SPEED_1_25", "SPEED_1_5", "SPEED_1_75", "SPEED_2") }
    execute {
        target(EXTENSION, "defaultSpeedName", "Ljava/lang/String;").returnEarly(initialSpeed!!)
        target("Lcom/rumble/battles/AndroidTvApplication;", "onCreate", "V").addInstructions(0,
            "invoke-static/range { p0 .. p0 }, $EXTENSION->initialize(Landroid/content/Context;)V")
        val store = target("LJd/k;", "<clinit>", "V")
        val field = classDefBy("LJd/k;").fields.single { it.type == "Ljava/util/LinkedHashMap;" }
        val end = store.implementation!!.instructions.indexOfLast { it.opcode == Opcode.RETURN_VOID }
        check(end >= 0)
        store.addInstructions(end, """
            sget-object v0, $field
            invoke-static { v0 }, $EXTENSION->restoreSpeed(Ljava/util/Map;)V
        """)
        val picked = target("LPd/r;", "invoke", OBJECT)
        val put = picked.referenceIndices {
            it is MethodReference && it.definingClass == "Ljava/util/Map;" && it.name == "put"
        }.single()
        val speedRegister = (picked.implementation!!.instructions[put] as FiveRegisterInstruction).registerE
        picked.addInstructions(put,
            "invoke-static/range { v$speedRegister .. v$speedRegister }, $EXTENSION->rememberSpeed(Ljava/lang/Enum;)V")
    }
}

@Suppress("unused")
val localResume = patch(
    name = "Prefer local resume position",
    description = "Uses the position saved on this device when resuming, including while signed out. " +
        "Preserves restart-from-beginning and near-end handling.",
) {
    compatibleWith(rumbleTv)
    execute {
        val method = target("Lcom/rumble/domain/video/domain/usecases/f;", "b", OBJECT,
            "Lcom/rumble/domain/feed/domain/domainmodel/video/VideoEntity;", "Z",
            "Lkotlin/coroutines/jvm/internal/ContinuationImpl;")
        val booleanRead = method.referenceIndices {
            it is MethodReference && it.definingClass == "Ljava/lang/Boolean;" && it.name == "booleanValue"
        }.single()
        val durationRead = method.referenceIndices {
            it is FieldReference && it.definingClass == "Lcom/rumble/domain/feed/domain/domainmodel/video/VideoEntity;" && it.name == "N"
        }.last()
        // This branch only selects a resume timestamp. Keep the saved local
        // milliseconds rather than replacing them with server progress or zero.
        val continueWithLocal = method.implementation!!.instructions[durationRead]
        method.addInstructionsAtControlFlowLabel(booleanRead - 1, "goto :local_position",
            ExternalLabel("local_position", continueWithLocal))
    }
}
