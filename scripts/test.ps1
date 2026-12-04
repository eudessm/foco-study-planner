$ErrorActionPreference = 'Stop'
if (-not (Get-Command javac -ErrorAction SilentlyContinue)) { throw 'JDK 21+ não encontrado no PATH (javac).' }
if (-not (Get-Command java -ErrorAction SilentlyContinue)) { throw 'Java não encontrado no PATH.' }
Set-Location (Join-Path $PSScriptRoot '..')

$build = Join-Path (Get-Location) 'build\manual-test'
$mainClasses = Join-Path $build 'classes'
$testClasses = Join-Path $build 'test-classes'
New-Item -ItemType Directory -Force -Path $mainClasses, $testClasses | Out-Null

$encoding = [System.Text.UTF8Encoding]::new($false)
$mainSources = Get-ChildItem 'src\main\java' -Recurse -Filter '*.java' | ForEach-Object {
    $_.FullName.Substring((Get-Location).Path.Length + 1).Replace('\', '/')
}
$mainList = Join-Path $build 'main-sources.txt'
[System.IO.File]::WriteAllLines($mainList, $mainSources, $encoding)

Write-Host "[1/3] Compilando aplicação com Java 21..." -ForegroundColor Cyan
& javac --release 21 -encoding UTF-8 -Xlint:all -d $mainClasses "@$mainList"
if ($LASTEXITCODE -ne 0) { throw 'Falha na compilação da aplicação.' }

$testSource = 'src/test-support/java/com/foco/planner/SmokeTest.java'
Write-Host "[2/3] Compilando verificador sem dependências externas..." -ForegroundColor Cyan
& javac --release 21 -encoding UTF-8 -Xlint:all -cp $mainClasses -d $testClasses $testSource
if ($LASTEXITCODE -ne 0) { throw 'Falha na compilação do verificador.' }

Write-Host "[3/3] Executando verificações..." -ForegroundColor Cyan
& java -ea -cp "$mainClasses;$testClasses" com.foco.planner.SmokeTest
if ($LASTEXITCODE -ne 0) { throw 'As verificações falharam.' }
