# =====================================================================
#  SIGOUAM - Deja lista una computadora nueva para correr el proyecto
#
#  Desde la carpeta del proyecto (la que tiene pom.xml):
#    powershell -ExecutionPolicy Bypass -File .\configurar-pc.ps1
#
#  Qué hace:
#   1. Crea src\main\resources\db.properties apuntando a la BD del servidor
#      (pide la contraseña; NO se guarda en git)
#   2. Revisa que la red llegue al servidor de MySQL (puerto 3306)
#   3. Busca Java y compila el proyecto con mvnw.cmd (clean package)
#  Se puede correr las veces que quieras.
#  Para no tener que escribir la contraseña cuando la pida:
#    powershell -ExecutionPolicy Bypass -File .\configurar-pc.ps1 -Contrasena 'LA_CONTRASEÑA'
# =====================================================================
param([string]$Contrasena)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

$Servidor = '82.180.161.33'
$Puerto   = 3306
$Url      = "jdbc:mysql://${Servidor}:${Puerto}/sigouam_dev?sslMode=REQUIRED&allowPublicKeyRetrieval=true&serverTimezone=America/Mexico_City&characterEncoding=UTF-8"
$Usuario  = 'sigouam_dev'
$Archivo  = Join-Path $PSScriptRoot 'src\main\resources\db.properties'

function Write-Paso($texto) { Write-Host ''; Write-Host "==> $texto" -ForegroundColor Cyan }
function Write-Bien($texto) { Write-Host "    OK: $texto" -ForegroundColor Green }
function Write-Mal($texto)  { Write-Host "    ERROR: $texto" -ForegroundColor Red }

if (-not (Test-Path -LiteralPath (Join-Path $PSScriptRoot 'pom.xml'))) {
    Write-Mal 'Corre este script dentro de la carpeta del proyecto (la que tiene pom.xml).'; exit 1
}

# ---------------------------------------------------------------------
Write-Paso '1. Archivo de conexion db.properties'
$crear = $true
if (-not $Contrasena -and (Test-Path -LiteralPath $Archivo)) {
    $resp = Read-Host '    Ya existe db.properties. ¿Reemplazarlo? (s/n)'
    $crear = ($resp -eq 's' -or $resp -eq 'S')
}
# Si alguien lo guardó como db.properties.txt (Windows oculta la extensión), se quita
$txt = "$Archivo.txt"
if (Test-Path -LiteralPath $txt) { Remove-Item -LiteralPath $txt -Force; Write-Bien 'se borró db.properties.txt (nombre incorrecto)' }
if ($crear) {
    $contrasena = $Contrasena
    if (-not $contrasena) { $contrasena = Read-Host '    Contraseña de la BD (pídesela a Marco)' }
    if ([string]::IsNullOrWhiteSpace($contrasena)) { Write-Mal 'no escribiste la contraseña'; exit 1 }
    $contenido = @(
        '# SIGOUAM - Base de desarrollo en el VPS (NO se sube a git)'
        "db.url=$Url"
        "db.user=$Usuario"
        "db.password=$($contrasena.Trim())"
    )
    # Sin BOM: Java lo lee en UTF-8 y un BOM ensuciaría la primera llave
    [IO.File]::WriteAllLines($Archivo, $contenido, (New-Object Text.UTF8Encoding($false)))
    Write-Bien "creado $Archivo"
} else {
    Write-Bien 'se conserva el db.properties actual'
}

# ---------------------------------------------------------------------
Write-Paso "2. Conexion de red con el servidor ($Servidor puerto $Puerto)"
$cliente = New-Object Net.Sockets.TcpClient
try {
    $intento = $cliente.BeginConnect($Servidor, $Puerto, $null, $null)
    $llego = $intento.AsyncWaitHandle.WaitOne(8000) -and $cliente.Connected
} catch { $llego = $false } finally { $cliente.Close() }
if ($llego) {
    Write-Bien 'la red sí llega al MySQL del servidor'
} else {
    Write-Mal "esta red bloquea el puerto $Puerto (común en redes de escuela/oficina)."
    Write-Host '    Prueba conectando la PC a los datos del celular. El resto se configura igual.' -ForegroundColor Yellow
}

# ---------------------------------------------------------------------
Write-Paso '3. Java y compilacion'
if (-not $env:JAVA_HOME -or -not (Test-Path -LiteralPath "$env:JAVA_HOME\bin\java.exe")) {
    # Busca un JDK en las carpetas donde lo instalan Oracle e IntelliJ
    $candidatos = @()
    foreach ($dir in @("$env:ProgramFiles\Java", "$env:USERPROFILE\.jdks", "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Amazon Corretto")) {
        if (Test-Path -LiteralPath $dir) {
            $candidatos += Get-ChildItem -LiteralPath $dir -Directory | Where-Object { Test-Path -LiteralPath "$($_.FullName)\bin\javac.exe" }
        }
    }
    $jdk = $candidatos | Sort-Object Name -Descending | Select-Object -First 1
    if (-not $jdk) {
        Write-Mal 'no encontré Java (JDK). En IntelliJ: File > Project Structure > SDK > Download JDK (versión 21) y vuelve a correr el script.'
        exit 1
    }
    $env:JAVA_HOME = $jdk.FullName
}
Write-Bien "Java: $env:JAVA_HOME"

& cmd /c '.\mvnw.cmd -q clean package -DskipTests'
if ($LASTEXITCODE -ne 0) { Write-Mal 'la compilación falló (revisa el mensaje de arriba)'; exit 1 }
Write-Bien 'proyecto compilado'

Write-Host ''
Write-Host 'LISTO. En IntelliJ: Build > Rebuild Project y ejecuta Tomcat.' -ForegroundColor Green
Write-Host 'Contraseñas del login: doctor = Doctor2026!   farmacia = Farmacia2026!   recepcionista = Recepcion2026!'
