package com.yuch.aturdana.ui

import android.content.Context
import androidx.annotation.IdRes
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.navOptions
import com.yuch.aturdana.ui.AppMotion.navigationAnimation

internal fun NavController.navigateToTab(@IdRes destinationId: Int, context: Context): Boolean {
    if (currentDestination?.id != destinationId) {
        val startDestination = graph.findStartDestination().id
        navigate(destinationId, null, navOptions {
            navigationAnimation(context)
            launchSingleTop = true
            // The stack saved above Home can belong to another tab.
            restoreState = destinationId != startDestination
            popUpTo(startDestination) { saveState = true }
        })
    }
    return currentDestination?.id == destinationId
}
