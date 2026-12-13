# Alternativa para Gradle Test Worker en rutas con tildes.
# Solo copia las fuentes y la configuracion del proyecto. No cambia el SDK ni el JDK.
$ErrorActionPreference = 'Stop'
$temporal = [IO.Path]::GetTempPath()
$nombre = 'SensorFit-' + [guid]::NewGuid().ToString('N')
$copia = Join-Path $temporal $nombre
if ($copia -cmatch '[^\x00-\x7F]') {
    throw 'La ruta temporal contiene caracteres no ASCII. Usa una carpeta de proyecto sin tildes.'
}

New-Item -ItemType Directory -Path $copia | Out-Null
Push-Location $PSScriptRoot
try {
    Copy-Item -Path gradle, gradlew.bat, gradle.properties, *.gradle.kts -Destination $copia -Recurse
    if (Test-Path -LiteralPath local.properties) {
        Copy-Item -LiteralPath local.properties -Destination $copia
    }
    $app = Join-Path $copia 'app'
    New-Item -ItemType Directory -Path $app | Out-Null
    Copy-Item -Path app/src, app/build.gradle.kts -Destination $app -Recurse
    & (Join-Path $copia 'gradlew.bat') -p $copia :app:testDebugUnitTest
    $resultado = $LASTEXITCODE
    foreach ($carpeta in 'reports/tests', 'test-results') {
        $origen = Join-Path $app "build/$carpeta/testDebugUnitTest"
        if (Test-Path -LiteralPath $origen) {
            $destino = Join-Path $PSScriptRoot "app/build/$carpeta"
            New-Item -ItemType Directory -Path $destino -Force | Out-Null
            Copy-Item -LiteralPath $origen -Destination $destino -Recurse -Force
        }
    }
    if ($resultado -ne 0) { throw "Gradle termino con codigo $resultado" }
} finally {
    Pop-Location
    $ruta = (Resolve-Path -LiteralPath $copia).Path
    if ($ruta -eq (Join-Path $temporal $nombre)) {
        Remove-Item -LiteralPath $ruta -Recurse -Force
    }
}
