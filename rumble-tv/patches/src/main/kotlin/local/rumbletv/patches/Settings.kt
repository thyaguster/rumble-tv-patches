package local.rumbletv.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly
import app.morphe.patcher.util.addInstructionsAtControlFlowLabel
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

private const val ENTRY = "Llocal/rumbletv/TvSettingsEntry;"
private const val VIEW = "Landroid/view/View;"

@Suppress("unused")
val tvPatchSettings = patch(
    name = "TV patch settings",
    description = "Adds a remote-friendly settings screen at the top of the TV Settings sidebar. " +
        "Configures installed quality, skip-interval, Fill screen and related-row patches on this device. " +
        "Optional; other patch choices remain unchanged.",
    default = false,
) {
    compatibleWith(rumbleTv)
    dependsOn(extensionPatch)
    execute {
        target(RUNTIME, "settingsInstalled", "Z").returnEarly(true)
        val fragment = "Lcom/rumble/ui3/settings/v4/SettingsHeadersSupportFragmentV4;"
        val create = target(fragment, "onCreateView", VIEW, "Landroid/view/LayoutInflater;",
            "Landroid/view/ViewGroup;", "Landroid/os/Bundle;")
        val returns = create.implementation!!.instructions.mapIndexedNotNull { index, instruction ->
            if (instruction.opcode == Opcode.RETURN_OBJECT) index else null
        }
        check(returns.size == 1)
        val register = (create.implementation!!.instructions[returns.single()] as OneRegisterInstruction).registerA
        val self = create.implementation!!.registerCount - 4
        check(register in 0..15 && self in 0..15)
        create.addInstructionsAtControlFlowLabel(returns.single(),
            "invoke-static { v$register, v$self }, $ENTRY->attach($VIEW$OBJECT)V")
        val getActivity = classDefBy("Landroidx/fragment/app/Fragment;").methods.single {
            it.name == "getActivity" && it.parameterTypes.isEmpty()
        }
        target(ENTRY, "owner", "Landroid/app/Activity;", OBJECT).addInstructions(0, """
            check-cast p0, Landroidx/fragment/app/Fragment;
            invoke-virtual { p0 }, $getActivity
            move-result-object p0
            return-object p0
        """)
        val resume = target(fragment, "onResume", "V")
        check(resume.implementation!!.registerCount > 1)
        val end = resume.implementation!!.instructions.indexOfLast { it.opcode == Opcode.RETURN_VOID }
        check(end >= 0)
        resume.addInstructionsAtControlFlowLabel(end, """
            invoke-virtual/range { p0 .. p0 }, Landroidx/fragment/app/Fragment;->getView()$VIEW
            move-result-object v0
            invoke-static { v0 }, $ENTRY->focus($VIEW)V
        """)
        target("Lcom/rumble/a;", "B", "V")
        target(ENTRY, "showSidebar", "V", OBJECT).addInstructions(0, """
            check-cast p0, Lcom/rumble/a;
            invoke-virtual { p0 }, Lcom/rumble/a;->B()V
            return-void
        """)
        val keys = target("LC3/b;", "d", "Z", "Landroid/view/KeyEvent;")
        check(keys.implementation!!.registerCount >= 3)
        val source = classDefBy("LC3/b;").fields.single { it.name == "e" && it.type == OBJECT }
        keys.addInstructions(0, """
            iget-object v0, p0, $source
            invoke-static { v0, p1 }, $ENTRY->headerKey(${OBJECT}Landroid/view/KeyEvent;)Z
            move-result v0
            if-eqz v0, :original
            const/4 v0, 0x1
            return v0
        """, ExternalLabel("original", keys.implementation!!.instructions[0]))
        resourceXml("AndroidManifest.xml").use { manifest ->
            manifest.root.children("application").single().appendChild("activity") {
                setAttribute("android:name", "local.rumbletv.TvPatchSettingsActivity")
                setAttribute("android:exported", "false")
                setAttribute("android:label", "TV patch settings")
                setAttribute("android:theme", "@android:style/Theme.Material.NoActionBar")
            }
        }
    }
}
