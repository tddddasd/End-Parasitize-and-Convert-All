param(
    [Parameter(Mandatory = $true)][string[]]$Cmd,
    [string]$RconHost = '127.0.0.1',
    [int]$Port = 25578,
    [string]$Password = 'epcaprobe'
)

function Send-Packet {
    param($Stream, [int]$Id, [int]$Type, [string]$Body)
    $bodyBytes = [Text.Encoding]::ASCII.GetBytes($Body)
    $len = 4 + 4 + $bodyBytes.Length + 2
    $ms = New-Object System.IO.MemoryStream
    $bw = New-Object System.IO.BinaryWriter($ms)
    $bw.Write([int]$len)
    $bw.Write([int]$Id)
    $bw.Write([int]$Type)
    $bw.Write($bodyBytes)
    $bw.Write([byte]0)
    $bw.Write([byte]0)
    $bw.Flush()
    $bytes = $ms.ToArray()
    $Stream.Write($bytes, 0, $bytes.Length)
    $Stream.Flush()
}

function Read-Packet {
    param($Stream)
    $hdr = New-Object byte[] 4
    $read = 0
    while ($read -lt 4) {
        $n = $Stream.Read($hdr, $read, 4 - $read)
        if ($n -le 0) { return $null }
        $read += $n
    }
    $len = [BitConverter]::ToInt32($hdr, 0)
    if ($len -lt 10 -or $len -gt 1048576) { return $null }
    $buf = New-Object byte[] $len
    $read = 0
    while ($read -lt $len) {
        $n = $Stream.Read($buf, $read, $len - $read)
        if ($n -le 0) { return $null }
        $read += $n
    }
    $id = [BitConverter]::ToInt32($buf, 0)
    $type = [BitConverter]::ToInt32($buf, 4)
    $bodyLen = $len - 10
    $body = if ($bodyLen -gt 0) { [Text.Encoding]::ASCII.GetString($buf, 8, $bodyLen) } else { '' }
    return [pscustomobject]@{ Id = $id; Type = $type; Body = $body }
}

$client = New-Object System.Net.Sockets.TcpClient
try {
    $client.Connect($RconHost, $Port)
} catch {
    Write-Output "RCON CONNECT FAILED: $_"
    exit 1
}
$stream = $client.GetStream()
Send-Packet -Stream $stream -Id 1 -Type 3 -Body $Password
$login = Read-Packet -Stream $stream
if ($null -eq $login -or $login.Id -eq -1) {
    Write-Output 'RCON AUTH FAILED'
    $client.Close()
    exit 1
}

$i = 10
foreach ($c in $Cmd) {
    Send-Packet -Stream $stream -Id $i -Type 2 -Body $c
    $resp = Read-Packet -Stream $stream
    if ($null -ne $resp) {
        Write-Output ">>> $c"
        if ($resp.Body -ne '') { Write-Output $resp.Body }
    }
    $i++
}
$client.Close()
