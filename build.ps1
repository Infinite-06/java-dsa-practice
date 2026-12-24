param([switch]$Verify,[switch]$Installer,[string]$Runtime,[string]$MakeNsis='makensis.exe')
$ErrorActionPreference='Stop'
Push-Location -LiteralPath $PSScriptRoot
try {
    function Assert-ToolExit {
        if ($LASTEXITCODE -ne 0) {throw "Build step failed ($LASTEXITCODE)"}
    }
    if ($Installer) {
        if (!$Runtime) {throw 'Supply -Runtime with a clean redistributable Java image.'}
        $Runtime=(Resolve-Path -LiteralPath $Runtime).Path
        $MakeNsis=(Get-Command $MakeNsis -CommandType Application).Source
        foreach ($name in @('bin\java.exe','bin\javaw.exe','bin\javac.exe','lib\modules','legal','release')) {
            if (!(Test-Path -LiteralPath (Join-Path $Runtime $name))){throw "Incomplete runtime: $name"}
        }
    }
    $work=Join-Path $PSScriptRoot ("build\"+[Guid]::NewGuid().ToString('N'))
    $classes=Join-Path $work 'classes'
    $package=Join-Path $work 'ALG'
    $app=Join-Path $package 'app'
    New-Item -ItemType Directory -Path $app,$classes -Force | Out-Null
    javac --release 17 -encoding UTF-8 -d $classes src/*.java
    Assert-ToolExit
    $jar=Join-Path $app 'Practice.jar'
    jar --create --file $jar --main-class Practice -C $classes . -C . src -C . assets -C . packaging -C . build.ps1 -C . practice.ico
    Assert-ToolExit
    if($Verify){
        javac --release 17 -encoding UTF-8 -cp $jar -d $classes tools/*.java
        Assert-ToolExit
        $java=if ($Installer){Join-Path $Runtime 'bin\java.exe'} else {'java.exe'}
        & $java '-Djava.awt.headless=true' '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -cp "$jar;$classes" Verify $work
        Assert-ToolExit
    }
    if ($Installer) {
        $images=Join-Path $work 'image'
        jpackage --type app-image --name ALG --app-version 1.6.2 --input $app --main-jar Practice.jar --main-class Practice --dest $images --runtime-image $Runtime --icon practice.ico --vendor ALG --java-options '-Dfile.encoding=UTF-8'
        Assert-ToolExit
        $root=Join-Path $images 'ALG'
        Copy-Item -LiteralPath 'assets\guide.txt' -Destination (Join-Path $root '使用说明.txt')
        Copy-Item -LiteralPath 'assets\OpenJDK.txt' -Destination $root
        Copy-Item -LiteralPath 'packaging\setup.nsi','practice.ico' -Destination $work
        # Generate an explicit uninstall list. Personal projects and scores are never included.
        $lines=@()
        foreach($entry in (Get-ChildItem -LiteralPath $root -Force -Recurse -File)){
            $lines+='    Delete "$INSTDIR\'+$entry.FullName.Substring($root.Length+1)+'"'
        }
        foreach($dir in (Get-ChildItem -LiteralPath $root -Force -Recurse -Directory | Sort-Object { $_.FullName.Length } -Descending)){
            $lines+='    RMDir "$INSTDIR\'+$dir.FullName.Substring($root.Length+1)+'"'
        }
        [IO.File]::WriteAllLines((Join-Path $work 'uninstall-files.nsh'),[string[]]$lines,[Text.UTF8Encoding]::new($true))
        & $MakeNsis /V3 (Join-Path $work 'setup.nsi')
        Assert-ToolExit
        Write-Output (Join-Path $work 'ALG-Setup-1.6.2-x64.exe')
    } else {
        $exe=Join-Path $package 'ALG.exe'
        java -cp $jar PracticeFiles (Join-Path $package 'projects')
        Assert-ToolExit
        Copy-Item -LiteralPath assets/guide.txt -Destination (Join-Path $package '使用说明.txt')
        $compiler=Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319\csc.exe'
        if (!(Test-Path -LiteralPath $compiler)) { $compiler=Join-Path $env:WINDIR 'Microsoft.NET\Framework\v4.0.30319\csc.exe' }
        & $compiler /nologo /target:winexe /optimize+ /win32icon:practice.ico /reference:System.Windows.Forms.dll "/out:$exe" tools\Launcher.cs
        Assert-ToolExit
        $check=Start-Process -FilePath $exe -ArgumentList '--check' -PassThru -Wait -WindowStyle Hidden
        if ($check.ExitCode -ne 0) {throw 'Windows launcher cannot find the JDK or app files'}
        Add-Type -AssemblyName System.IO.Compression.FileSystem
        $zip=Join-Path $work 'java-dsa-practice-windows.zip'
        [IO.Compression.ZipFile]::CreateFromDirectory($package,$zip,[IO.Compression.CompressionLevel]::Optimal,$true)
        Write-Output $zip
    }
} finally { Pop-Location }
