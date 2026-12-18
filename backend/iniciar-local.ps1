$ErrorActionPreference = 'Stop'

$local = Join-Path $PSScriptRoot '.local'
$servicios = @(
    @{ Nombre = 'plan-service'; Puerto = 8082; Ruta = '/api/plans'; Clave = $env:TIOTEC_PLAN_DB_PASSWORD }
    @{ Nombre = 'evaluation-service'; Puerto = 8081; Ruta = '/api/cuentas/estado'; Clave = $env:TIOTEC_DB_PASSWORD }
)

function Test-Puerto($Puerto) {
    $cliente = [Net.Sockets.TcpClient]::new()
    try {
        $conexion = $cliente.ConnectAsync('127.0.0.1', $Puerto)
        return $conexion.Wait(700) -and $cliente.Connected
    } catch {
        return $false
    } finally {
        $cliente.Dispose()
    }
}

function Test-Servicio($Servicio) {
    try {
        $url = "http://127.0.0.1:$($Servicio.Puerto)$($Servicio.Ruta)"
        $respuesta = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 2
        return $respuesta.StatusCode -eq 200
    } catch {
        return $false
    }
}

$limiteMySql = [DateTime]::UtcNow.AddSeconds(20)
while (-not (Test-Puerto 3306)) {
    if ([DateTime]::UtcNow -ge $limiteMySql) {
        throw 'MySQL no responde en el puerto 3306. Comprueba que el servicio MySQL de Windows este iniciado.'
    }
    Start-Sleep -Seconds 1
}

$pendientes = @($servicios | Where-Object { -not (Test-Servicio $_) })
if ($pendientes.Count -eq 0) {
    Write-Host 'TioTec listo. Ambos servicios ya responden.'
    exit 0
}

$maven = Get-Command mvn.cmd -ErrorAction SilentlyContinue
if ($maven) {
    $mvn = $maven.Source
} else {
    $distribuciones = Join-Path $env:USERPROFILE '.m2\wrapper\dists'
    $copia = Get-ChildItem -LiteralPath $distribuciones -Filter 'mvn.cmd' -Recurse -File -ErrorAction SilentlyContinue |
        Where-Object { $_.FullName -match 'apache-maven-3\.9\.' } |
        Select-Object -First 1
    if (-not $copia) { throw 'Maven no esta disponible en este equipo.' }
    $mvn = $copia.FullName
}

$credencial = Join-Path $local 'mysql.credential'
$claveLocal = $null
if (($pendientes | Where-Object { -not $_.Clave }) -and (Test-Path -LiteralPath $credencial)) {
    $segura = Get-Content -LiteralPath $credencial | ConvertTo-SecureString
    try {
        $claveLocal = [pscredential]::new('tiotec_app', $segura).GetNetworkCredential().Password
    } finally {
        $segura.Dispose()
    }
}
New-Item -Path $local -ItemType Directory -Force | Out-Null

try {
    foreach ($servicio in $pendientes) {
        if (Test-Servicio $servicio) { continue }
        if (Test-Puerto $servicio.Puerto) {
            throw "El puerto $($servicio.Puerto) esta ocupado. Deten la version anterior de ese servicio y vuelve a ejecutar la configuracion."
        }
        $clave = $servicio.Clave
        if (-not $clave) { $clave = $claveLocal }
        if (-not $clave) {
            throw 'Configura las variables TIOTEC_DB_PASSWORD y TIOTEC_PLAN_DB_PASSWORD o guarda la credencial cifrada en backend/.local/mysql.credential.'
        }

        $directorio = Join-Path $PSScriptRoot $servicio.Nombre
        $salida = Join-Path $local "$($servicio.Nombre).log"
        $errorLog = Join-Path $local "$($servicio.Nombre).error.log"
        $anterior = $env:SPRING_DATASOURCE_PASSWORD
        Write-Host "Iniciando $($servicio.Nombre) en $($servicio.Puerto)..."
        try {
            $env:SPRING_DATASOURCE_PASSWORD = $clave
            # CMD redirige los tres flujos para que Maven no mantenga abiertos los de Gradle.
            $argumentos = '/d /s /c ""{0}" spring-boot:run <nul >"{1}" 2>"{2}""' -f $mvn, $salida, $errorLog
            $proceso = Start-Process -FilePath $env:ComSpec -ArgumentList $argumentos -WorkingDirectory $directorio -WindowStyle Hidden -PassThru
        } finally {
            $env:SPRING_DATASOURCE_PASSWORD = $anterior
            $clave = $null
        }

        $limite = [DateTime]::UtcNow.AddSeconds(90)
        while (-not (Test-Servicio $servicio)) {
            if ($proceso.HasExited -or [DateTime]::UtcNow -ge $limite) {
                throw "$($servicio.Nombre) no respondio. Revisa backend/.local/$($servicio.Nombre).log."
            }
            Start-Sleep -Seconds 1
        }
    }
} finally {
    $claveLocal = $null
}
Write-Host 'TioTec listo. Ambos servicios responden.'
