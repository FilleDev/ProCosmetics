repositories {
    // Plugins
    maven("https://repo.essentialsx.net/releases/")
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
    maven("https://maven.enginehub.org/repo/")
    maven("https://ci.ender.zone/plugin/repository/everything/")
    maven("https://repo.rosewooddev.io/repository/public/")
    maven("https://maven.enginehub.org/repo/") // WorldGuard
    maven("https://jitpack.io") // SuperVanish
}

// Libraries the server downloads on startup (listed in plugin.yml), so they are not shaded
val library: Configuration by configurations.creating

configurations.compileOnly {
    extendsFrom(library)
}

dependencies {
    // Spigot API
    compileOnly("org.spigotmc:spigot:26.4-R0.1-SNAPSHOT") // Includes libs
    compileOnly("org.spigotmc:spigot-api:26.4.1-R0.1-SNAPSHOT")

    // Project dependencies
    implementation(project(":api"))
    implementation(project(":paper"))
    compileOnly("org.jetbrains:annotations:26.1.0")

    // Runtime libraries (will be shaded)
    implementation("com.github.FilleDev:NoteBlockAPI:1.7.0")
    implementation("org.bstats:bstats-bukkit:3.2.1")

    // Runtime libraries (downloaded by the server)
    library("dev.dejvokep:boosted-yaml:1.3.8")
    library("org.mongodb:mongodb-driver-sync:5.17.0")
    library("com.zaxxer:HikariCP:7.1.0")
    library("org.postgresql:postgresql:42.7.15")
    library("redis.clients:jedis:8.1.0")
    compileOnly("org.xerial:sqlite-jdbc:3.55.0.0") // Included in Spigot

    library("net.kyori:adventure-api:4.26.1")
    library("net.kyori:adventure-text-minimessage:4.26.1")
    library("net.kyori:adventure-text-serializer-json:4.26.1")
    library("net.kyori:adventure-text-serializer-gson:4.26.1")
    library("net.kyori:adventure-text-serializer-legacy:4.26.1")
    library("net.kyori:adventure-text-serializer-plain:4.26.1")

    // Plugin hooks
    compileOnly("me.clip:placeholderapi:2.12.2")
    compileOnly("com.github.MilkBowl:VaultAPI:1.7.1")
    compileOnly("net.essentialsx:EssentialsX:2.21.2")
    {
        exclude(group = "io.papermc.paper")
    }
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.21-SNAPSHOT")
    {
        exclude(group = "com.google.guava")
        exclude(group = "com.google.code.gson")
    }
    compileOnly("com.github.Zrips:CMI-API:9.8.6.4")
    compileOnly("org.black_ixx:playerpoints:3.3.3")
    compileOnly("com.github.LeonMangler:SuperVanish:6.2.19")
}