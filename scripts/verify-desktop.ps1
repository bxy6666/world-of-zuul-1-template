param(
    [string]$JdkHome,
    [string]$Java = 'java'
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
if (!$JdkHome -and (Test-Path -LiteralPath "$root/.jdk-home.local")) {
    $JdkHome = (Get-Content -LiteralPath "$root/.jdk-home.local" -Raw -Encoding UTF8).Trim()
}
if (!$JdkHome) { $JdkHome = $env:JAVA_HOME }
$compiler = if ($JdkHome) { Join-Path $JdkHome 'bin/javac.exe' } else { 'javac' }
$jars = @(Get-ChildItem "$root/target/zuul-*.jar" -File)
if ($jars.Count -ne 1) { throw 'Run scripts/verify.ps1 to build the game first.' }
$jar = $jars[0].FullName
$run = Join-Path $root ('target/desktop/' + [Guid]::NewGuid().ToString('N'))
$bin = [System.IO.Directory]::CreateDirectory((Join-Path $run 'classes')).FullName
& $compiler --release 17 -encoding UTF-8 -classpath $jar -d $bin "$PSScriptRoot/desktop/SoloProbe.java"
if ($LASTEXITCODE) { throw 'Could not compile desktop probe.' }

# All databases, including the intentionally invalid path, are private to this run.
& $Java '-Dfile.encoding=UTF-8' '-Dsun.java2d.uiScale=1' -classpath "$jar;$bin" cn.edu.whut.sept.zuul.SoloProbe "$run/images" "$run/db"
if ($LASTEXITCODE) { throw 'Desktop verification failed.' }
Write-Output "Desktop verification passed. PNG files saved under $run/images"
