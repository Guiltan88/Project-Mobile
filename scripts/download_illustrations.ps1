$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$assetDir = Join-Path $projectRoot "app\src\main\assets\illustrations"
New-Item -ItemType Directory -Force -Path $assetDir | Out-Null

$assets = @(
    @{ Name = "green-garbage-truck.png"; Url = "https://mint.gg/free-3d-models/png/green-garbage-truck.png?v=2026-12-02" },
    @{ Name = "cardboard-file-storage-box.png"; Url = "https://mint.gg/free-3d-models/png/cardboard-file-storage-box.png?v=2026-12-02" },
    @{ Name = "wooden-compost-bin.png"; Url = "https://mint.gg/free-3d-models/png/wooden-compost-bin.png?v=2026-12-02" }
)

foreach ($asset in $assets) {
    $destination = Join-Path $assetDir $asset.Name
    Write-Host "Downloading $($asset.Name)..."
    Invoke-WebRequest -Uri $asset.Url -OutFile $destination
    if ((Get-Item $destination).Length -lt 1024) {
        throw "Downloaded file looks incomplete: $destination"
    }
}

Write-Host "Illustrations are ready in: $assetDir"
