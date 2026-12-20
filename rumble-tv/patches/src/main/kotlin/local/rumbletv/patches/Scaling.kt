package local.rumbletv.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference

private const val RESIZE_MODE = "Lcom/rumble/videoplayer/presentation/internal/views/ResizeMode;"
private const val SCALING = "Llocal/rumbletv/VideoScaling;"

@Suppress("unused")
val fillScreen = patch(
    name = "Fill screen",
    description = "Zooms landscape TV playback to fill the screen, cropping the edges. " +
        "Keeps portrait layouts, picture-in-picture and an existing non-Fit mode unchanged. " +
        "Optional; enable this patch when patching to apply it.",
    default = false,
) {
    compatibleWith(rumbleTv)
    dependsOn(extensionPatch)
    execute {
        target(RUNTIME, "fillAvailable", "Z").returnEarly(true)
        // The TV player uses its own SurfaceView rather than mobile's Media3
        // AspectRatioFrameLayout. onMeasure has already replaced p1/p2 with
        // viewport pixel dimensions before it reads the ResizeMode enum.
        val surface = "LOd/x;"
        val getter = target(surface, "getResizeMode", RESIZE_MODE)
        val modeField = getter.referenceIndices {
            it is FieldReference && it.definingClass == surface && it.type == RESIZE_MODE
        }.single().let { index ->
            (getter.implementation!!.instructions[index] as com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction).reference
        }
        val measure = target(surface, "onMeasure", "V", "I", "I")
        val read = measure.referenceIndices { it == modeField }.single()
        check(measure.implementation!!.instructions[read].opcode == Opcode.IGET_OBJECT)
        val mode = (measure.implementation!!.instructions[read] as TwoRegisterInstruction).registerA
        val self = measure.implementation!!.registerCount - 3
        check(self >= 0 && self + 2 <= 15 && mode <= 15) { "Unexpected TV surface registers" }
        val zoomField = classDefBy(RESIZE_MODE).fields.single { it.name == "e" && it.type == RESIZE_MODE }
        target(SCALING, "zoomMode", OBJECT).returnSingleton(zoomField.toString())
        measure.addInstructions(read + 1, """
            invoke-static { v$self, v${self + 1}, v${self + 2}, v$mode }, $SCALING->resizeMode(Landroid/view/View;II$OBJECT)$OBJECT
            move-result-object v$mode
            check-cast v$mode, $RESIZE_MODE
        """)
    }
}
