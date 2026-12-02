package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.ConfigDefaults
import io.scottmckenzie.brick.config.LayoutNotifierType
import io.scottmckenzie.brick.config.PartialLayoutNotifierType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

internal object NotifierSection {
    fun merge(base: PartialLayoutNotifierType?, top: PartialLayoutNotifierType?): PartialLayoutNotifierType? =
        Tables.merge(base, top) { b, t ->
            PartialLayoutNotifierType(
                position = t.position ?: b.position,
                timeout = t.timeout ?: b.timeout,
            )
        }

    fun problem(notifier: PartialLayoutNotifierType): DisplayText? {
        val timeout = notifier.timeout
        return notifier.position?.let { PositionCheck.problem(it, "notifier") }
            ?: if (timeout != null && timeout < 0) DisplayText.Resource(Strings.config_notifier_timeout_negative) else null
    }

    fun resolve(notifier: PartialLayoutNotifierType?): LayoutNotifierType = LayoutNotifierType(
        position = notifier?.position ?: ConfigDefaults.NOTIFIER.position,
        timeout = notifier?.timeout ?: ConfigDefaults.NOTIFIER.timeout,
    )
}
