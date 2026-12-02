package io.scottmckenzie.brick.config.impl

internal object Tables {
    // [top] layered over [base]: [fields] picks each value. Null only when
    // neither has the table.
    inline fun <T : Any> merge(base: T?, top: T?, fields: (base: T, top: T) -> T): T? =
        if (base == null || top == null) top ?: base else fields(base, top)
}
