package local.rumbletv.patches

import app.morphe.patcher.patch.*
import app.morphe.patcher.util.returnEarly

// Repository entry points were compared with Lurk's Rumble ad/analytics patches
// (GPL-3.0). TV 2.12.1 has fewer repository operations than mobile 3.26.0.
@Suppress("unused")
val blockVideoAds = patch(
    name = "Block video ads",
    description = "Returns the app's empty ad-list result and disables ad impression and event reports.",
) {
    compatibleWith(rumbleTv)
    execute {
        val repository = "Lcom/rumble/domain/rumbleads/model/repository/a;"
        target(repository, "a", OBJECT, "Ljava/lang/String;",
            "Lcom/rumble/network/queryHelpers/PublisherId;",
            "Lcom/rumble/network/queryHelpers/AdDebugValue;",
            "Lcom/rumble/network/queryHelpers/AdDebugValue;", "Ljava/lang/Long;", "F", "F", "LIe/a;")
            .returnSingleton("Lic/d;->a:Lic/d;")
        target(repository, "b", OBJECT, "Ljava/lang/String;", "Lkotlin/coroutines/jvm/internal/ContinuationImpl;")
            .returnSingleton(UNIT)
        target(repository, "c", OBJECT, "Ljava/util/List;", "J", "Lkotlin/coroutines/jvm/internal/ContinuationImpl;")
            .returnSingleton("Lic/a;->a:Lic/a;")
    }
}

@Suppress("unused")
val disableAnalytics = patch(
    name = "Disable analytics and tracking",
    description = "Stops Rumble event uploads, AppsFlyer startup and app analytics calls. " +
        "Disables Firebase analytics/performance collection and removes advertising permissions. " +
        "Server-side watch history will not update; local resume is separate.",
) {
    compatibleWith(rumbleTv)
    execute {
        val repository = "Lcom/rumble/domain/events/model/repository/a;"
        target(repository, "f", OBJECT, "Ljava/util/List;", *Array(6) { "Ljava/lang/String;" },
            "Lkotlin/coroutines/jvm/internal/ContinuationImpl;").returnSingleton("Llb/i;->a:Llb/i;")
        target(repository, "e", OBJECT, *Array(6) { "Ljava/lang/String;" }, "Ljava/util/Map;",
            "Lkotlin/coroutines/jvm/internal/ContinuationImpl;").returnSingleton(UNIT)
        target(repository, "g", OBJECT, "Ljava/lang/String;", "Ljava/lang/String;", "J", "Ljava/lang/String;", "LIe/a;")
            .returnSingleton(UNIT)

        target("Lta/a;", "a", "V", "Ljava/util/Set;", "Z").returnEarly()
        target("Lta/a;", "b", "V", "Ljava/util/Set;", "Z").returnEarly()
        target("Lka/b;", "a", "V", "Loa/a;").returnEarly()
        target("Lka/b;", "b", "V", "Lna/a;").returnEarly()

        resourceXml("AndroidManifest.xml").use { manifest ->
            val application = manifest.root.children("application").single()
            mapOf(
                "firebase_analytics_collection_deactivated" to "true",
                "firebase_analytics_collection_enabled" to "false",
                "firebase_performance_collection_deactivated" to "true",
                "google_analytics_adid_collection_enabled" to "false",
            ).forEach { (name, value) ->
                val metadata = application.children("meta-data")
                    .firstOrNull { it.attribute("android:name") == name }
                    ?: application.appendChild("meta-data") { setAttribute("android:name", name) }
                metadata.setAttribute("android:value", value)
            }
            val permissions = setOf(
                "com.google.android.gms.permission.AD_ID",
                "android.permission.ACCESS_ADSERVICES_AD_ID",
                "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
            )
            manifest.root.children("uses-permission").filter {
                it.attribute("android:name") in permissions
            }.forEach { it.remove() }
        }
    }
}
