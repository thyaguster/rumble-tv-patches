package local.rumbletv.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly

private const val FILTERS = "Llocal/rumbletv/StreamFilters;"
private const val ENTITY = "Lcom/rumble/domain/feed/domain/domainmodel/video/VideoEntity;"
private const val DTO = "Lcom/rumble/network/dto/video/Video;"
private const val CATEGORY = "Lcom/rumble/network/dto/categories/VideoCategory;"
private const val CATEGORIES = "Lcom/rumble/network/dto/categories/Categories;"
private const val DOMAIN_CATEGORY = "Lcom/rumble/domain/feed/domain/domainmodel/category/VideoCategoryEntity;"
private const val SOURCE = "Lcom/rumble/network/dto/video/VideoSource;"
private const val RESULT = "Lcom/rumble/domain/channels/channeldetails/domain/domainmodel/VideoSearchResult;"
private const val STRING = "Ljava/lang/String;"

@Suppress("unused")
val hideStreams = patch(
    name = "Hide streams",
    description = "Adds channel/category/title-or-tag filters to TV patch settings. " +
        "Names match exactly, keywords match literal substrings, ignoring case. Empty initially. " +
        "Applies to Home, related and paged video lists including channels/library; preserves paging keys.",
    default = false,
) {
    compatibleWith(rumbleTv)
    dependsOn(tvPatchSettings, homeVideoLists, otherVideoLists)
    execute {
        target(RUNTIME, "streamAvailable", "Z").returnEarly(true)
        target(RESULT, "getVideoEntity", ENTITY)
        target(FILTERS, "unwrap", OBJECT, OBJECT).addInstructions(0, """
            instance-of v0, p0, $RESULT
            if-eqz v0, :done
            check-cast p0, $RESULT
            invoke-virtual { p0 }, $RESULT->getVideoEntity()$ENTITY
            move-result-object p0
            :done
            return-object p0
        """)
        // Domain names are obfuscated; DTO getters below are checked by exact signatures.
        fun bridge(name: String, returns: String, field: String, fieldType: String, getter: String, dtoType: String) {
            check(classDefBy(ENTITY).fields.any { it.name == field && it.type == fieldType })
            target(DTO, getter, dtoType)
            target(FILTERS, name, returns, OBJECT).addInstructions(0, """
                instance-of v0, p0, $ENTITY
                if-eqz v0, :dto
                check-cast p0, $ENTITY
                iget-object p0, p0, $ENTITY->$field:$fieldType
                return-object p0
                :dto
                instance-of v0, p0, $DTO
                if-eqz v0, :none
                check-cast p0, $DTO
                invoke-virtual { p0 }, $DTO->$getter()$dtoType
                move-result-object p0
                return-object p0
                :none
                const/4 p0, 0x0
                return-object p0
            """)
        }
        bridge("title", STRING, "O", STRING, "J", STRING)
        bridge("tags", "Ljava/util/List;", "k0", "Ljava/util/List;", "H", "Ljava/util/List;")
        bridge("categories", OBJECT, "l0", "Ljava/util/ArrayList;", "e", CATEGORIES)
        check(classDefBy(ENTITY).fields.any { it.name == "I" && it.type == STRING })
        target(DTO, "O", SOURCE); target(SOURCE, "g", STRING)
        target(FILTERS, "channel", STRING, OBJECT).addInstructions(0, """
            instance-of v0, p0, $ENTITY
            if-eqz v0, :dto
            check-cast p0, $ENTITY
            iget-object p0, p0, $ENTITY->I:$STRING
            return-object p0
            :dto
            instance-of v0, p0, $DTO
            if-eqz v0, :none
            check-cast p0, $DTO
            invoke-virtual { p0 }, $DTO->O()$SOURCE
            move-result-object p0
            if-eqz p0, :none
            invoke-virtual { p0 }, $SOURCE->g()$STRING
            move-result-object p0
            return-object p0
            :none
            const/4 p0, 0x0
            return-object p0
        """)
        listOf("firstCategory" to "a", "secondCategory" to "b").forEach { (name, getter) ->
            target(CATEGORIES, getter, CATEGORY)
            target(FILTERS, name, OBJECT, OBJECT).addInstructions(0, """
                instance-of v0, p0, $CATEGORIES
                if-eqz v0, :none
                check-cast p0, $CATEGORIES
                invoke-virtual { p0 }, $CATEGORIES->$getter()$CATEGORY
                move-result-object p0
                return-object p0
                :none
                const/4 p0, 0x0
                return-object p0
            """)
        }
        check(classDefBy(DOMAIN_CATEGORY).fields.any { it.name == "e" && it.type == STRING })
        target(CATEGORY, "b", STRING)
        target(FILTERS, "categoryTitle", STRING, OBJECT).addInstructions(0, """
            instance-of v0, p0, $DOMAIN_CATEGORY
            if-eqz v0, :dto
            check-cast p0, $DOMAIN_CATEGORY
            iget-object p0, p0, $DOMAIN_CATEGORY->e:$STRING
            return-object p0
            :dto
            instance-of v0, p0, $CATEGORY
            if-eqz v0, :none
            check-cast p0, $CATEGORY
            invoke-virtual { p0 }, $CATEGORY->b()$STRING
            move-result-object p0
            return-object p0
            :none
            const/4 p0, 0x0
            return-object p0
        """)
    }
}
