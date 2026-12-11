# Genera el certificado autofirmado de desarrollo (HTTPS) en backend/ssl/vulnfollowup.p12.
# Uso (desde la carpeta backend):   .\ssl\generar-certificado.ps1
# La contraseña del almacén se lee de SSL_KEYSTORE_PASSWORD en el .env de la raíz del repositorio.
# El .p12 NO se sube a Git (está en .gitignore): cada miembro genera el suyo.
$ErrorActionPreference = 'Stop'
$envFile = Join-Path $PSScriptRoot '..\..\.env'
$line = Get-Content $envFile | Where-Object { $_ -match '^SSL_KEYSTORE_PASSWORD=' } | Select-Object -First 1
if (-not $line) { throw 'Falta SSL_KEYSTORE_PASSWORD en el .env (mínimo 6 caracteres).' }
$password = $line.Substring($line.IndexOf('=') + 1).Trim()
$store = Join-Path $PSScriptRoot 'vulnfollowup.p12'
if (Test-Path $store) { Remove-Item $store }
keytool -genkeypair -alias vulnfollowup -keyalg RSA -keysize 2048 -storetype PKCS12 `
  -keystore $store -storepass $password -keypass $password -validity 365 `
  -dname 'CN=localhost, OU=VulnFollowUp, O=DAM, C=ES' `
  -ext 'SAN=dns:localhost,ip:127.0.0.1,ip:10.0.2.2'
$cer = Join-Path $PSScriptRoot 'vulnfollowup.cer'
keytool -exportcert -alias vulnfollowup -keystore $store -storepass $password -rfc -file $cer
Write-Host "Certificado creado en $store (y exportado en $cer, válido 365 días)"
