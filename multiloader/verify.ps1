param([switch]$FabricOnly)
$ErrorActionPreference='Stop'
$envMap=Get-Content work/env.json -Raw|ConvertFrom-Json
$cp=($envMap.common -join ';')
$outputDir=if ($env:CLOUDVIDEO_OUTPUT) { $env:CLOUDVIDEO_OUTPUT } else { 'build/compat' }
$checks=@()
foreach($ver in $envMap.versions.PSObject.Properties){
foreach($loader in @('Forge','NeoForge','Fabric')){
if($FabricOnly -and $loader -ne 'Fabric'){continue}
if($loader -eq 'Fabric' -and $ver.Name -eq '26.3'){continue}
$mc=$ver.Value[0]
if ($ver.Name -eq '1.21.11' -and $loader -eq 'Fabric') { $mc=$mc.Replace('minecraft-merged','minecraft-merged-intermediary') }
$checks+=@($ver.Name,$loader,$mc)
}}
& "$env:JAVA_HOME/bin/java.exe" "-Dcloudvideo.fabricOnly=$($FabricOnly.IsPresent)" -cp $cp multiloader/Verify.java @checks *> (Join-Path $outputDir verified.log)
Get-Content (Join-Path $outputDir verified.log)
if ($LASTEXITCODE -ne 0) { throw "Compatibility verification failed" }
if (!$FabricOnly) {
    $classes = 'work/cleanup-tests'
    foreach ($plugin in Get-ChildItem -LiteralPath $outputDir -Filter 'CloudVideo-Server-*.jar') {
        & "$env:JAVA_HOME/bin/javac.exe" -proc:none -encoding UTF-8 -cp $plugin.FullName -d $classes multiloader/tests/com/github/squi2rel/vp/CleanupTasksTest.java
        if ($LASTEXITCODE -ne 0) { throw "Cleanup test compilation failed for $plugin" }
        & "$env:JAVA_HOME/bin/java.exe" -cp "$classes;$($plugin.FullName)" com.github.squi2rel.vp.CleanupTasksTest
        if ($LASTEXITCODE -ne 0) { throw "Cleanup test failed for $plugin" }
    }
}
$hashes = Get-ChildItem -LiteralPath $outputDir -Filter '*.jar' | Sort-Object Name | ForEach-Object {
    (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant() + '  ' + $_.Name
}
$hashes | Set-Content -LiteralPath (Join-Path $outputDir SHA256SUMS.txt) -Encoding ascii
