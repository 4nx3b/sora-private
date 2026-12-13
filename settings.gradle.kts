@file:Suppress("UnstableApiUsage")

// the hilt plugin's marker lives on google() and mavenCentral(); without these the release build
// searched only the plugin portal and failed to resolve it
pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)

    repositories {
        google()
        mavenCentral()
        maven { setUrl("https://jitpack.io") }
        maven { setUrl("https://maven.aliyun.com/repository/public") }
    }
}

rootProject.name = "mochy"
includeBuild("modules/google-drive-backup")
include(":app")
include(":providers:canvas")
include(":providers:innertube")
include(":providers:kugou")
include(":providers:lrclib")
include(":providers:lastfm")
include(":providers:betterlyrics")
include(":providers:simpmusic")
include(":providers:youlyplus")
include(":providers:shazamkit")
include(":providers:artistvideo")
include(":providers:applecanvas")
include(":providers:paxsenixlyrics")
include(":providers:directlyrics")
include(":providers:musixmatch")
include(":providers:genius")
include(":providers:wikipedia")

// byos module api, compiled .mochypck format, bridge, separate service packs, and kept built-in source modules
include(":modules:api")
include(":modules:tdlib")
include(":modules:pack")
include(":modules:bridge")
include(":modules:applemusic")
include(":modules:applemusic-pack")
include(":modules:spotify")
include(":modules:spotify-pack")
include(":modules:navidrome")
include(":modules:navidrome-pack")
include(":modules:monochrome")
include(":modules:jiosaavn")
// telegram lists via TDLib
// the ArchiveTune fork's sources, ported as built-in modules
include(":modules:qobuz")
include(":modules:pool")
include(":modules:tidal")
include(":modules:deezer")
include(":modules:soundcloud")

// local newpipe extractor
//includeBuild("../NewPipeExtractor") {
//    dependencySubstitution {
//        substitute(module("com.github.teamnewpipe:NewPipeExtractor")).using(project(":extractor"))
//    }
//}
