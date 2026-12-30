package local.rumbletv.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.*
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference

private const val FILTER = "Llocal/rumbletv/FeedFilters;"
private const val LIST = "Ljava/util/List;"
private const val ENTITY = "Lcom/rumble/domain/feed/domain/domainmodel/video/VideoEntity;"
private const val BOOST = "Lcom/rumble/domain/feed/domain/domainmodel/video/BoostedEntity;"
private const val RESULT = "Lcom/rumble/domain/channels/channeldetails/domain/domainmodel/VideoSearchResult;"
private const val DTO = "Lcom/rumble/network/dto/video/Video;"

internal val otherVideoLists = patch {
    dependsOn(extensionPatch)
    execute {
        val page = target("Lw4/H;", "<init>", "V", "I", "I", "Ljava/lang/Integer;", LIST)
        // Caller has already computed nextKey from the ORIGINAL server page.
        // Replace only the stored data; never recompute keys from the filtered size.
        val store = page.referenceIndices {
            it is FieldReference && it.definingClass == "Lw4/H;" && it.name == "d" && it.type == LIST
        }.single()
        check(page.implementation!!.instructions[store].opcode == Opcode.IPUT_OBJECT)
        page.addInstructions(store, """
            invoke-static/range { p4 .. p4 }, $FILTER->filter($LIST)$LIST
            move-result-object p4
        """)

        // These are nonpaged video lists, not stream variations or experiments.
        listOf("Lcom/rumble/network/dto/video/RelatedVideoData;" to "c", DTO to "z").forEach { (type, getter) ->
            val method = target(type, getter, LIST)
            val end = method.implementation!!.instructions.indexOfLast { it.opcode == Opcode.RETURN_OBJECT }
            check(end >= 0)
            val result = (method.implementation!!.instructions[end] as OneRegisterInstruction).registerA
            method.addInstructions(end, """
                invoke-static/range { v$result .. v$result }, $FILTER->filter($LIST)$LIST
                move-result-object v$result
            """)
        }
    }
}

@Suppress("unused")
val hideBoostedOtherFeeds = patch(
    name = "Hide boosted videos in other feeds",
    description = "Filters promoted videos from paged search, channel, category, subscription, live and library lists, " +
        "and related-video lists. Preserves paging keys and ordinary entries. Optional; Home has its own patch.",
    default = false,
) {
    compatibleWith(rumbleTv)
    dependsOn(otherVideoLists)
    execute {
        target(RESULT, "getVideoEntity", ENTITY)
        target(DTO, "d", "Lcom/rumble/network/dto/video/Boosted;")
        // Check the field descriptor as well as the fixed-version class signature.
        check(classDefBy(ENTITY).fields.any { it.name == "R0" && it.type == BOOST })
        target(FILTER, "isBoosted", "Z", OBJECT).addInstructions(0, """
            instance-of v0, p0, $RESULT
            if-eqz v0, :entity
            check-cast p0, $RESULT
            invoke-virtual { p0 }, $RESULT->getVideoEntity()$ENTITY
            move-result-object p0
            :entity
            instance-of v0, p0, $ENTITY
            if-eqz v0, :dto
            check-cast p0, $ENTITY
            iget-object p0, p0, $ENTITY->R0:$BOOST
            goto :boost
            :dto
            instance-of v0, p0, $DTO
            if-eqz v0, :ordinary
            check-cast p0, $DTO
            invoke-virtual { p0 }, $DTO->d()Lcom/rumble/network/dto/video/Boosted;
            move-result-object p0
            :boost
            if-eqz p0, :ordinary
            const/4 v0, 0x1
            return v0
            :ordinary
            const/4 v0, 0x0
            return v0
        """)
    }
}
