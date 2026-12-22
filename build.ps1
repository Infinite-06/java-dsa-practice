param([switch]$Verify)
$ErrorActionPreference = 'Stop'
Push-Location -LiteralPath $PSScriptRoot
try {
    function Assert-ToolExit {
        if ($LASTEXITCODE -ne 0) { throw "Build step failed ($LASTEXITCODE)" }
    }
    $work = Join-Path $PSScriptRoot ("build\" + [Guid]::NewGuid().ToString('N'))
    $classes = Join-Path $work 'classes'
    $package = Join-Path $work 'java-dsa-practice'
    $app = Join-Path $package 'app'
    $exe = Join-Path $package 'Java机考练习.exe'
    New-Item -ItemType Directory -Path $app, $classes -Force | Out-Null
    javac --release 17 -encoding UTF-8 -d $classes src/Practice.java src/Engine.java src/Ui.java src/ExamPanel.java src/ExamSession.java src/PracticeFiles.java
    Assert-ToolExit
    $jar = Join-Path $app 'Practice.jar'
    jar --create --file $jar --main-class Practice -C $classes . -C . assets -C . src
    Assert-ToolExit
    if ($Verify) {
        javac --release 17 -encoding UTF-8 -cp $jar -d $classes tools/Verify.java
        Assert-ToolExit
        java '-Djava.awt.headless=true' -cp "$jar;$classes" Verify $work
        Assert-ToolExit
    }
    java -cp $jar PracticeFiles (Join-Path $package 'projects')
    Assert-ToolExit
    Copy-Item -LiteralPath assets/guide.txt -Destination (Join-Path $package '使用说明.txt')
    $compiler = Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319\csc.exe'
    if (!(Test-Path -LiteralPath $compiler)) { $compiler=Join-Path $env:WINDIR 'Microsoft.NET\Framework\v4.0.30319\csc.exe' }
    & $compiler /nologo /target:winexe /optimize+ /win32icon:practice.ico /reference:System.Windows.Forms.dll "/out:$exe" tools\Launcher.cs
    Assert-ToolExit
    $check = Start-Process -FilePath $exe -ArgumentList '--check' -PassThru -Wait -WindowStyle Hidden
    if ($check.ExitCode -ne 0) {throw 'Windows launcher cannot find the JDK or app files'}
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip=Join-Path $work 'java-dsa-practice-windows.zip'
    [IO.Compression.ZipFile]::CreateFromDirectory($package,$zip,[IO.Compression.CompressionLevel]::Optimal,$true)
    Write-Output $zip
} finally {
    Pop-Location
}
