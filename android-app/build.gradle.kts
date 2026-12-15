plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.services) apply false
}

subprojects {
    layout.buildDirectory.set(
        // canonical: on macOS tmpdir is a /var -> /private/var symlink, which breaks Kotlin incremental builds
        file("${File(System.getProperty("java.io.tmpdir")).canonicalPath}/ActiveStudentBuild/${project.name}")
    )
}
