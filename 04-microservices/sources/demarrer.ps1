$ErrorActionPreference = 'Stop'
$racine = $PSScriptRoot
$donnees = Join-Path $racine 'data'
$registre = Join-Path $donnees 'processus.json'
New-Item -ItemType Directory -Force -Path $donnees | Out-Null
if (Test-Path -LiteralPath $registre) {
    throw 'Un registre de processus existe déjà. Utilisez arreter.ps1 avant de redémarrer.'
}
$services = @(
    @{ Nom = 'catalogue'; Classe = 'tn.unishop.catalogue.CatalogueMain'; Port = 8092; Variable = 'UNISHOP_CATALOGUE_PORT' },
    @{ Nom = 'stock'; Classe = 'tn.unishop.stock.StockMain'; Port = 8093; Variable = 'UNISHOP_STOCK_PORT' },
    @{ Nom = 'commandes'; Classe = 'tn.unishop.commandes.CommandesMain'; Port = 8094; Variable = 'UNISHOP_COMMANDES_PORT' }
)
$lances = @()
$ancienneBase = $env:UNISHOP_DATA_DIR
try {
    foreach ($service in $services) {
        $port = [Environment]::GetEnvironmentVariable($service.Variable)
        if (-not $port) { $port = $service.Port }
        $dossier = Join-Path $donnees $service.Nom
        New-Item -ItemType Directory -Force -Path $dossier | Out-Null
        $env:UNISHOP_DATA_DIR = $dossier
        $classes = Join-Path $racine ($service.Nom + '\target\classes')
        $dependances = Join-Path $racine ($service.Nom + '\target\dependency\*')
        if (-not (Test-Path -LiteralPath $classes)) { throw 'Compilez le projet avec Maven avant le démarrage.' }
        $cp = '"' + $classes + ';' + $dependances + '"'
        $p = Start-Process -FilePath 'java' -ArgumentList @('-cp', $cp, $service.Classe) -WorkingDirectory $racine -WindowStyle Hidden -RedirectStandardOutput (Join-Path $dossier 'sortie.log') -RedirectStandardError (Join-Path $dossier 'erreur.log') -PassThru
        $lances += @{ nom = $service.Nom; pid = $p.Id; debut = $p.StartTime.ToUniversalTime().ToString('o') }
        $pret = $false
        for ($i = 0; $i -lt 60; $i++) {
            if ($p.HasExited) { break }
            try {
                $null = Invoke-RestMethod -Uri "http://127.0.0.1:$port/health" -TimeoutSec 1
                Start-Sleep -Milliseconds 300
                if (-not $p.HasExited) { $pret = $true; break }
            } catch { Start-Sleep -Milliseconds 500 }
        }
        if (-not $pret) { throw "Échec du démarrage de $($service.Nom). Consultez les journaux dans $dossier." }
        Write-Host "$($service.Nom) disponible sur http://127.0.0.1:$port"
    }
    $lances | ConvertTo-Json | Set-Content -LiteralPath $registre -Encoding utf8
} catch {
    foreach ($lance in $lances) {
        $p = Get-Process -Id $lance.pid -ErrorAction SilentlyContinue
        if ($p -and $p.StartTime.ToUniversalTime().ToString('o') -eq $lance.debut) {
            Stop-Process -Id $p.Id -ErrorAction SilentlyContinue
        }
    }
    throw
} finally {
    $env:UNISHOP_DATA_DIR = $ancienneBase
}
