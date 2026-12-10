package com.pass.hype.autofill.builder

import com.pass.hype.data.room.model.Passwords
import com.pass.hype.data.room.model.linkedPackage

/**
 * The saved passwords that belong to the app or website asking for autofill, best first.
 *
 * In an app, passwords linked to that exact app win. Without a link (older entries,
 * websites, "Other" entries) it falls back to comparing names.
 *
 * @param appLabel the requesting app's name as shown in the launcher, if known
 */
fun matchPasswords(
    passwords: List<Passwords>,
    packageName: String,
    webDomain: String?,
    appLabel: String?,
): List<Passwords> {
    val domain = webDomain?.lowercase()
    val pkg = packageName.lowercase()
    // Inside a browser the app is the browser itself, so only the website counts.
    val label = appLabel?.lowercase()?.takeIf { domain == null }

    if (domain == null) {
        val linked = passwords.filter { it.linkedPackage == packageName }
        if (linked.isNotEmpty()) return linked
    }

    val identifier = domain ?: pkg

    return passwords.filter { password ->
        val name = password.appName.lowercase()
        // In an app, an entry linked to a different app is not a match.
        if (name.isBlank() || (domain == null && password.linkedPackage != null)) return@filter false

        name == label ||
                name.contains(identifier) ||
                identifier.contains(name) ||
                (domain != null && name.contains(domain.substringBefore("."))) ||
                (domain == null && pkg.contains(name)) ||
                name.split(" ").any { word -> word.length > 2 && identifier.contains(word) }
    }.sortedByDescending { password ->
        val name = password.appName.lowercase()
        when {
            name == label || name == identifier -> 2
            identifier.contains(name) -> 1
            else -> 0
        }
    }
}
