// Testes em Java puro das regras que não dependem do Android (links, Markdown, sincronização, envio
// contra um GitHub simulado). As classes continuam no módulo app; aqui elas só são compiladas de novo.
plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

sourceSets {
    main {
        java.srcDir("../app/src/main/java")
        java.include(listOf("Bloqueio", "Git", "Md", "Sync", "Titulo", "Url").map { "br/luan/coletas/$it.java" })
    }
}

tasks.withType<JavaCompile> { options.encoding = "UTF-8" }

dependencies {
    testImplementation("junit:junit:4.13.2")
}
