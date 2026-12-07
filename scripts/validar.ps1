param(
    [string]$EventosUrl = 'http://127.0.0.1:8080',
    [string]$KongUrl = 'http://127.0.0.1:8000'
)

$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

function Invocar-Demo {
    param(
        [string]$Uri,
        [int]$Esperado,
        [string]$Metodo = 'GET',
        [hashtable]$Headers = @{},
        [string]$Json
    )

    $opciones = @{
        Uri = $Uri
        Method = $Metodo
        Headers = $Headers
        TimeoutSec = 15
        UseBasicParsing = $true
    }
    if ($PSBoundParameters.ContainsKey('Json')) {
        $opciones.Body = $Json
        $opciones.ContentType = 'application/json; charset=utf-8'
    }

    try {
        $respuesta = Invoke-WebRequest @opciones
        $status = [int]$respuesta.StatusCode
    } catch {
        if ($null -eq $_.Exception.Response) { throw }
        $status = [int]$_.Exception.Response.StatusCode
        if ($status -ne $Esperado) { throw }
        Write-Host "$Metodo $Uri -> HTTP $status"
        return
    }

    if ($status -ne $Esperado) {
        throw "Se esperaba HTTP $Esperado y se obtuvo HTTP $status en $Uri"
    }
    Write-Host "$Metodo $Uri -> HTTP $status"
    return ($respuesta.Content | ConvertFrom-Json)
}

$health = Invocar-Demo -Uri "$EventosUrl/actuator/health" -Esperado 200
if ($health.status -ne 'UP') { throw 'Eventos todavia no esta listo.' }

$recinto = Invocar-Demo -Uri "$KongUrl/venues/R01" -Esperado 200
if ($recinto.id -ne 'R01' -or $recinto.capacidadMaxima -ne 100) {
    throw 'Kong no devolvio la respuesta esperada para R01.'
}

$datos = @{
    title = "Darkwave Demo $(Get-Date -Format 'yyyyMMdd-HHmmss')"
    startsAt = (Get-Date).AddDays(30).ToString('yyyy-MM-ddTHH:mm:sszzz')
    venueId = 'R01'
    requestedCapacity = 80
}

$null = Invocar-Demo -Uri "$EventosUrl/api/v1/events" -Esperado 401 -Metodo POST -Json ($datos | ConvertTo-Json -Compress)

$token = docker compose exec -T eventos java -cp /app/demo DemoToken
if ($LASTEXITCODE -ne 0 -or -not $token) {
    throw 'No se pudo generar el JWT de demostracion.'
}
$headers = @{ Authorization = "Bearer $($token.Trim())" }

$creado = Invocar-Demo -Uri "$EventosUrl/api/v1/events" -Esperado 201 -Metodo POST -Headers $headers -Json ($datos | ConvertTo-Json -Compress)
if (-not $creado.id -or $creado.venueCapacity -ne $recinto.capacidadMaxima) {
    throw 'La creacion no devolvio el evento y el aforo esperado.'
}

$persistido = Invocar-Demo -Uri "$EventosUrl/api/v1/events/$($creado.id)" -Esperado 200 -Headers $headers
if ($persistido.id -ne $creado.id -or $persistido.requestedCapacity -ne 80) {
    throw 'El evento consultado no coincide con el evento registrado.'
}

$datos.requestedCapacity = 120
$null = Invocar-Demo -Uri "$EventosUrl/api/v1/events" -Esperado 422 -Metodo POST -Headers $headers -Json ($datos | ConvertTo-Json -Compress)

$datos.venueId = 'R99'
$null = Invocar-Demo -Uri "$EventosUrl/api/v1/events" -Esperado 404 -Metodo POST -Headers $headers -Json ($datos | ConvertTo-Json -Compress)

Write-Host "Validacion completada. Evento guardado con ID $($creado.id)."
