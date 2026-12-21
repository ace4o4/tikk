plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}


tasks.register("bumpVersion") {
    group = "versioning"
    description = "Increments VERSION_CODE by 1 and bumps VERSION_NAME (-Ptype=patch|minor|major)"
    doLast {
        val type = (project.findProperty("type") as? String)?.lowercase() ?: "patch"
        val propsFile = file("version.properties")
        val props = java.util.Properties().apply {
            if (propsFile.exists()) propsFile.inputStream().use { load(it) }
        }
        val curCode = props.getProperty("VERSION_CODE", "1").trim().toInt()
        val curName = props.getProperty("VERSION_NAME", "1.0.0").trim()
        val parts = curName.split(".").map { it.toIntOrNull() ?: 0 }.toMutableList()
        while (parts.size < 3) parts.add(0)

        when (type) {
            "major" -> { parts[0] += 1; parts[1] = 0; parts[2] = 0 }
            "minor" -> { parts[1] += 1; parts[2] = 0 }
            "patch" -> { parts[2] += 1 }
            else -> throw GradleException("Invalid -Ptype=$type. Use patch, minor, or major.")
        }
        val nextCode = curCode + 1
        val nextName = "${parts[0]}.${parts[1]}.${parts[2]}"
        propsFile.writeText("VERSION_CODE=$nextCode\nVERSION_NAME=$nextName\n")
        println("Bumped version: $curName ($curCode) -> $nextName ($nextCode)")
    }
}
