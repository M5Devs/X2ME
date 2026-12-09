# Build a portable X2ME distribution for Windows.
param(
    [string]$BuildDir = "build",
    [string]$OutDir = "dist"
)

$ErrorActionPreference = "Stop"
$Root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
if (-not [System.IO.Path]::IsPathRooted($BuildDir)) { $BuildDir = Join-Path $Root $BuildDir }
if (-not [System.IO.Path]::IsPathRooted($OutDir)) { $OutDir = Join-Path $Root $OutDir }

$VersionLine = Select-String -Path (Join-Path $Root "CMakeLists.txt") -Pattern 'project\(X2ME VERSION ([0-9.]+)' | Select-Object -First 1
$Version = if ($VersionLine) { $VersionLine.Matches[0].Groups[1].Value } else { "0.1.0" }
$Arch = $env:PROCESSOR_ARCHITECTURE.ToLower()
$Name = "X2ME-$Version-windows-$Arch"
$Stage = Join-Path $OutDir $Name

New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

# The Java archives are built by a bash script; invoke it explicitly so the
# CMake custom target does not need a POSIX shell on Windows.
& bash (Join-Path $Root "tools/build_jars.sh") (Join-Path $BuildDir "jars")
if ($LASTEXITCODE -ne 0) { throw "Java archive build failed" }

cmake -S $Root -B $BuildDir -DCMAKE_BUILD_TYPE=Release -DX2ME_BUILD_JARS=OFF -DX2ME_FETCH_SDL2=ON
if ($LASTEXITCODE -ne 0) { throw "cmake configure failed" }
cmake --build $BuildDir --config Release --parallel
if ($LASTEXITCODE -ne 0) { throw "cmake build failed" }

if (Test-Path $Stage) { Remove-Item -Recurse -Force $Stage }
cmake --install $BuildDir --prefix $Stage --config Release
if ($LASTEXITCODE -ne 0) { throw "cmake install failed" }

# Some SDL2 packages link dynamically; keep the DLL next to x2me.exe.
$SdlDll = Get-ChildItem -Path $BuildDir -Filter "SDL2.dll" -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
if ($SdlDll) { Copy-Item $SdlDll.FullName (Join-Path $Stage "bin") -Force }

$DocDir = Join-Path $Stage "share/doc/x2me"
New-Item -ItemType Directory -Force -Path $DocDir | Out-Null
Copy-Item (Join-Path $Root "README.md") $DocDir -Force
Copy-Item (Join-Path $Root "LICENSE") $DocDir -Force
Copy-Item (Join-Path $Root "NOTICE") $DocDir -Force

$Zip = Join-Path $OutDir "$Name.zip"
if (Test-Path $Zip) { Remove-Item -Force $Zip }
Compress-Archive -Path (Join-Path $Stage "*") -DestinationPath $Zip
Write-Host "directory: $Stage"
Write-Host "archive:   $Zip"
