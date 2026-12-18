#!/usr/bin/env pwsh
<#
.SYNOPSIS
Builds the Shimeji-ee distributable with Maven.

.DESCRIPTION
Run from any directory with: .\compile.ps1
Requires JDK 25+ and Maven on PATH. Tests are skipped.
#>

$ErrorActionPreference = 'Stop'

$preferredJdk = 'C:\tools\jdk-25.0.5.1+2'
if (Test-Path (Join-Path $preferredJdk 'bin\java.exe')) {
    $env:JAVA_HOME = $preferredJdk
    $env:Path = "$(Join-Path $preferredJdk 'bin');$env:Path"
}

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    throw 'Java is not on PATH. Install JDK 25 or newer, then run .\compile.ps1 again.'
}

$javaVersion = (& java --version | Out-String)
if ($javaVersion -notmatch '(?:openjdk|java) (?<major>\d+)') {
    throw "Could not determine Java version: $javaVersion"
}
if ([int]$Matches.major -lt 25) {
    throw "JDK 25 or newer is required; found Java $($Matches.major)."
}

if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    throw 'Maven is not on PATH. Install Maven, then run .\compile.ps1 again.'
}

Push-Location $PSScriptRoot
try {
    & mvn --batch-mode -DskipTests clean package
    if ($LASTEXITCODE -ne 0) {
        throw "Maven build failed with exit code $LASTEXITCODE."
    }

    Write-Host 'Build complete. Artifacts are in target/.'
    Get-ChildItem (Join-Path $PSScriptRoot 'target') -File |
        Where-Object { $_.Extension -in '.jar', '.exe', '.zip' } |
        Select-Object -ExpandProperty FullName
}
finally {
    Pop-Location
}
