<# :
@echo off
rem Double-click to playtest: docs/dev/PLAYTEST_BUTTON.md. Everything below the line with the closing mark is PowerShell.
setlocal
set "KC_SELF=%~f0"
set "KC_CHOICE=%~1"
powershell -NoProfile -ExecutionPolicy Bypass -Command "& ([scriptblock]::Create((Get-Content -LiteralPath $env:KC_SELF -Raw)))" & if "%~1"=="" (pause & exit /b) else (exit /b)
#>

# playtest.cmd            asks which version, builds the .mrpack into Downloads, and starts the game
# playtest.cmd current    the version in the checkout now, without asking
# playtest.cmd newest     gets the newest version first, without asking
# playtest.cmd check      says what it would do, and changes nothing
# This file has to stay plain ASCII: Windows PowerShell 5.1 runs it.

$ErrorActionPreference = 'Stop'

# The branch that finished work is merged into. Change it here when that moves.
$branch = 'claude/project-thread-d92x34'

function Stop-Here([string]$why) {
    Write-Host ''
    Write-Host $why -ForegroundColor Red
    exit 1
}

function Invoke-Git {
    $out = & git @args
    if ($LASTEXITCODE -ne 0) { Stop-Here "This didn't work: git $args" }
    $out
}

function Get-VersionName([string]$commit) {
    $line = Invoke-Git show "${commit}:gradle.properties" | Where-Object { $_ -match '^mod_version=' } | Select-Object -First 1
    '{0} ({1})' -f ($line -replace '^mod_version=', ''), (Invoke-Git rev-parse --short=8 $commit)
}

# A game or robot started with Gradle from this checkout or one of its worktrees, or any window of the game, a friend's pack included.
# They share james's progress. The game's own command line is no help: with Sodium it names neither the checkout nor Gradle's files.
function Test-GameOpen {
    $here = [regex]::Escape($repo)
    $gradle = Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
        Where-Object { $_.CommandLine -match $here -and $_.CommandLine -match 'gradle-wrapper\.jar"?\s.*\brun[A-Z]' }
    $window = Get-Process -Name java, javaw -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -like 'Kill Claude*' }
    [bool]($gradle -or $window)
}

function Get-Downloads {
    try {
        $path = (New-Object -ComObject Shell.Application).NameSpace('shell:Downloads').Self.Path
        if ($path) { return $path }
    } catch { }
    Join-Path $HOME 'Downloads'
}

# This file can lie anywhere, such as on the desktop. Inside a checkout it uses that one.
$repo = $env:KC_REPO
if (-not $repo) {
    $repo = Split-Path (Split-Path $env:KC_SELF)
    if (-not ($repo -and (Test-Path (Join-Path $repo 'gradlew.bat')))) { $repo = 'C:\hackerman\Kill-Claude' }
}
if (-not (Test-Path (Join-Path $repo 'gradlew.bat'))) { Stop-Here "There is no Kill Claude checkout at $repo. Set KC_REPO to where it is." }
$repo = (Resolve-Path $repo).Path
Set-Location $repo

$choice = "$env:KC_CHOICE".ToLowerInvariant()
if ($choice -notin '', 'current', 'newest', 'check') { Stop-Here "I don't know '$choice'. Use current, newest or check." }

$gameOpen = Test-GameOpen
if ($gameOpen -and $choice -ne 'check') { Stop-Here 'Kill Claude is already open. Close the game, then try again.' }

Write-Host 'Looking for the newest version...'
& git fetch --quiet origin "+refs/heads/${branch}:refs/remotes/origin/$branch"
$online = $LASTEXITCODE -eq 0
$now = Invoke-Git rev-parse HEAD
$new = $now
if ($online) { $new = Invoke-Git rev-parse "refs/remotes/origin/$branch" }
$edited = [bool](Invoke-Git status --porcelain --untracked-files=no)
$downloads = Get-Downloads
$sodium = Test-Path (Join-Path $repo 'run\mods\sodium*.jar')

$nowName = Get-VersionName $now
$newName = Get-VersionName $new
$editedNote = ''
if ($edited) { $editedNote = ', with changes that are not committed' }

