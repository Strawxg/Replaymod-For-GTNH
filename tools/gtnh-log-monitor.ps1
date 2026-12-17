param(
    [string]$Log = 'G:\Minecraft\.minecraft\versions\GTNH 2.9.2\logs\fml-client-latest.log'
)
# Read-only incremental log monitor for Replaymod GTNH alpha testing.
# Tails only lines appended after start; prints replaycompat / terrain / storage / world / crash lines.
# Exits by itself 12 s after a graceful-shutdown or crash marker, or after 10 min of no log growth.
$ErrorActionPreference = 'Stop'
$pattern = '\[replaycompat\]|terrain snapshot|TerrainSnapshotFilter|split backup|replay editing|GuiEditReplay|EditTimeline|MixinMarkerProcessorSafeFiltering|MixinSquashFilterSafeBulkRead|Starting recording|Started recording|Recording started|Stopping recording|Stopped recording|Recording stopped|Saving replay|Replay saved|World loaded|World unloaded|Dimension changed|Stopping server|Stopping integrated server|shutting down|SoundSystem shutting down|Stopping! |A fatal error|/FATAL\]|\[FATAL\]|OutOfMemoryError|Crash report|hs_err|crashed|Exception in server tick|Encountered an unexpected exception'
$noisePattern = 'Fixed (block|item) id mismatch'
$shutdownPattern = 'shutting down|SoundSystem shutting down|Stopping! |Stopping server|Stopping integrated server'
$crashPattern = 'A fatal error|/FATAL\]|\[FATAL\]|OutOfMemoryError|Crash report|hs_err|crashed|Exception in server tick|Encountered an unexpected exception'

$fs = [System.IO.FileStream]::new($Log, 'Open', 'Read', 'ReadWrite')
$null = $fs.Seek(0, [System.IO.SeekOrigin]::End)
$buf = ''
$lineNo = 0
$hits = 0
$started = Get-Date
$lastData = Get-Date
$lastHb = Get-Date
$endReason = $null
$endSeenAt = $null
$contextLeft = 0
$lastLen = $fs.Length

Write-Output ("[{0:HH:mm:ss}] MONITOR START at EOF ({1} B), file={2}" -f (Get-Date), $lastLen, $Log)
while ($true) {
    $chunk = [byte[]]::new(131072)
    $n = $fs.Read($chunk, 0, $chunk.Length)
    if ($n -gt 0) {
        $buf += [System.Text.Encoding]::UTF8.GetString($chunk, 0, $n)
        $lastData = Get-Date
    }
    else {
        Start-Sleep -Milliseconds 300
        try {
            if ([System.IO.File]::Exists($Log) -and ((Get-Item -LiteralPath $Log).Length -lt $fs.Position)) {
                Write-Output ("[{0:HH:mm:ss}] LOG ROTATED/TRUNCATED - reopening" -f (Get-Date))
                $fs.Close()
                Start-Sleep -Milliseconds 800
                $fs = [System.IO.FileStream]::new($Log, 'Open', 'Read', 'ReadWrite')
                $buf = ''
            }
        } catch { }
    }
    while (($i = $buf.IndexOf("`n")) -ge 0) {
        $line = $buf.Substring(0, $i).TrimEnd("`r")
        $buf = $buf.Substring($i + 1)
        $lineNo++
        $show = $false
        if ($line -match $pattern) { $hits++; if ($line -notmatch $noisePattern) { $show = $true } }
        if ($contextLeft -gt 0) { $show = $true; $contextLeft-- }
        if ($show) {
            Write-Output ("[{0:HH:mm:ss}] +L{1} {2}" -f (Get-Date), $lineNo, $line.Substring(0, [Math]::Min(340, $line.Length)))
            [Console]::Out.Flush()
        }
        if ($line -match $crashPattern) {
            if ($null -eq $endReason) { $endReason = 'CRASH-MARKER'; $endSeenAt = Get-Date }
            $contextLeft = 45
        }
        elseif ($line -match $shutdownPattern) {
            if ($null -eq $endReason) { $endReason = 'SHUTDOWN-MARKER'; $endSeenAt = Get-Date }
        }
    }
    $now = Get-Date
    if ($null -ne $endSeenAt) {
        $idleAfterEnd = ($now - $lastData).TotalSeconds
        if (($now - $endSeenAt).TotalSeconds -ge 12 -and $idleAfterEnd -ge 3) {
            Write-Output ("[{0:HH:mm:ss}] MONITOR END ({1}); lines={2} hits={3} logSize={4}" -f $now, $endReason, $lineNo, $hits, $fs.Length)
            break
        }
    }
    if (($now - $lastData).TotalSeconds -ge 600) {
        Write-Output ("[{0:HH:mm:ss}] MONITOR END (IDLE-600s); lines={1} hits={2} logSize={3}" -f $now, $lineNo, $hits, $fs.Length)
        break
    }
    if (($now - $lastHb).TotalSeconds -ge 30) {
        Write-Output ("[{0:HH:mm:ss}] [hb] newLines={1} hits={2} logSize={3} idle={4:n1}s" -f $now, $lineNo, $hits, $fs.Length, ($now - $lastData).TotalSeconds)
        $lastHb = $now
        [Console]::Out.Flush()
    }
}
$fs.Close()
