package local.rumbletv.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly
import app.morphe.patcher.util.addInstructionsAtControlFlowLabel
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val PLAYER_UI = "Llocal/rumbletv/PlayerUi;"
private const val PLAYLIST = "LKd/a;"
private const val PLAYLIST_TYPE = "Lcom/rumble/videoplayer/player/internal/notification/PlayListType;"
private const val CONTROLS = "Lcom/rumble/videoplayer/presentation/internal/controlViews/"

private fun MutableMethod.playlistReads() = referenceIndices {
    it is FieldReference && it.definingClass == PLAYER && it.name == "Z1" && it.type == PLAYLIST
}.also { indices ->
    check(indices.all { implementation!!.instructions[it].opcode == Opcode.IGET_OBJECT })
}

private fun MutableMethod.filterUiRead(index: Int) {
    val register = (implementation!!.instructions[index] as OneRegisterInstruction).registerA
    addInstructionsAtControlFlowLabel(index + 1, """
        invoke-static/range { v$register .. v$register }, $PLAYER_UI->visiblePlaylist($OBJECT)$OBJECT
        move-result-object v$register
        check-cast v$register, $PLAYLIST
    """)
}

@Suppress("unused")
val hideRelatedVideoRow = patch(
    name = "Hide related-video row",
    description = "Hides the Up Next thumbnail row in the TV player and skips its remote focus target. " +
        "Keeps named playlists, search and the player's autoplay queue. " +
        "The next-video countdown overlay remains available. Optional; enable when patching.",
    default = false,
) {
    compatibleWith(rumbleTv)
    dependsOn(extensionPatch)
    execute {
        target(RUNTIME, "relatedAvailable", "Z").returnEarly(true)
        val typeField = classDefBy(PLAYLIST).fields.single { it.name == "e" && it.type == PLAYLIST_TYPE }
        target(PLAYER_UI, "playlistType", "Ljava/lang/Enum;", OBJECT).addInstructions(0, """
            check-cast p0, $PLAYLIST
            iget-object p0, p0, $typeField
            return-object p0
        """)

        val layout = target(
            CONTROLS + "TvControlsViewKt\$TvControlsView\$lambda\$42\$\$inlined\$ConstraintLayout\$5;",
            "invoke", OBJECT, OBJECT, OBJECT,
        )
        val reads = layout.playlistReads()
        check(reads.size == 2) { "Expected separate countdown and row playlist reads" }
        val rowCall = layout.referenceIndices {
            it is MethodReference && it.definingClass == CONTROLS + "b;" && it.name == "e" &&
                it.parameterTypes.map(CharSequence::toString).getOrNull(1) == PLAYLIST
        }.single()
        val read = reads.last()
        check(read < rowCall && layout.implementation!!.instructions[read + 1].opcode == Opcode.IF_NEZ) {
            "Expected the row's existing null-playlist branch before PlayListView"
        }
        // Keep the earlier countdown read and all player queue/state methods intact.
        // Supplying null here uses Compose's existing balanced no-row branch.
        layout.filterUiRead(read)

        val remote = target(CONTROLS + "d;", "invoke", OBJECT, OBJECT)
        val remoteReads = remote.playlistReads()
        check(remoteReads.size == 2) { "Expected visibility and DPAD_DOWN playlist checks" }
        remoteReads.sortedDescending().forEach { remote.filterUiRead(it) }
    }
}
