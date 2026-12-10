<#
.SYNOPSIS
  Crea ~500 vulnerabilidades sinteticas (identificadores SYN-0001...) para medir la sostenibilidad (A11/A17).

.DESCRIPTION
  1. Hace login como ADMIN.
  2. Lee los activos activos que ya existen (hay que tener datos: arranca el backend con APP_SEED=true una vez).
  3. Genera un fichero JSON con -Count registros validos (mismo formato que la importacion de la A10).
  4. Lo importa con POST /api/imports.
  Los datos son SOLO para medir: borralos despues con  .\generar-datos.ps1 -Limpiar

  Ejemplo:
    $env:VULN_ADMIN_PASSWORD = "<contrasena de admin1, ver README>"
    .\generar-datos.ps1 -BaseUrl http://localhost:8081
  (El fichero es solo ASCII a proposito: PowerShell 5.1 lee mal los acentos de un .ps1 sin BOM.)
#>
param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$User = "admin1",
    [string]$Password = $env:VULN_ADMIN_PASSWORD,
    [int]$Count = 500,
    [switch]$Limpiar,                         # borra las SYN-* de la base de datos (usa docker exec)
    [string]$DbContainer = "vulnfollowup-db"
)

$ErrorActionPreference = "Stop"
$utf8 = New-Object System.Text.UTF8Encoding($false)

if ($Limpiar) {
    # Las tablas hijas (referencias, activos, valoraciones, comentarios) se borran solas por ON DELETE CASCADE.
    docker exec $DbContainer psql -U vulnfollowup -d vulnfollowup -c "DELETE FROM vulnerability WHERE identifier LIKE 'SYN-%';"
    docker exec $DbContainer psql -U vulnfollowup -d vulnfollowup -c "SELECT count(*) AS vulnerabilidades_restantes FROM vulnerability;"
    return
}

if (-not $Password) { throw "Falta la contrasena: usa -Password o la variable de entorno VULN_ADMIN_PASSWORD" }

$work = Join-Path $env:TEMP "vulnfollowup-medicion"
New-Item -ItemType Directory -Force -Path $work | Out-Null

# 1. Login (curl.exe a fichero: asi la codificacion UTF-8 no se estropea)
$loginBody = Join-Path $work "login.json"
[IO.File]::WriteAllText($loginBody, (@{ username = $User; password = $Password } | ConvertTo-Json -Compress), $utf8)
$loginOut = Join-Path $work "login-respuesta.json"
curl.exe -s -o $loginOut -X POST "$BaseUrl/api/auth/login" -H "Content-Type: application/json" --data-binary "@$loginBody"
$token = ([IO.File]::ReadAllText($loginOut, $utf8) | ConvertFrom-Json).token
if (-not $token) { throw "Login fallido: $([IO.File]::ReadAllText($loginOut, $utf8))" }

# 2. Activos activos
$assetsOut = Join-Path $work "activos.json"
curl.exe -s -o $assetsOut "$BaseUrl/api/assets?status=ACTIVE&size=100" -H "Authorization: Bearer $token"
$assets = @(([IO.File]::ReadAllText($assetsOut, $utf8) | ConvertFrom-Json).content | ForEach-Object { $_.name })
if ($assets.Count -eq 0) { throw "No hay activos activos. Arranca el backend con APP_SEED=true para cargar los de prueba." }
Write-Host "Activos disponibles: $($assets.Count)"

# 3. Generar los registros. Vector, puntuacion y severidad coherentes entre si (el validador lo exige).
$cvss = @(
    @("CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H", 9.8, "CRITICA"),
    @("CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:H/I:H/A:H", 8.8, "ALTA"),
    @("CVSS:3.1/AV:N/AC:L/PR:N/UI:R/S:C/C:L/I:L/A:N", 6.1, "MEDIA"),
    @("CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:L/I:N/A:N", 4.3, "MEDIA"),
    @("CVSS:3.1/AV:L/AC:L/PR:L/UI:N/S:U/C:L/I:N/A:N", 3.3, "BAJA")
)
$states = @("ABIERTA", "PENDIENTE_REMEDIACION", "RESUELTA", "CERRADA")
$records = New-Object System.Collections.ArrayList
for ($i = 1; $i -le $Count; $i++) {
    $id = "SYN-{0:D4}" -f $i
    $c = $cvss[$i % $cvss.Count]
    $names = @($assets[$i % $assets.Count])
    if ($i % 3 -eq 0 -and $assets.Count -gt 1) { $names += $assets[($i + 1) % $assets.Count] }
    $day = 1 + ($i % 28)
    [void]$records.Add([ordered]@{
        identifier    = $id
        title         = "Vulnerabilidad sintetica $id en componente de prueba"
        description   = "Registro generado solo para medir el consumo de la API. Descripcion de longitud parecida a una real: el componente expone una funcionalidad que permite a un atacante remoto manipular datos o provocar una denegacion de servicio si no se aplica el parche del fabricante. Registro numero $i."
        publishedDate = "2026-10-{0:D2}" -f $day
        assetNames    = [string[]]$names
        cvssVersion   = "3.1"
        vector        = $c[0]
        baseScore     = $c[1]
        severity      = $c[2]
        status        = $states[$i % $states.Count]
        references    = [string[]]@("https://example.com/avisos/$id", "https://nvd.nist.gov/vuln/detail/$id")
    })
}
$file = Join-Path $work "sinteticas-$Count.json"
[IO.File]::WriteAllText($file, (ConvertTo-Json -InputObject $records -Depth 5), $utf8)
Write-Host "Fichero generado: $file ($([math]::Round((Get-Item $file).Length / 1KB)) KB)"

# 4. Importar
$importOut = Join-Path $work "importacion-respuesta.json"
curl.exe -s -o $importOut -X POST "$BaseUrl/api/imports" -H "Authorization: Bearer $token" -F "file=@$file;type=application/json"
$job = [IO.File]::ReadAllText($importOut, $utf8) | ConvertFrom-Json
Write-Host "Importacion #$($job.id): $($job.status), $($job.importedRecords) de $($job.totalRecords) registros"
if ($job.status -ne "COMPLETADA") { $job.errors | Select-Object -First 10; throw "La importacion no se completo" }
