[CmdletBinding()]
param([Parameter(Mandatory=$true)][string]$Sdk,[string]$Jdk=$env:JAVA_HOME)
$ErrorActionPreference='Stop'
if(!$Jdk){$Jdk=Split-Path -Parent (Split-Path -Parent (Get-Command javac.exe).Source)}
$javac=Join-Path $Jdk 'bin/javac.exe'
$jar=Join-Path $Jdk 'bin/jar.exe'
$api=Join-Path $Sdk 'lib/net_rim_api.jar'
$pre=Join-Path $Sdk 'bin/preverify.exe'
foreach($file in $javac,$jar,$api,$pre){if(!(Test-Path -LiteralPath $file -PathType Leaf)){throw "Missing $file"}}
$base=Join-Path $PSScriptRoot ('build/'+[DateTime]::UtcNow.ToString('yyyyMMdd-HHmmssfff'))
$classes=Join-Path $base 'classes'
$verified=Join-Path $base 'verified'
New-Item -ItemType Directory -Path $classes,$verified | Out-Null
$src=@(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src/com/bbwolf') -File -Filter '*.java'|ForEach-Object FullName)
& $javac -source 1.4 -target 1.4 -encoding UTF-8 -bootclasspath $api -d $classes $src
if($LASTEXITCODE){throw 'BBOS compile failed'}
& $pre -classpath $api -d $verified $classes
if($LASTEXITCODE){throw 'Preverify failed'}
$fields=@('MIDlet-Name: Wolfenstein 3D','MIDlet-Version: 0.7.0','MIDlet-Vendor: BBWolf','MIDlet-1: Wolf3D, , com.bbwolf.Wolf','MicroEdition-Configuration: CLDC-1.1','MicroEdition-Profile: MIDP-2.0')
$manifest=Join-Path $base 'MANIFEST.MF'
(@('Manifest-Version: 1.0')+$fields+@(''))|Set-Content -LiteralPath $manifest -Encoding ascii
$mid=Join-Path $base 'Wolf3D.jar'
& $jar cfm $mid $manifest -C $verified .
if($LASTEXITCODE){throw 'JAR creation failed'}
$fields+@('MIDlet-Jar-URL: Wolf3D.jar',('MIDlet-Jar-Size: '+(Get-Item -LiteralPath $mid).Length)) | Set-Content -LiteralPath (Join-Path $base 'Wolf3D.jad') -Encoding ascii
Write-Output "BUILD $base"

$java=Join-Path $Jdk 'bin/java.exe'
$rapc=Join-Path $Sdk 'bin/rapc.jar'
$cod=Join-Path $base 'cod'
New-Item -ItemType Directory -Path $cod | Out-Null
Copy-Item -LiteralPath $mid,(Join-Path $base 'Wolf3D.jad') -Destination $cod
Push-Location -LiteralPath $cod
try {
    & $java -Xmx256m -jar $rapc "import=$api" 'codename=Wolf3D' '-midlet' 'jad=Wolf3D.jad' 'Wolf3D.jar'
    if($LASTEXITCODE){throw 'COD packaging failed'}
} finally {Pop-Location}
function Add-WolfCodMetadata([string]$c) {
    $file=Join-Path $c 'Wolf3D.cod'
    $bytes=[IO.File]::ReadAllBytes($file)
    if($bytes.Length -lt 16 -or [BitConverter]::ToUInt32($bytes,0) -ne [uint32]4294951134){throw 'Expected a single-module BlackBerry COD'}
    $sha=((Get-FileHash -LiteralPath $file -Algorithm SHA1).Hash.ToLowerInvariant() -replace '(..)','$1 ').Trim()
    $jad=Join-Path $c 'Wolf3D.jad'
    $lines=@(Get-Content -LiteralPath (Join-Path (Split-Path -Parent $c) 'Wolf3D.jad'))+
      @('RIM-COD-Module-Name: Wolf3D','RIM-MIDlet-Flags-1: 0','RIM-COD-URL: Wolf3D.cod',('RIM-COD-Size: '+$bytes.Length),('RIM-COD-SHA1: '+$sha))
    $lines | Set-Content -LiteralPath $jad -Encoding ascii
}
Add-WolfCodMetadata $cod
Write-Output "COD $cod"