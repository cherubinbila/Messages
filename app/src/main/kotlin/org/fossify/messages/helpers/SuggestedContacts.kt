package org.fossify.messages.helpers

import org.fossify.commons.models.SimpleContact

/**
 * One suggestion per person: someone saved with several numbers shows once, with the number of
 * their latest message, which comes first in [this].
 */
fun List<SimpleContact>.oncePerPerson(): List<SimpleContact> = distinctBy { it.name.trim().lowercase() }
