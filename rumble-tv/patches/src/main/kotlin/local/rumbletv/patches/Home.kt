package local.rumbletv.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

private const val FILTERS = "Llocal/rumbletv/HomeFilters;"
private const val SECTION = "Lcom/rumble/network/dto/home/HomeSectionDto;"
private const val LIST = "Ljava/util/List;"

internal val homeVideoLists = patch {
    dependsOn(extensionPatch)
    execute {
        val initial = target(SECTION, "l", LIST)
        val end = initial.implementation!!.instructions.indexOfLast { it.opcode == Opcode.RETURN_OBJECT }
        check(end >= 0)
        val result = (initial.implementation!!.instructions[end] as OneRegisterInstruction).registerA
        initial.addInstructions(end, """
            invoke-static/range { v$result .. v$result }, $FILTERS->filterVideos($LIST)$LIST
            move-result-object v$result
        """)

        val claim = target("Lcom/rumble/domain/home/model/repository/HomeRepositoryImpl\$claimHomeSection\$2;",
            "invokeSuspend", OBJECT, OBJECT)
        val lists = claim.referenceIndices { it is TypeReference && it.type == LIST }
            .filter { claim.implementation!!.instructions[it].opcode == Opcode.CHECK_CAST }
        check(lists.size == 4) { "Expected video, category, creator and playlist claim lists" }
        val index = lists.first()
        val register = (claim.implementation!!.instructions[index] as OneRegisterInstruction).registerA
        claim.addInstructions(index + 1, """
            invoke-static/range { v$register .. v$register }, $FILTERS->filterVideos($LIST)$LIST
            move-result-object v$register
        """)
    }
}

@Suppress("unused")
val hideBoostedHomeVideos = patch(
    name = "Hide boosted Home videos",
    description = "Removes promoted video cards from Home, including sections loaded while scrolling. " +
        "Does not filter ordinary recommendations or search results.",
) {
    compatibleWith(rumbleTv)
    dependsOn(homeVideoLists)
    execute {
        val dto = "Lcom/rumble/network/dto/video/Video;"
        target(dto, "d", "Lcom/rumble/network/dto/video/Boosted;")
        target(FILTERS, "isBoosted", "Z", OBJECT).addInstructions(0, """
            check-cast p0, $dto
            invoke-virtual { p0 }, $dto->d()Lcom/rumble/network/dto/video/Boosted;
            move-result-object p0
            if-eqz p0, :ordinary
            const/4 p0, 0x1
            return p0
            :ordinary
            const/4 p0, 0x0
            return p0
        """)
    }
}

@Suppress("unused")
val hideHomeSections = patch(
    name = "Hide Home sections",
    description = "Hides Home rows by kind or exact title. Defaults to hiding Shorts. " +
        "Changes apply when Home reloads; other tabs are unaffected.",
) {
    compatibleWith(rumbleTv)
    dependsOn(extensionPatch)
    val kinds by stringOption(
        key = "kinds", default = "shorts", title = "Hidden section kinds",
        description = "Comma-separated: shorts, videos, categories, creators, playlists. Leave empty to keep all kinds.",
    ) { it != null && it.split(',').all { token -> token.trim() in setOf("", "shorts", "videos", "categories", "creators", "playlists") } }
    val titles by stringOption(
        key = "titles", default = "", title = "Hidden section titles",
        description = "Comma-separated exact row titles, ignoring case. Leave empty to keep all titles.",
    ) { it != null }
    execute {
        target(FILTERS, "hiddenKinds", "Ljava/lang/String;").returnEarly(kinds!!)
        target(FILTERS, "hiddenTitles", "Ljava/lang/String;").returnEarly(titles!!)
        listOf("sectionKind" to "f", "sectionTitle" to "k").forEach { (bridge, getter) ->
            target(SECTION, getter, "Ljava/lang/String;")
            target(FILTERS, bridge, "Ljava/lang/String;", OBJECT).addInstructions(0, """
                check-cast p0, $SECTION
                invoke-virtual { p0 }, $SECTION->$getter()Ljava/lang/String;
                move-result-object p0
                return-object p0
            """)
        }
        val layout = target("Lcom/rumble/network/dto/home/HomeLayoutData;", "a", LIST)
        val end = layout.implementation!!.instructions.indexOfLast { it.opcode == Opcode.RETURN_OBJECT }
        check(end >= 0)
        val result = (layout.implementation!!.instructions[end] as OneRegisterInstruction).registerA
        layout.addInstructions(end, """
            invoke-static/range { v$result .. v$result }, $FILTERS->filterSections($LIST)$LIST
            move-result-object v$result
        """)
    }
}
