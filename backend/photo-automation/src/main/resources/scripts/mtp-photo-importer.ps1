param(
    [Parameter(Mandatory = $true)]
    [string]$DeviceName,

    [Parameter(Mandatory = $true)]
    [string]$ImportFolder,

    [int]$PollSeconds = 5
)

$ErrorActionPreference = "Stop"

New-Item -ItemType Directory -Force -Path $ImportFolder |
        Out-Null

$stateFile = Join-Path $ImportFolder ".mtp-import-state.json"
$stagingFolder = Join-Path $env:TEMP "WeddingPhotoMtpStaging"

New-Item -ItemType Directory -Force -Path $stagingFolder |
        Out-Null

$shell = New-Object -ComObject Shell.Application

$knownPhotos = [System.Collections.Generic.HashSet[string]]::new(
        [System.StringComparer]::OrdinalIgnoreCase
)

$knownHashes = [System.Collections.Generic.HashSet[string]]::new(
        [System.StringComparer]::OrdinalIgnoreCase
)

$monitoring = $false
$baselineInitialized = $false
$consecutiveMisses = 0
$disconnectThreshold = 3

Write-Host "ANDROID MTP PHOTO IMPORTER"
Write-Host "Device: $DeviceName"
Write-Host "Import folder: $ImportFolder"
Write-Host "Persistent state: $stateFile"
Write-Host "Duplicate detection: SHA-256"

function Get-CameraFolder {

    try {
        $pc = $shell.NameSpace(0x11)

        if ($null -eq $pc) {
            return $null
        }

        $phone = $pc.Items() |
                Where-Object { $_.Name -eq $DeviceName } |
                Select-Object -First 1

        if ($null -eq $phone) {
            return $null
        }

        $phoneFolder = $phone.GetFolder

        $storage = $phoneFolder.Items() |
                Where-Object { $_.Name -eq "Internal storage" } |
                Select-Object -First 1

        if ($null -eq $storage) {
            return $null
        }

        $storageFolder = $storage.GetFolder

        $dcim = $storageFolder.Items() |
                Where-Object { $_.Name -eq "DCIM" } |
                Select-Object -First 1

        if ($null -eq $dcim) {
            return $null
        }

        $dcimFolder = $dcim.GetFolder

        $camera = $dcimFolder.Items() |
                Where-Object { $_.Name -eq "Camera" } |
                Select-Object -First 1

        if ($null -eq $camera) {
            return $null
        }

        return $camera.GetFolder

    } catch {
        Write-Host "Temporary MTP access error: $($_.Exception.Message)"
        return $null
    }
}

