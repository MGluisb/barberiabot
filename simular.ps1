param([string]$texto = "hola")

$body = @{
    object = "whatsapp_business_account"
    entry  = @(@{
        changes = @(@{
            field = "messages"
            value = @{
                contacts = @(@{ profile = @{ name = "Luis" }; wa_id = "5214773410696" })
                messages = @(@{
                    from = "5214773410696"
                    id   = "sim-$(Get-Random)"
                    type = "text"
                    text = @{ body = $texto }
                })
            }
        })
    })
} | ConvertTo-Json -Depth 10

Invoke-RestMethod -Uri "http://localhost:8081/webhook" -Method Post `
    -ContentType "application/json; charset=utf-8" `
    -Body ([System.Text.Encoding]::UTF8.GetBytes($body))

Write-Host "Enviado: $texto  -> revisa la terminal de la app"