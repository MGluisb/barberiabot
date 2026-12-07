# Simula una conversacion completa con el bot (agendar una cita y consultarla).
# Uso:  powershell -ExecutionPolicy Bypass -File .\simular-conversacion.ps1
# Requisito: la app debe estar corriendo (.\mvnw spring-boot:run) en el puerto 8081.

$mensajes = @(
    "hola",   # menu principal
    "1",      # agendar cita
    "3",      # servicio: corte + barba
    "1",      # primer dia disponible
    "2",      # segunda hora disponible
    "si",     # confirmar
    "4"       # ver mis citas
)

foreach ($m in $mensajes) {
    & "$PSScriptRoot\simular.ps1" $m
    Start-Sleep -Milliseconds 800
}

Write-Host ""
Write-Host "Conversacion simulada completa. Revisa la terminal 'java' para ver las respuestas del bot."
