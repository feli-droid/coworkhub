# Escenario 13: dos solicitudes SIMULTÁNEAS para la misma sala y horario.
# Resultado esperado: una 201 y la otra 409 (RN-01).
# Uso (con la API corriendo):  powershell -ExecutionPolicy Bypass -File docs\escenario13.ps1

$base = "http://localhost:8080"

$login = Invoke-RestMethod -Method Post -Uri "$base/auth/login" -ContentType "application/json" `
    -Body '{"usuario":"recepcion","contrasena":"recepcion123"}'

$fecha = (Get-Date).AddDays(25).ToString("yyyy-MM-dd")
$cuerpo = "{""salaId"":4,""miembroId"":5,""inicio"":""${fecha}T14:00:00"",""fin"":""${fecha}T15:00:00"",""asistentes"":2,""servicios"":[]}"

Add-Type -AssemblyName System.Net.Http
$cliente = New-Object System.Net.Http.HttpClient
$cliente.DefaultRequestHeaders.Authorization =
    New-Object System.Net.Http.Headers.AuthenticationHeaderValue("Bearer", $login.token)

# Las dos salen sin esperar respuesta de la otra
$tareas = @()
foreach ($i in 1..2) {
    $contenido = New-Object System.Net.Http.StringContent($cuerpo, [System.Text.Encoding]::UTF8, "application/json")
    $tareas += $cliente.PostAsync("$base/api/reservas", $contenido)
}
[System.Threading.Tasks.Task]::WaitAll([System.Threading.Tasks.Task[]]$tareas)

Write-Host "Sala 4, $fecha 14:00-15:00"
foreach ($t in $tareas) {
    $r = $t.Result
    Write-Host ("{0} -> {1}" -f [int]$r.StatusCode, $r.Content.ReadAsStringAsync().Result)
}