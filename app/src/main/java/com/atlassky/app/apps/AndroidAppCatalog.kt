package com.atlassky.app.apps

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.atlassky.core.LaunchableApp

/** Finds only publicly launchable activities, without QUERY_ALL_PACKAGES. */
object AndroidAppCatalog {
    fun discover(context: Context): List<LaunchableApp> {
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(launcher, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcher, 0)
        }
        return activities.mapNotNull { resolved ->
            val activity = resolved.activityInfo ?: return@mapNotNull null
            if (!activity.exported || activity.packageName == context.packageName) {
                return@mapNotNull null
            }
            val label = resolved.loadLabel(pm)?.toString()?.trim().orEmpty()
            if (label.isEmpty()) return@mapNotNull null
            LaunchableApp(
                packageName = activity.packageName,
                activityClassName = activity.name,
                displayName = label
            )
        }.distinctBy { it.packageName to it.activityClassName }
    }

    /** Call only from a user-confirmed choice returned by discover(). */
    fun openConfirmed(context: Context, app: LaunchableApp): String {
        if (app.packageName.isBlank() || app.activityClassName.isBlank()) {
            return "Destino inválido; nenhum aplicativo foi aberto."
        }
        val destination = ComponentName(app.packageName, app.activityClassName)
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(destination)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            "Solicitação enviada para abrir " + app.displayName + "."
        } catch (_: ActivityNotFoundException) {
            "O aplicativo não está mais disponível. Faça a busca novamente."
        } catch (_: SecurityException) {
            "O Android não autorizou a abertura deste aplicativo."
        } catch (_: RuntimeException) {
            "Não foi possível abrir o aplicativo neste dispositivo."
        }
    }
}
