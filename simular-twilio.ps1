# Simula un mensaje de WhatsApp tal como lo manda Twilio (formulario) y muestra la respuesta TwiML.
# Uso:  powershell -ExecutionPolicy Bypass -File .\simular-twilio.ps1 "hola"
param([string]$texto = "hola")

$form = @{
    From        = "whatsapp:+5214773410696"
    Body        = $texto
    ProfileName = "Luis"
}

$r = Invoke-WebRequest -Uri "http://localhost:8081/twilio/webhook" -Method Post -Body $form -UseBasicParsing
Write-Host "Enviado: $texto"
Write-Host "Respuesta del bot (TwiML):"
Write-Host $r.Content
