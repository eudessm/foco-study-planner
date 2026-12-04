$ErrorActionPreference = 'Stop'

$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$Owner = 'eudessm'
$RepoName = 'foco-study-planner'
$FullRepo = "$Owner/$RepoName"
$Description = 'Java 21 study planner CLI with CSV persistence, progress tracking and JUnit 5 tests.'

function Invoke-GitChecked {
    param([Parameter(Mandatory = $true)][string[]]$GitArgs)
    & git @GitArgs
    if ($LASTEXITCODE -ne 0) {
        throw "Comando Git falhou: git $($GitArgs -join ' ')"
    }
}

function Invoke-GhText {
    param([Parameter(Mandatory = $true)][string[]]$GhArgs)
    $result = & gh @GhArgs
    if ($LASTEXITCODE -ne 0) {
        throw "Comando GitHub CLI falhou: gh $($GhArgs -join ' ')"
    }
    return ($result -join "`n")
}

Write-Host "`n=== FOCO | PUBLICAÇÃO SEGURA ===" -ForegroundColor Cyan
Write-Host "Projeto: $ProjectRoot"

if (-not (Get-Command git -ErrorAction SilentlyContinue)) { throw 'Git não foi encontrado no PATH.' }
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw 'GitHub CLI (gh) não foi encontrado no PATH.' }

$login = (Invoke-GhText -GhArgs @('api', 'user', '--jq', '.login')).Trim()
if ($login -ne $Owner) {
    throw "Conta autenticada inesperada: '$login'. Esperado: '$Owner'. Nenhuma publicação foi feita."
}

$reposJson = Invoke-GhText -GhArgs @('repo', 'list', $Owner, '--limit', '1000', '--json', 'name')
$repos = @($reposJson | ConvertFrom-Json)
if ($repos | Where-Object { $_.name -eq $RepoName }) {
    throw "O repositório $FullRepo já existe. Por segurança, o script não reutiliza nem sobrescreve repositórios."
}

if (Test-Path -LiteralPath (Join-Path $ProjectRoot '.git')) {
    throw 'Esta pasta já contém .git. O script não altera um histórico Git preexistente.'
}

$forbidden = Get-ChildItem -LiteralPath $ProjectRoot -Recurse -Force -File |
    Where-Object {
        $_.FullName -notmatch '[\\/](build|target)[\\/]' -and
        ($_.Name -match '^\.env($|\.)' -or $_.Extension -in @('.pem', '.key', '.p12', '.pfx'))
    }
if ($forbidden) {
    $forbidden | ForEach-Object { Write-Host "Bloqueado: $($_.FullName)" -ForegroundColor Red }
    throw 'Foram encontrados arquivos que podem conter segredos. Revise antes de publicar.'
}

$gitConfig = (& git config --list) -join "`n"
$userName = ''
$userEmail = ''
if ($gitConfig -match '(?m)^user\.name=(.+)$') { $userName = $Matches[1] }
if ($gitConfig -match '(?m)^user\.email=(.+)$') { $userEmail = $Matches[1] }
if ([string]::IsNullOrWhiteSpace($userName) -or [string]::IsNullOrWhiteSpace($userEmail)) {
    throw 'Configure git config --global user.name e git config --global user.email antes de publicar.'
}

Set-Location -LiteralPath $ProjectRoot
Write-Host "Executando a suíte de verificações antes da publicação..." -ForegroundColor Cyan
& (Join-Path $PSScriptRoot 'test.ps1')
if ($LASTEXITCODE -ne 0) { throw 'As verificações falharam; publicação cancelada.' }

Invoke-GitChecked -GitArgs @('init', '--initial-branch=main')
Invoke-GitChecked -GitArgs @('add', '--all')
$staged = @(& git ls-files)
if ($LASTEXITCODE -ne 0 -or $staged.Count -lt 1) { throw 'Nenhum arquivo versionável foi encontrado.' }
Invoke-GitChecked -GitArgs @('commit', '-m', 'feat: add FOCO Java study planner')
$localSha = (& git rev-parse HEAD).Trim()
if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($localSha)) { throw 'Não foi possível identificar o commit local.' }

Write-Host "Criando repositório público independente: $FullRepo" -ForegroundColor Cyan
Invoke-GhText -GhArgs @('repo', 'create', $FullRepo, '--public', '--description', $Description, '--source', '.', '--remote', 'origin', '--push') | Out-Null

$repoInfo = Invoke-GhText -GhArgs @('api', "repos/$FullRepo") | ConvertFrom-Json
if ($repoInfo.full_name -ne $FullRepo -or $repoInfo.visibility -ne 'public' -or $repoInfo.default_branch -ne 'main') {
    throw 'A verificação de proprietário, visibilidade ou branch padrão falhou.'
}

$remoteSha = (Invoke-GhText -GhArgs @('api', "repos/$FullRepo/commits/main", '--jq', '.sha')).Trim()
if ($remoteSha -ne $localSha) {
    throw "O commit remoto ($remoteSha) não corresponde ao commit local ($localSha)."
}

$tree = Invoke-GhText -GhArgs @('api', "repos/$FullRepo/git/trees/main?recursive=1") | ConvertFrom-Json
if ($tree.truncated) { throw 'A árvore remota foi truncada; não foi possível verificar todos os arquivos.' }
$remotePaths = @($tree.tree | Where-Object { $_.type -eq 'blob' } | ForEach-Object { $_.path })
$missing = @($staged | Where-Object { $_ -notin $remotePaths })
if ($missing.Count -gt 0) {
    throw "Arquivos não encontrados no GitHub: $($missing -join ', ')"
}

Write-Host "`nPUBLICAÇÃO VALIDADA" -ForegroundColor Green
Write-Host "Repositório: https://github.com/$FullRepo"
Write-Host "Visibilidade: $($repoInfo.visibility)"
Write-Host "Branch: $($repoInfo.default_branch)"
Write-Host "Commit: $remoteSha"
Write-Host "Arquivos verificados: $($staged.Count)"
Invoke-GitChecked -GitArgs @('status', '--short', '--branch')

$desktop = Join-Path $env:LOCALAPPDATA 'GitHubDesktop\GitHubDesktop.exe'
if (Test-Path -LiteralPath $desktop) {
    Start-Process -FilePath $desktop -ArgumentList @($ProjectRoot)
}
