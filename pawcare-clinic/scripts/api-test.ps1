[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8

$baseUrl = "http://localhost:8080"
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$logPath = Join-Path $scriptDir "api-test-output.log"
$lines = New-Object System.Collections.Generic.List[string]

function Invoke-ApiCase {
    param(
        [string]$Section,
        [string]$CaseName,
        [string]$Method,
        [string]$Url,
        [string]$Body = ""
    )

    $lines.Add("=== [$Section] $CaseName ===")
    if ($Body) {
        $lines.Add("INPUT: $Method $Url | BODY: $Body")
        $tempJson = [System.IO.Path]::GetTempFileName()
        [System.IO.File]::WriteAllText($tempJson, $Body, (New-Object System.Text.UTF8Encoding($false)))
        $raw = & curl.exe -i -sS -X $Method $Url -H "Content-Type: application/json; charset=utf-8" --data-binary "@$tempJson" 2>&1
        Remove-Item $tempJson -Force -ErrorAction SilentlyContinue
    } else {
        $lines.Add("INPUT: $Method $Url")
        $raw = & curl.exe -i -sS -X $Method $Url 2>&1
    }

    foreach ($line in $raw) {
        $lines.Add([string]$line)
    }
    $lines.Add("")
}

# --- 4.1 Filter by name & cancel stay ---
Invoke-ApiCase -Section "4.1" -CaseName "Filter petName=' milo ' (trim + case-insensitive)" -Method "GET" -Url "$baseUrl/api/stays?petName=%20milo%20"
Invoke-ApiCase -Section "4.1" -CaseName "Filter status=BOOKED & petName=bo" -Method "GET" -Url "$baseUrl/api/stays?status=BOOKED&petName=bo"
Invoke-ApiCase -Section "4.1" -CaseName "Filter invalid status=UNKNOWN (400)" -Method "GET" -Url "$baseUrl/api/stays?status=UNKNOWN"
Invoke-ApiCase -Section "4.1" -CaseName "Cancel CANCELLED stay id=4 (409)" -Method "POST" -Url "$baseUrl/api/stays/4/cancel"
Invoke-ApiCase -Section "4.1" -CaseName "Cancel COMPLETED stay id=5 (409)" -Method "POST" -Url "$baseUrl/api/stays/5/cancel"
Invoke-ApiCase -Section "4.1" -CaseName "Cancel non-existent stay id=999 (404)" -Method "POST" -Url "$baseUrl/api/stays/999/cancel"
Invoke-ApiCase -Section "4.1" -CaseName "Cancel BOOKED stay id=17 (200)" -Method "POST" -Url "$baseUrl/api/stays/17/cancel"
Invoke-ApiCase -Section "4.1" -CaseName "Cancel already CANCELLED stay id=17 (409)" -Method "POST" -Url "$baseUrl/api/stays/17/cancel"

# --- 4.2 Reschedule stay & history ---
Invoke-ApiCase -Section "4.2" -CaseName "Reschedule id=1 notice>=3 days -> fee 0 (200)" -Method "POST" -Url "$baseUrl/api/stays/1/reschedule" -Body '{"newDate":"2026-12-27"}'
Invoke-ApiCase -Section "4.2" -CaseName "Reschedule id=2 notice=2 days -> fee 15% (200)" -Method "POST" -Url "$baseUrl/api/stays/2/reschedule" -Body '{"newDate":"2026-12-27"}'
Invoke-ApiCase -Section "4.2" -CaseName "Reschedule id=3 LARGE notice=0 days -> fee 30% (200)" -Method "POST" -Url "$baseUrl/api/stays/3/reschedule" -Body '{"newDate":"2026-12-26"}'
Invoke-ApiCase -Section "4.2" -CaseName "Reschedule id=15 SMALL to full 2026-12-26 (409)" -Method "POST" -Url "$baseUrl/api/stays/15/reschedule" -Body '{"newDate":"2026-12-26"}'
Invoke-ApiCase -Section "4.2" -CaseName "Reschedule id=10 max 2 times reached (409)" -Method "POST" -Url "$baseUrl/api/stays/10/reschedule" -Body '{"newDate":"2026-12-27"}'
Invoke-ApiCase -Section "4.2" -CaseName "Reschedule id=13 past checkInDate (409)" -Method "POST" -Url "$baseUrl/api/stays/13/reschedule" -Body '{"newDate":"2026-12-27"}'
Invoke-ApiCase -Section "4.2" -CaseName "Reschedule id=11 invalid date 2026-02-31 (400)" -Method "POST" -Url "$baseUrl/api/stays/11/reschedule" -Body '{"newDate":"2026-02-31"}'
Invoke-ApiCase -Section "4.2" -CaseName "Reschedule id=11 before TODAY 2026-12-19 (400)" -Method "POST" -Url "$baseUrl/api/stays/11/reschedule" -Body '{"newDate":"2026-12-19"}'
Invoke-ApiCase -Section "4.2" -CaseName "Reschedule id=4 CANCELLED (409)" -Method "POST" -Url "$baseUrl/api/stays/4/reschedule" -Body '{"newDate":"2026-12-27"}'
Invoke-ApiCase -Section "4.2" -CaseName "Reschedule id=999 not found (404)" -Method "POST" -Url "$baseUrl/api/stays/999/reschedule" -Body '{"newDate":"2026-12-27"}'
Invoke-ApiCase -Section "4.2" -CaseName "Get reschedule history id=2 (200)" -Method "GET" -Url "$baseUrl/api/stays/2/reschedules"

# --- 4.3 Complete stay & daily report ---
Invoke-ApiCase -Section "4.3" -CaseName "Complete id=16 without loyaltyCode (200)" -Method "POST" -Url "$baseUrl/api/stays/16/complete" -Body '{}'
Invoke-ApiCase -Section "4.3" -CaseName "Complete id=22 with PAW10 2 nights (200)" -Method "POST" -Url "$baseUrl/api/stays/22/complete" -Body '{"loyaltyCode":"PAW10"}'
Invoke-ApiCase -Section "4.3" -CaseName "Complete id=14 with PAW10 cap 100k (200)" -Method "POST" -Url "$baseUrl/api/stays/14/complete" -Body '{"loyaltyCode":"PAW10"}'
Invoke-ApiCase -Section "4.3" -CaseName "Complete id=13 with PAW10 1 night (400)" -Method "POST" -Url "$baseUrl/api/stays/13/complete" -Body '{"loyaltyCode":"PAW10"}'
Invoke-ApiCase -Section "4.3" -CaseName "Complete id=12 with invalid code VIP99 (400)" -Method "POST" -Url "$baseUrl/api/stays/12/complete" -Body '{"loyaltyCode":"VIP99"}'
Invoke-ApiCase -Section "4.3" -CaseName "Complete id=1 before checkInDate (409)" -Method "POST" -Url "$baseUrl/api/stays/1/complete" -Body '{}'
Invoke-ApiCase -Section "4.3" -CaseName "Reschedule after COMPLETED id=16 (409)" -Method "POST" -Url "$baseUrl/api/stays/16/reschedule" -Body '{"newDate":"2026-12-27"}'
Invoke-ApiCase -Section "4.3" -CaseName "Cancel after COMPLETED id=16 (409)" -Method "POST" -Url "$baseUrl/api/stays/16/cancel"
Invoke-ApiCase -Section "4.3" -CaseName "Daily report 2026-12-19 (200)" -Method "GET" -Url "$baseUrl/api/reports/daily?date=2026-12-19"
Invoke-ApiCase -Section "4.3" -CaseName "Daily report 2026-12-20 (200)" -Method "GET" -Url "$baseUrl/api/reports/daily?date=2026-12-20"
Invoke-ApiCase -Section "4.3" -CaseName "Daily report missing date (400)" -Method "GET" -Url "$baseUrl/api/reports/daily"
Invoke-ApiCase -Section "4.3" -CaseName "Daily report invalid date 2026-02-31 (400)" -Method "GET" -Url "$baseUrl/api/reports/daily?date=2026-02-31"

$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllLines($logPath, $lines, $utf8NoBom)
Get-Content -Encoding UTF8 $logPath
