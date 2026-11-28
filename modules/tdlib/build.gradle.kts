// TDLight's Java bindings (org.drinkless.tdlib), vendored byte for byte from ArchiveTune (github.com/4nx3b/ArchiveTune, GPL-3.0)
// at tdlight-2b51b33, the same commit as the libtdjni.so the app downloads on first use. Its own module so the 5 MB
// TdApi.java compiles once and is then served from the build cache.
plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

dependencies {
    compileOnly("androidx.annotation:annotation:1.9.1")
}
