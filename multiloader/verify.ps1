$ErrorActionPreference='Stop'
$envMap=Get-Content work/env.json -Raw|ConvertFrom-Json
$cp=($envMap.common -join ';')
$checks=@()
foreach($ver in $envMap.versions.PSObject.Properties){
foreach($loader in @('Forge','NeoForge','Fabric')){
if($loader -eq 'Fabric' -and $ver.Name -in '1.21.11','26.2','26.3'){continue}
$mc=$ver.Value[0]
$checks+=@($ver.Name,$loader,$mc)
}}
& "$env:JAVA_HOME/bin/java.exe" -cp $cp multiloader/Verify.java @checks *> work/verified.log
Get-Content work/verified.log
if ($LASTEXITCODE -ne 0) { throw "兼容性校验失败" }
$hashes = Get-ChildItem -LiteralPath build/compat -Filter '*.jar' | Sort-Object Name | ForEach-Object {
    (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant() + '  ' + $_.Name
}
$hashes | Set-Content -LiteralPath build/compat/SHA256SUMS.txt -Encoding ascii
