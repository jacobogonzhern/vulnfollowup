<#
.SYNOPSIS
  Mide GET /api/vulnerabilities: tamano de la respuesta (KB), tiempo (ms, media de 5 peticiones) y consultas SQL.
  Es el MISMO script para el "antes" (A11) y el "despues" (A17): solo cambian los parametros.

.DESCRIPTION
  Herramienta: curl.exe (viene con Windows 10/11). Cada peticion ejecuta exactamente:

      curl.exe -s -o NUL -w "%{http_code} %{size_download} %{time_total}" [--compressed] -H "Authorization: Bearer <token>" "<BaseUrl>/api/vulnerabilities?page=<n>&size=<Size>"

  - size_download = bytes que viajan por la red (si hay gzip, ya comprimidos).
  - time_total    = segundos de la peticion completa.
  - --compressed  = envia Accept-Encoding: gzip. SIN esta opcion el servidor no comprime nunca.
  Se hace UNA peticion de calentamiento que no cuenta (la primera carga clases y abre conexiones) y despues -Runs peticiones medidas.

  Consultas SQL: arranca el backend con el log de Hibernate activado y redirigido a un fichero, y pasa ese fichero con -LogFile.
  El script cuenta las lineas "org.hibernate.SQL" que salen durante UNA peticion.

      ./mvnw spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081 --logging.level.org.hibernate.SQL=DEBUG --logging.file.name=medicion.log"
      (desde backend/; Spring escribe el log en backend/medicion.log. Se usa un puerto distinto del habitual para no tocar
       tu servidor normal. OJO: la variable de entorno LOGGING_LEVEL_ORG_HIBERNATE_SQL NO sirve, porque Spring pasa el
       nombre a minusculas y el logger se llama org.hibernate.SQL, con mayusculas.)

  ANTES (A11):   .\medir.ps1 -BaseUrl http://localhost:8081 -Size 100 -Pages 5 -LogFile ..\..\backend\medicion.log
  DESPUES (A17): .\medir.ps1 -BaseUrl http://localhost:8081 -Size 25 -Gzip -LogFile ..\..\backend\medicion.log
  (El fichero es solo ASCII a proposito.)
#>
param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$User = "analyst1",
    [string]$Password = $env:VULN_PASSWORD,
    [int]$Size = 100,
    [int]$Pages = 1,                          # cuantas paginas seguidas forman UNA medicion (5 paginas de 100 = 500 registros)
    [int]$Runs = 5,
    [switch]$Gzip,
    [string]$LogFile
)

$ErrorActionPreference = "Stop"
$utf8 = New-Object System.Text.UTF8Encoding($false)
if (-not $Password) { throw "Falta la contrasena: usa -Password o la variable de entorno VULN_PASSWORD" }

$work = Join-Path $env:TEMP "vulnfollowup-medicion"
New-Item -ItemType Directory -Force -Path $work | Out-Null

# Login (no se mide)
$loginBody = Join-Path $work "login-medir.json"
[IO.File]::WriteAllText($loginBody, (@{ username = $User; password = $Password } | ConvertTo-Json -Compress), $utf8)
$loginOut = Join-Path $work "login-medir-respuesta.json"
curl.exe -s -o $loginOut -X POST "$BaseUrl/api/auth/login" -H "Content-Type: application/json" --data-binary "@$loginBody"
$token = ([IO.File]::ReadAllText($loginOut, $utf8) | ConvertFrom-Json).token
if (-not $token) { throw "Login fallido" }

$url = "$BaseUrl/api/vulnerabilities?page=<0..$($Pages - 1)>&size=$Size"

# Una medicion = las paginas 0..Pages-1, sumadas (con Pages=1 es una sola peticion)
function Invoke-Measure {
    $bytes = 0.0; $ms = 0.0
    for ($p = 0; $p -lt $Pages; $p++) {
        $curlArgs = @("-s", "-o", "NUL", "-w", "%{http_code} %{size_download} %{time_total}", "-H", "Authorization: Bearer $token")
        if ($Gzip) { $curlArgs += "--compressed" }
        $curlArgs += "$BaseUrl/api/vulnerabilities?page=$p&size=$Size"
        $out = (& curl.exe @curlArgs).Trim().Split(" ")
        if ($out[0] -ne "200") { throw "La peticion devolvio HTTP $($out[0]) (pagina $p, size $Size)" }
        $bytes += [double]::Parse($out[1], [Globalization.CultureInfo]::InvariantCulture)
        $ms += [double]::Parse($out[2], [Globalization.CultureInfo]::InvariantCulture) * 1000
    }
    [pscustomobject]@{ Bytes = $bytes; Ms = $ms }
}

function Get-SqlCount {
    if (-not $LogFile) { return $null }
    # Lineas del log que son sentencias SQL de Hibernate
    return @(Select-String -Path $LogFile -Pattern "org\.hibernate\.SQL" -Encoding UTF8).Count
}

$null = Invoke-Measure   # calentamiento: no cuenta

$sqlBefore = Get-SqlCount
$results = @(1..$Runs | ForEach-Object { Invoke-Measure })
$sqlAfter = Get-SqlCount

$avgBytes = ($results | Measure-Object Bytes -Average).Average
$avgMs = ($results | Measure-Object Ms -Average).Average
$sqlPerRequest = if ($null -ne $sqlBefore) { ($sqlAfter - $sqlBefore) / $Runs } else { "n/d (usa -LogFile)" }

$ci = [Globalization.CultureInfo]::InvariantCulture
Write-Host ""
Write-Host "Fecha:      $(Get-Date -Format 'yyyy-MM-dd HH:mm')"
Write-Host "Peticion:   GET $url   (gzip: $([bool]$Gzip))"
Write-Host "Tamano:     $($results | ForEach-Object { [math]::Round($_.Bytes / 1KB, 1).ToString($ci) }) KB   -> media $([math]::Round($avgBytes / 1KB, 1).ToString($ci)) KB"
Write-Host "Tiempo:     $($results | ForEach-Object { [math]::Round($_.Ms).ToString($ci) }) ms   -> media $([math]::Round($avgMs, 1).ToString($ci)) ms"
Write-Host "Consultas SQL por medicion ($Pages peticion/es): $sqlPerRequest"
