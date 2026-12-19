param([string]$JdkHome)
$ErrorActionPreference = 'Stop'
$originalJavaHome = $env:JAVA_HOME
Push-Location (Join-Path $PSScriptRoot '..')
try {
    if (!$JdkHome -and (Test-Path -LiteralPath '.jdk-home.local')) {
        $JdkHome = (Get-Content -LiteralPath '.jdk-home.local' -Raw -Encoding UTF8).Trim()
    }
    if (!$JdkHome) { $JdkHome = $env:JAVA_HOME }
    if (!$JdkHome -or !(Test-Path -LiteralPath (Join-Path $JdkHome 'bin/javac.exe'))) {
        $compiler = Get-Command javac.exe -ErrorAction SilentlyContinue
        if (!$compiler) { throw 'Set JAVA_HOME to a JDK 17+ installation or supply -JdkHome.' }
        $JdkHome = Split-Path (Split-Path $compiler.Source -Parent) -Parent
    }
    $env:JAVA_HOME = $JdkHome
    & .\mvnw.cmd -B -ntp clean verify
    if ($LASTEXITCODE -ne 0) { throw 'Maven verification failed.' }
    if (Get-Command python -ErrorAction SilentlyContinue) {
        & python scripts/coverage.py
    } elseif (Get-Command python3 -ErrorAction SilentlyContinue) {
        & python3 scripts/coverage.py
    } else {
        throw 'Install Python 3 to verify the JaCoCo coverage thresholds.'
    }
    if ($LASTEXITCODE -ne 0) { throw 'Coverage verification failed.' }
    $jar = (Get-ChildItem -Path 'target/zuul-*.jar' -File).FullName
    $options = @('-classpath', $jar, '-quiet', '-private', '-Xdoclint:all', '-Werror', '-encoding', 'UTF-8',
        '-docencoding', 'UTF-8', '-charset', 'UTF-8', '-d', 'target/apidocs',
        '-sourcepath', 'src/main/java', '-subpackages', 'cn.edu.whut.sept.zuul')
    & (Join-Path $JdkHome 'bin/javadoc.exe') @options
    if ($LASTEXITCODE -ne 0) { throw 'Javadoc verification failed.' }
    Write-Output 'Javadoc OK: target/apidocs/index.html'
} finally {
    $env:JAVA_HOME = $originalJavaHome
    Pop-Location
}
