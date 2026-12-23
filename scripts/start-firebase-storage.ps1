param([string] $JavaHome = $env:JAVA_HOME)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
$config = Join-Path $repo 'firebase.local.json'
$data = Join-Path $repo '.firebase-local-data'
$cache = Join-Path $HOME 'AppData/Local/Temp'
if (!(Test-Path -LiteralPath $cache)) { $cache = $env:TEMP }
$tools = Join-Path $cache 'goalguard-firebase-cli'
$cli = Join-Path $tools 'node_modules/.bin/firebase.cmd'

if (!$PSBoundParameters.ContainsKey('JavaHome')) {
    $candidates = @($env:JAVA_HOME) + @(Get-ChildItem (Join-Path $HOME '.jdks') -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending | Select-Object -ExpandProperty FullName)
    foreach ($jdk in $candidates) {
        if (!$jdk) { continue }
        $release = Join-Path $jdk 'release'
        if ((Test-Path -LiteralPath $release) -and
            ((Get-Content -LiteralPath $release -Raw) -match '(?m)^JAVA_VERSION="(\d+)') -and
            ([int]$Matches[1] -ge 21)) {
            $JavaHome = $jdk
            break
        }
    }
}
if ($JavaHome) {
    $env:JAVA_HOME = $JavaHome
    $env:Path = (Join-Path $JavaHome 'bin') + ';' + $env:Path
}

$env:npm_config_cache = Join-Path $cache 'goalguard-firebase-npm-cache'
$env:FIREBASE_EMULATORS_PATH = Join-Path $cache 'goalguard-firebase-emulators'
$env:XDG_CONFIG_HOME = Join-Path $cache 'goalguard-firebase-config'

if (!(Test-Path -LiteralPath $cli)) {
    npm.cmd install --prefix $tools --no-save --no-package-lock --no-audit --no-fund firebase-tools@15.40.0
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

$arguments = @('emulators:start', '--only', 'storage', '--project', 'demo-goalguard',
    '--config', $config, '--export-on-exit', $data)
if (Test-Path -LiteralPath (Join-Path $data 'firebase-export-metadata.json')) {
    $arguments += @('--import', $data)
}

Push-Location -LiteralPath $repo
try {
    & $cli @arguments
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
