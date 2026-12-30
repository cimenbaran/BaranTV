package dev.barantv.core

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.tv.TvContract
import android.net.Uri
import android.provider.Settings

internal fun leanback() = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)

internal fun ActivityInfo.asCandidate(context: Context): Candidate {
    val flags = applicationInfo.flags
    val needs = permission
    return Candidate(
        component = ComponentName(packageName, name).flattenToString(),
        system = flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0,
        accessible = exported && enabled && applicationInfo.enabled &&
            flags and ApplicationInfo.FLAG_SUSPENDED == 0 &&
            (needs.isNullOrEmpty() || context.checkSelfPermission(needs) == PackageManager.PERMISSION_GRANTED)
    )
}

internal class AndroidActions(private val context: Context, private val inputs: TvInputs) : ActionDriver {
    private val pm = context.packageManager

    private fun intent(target: Target) = when (target) {
        // The untyped URI opens a browser on the G10. Keep both MIME type and exact TV package.
        is Target.Hdmi -> Intent(Intent.ACTION_VIEW)
            .setDataAndType(
                TvContract.buildChannelUriForPassthroughInput(target.inputId),
                TvContract.Channels.CONTENT_ITEM_TYPE
            )
            .setPackage(TV_PLAYER_PACKAGE)
        is Target.App -> leanback().setPackage(target.component.substringBefore('/'))
        is Target.Details -> Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", target.packageName, null)
        )
        Target.Settings -> Intent(Settings.ACTION_SETTINGS)
        Target.InstalledApps -> Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)
        Target.Stock -> Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .setPackage(STOCK_PACKAGE)
    }

    override fun resolve(target: Target): Candidate? {
        // Explicit components alone bypass intent-filter matching. Check the current
        // TV/HOME filters before pinning the final intent to the trusted component.
        val request = intent(target)
        val flags = when (target) {
            is Target.App, Target.Stock -> 0
            else -> PackageManager.MATCH_DEFAULT_ONLY or PackageManager.MATCH_SYSTEM_ONLY
        }
        return pm.queryIntentActivities(request, flags).asSequence()
            .mapNotNull { it.activityInfo?.asCandidate(context) }
            .firstOrNull { target.accepts(it, context.packageName) }
    }

    override fun start(target: Target, component: String): Boolean {
        if (target is Target.Hdmi && !inputs.stillPresent(target.inputId)) return false
        val exact = ComponentName.unflattenFromString(component) ?: return false
        val request = intent(target).setComponent(exact).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (target is Target.App || target == Target.Stock) {
            request.addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        // The independent recovery route must stay usable even across process death.
        // Only a deliberate Resume in BaranTV may re-arm it.
        if (target == Target.Stock && HomeRouting.connected.value) {
            HomeRouting.pause(context, true)
        }
        return try {
            context.startActivity(request)
            true
        } catch (_: ActivityNotFoundException) {
            // The package may disappear between resolution and startActivity.
            false
        }
    }
}
