$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8081'
function Mostrar($obj) { $obj | ConvertTo-Json -Depth 10 }
function Probar-Cache($ruta, $ttl) {
    $primera = Invoke-RestMethod "$base$ruta"
    $segunda = Invoke-RestMethod "$base$ruta"
    Mostrar $primera; Mostrar $segunda
    if ($primera.fuente -ne 'BASE DE DATOS' -or $segunda.fuente -ne 'CACHE Redis' -or $segunda.ttlSegundos -ne $ttl) { throw "Fallo de cache: $ruta" }
}
foreach ($ruta in @('/catalogo/health','/prestamos/health','/miembros/health')) { Mostrar (Invoke-RestMethod "$base$ruta") }
$uid = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds().ToString()
$libro = Invoke-RestMethod "$base/libros" -Method Post -ContentType 'application/json' -Body (@{isbn="ISBN-$uid"; titulo='Libro de prueba'; autor='Autor de prueba'; genero='Novela'; anioPublicacion=2026; disponible=$true; copiasTotales=5; copiasDisponibles=3} | ConvertTo-Json)
Mostrar $libro
Probar-Cache "/libros/$($libro.isbn)" 60
$miembro = Invoke-RestMethod "$base/miembros" -Method Post -ContentType 'application/json' -Body (@{nombre='Carla Prueba'; email="carla$uid@example.com"; tipoMiembro='ESTUDIANTE'} | ConvertTo-Json)
Mostrar $miembro
Probar-Cache "/miembros/$($miembro.id)" 120
$prestamo = Invoke-RestMethod "$base/prestamos" -Method Post -ContentType 'application/json' -Body (@{isbn=$libro.isbn; miembroId=$miembro.id} | ConvertTo-Json)
Mostrar $prestamo
Probar-Cache "/prestamos/$($prestamo.id)" 60
Mostrar (Invoke-RestMethod "$base/prestamos/$($prestamo.id)/devolver" -Method Put)
$devuelto = Invoke-RestMethod "$base/prestamos/$($prestamo.id)"
Mostrar $devuelto
if ($devuelto.data.estado -ne 'DEVUELTO' -or $devuelto.fuente -ne 'BASE DE DATOS') { throw 'Fallo de devolucion o invalidacion' }
Write-Host 'Pruebas completadas.'
