// Declara los plugins del proyecto. El módulo app los activa.
plugins {
    // Deja disponibles los plugins para que el módulo app los active.
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
// Esta tarea inicia los dos servicios locales antes de ejecutar TíoTec con MySQL.
tasks.register<Exec>("iniciarBackendLocal") {
    // Agrupa esta tarea y le da una descripción en el panel de Gradle.
    group = "application"
    description = "Inicia los servicios locales de TioTec antes de ejecutar la app."
    // Ubica el script del backend y lo ejecuta desde su propia carpeta.
    val launcher = layout.projectDirectory.file("backend/iniciar-local.ps1").asFile
    workingDir = launcher.parentFile
    // Llama a PowerShell para ejecutar el script que arranca el backend.
    commandLine(
        "powershell.exe",
        // Ejecuta sin cargar perfiles personales ni pedir datos en la consola.
        "-NoProfile",
        "-NonInteractive",
        // Aplica esta política solo al proceso de PowerShell que lanza la tarea.
        "-ExecutionPolicy", "Bypass",
        "-File", launcher.absolutePath
    )
}
