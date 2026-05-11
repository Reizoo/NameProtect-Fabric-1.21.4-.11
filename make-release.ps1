# Create GitHub release v1.0.0 and upload every jar from build/libs/multi/.
#
# Auth: the script prompts for a Personal Access Token (or reuses
# $env:GH_TOKEN / $env:GITHUB_TOKEN if set). Token must have `repo` scope.
#
#   gh PAT page: https://github.com/settings/tokens
#
# Usage:
#   .\make-release.ps1
#   .\make-release.ps1 -Tag v1.0.0 -Repo Reizoo/NameProtect-Fabric-1.21.4-.11

param(
    [string]$Tag = 'v1.0.0',
    [string]$Repo = 'Reizoo/NameProtect-Fabric-1.21.4-.11',
    [string]$Name = 'NameProtect 1.0.0 — 30 Minecraft versions',
    [string]$JarDir = 'build\libs\multi',
    [switch]$Draft,
    [switch]$Prerelease
)

$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$JarPath = Join-Path $Root $JarDir
if (-not (Test-Path $JarPath)) {
    Write-Error "JarDir not found: $JarPath"
}

$Token = $env:GH_TOKEN
if (-not $Token) { $Token = $env:GITHUB_TOKEN }
if (-not $Token) {
    $sec = Read-Host -AsSecureString "GitHub PAT (repo scope)"
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
    try { $Token = [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
}
if (-not $Token) { Write-Error "No token provided." }

$headers = @{
    Authorization = "Bearer $Token"
    Accept = 'application/vnd.github+json'
    'X-GitHub-Api-Version' = '2022-11-28'
    'User-Agent' = 'nameprotect-release-script'
}

$body = @"
NameProtect v1.0.0 — full Minecraft 1.16.5 -> 1.21.11 coverage.

Pick the jar matching your Minecraft version. Drop it into ``mods/`` next
to Fabric API.

## Jars

| MC | Java |
|----|------|
| 1.16.5 | 8 |
| 1.17, 1.17.1 | 16 |
| 1.18, 1.18.1, 1.18.2 | 17 |
| 1.19 -> 1.20.4 | 17 |
| 1.20.5 -> 1.21.11 | 21 |

## Build matrix

See ``README.md`` for the per-era overlay layout and ``build-all.ps1``
multi-version driver.
"@

# 1. Create release (or reuse existing one).
$payload = @{
    tag_name = $Tag
    name = $Name
    body = $body
    draft = [bool]$Draft
    prerelease = [bool]$Prerelease
    generate_release_notes = $false
} | ConvertTo-Json -Depth 5

$createUrl = "https://api.github.com/repos/$Repo/releases"
try {
    $rel = Invoke-RestMethod -Uri $createUrl -Method Post -Headers $headers -Body $payload -ContentType 'application/json'
} catch {
    $resp = $_.Exception.Response
    if ($resp -and $resp.StatusCode -eq 'UnprocessableEntity') {
        Write-Host "Release for tag $Tag already exists — reusing it." -ForegroundColor Yellow
        $rel = Invoke-RestMethod -Uri "https://api.github.com/repos/$Repo/releases/tags/$Tag" -Headers $headers
    } else {
        throw
    }
}

$uploadUrlTmpl = $rel.upload_url -replace '\{\?.*\}',''
Write-Host "Release ID $($rel.id): $($rel.html_url)" -ForegroundColor Green

# 2. Map existing asset names so we can replace duplicates.
$existing = @{}
foreach ($a in $rel.assets) { $existing[$a.name] = $a.id }

# 3. Upload every jar.
$jars = Get-ChildItem -Path $JarPath -Filter '*.jar' -File | Where-Object { $_.Name -notmatch 'sources' }
if (-not $jars) { Write-Error "No jars to upload in $JarPath" }

foreach ($jar in $jars) {
    if ($existing.ContainsKey($jar.Name)) {
        Write-Host "Removing stale asset $($jar.Name)..." -ForegroundColor DarkYellow
        Invoke-RestMethod -Uri "https://api.github.com/repos/$Repo/releases/assets/$($existing[$jar.Name])" -Headers $headers -Method Delete | Out-Null
    }
    $name = [Uri]::EscapeDataString($jar.Name)
    $url = "${uploadUrlTmpl}?name=$name"
    Write-Host "Uploading $($jar.Name) ($($jar.Length) bytes)..." -ForegroundColor Cyan
    Invoke-RestMethod -Uri $url -Method Post -Headers $headers -ContentType 'application/java-archive' -InFile $jar.FullName | Out-Null
}

Write-Host ""
Write-Host "Done. Release URL: $($rel.html_url)" -ForegroundColor Magenta
