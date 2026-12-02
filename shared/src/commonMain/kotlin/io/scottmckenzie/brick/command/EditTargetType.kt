package io.scottmckenzie.brick.command

// What text-editing commands act on.
enum class EditTargetType(val configName: String) {
    Host("host"),
    Buffer("buffer"),
}
