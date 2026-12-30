param([Parameter(Mandatory = $true)][string]$OutputDirectory)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path $PSScriptRoot
$releaseOutput = [IO.Path]::GetFullPath($OutputDirectory)
$properties = Get-Content "$PSScriptRoot/gradle.properties" -Raw
$version = [regex]::Match($properties, '(?m)^version\s*=\s*(\S+)').Groups[1].Value
if (!$version) { throw 'Missing TV version' }
$catalogPath = Join-Path $PSScriptRoot 'patches-list.json'
$catalog = Get-Content $catalogPath -Raw | ConvertFrom-Json
if ($catalog.version -ne $version -or $catalog.patches.Count -ne 16) {
    throw 'Build generatePatchesList for the current sixteen-patch TV bundle first'
}
if (@($catalog.patches | Where-Object default).Count -ne 10) { throw 'The original ten-patch default selection must remain unchanged' }
foreach ($patch in $catalog.patches) {
    if ($patch.compatiblePackages.Count -ne 1 -or
        $patch.compatiblePackages[0].packageName -ne 'com.rumble.battles' -or
        $patch.compatiblePackages[0].targets.Count -ne 1 -or
        $patch.compatiblePackages[0].targets[0].version -ne '2.12.1' -or
        !$patch.compatiblePackages[0].targets[0].versionCodes -or
        @($patch.compatiblePackages[0].targets[0].versionCodes.PSObject.Properties.Value | Where-Object { $_ -ne 10202 }).Count -ne 0) {
        throw "Unexpected target in $($patch.name)"
    }
}
foreach ($optionalName in @('Fill screen', 'Hide related-video row', 'TV patch settings', 'Hide boosted videos in other feeds', 'Sleep timer', 'Hide streams')) {
    $optional = @($catalog.patches | Where-Object name -eq $optionalName)
    if ($optional.Count -ne 1 -or $optional[0].default) {
        throw "$optionalName must be optional and unselected by default"
    }
}
$bundleName = "patches-$version.mpp"
$bundlePath = Join-Path $PSScriptRoot "patches/build/libs/$bundleName"
if (!(Test-Path -LiteralPath $bundlePath)) { throw 'Build the current MPP first' }
$notes = Get-Content "$PSScriptRoot/RELEASE_NOTES.md" -Raw
$manifest = [ordered]@{
    created_at = [DateTime]::UtcNow.ToString('yyyy-MM-ddTHH:mm:ss')
    description = $notes
    download_url = "https://github.com/thyaguster/rumble-tv-patches/releases/download/v$version/$bundleName"
    signature_download_url = ''
    version = $version
}
$manifest | ConvertTo-Json -Depth 10 | Set-Content "$repoRoot/patches-bundle.json" -Encoding utf8
Copy-Item -LiteralPath $catalogPath -Destination "$repoRoot/patches-list.json"
New-Item -ItemType Directory -Path $releaseOutput -Force | Out-Null
Copy-Item -LiteralPath $bundlePath -Destination (Join-Path $releaseOutput $bundleName)
Copy-Item -LiteralPath "$PSScriptRoot/RELEASE_NOTES.md" -Destination (Join-Path $releaseOutput 'RELEASE_NOTES.md')
$checksum = (Get-FileHash -LiteralPath $bundlePath -Algorithm SHA256).Hash.ToLowerInvariant()
"$checksum  $bundleName" | Set-Content (Join-Path $releaseOutput 'SHA256SUMS.txt') -Encoding utf8
Write-Output "Prepared TV $version with $($catalog.patches.Count) patches in $releaseOutput"
