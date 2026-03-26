Write-Host "Running DemoApp..."
java -cp "target/classes" aus.sem_proj_1.app.DemoApp
Write-Host "Press any key to continue..."
$Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")