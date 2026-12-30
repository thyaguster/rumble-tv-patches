package local.rumbletv.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly

@Suppress("unused")
val sleepTimer = patch(
    name = "Sleep timer",
    description = "Adds a timer in TV patch settings that pauses playback after 1 to 120 minutes. " +
        "Counts elapsed time across pauses/video changes; does not resume playback. Off initially and after process restart.",
    default = false,
) {
    compatibleWith(rumbleTv)
    dependsOn(tvPatchSettings)
    execute {
        target(RUNTIME, "sleepAvailable", "Z").returnEarly(true)
        target(PLAYER, "O", "V") // Native pause-by-controls: also cancels countdown/autoplay state.
        target("Llocal/rumbletv/SleepTimer;", "pause", "V", OBJECT).addInstructions(0, """
            check-cast p0, $PLAYER
            invoke-virtual { p0 }, $PLAYER->O()V
            return-void
        """)
        target(PLAYER, "n0", "V").addInstructions(0,
            "invoke-static/range { p0 .. p0 }, Llocal/rumbletv/SleepTimer;->bind($OBJECT)V")
        target(PLAYER, "X", "V").addInstructions(0,
            "invoke-static/range { p0 .. p0 }, Llocal/rumbletv/SleepTimer;->unbind($OBJECT)V")
    }
}
