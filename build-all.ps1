# Multi-version build driver for NameProtect.
# Iterates versions/*.properties, runs `gradlew build` per version,
# collects jars into build/libs/multi/.

param(
    [string[]]$Only,          # explicit list of versions to build (e.g. 1.21.4)
    [switch]$IncludeLegacy,   # also attempt 1.16.5-1.19.0 (require overlay ports)
    [switch]$Clean,           # gradlew clean per version
    [switch]$KeepGradleProps  # do not restore original gradle.properties at end
)

$ErrorActionPreference = 'Continue'
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$VersionsDir = Join-Path $Root 'versions'
$OutDir = Join-Path $Root 'build\libs\multi'
$LibsDir = Join-Path $Root 'build\libs'
$GradleProps = Join-Path $Root 'gradle.properties'
$GradleBackup = Join-Path $Root 'gradle.properties.bak'

# Prefer project gradlew, else local gradle dist on Desktop, else system gradle.
$Gradlew = $null
$GradleDistRoot = 'C:\Users\Irregentisation\Desktop\gradle-dist'
$DefaultGradle = $null
$DefaultCandidates = @(
    (Join-Path $Root 'gradlew.bat'),
    (Join-Path $GradleDistRoot 'gradle-8.14\bin\gradle.bat'),
    (Join-Path $GradleDistRoot 'gradle-8.11.1\bin\gradle.bat'),
    (Join-Path $GradleDistRoot 'gradle-8.10\bin\gradle.bat')
)
foreach ($c in $DefaultCandidates) {
    if (Test-Path $c) { $DefaultGradle = $c; break }
}
if (-not $DefaultGradle) {
    $sys = Get-Command gradle -ErrorAction SilentlyContinue
    if ($sys) { $DefaultGradle = $sys.Source }
}
if (-not $DefaultGradle) {
    Write-Error "No gradle launcher found (gradlew.bat, gradle-dist, or PATH gradle)."
}
Write-Host "Default gradle: $DefaultGradle"

function Select-Gradle([string]$loomVersion) {
    # Map loom version to a compatible local Gradle dist.
    # Loom 1.10-1.13  -> Gradle 8.12+ (use 8.14)
    # Loom 1.14+      -> Gradle 9.x
    if (-not $loomVersion) { return $DefaultGradle }
    $major = 0
    $minor = 0
    if ($loomVersion -match '^(\d+)\.(\d+)') {
        $major = [int]$matches[1]
        $minor = [int]$matches[2]
    }
    if ($major -ge 1 -and $minor -ge 14) {
        $g94 = Join-Path $GradleDistRoot 'gradle-9.4.0\bin\gradle.bat'
        if (Test-Path $g94) { return $g94 }
    }
    return $DefaultGradle
}

if (-not (Test-Path $OutDir)) {
    New-Item -ItemType Directory -Path $OutDir -Force | Out-Null
}

# Versions requiring source overlay ports (skipped unless -IncludeLegacy).
$LegacySet = @()

$VersionFiles = Get-ChildItem -Path $VersionsDir -Filter '*.properties' | Sort-Object Name
if ($Only) {
    $VersionFiles = $VersionFiles | Where-Object { $Only -contains [IO.Path]::GetFileNameWithoutExtension($_.Name) }
}

if (Test-Path $GradleProps) {
    Copy-Item $GradleProps $GradleBackup -Force
}

$Results = @()
$Total = $VersionFiles.Count
$Index = 0

foreach ($vf in $VersionFiles) {
    $Index++
    $ver = [IO.Path]::GetFileNameWithoutExtension($vf.Name)

    if (-not $IncludeLegacy -and ($LegacySet -contains $ver)) {
        Write-Host "[$Index/$Total] SKIP $ver (legacy, needs overlay port; pass -IncludeLegacy to attempt)" -ForegroundColor DarkYellow
        $Results += [pscustomobject]@{ Version = $ver; Status = 'skipped'; Jar = '' }
        continue
    }

    Write-Host "[$Index/$Total] BUILD $ver" -ForegroundColor Cyan

    # Compose gradle.properties: keep original mod_version/maven_group/archives_base_name lines,
    # overwrite version-specific lines from the per-version file.
    $base = @(
        'org.gradle.jvmargs=-Xmx2G',
        'org.gradle.parallel=true',
        '',
        'mod_version=1.0.0',
        'maven_group=ru.nameprotect',
        'archives_base_name=nameprotect'
    )
    $perVer = Get-Content $vf.FullName
    Set-Content -Path $GradleProps -Value ($base + '') -Encoding ASCII
    Add-Content -Path $GradleProps -Value $perVer -Encoding ASCII

    # Extract loom_version (if any) to choose the right Gradle dist.
    $loomLine = $perVer | Where-Object { $_ -match '^\s*loom_version\s*=' } | Select-Object -First 1
    $loomVer = $null
    if ($loomLine) { $loomVer = ($loomLine -split '=', 2)[1].Trim() }
    $gradleBin = Select-Gradle $loomVer

    if ($Clean) {
        & $gradleBin clean --no-daemon 2>&1 | Out-Null
    }

    if (-not (Test-Path $OutDir)) {
        New-Item -ItemType Directory -Path $OutDir -Force | Out-Null
    }

    $logFile = Join-Path $OutDir "build-$ver.log"
    Write-Host "    gradle: $gradleBin (loom=$loomVer)"

    $code = -1
    try {
        & $gradleBin build --no-daemon --console=plain 2>&1 | Out-File -FilePath $logFile -Encoding utf8
        $code = $LASTEXITCODE
    } catch {
        $_ | Out-File -FilePath $logFile -Append -Encoding utf8
        $code = 99
    }

    if ($code -eq 0) {
        $jar = Get-ChildItem -Path $LibsDir -Filter "nameprotect-mc$ver-*.jar" -ErrorAction SilentlyContinue |
               Where-Object { $_.Name -notmatch 'sources' } | Select-Object -First 1
        if ($jar) {
            $dest = Join-Path $OutDir $jar.Name
            Copy-Item $jar.FullName $dest -Force
            Write-Host "    OK -> $($jar.Name)" -ForegroundColor Green
            $Results += [pscustomobject]@{ Version = $ver; Status = 'ok'; Jar = $jar.Name }
        } else {
            Write-Host "    OK but jar not found in $LibsDir" -ForegroundColor Yellow
            $Results += [pscustomobject]@{ Version = $ver; Status = 'ok-no-jar'; Jar = '' }
        }
    } else {
        Write-Host "    FAIL (exit $code) -- see $logFile" -ForegroundColor Red
        $Results += [pscustomobject]@{ Version = $ver; Status = "fail-$code"; Jar = '' }
    }
}

if (-not $KeepGradleProps -and (Test-Path $GradleBackup)) {
    Copy-Item $GradleBackup $GradleProps -Force
    Remove-Item $GradleBackup -Force
}

Write-Host ""
Write-Host "==== Summary ====" -ForegroundColor Magenta
$Results | Format-Table -AutoSize
$okCount = ($Results | Where-Object { $_.Status -eq 'ok' }).Count
$failCount = ($Results | Where-Object { $_.Status -like 'fail*' }).Count
$skipCount = ($Results | Where-Object { $_.Status -eq 'skipped' }).Count
Write-Host "ok=$okCount fail=$failCount skipped=$skipCount  jars in $OutDir"