function Get-PhotoKey($item) {
    return "{0}|{1}|{2}" -f `
        $item.Name,
    $item.Size,
    $item.ModifyDate
}

function Get-PhotoItems($cameraFolder) {

    return @(
    $cameraFolder.Items() |
            Where-Object {
                $_.Name -match '\.(jpg|jpeg|png)$' -and
                        !$_.Name.StartsWith(".")
            }
    )
}

function Save-PhotoState {

    $data = @{
        Version = 2
        PhotoKeys = @($knownPhotos | Sort-Object)
        PhotoHashes = @($knownHashes | Sort-Object)
    }

    $tempFile = "$stateFile.tmp"

    $json = ConvertTo-Json -InputObject $data -Depth 5

    Set-Content -Path $tempFile -Value $json -Encoding UTF8

    Move-Item -Path $tempFile -Destination $stateFile -Force
}

function Load-PhotoState {

    if (!(Test-Path $stateFile)) {
        return $false
    }

    $saved = Get-Content -Path $stateFile -Raw |
            ConvertFrom-Json

    # Migrate the old JSON array format without losing its records.
    if ($saved -is [System.Array]) {

        foreach ($key in $saved) {
            if (![string]::IsNullOrWhiteSpace([string]$key)) {
                [void]$knownPhotos.Add([string]$key)
            }
        }

        Write-Host "Legacy photo history migrated:"
        Write-Host $knownPhotos.Count

        return $true
    }

    foreach ($key in @($saved.PhotoKeys)) {
        if (![string]::IsNullOrWhiteSpace([string]$key)) {
            [void]$knownPhotos.Add([string]$key)
        }
    }

    foreach ($hash in @($saved.PhotoHashes)) {
        if (![string]::IsNullOrWhiteSpace([string]$hash)) {
            [void]$knownHashes.Add([string]$hash)
        }
    }

    Write-Host "Persistent photo history loaded:"
    Write-Host "Photo keys: $($knownPhotos.Count)"
    Write-Host "SHA-256 hashes: $($knownHashes.Count)"

    return $true
}

function Wait-ForStableFile($path) {

    $previousSize = -1
    $stableCount = 0

    for ($i = 0; $i -lt 60; $i++) {

        if (Test-Path $path) {

            $file = Get-Item $path
            $currentSize = $file.Length

            if ($currentSize -gt 0 -and
                    $currentSize -eq $previousSize) {

                $stableCount++

                if ($stableCount -ge 3) {
                    return $true
                }

            } else {
                $stableCount = 0
            }

            $previousSize = $currentSize
        }

        Start-Sleep -Seconds 1
    }

    return $false
}

function Get-UniqueDestination($fileName) {

    $destination = Join-Path $ImportFolder $fileName

    if (!(Test-Path $destination)) {
        return $destination
    }

    $base = [System.IO.Path]::GetFileNameWithoutExtension($fileName)
    $extension = [System.IO.Path]::GetExtension($fileName)

    return Join-Path $ImportFolder (
    "{0}_{1}{2}" -f $base, [guid]::NewGuid().ToString("N").Substring(0,8), $extension
    )
}

# Load persistent history and reconcile imported files.
try {

    $stateExists = Load-PhotoState

    $existingFiles = Get-ChildItem -Path $ImportFolder -File |
            Where-Object {
                $_.Extension -match '^\.(jpg|jpeg|png)$'
            }

    foreach ($file in $existingFiles) {

        $hash = (Get-FileHash -Path $file.FullName -Algorithm SHA256).Hash

        [void]$knownHashes.Add($hash)
    }

    Save-PhotoState

    Write-Host "Existing imported-file hashes reconciled:"
    Write-Host $knownHashes.Count

} catch {

    Write-Host "ERROR: Could not load or reconcile photo history."
    Write-Host $_.Exception.Message
    exit 1
}

while ($true) {

    try {

        $cameraFolder = Get-CameraFolder

        if ($null -eq $cameraFolder) {

            $consecutiveMisses++

            if ($monitoring -and
                    $consecutiveMisses -ge $disconnectThreshold) {

                Write-Host "MTP camera folder unavailable for $disconnectThreshold checks."
                Write-Host "Phone disconnected or MTP unavailable. Waiting..."

                $monitoring = $false
            }

            Start-Sleep -Seconds $PollSeconds
            continue
        }

        $consecutiveMisses = 0

        if (!$baselineInitialized) {

            Write-Host "Android phone connected."

            if (!$stateExists) {

                Write-Host "Creating initial persistent photo baseline..."

                foreach ($item in (Get-PhotoItems $cameraFolder)) {
                    [void]$knownPhotos.Add((Get-PhotoKey $item))
                }

                Save-PhotoState

                Write-Host "Initial baseline saved."
            }

            $baselineInitialized = $true
            $monitoring = $true

            Write-Host "Tracked photo keys: $($knownPhotos.Count)"
            Write-Host "Tracked SHA-256 hashes: $($knownHashes.Count)"
            Write-Host "Monitoring for new photographs..."

        } elseif (!$monitoring) {

            $monitoring = $true

            Write-Host "Android phone reconnected or MTP access restored."
            Write-Host "Checking for new photographs..."
        }

        foreach ($item in (Get-PhotoItems $cameraFolder)) {

            $key = Get-PhotoKey $item

            if ($knownPhotos.Contains($key)) {
                continue
            }

            $fileName = $item.Name
            $workFolder = Join-Path $stagingFolder ([guid]::NewGuid().ToString("N"))

            New-Item -ItemType Directory -Force -Path $workFolder |
                    Out-Null

            $stagedFile = Join-Path $workFolder $fileName

            Write-Host "New photo detected: $fileName"
            Write-Host "Copying to temporary staging folder..."

            try {

                $stagingDestination = $shell.NameSpace($workFolder)

                if ($null -eq $stagingDestination) {
                    throw "Could not access temporary staging folder."
                }

                $stagingDestination.CopyHere($item, 16)

                if (!(Wait-ForStableFile $stagedFile)) {
                    Write-Host "Photo transfer to staging timed out: $fileName"
                    continue
                }

                $hash = (
                Get-FileHash -Path $stagedFile -Algorithm SHA256
                ).Hash

                # Same image content, even if filename differs.
                if ($knownHashes.Contains($hash)) {

                    Write-Host "Duplicate image detected by SHA-256: $fileName"

                    [void]$knownPhotos.Add($key)

                    Save-PhotoState

                    Remove-Item -Path $workFolder -Recurse -Force

                    continue
                }

                $destinationPath = Get-UniqueDestination $fileName

                Move-Item -Path $stagedFile -Destination $destinationPath

                [void]$knownPhotos.Add($key)
                [void]$knownHashes.Add($hash)

                Save-PhotoState

                Write-Host "Photo imported successfully: $fileName"
                Write-Host "SHA-256 recorded."
                Write-Host "Persistent history updated."

            } catch {

                Write-Host "Photo processing error: $($_.Exception.Message)"

            } finally {

                if (Test-Path $workFolder) {
                    Remove-Item -Path $workFolder -Recurse -Force `
                        -ErrorAction SilentlyContinue
                }
            }
        }

    } catch {

        Write-Host "Import error: $($_.Exception.Message)"
    }

    Start-Sleep -Seconds $PollSeconds
}