Write-Host ''
Write-Host "  1  Keep playtesting $nowName$editedNote"
if (-not $online) { Write-Host '     (The newest version could not be looked up. Are you online?)' }
elseif ($new -eq $now) { Write-Host '     (This is the newest version.)' }
else { Write-Host "  2  Get the newest, $newName. It may not be fully tested yet." }
Write-Host ''
if (-not $sodium) { Write-Host 'Sodium is not in run\mods, so the pack will not have it either.' -ForegroundColor Yellow }

if ($choice -eq 'check') {
    Write-Host "Checkout:     $repo"
    Write-Host "Game open:    $gameOpen"
    Write-Host "Sodium:       $sodium"
    Write-Host "Pack goes to: $downloads"
    exit 0
}

if (-not $choice) {
    if ($new -eq $now) {
        if ((Read-Host 'Press Enter to start, or Q to quit') -match '^\s*q') { exit 0 }
        $choice = 'current'
    } else {
        do { $key = (Read-Host '1 or 2, or Q to quit').Trim().ToLowerInvariant() } until ($key -in '1', '2', 'q')
        if ($key -eq 'q') { exit 0 }
        $choice = @{ '1' = 'current'; '2' = 'newest' }[$key]
    }
}

if ($choice -eq 'newest') {
    if (-not $online) { Stop-Here 'The newest version could not be looked up, so nothing was changed.' }
    if ($new -ne $now) {
        if ($edited) { Stop-Here "$repo has changes that are not committed, so I left it alone. Commit them first, or choose 1." }
        if (-not (Invoke-Git for-each-ref --contains $now refs/heads refs/remotes)) {
            Stop-Here "$repo has commits that are on no branch, so I left it alone. Put them on a branch first, or choose 1."
        }

        # A newer version may change a save so that an older one can't read it. So the saves are copied first, and never deleted.
        $backup = Join-Path $repo ('run\save-backups\{0}-before-{1}' -f (Get-Date -Format 'yyyy-MM-dd-HHmmss'), (Invoke-Git rev-parse --short=8 $new))
        foreach ($folder in @((Join-Path $repo 'run\saves'), (Join-Path $HOME '.kill-claude\players'))) {
            if ((Test-Path $folder) -and (Get-ChildItem -LiteralPath $folder -Force)) {
                New-Item -ItemType Directory -Force $backup | Out-Null
                Copy-Item -LiteralPath $folder -Destination $backup -Recurse -Force
                Write-Host "Copied $folder to $backup"
            }
        }

        if ((& git symbolic-ref --quiet --short HEAD) -eq $branch) { Invoke-Git merge --ff-only $new | Out-Null }
        else { Invoke-Git -c advice.detachedHead=false checkout --quiet --detach $new | Out-Null }
        Write-Host "Now on $newName."
    }
}

# Gradle can't start from some Claude sessions without this (CLAUDE.md). It does no harm elsewhere.
if (-not $env:JAVA_TOOL_OPTIONS -and $repo -notmatch '\s') {
    $sockets = Join-Path $repo '.gradle\udtmp'
    New-Item -ItemType Directory -Force $sockets | Out-Null
    $env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=$sockets"
}
$gradle = Join-Path $repo 'gradlew.bat'

Write-Host ''
Write-Host 'Building the .mrpack...'
$packed = $null
& $gradle playtestPack --console=plain
if ($LASTEXITCODE -eq 0) {
    $file = Get-ChildItem (Join-Path $repo 'build\playtest\*.mrpack') | Sort-Object LastWriteTime | Select-Object -Last 1
    New-Item -ItemType Directory -Force $downloads | Out-Null
    $packed = Join-Path $downloads $file.Name
    Copy-Item -LiteralPath $file.FullName -Destination $packed -Force
    Write-Host "The pack is at $packed" -ForegroundColor Green
} else {
    Write-Host 'The .mrpack was not built; the reason is above. Starting the game anyway.' -ForegroundColor Yellow
}

Write-Host ''
Write-Host 'Starting the game. Keep this window open while you play: closing it closes the game.'
& $gradle runClient --console=plain
$played = $LASTEXITCODE

Write-Host ''
if ($packed) { Write-Host "The pack is at $packed" -ForegroundColor Green }
else { Write-Host 'There is no new .mrpack this time.' -ForegroundColor Yellow }
if ($played -ne 0) { Stop-Here 'The game did not start, or it crashed. The reason is above.' }
if (-not $packed) { exit 1 }
