$ErrorActionPreference = "Stop"

function Assert-CommandExists {
    param(
        [Parameter(Mandatory = $true)]
        [string]$CommandName
    )

    if (-not (Get-Command $CommandName -ErrorAction SilentlyContinue)) {
        throw "Command not found: $CommandName"
    }
}

if (-not $env:JAVA_HOME) {
    throw "JAVA_HOME is not set. Please install JDK 17 and set JAVA_HOME first."
}

$javaExe = Join-Path $env:JAVA_HOME "bin\java.exe"
if (-not (Test-Path $javaExe)) {
    throw "JAVA_HOME is invalid: $javaExe not found."
}

Assert-CommandExists -CommandName "powershell"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $scriptDir

Write-Host "Starting InspectFlow backend locally..."
Write-Host "JAVA_HOME=$env:JAVA_HOME"

if (-not $env:DB_URL) {
    Write-Host "DB_URL not set. Using application.yml default localhost MySQL config."
}

if (-not $env:REDIS_HOST) {
    Write-Host "REDIS_HOST not set. Using application.yml default localhost Redis config."
}

& ".\mvnw.cmd" spring-boot:run

