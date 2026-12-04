param(
    [switch]$Demo,
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]]$AppArgs
)

$ErrorActionPreference = 'Stop'
if (-not (Get-Command javac -ErrorAction SilentlyContinue)) { throw 'JDK 21+ não encontrado no PATH (javac).' }
if (-not (Get-Command java -ErrorAction SilentlyContinue)) { throw 'Java não encontrado no PATH.' }
$Utf8 = [System.Text.UTF8Encoding]::new($false)
[Console]::OutputEncoding = $Utf8
[Console]::InputEncoding = $Utf8
$OutputEncoding = $Utf8
Set-Location (Join-Path $PSScriptRoot '..')

$classes = Join-Path (Get-Location) 'build\app-classes'
New-Item -ItemType Directory -Force -Path $classes | Out-Null
$sourceList = Join-Path (Get-Location) 'build\main-sources.txt'
New-Item -ItemType Directory -Force -Path (Split-Path $sourceList) | Out-Null
$encoding = [System.Text.UTF8Encoding]::new($false)
$sources = Get-ChildItem 'src\main\java' -Recurse -Filter '*.java' | ForEach-Object {
    $_.FullName.Substring((Get-Location).Path.Length + 1).Replace('\', '/')
}
[System.IO.File]::WriteAllLines($sourceList, $sources, $encoding)

& javac --release 21 -encoding UTF-8 -d $classes "@$sourceList"
if ($LASTEXITCODE -ne 0) { throw 'Falha na compilação.' }
if ($Demo) { $AppArgs = @('--demo') + $AppArgs }
& java -cp $classes com.foco.planner.app.Main @AppArgs
if ($LASTEXITCODE -ne 0) { throw 'A aplicação terminou com erro.' }
