$ErrorActionPreference = 'Stop'
$registre = Join-Path $PSScriptRoot 'data\processus.json'
if (-not (Test-Path -LiteralPath $registre)) { Write-Host 'Aucun processus enregistré.'; return }
$services = @(Get-Content -LiteralPath $registre -Raw | ConvertFrom-Json)
foreach ($service in $services) {
    $p = Get-Process -Id $service.pid -ErrorAction SilentlyContinue
    if ($p -and $p.StartTime.ToUniversalTime().ToString('o') -eq $service.debut) {
        Stop-Process -Id $p.Id
        Write-Host "$($service.nom) arrêté."
    }
}
Remove-Item -LiteralPath $registre
