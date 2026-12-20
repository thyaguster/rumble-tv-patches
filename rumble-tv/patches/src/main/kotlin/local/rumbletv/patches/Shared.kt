package local.rumbletv.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.*
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.Reference

internal const val PLAYER = "Lcom/rumble/videoplayer/player/e;"
internal const val VIDEO = "LHd/g;"
internal const val SPEED = "Lcom/rumble/videoplayer/player/config/PlaybackSpeed;"
internal const val EXTENSION = "Llocal/rumbletv/PlaybackPreferences;"
internal const val RUNTIME = "Llocal/rumbletv/RuntimeSettings;"
internal const val OBJECT = "Ljava/lang/Object;"
internal const val UNIT = "Lkotlin/Unit;->a:Lkotlin/Unit;"

internal val extensionPatch = patch {
    extendWith("extensions/rumble-tv.dex")
    execute {
        target("Lcom/rumble/battles/AndroidTvApplication;", "onCreate", "V").addInstructions(0,
            "invoke-static/range { p0 .. p0 }, $RUNTIME->initialize(Landroid/content/Context;)V")
    }
}

internal val rumbleTv = Compatibility(
    name = "Rumble (Android TV)",
    packageName = "com.rumble.battles",
    apkFileType = ApkFileType.APKM,
    appIconColor = 0x84C840,
    formFactor = FormFactor.TV,
    targets = listOf(AppTarget(version = "2.12.1", versionCode = 10202)),
)

internal fun target(type: String, name: String, returns: String, vararg params: String) = Fingerprint(
    definingClass = type, name = name, returnType = returns, parameters = params.toList(),
).method

internal fun MutableMethod.referenceIndices(predicate: (Reference) -> Boolean): List<Int> =
    implementation!!.instructions.mapIndexedNotNull { index, instruction ->
        val reference = (instruction as? ReferenceInstruction)?.reference
        if (reference != null && predicate(reference)) index else null
    }

internal fun MutableMethod.returnSingleton(field: String) {
    addInstructions(0, "sget-object v0, $field\nreturn-object v0")
}
