plugins {
    id("challenge.fabric-mod")
}

version = "0.0.0" // 0.0.0 = not released yet. Bump it in a PR to release.

dependencies {
    // Gravity in any direction (shared/fabric-gravity), nested in this mod's jar
    implementation(project(":shared:fabric-gravity"))
    include(project(":shared:fabric-gravity"))
}
