# DarkRitual Underground Network · Gestión de Eventos

Demo de las preguntas 3 y 4. Un organizador registra un evento privado. Antes de guardar el evento, el microservicio consulta en Kong cuánto aforo admite el recinto. El dummy de Recintos devuelve ese dato y el dominio decide si acepta el registro.

| Servicio | Función | Dirección desde Windows |
|---|---|---|
| `eventos` | Java 21 y Spring Boot. Autentica con JWT, valida el aforo y guarda el evento. | `http://127.0.0.1:8080` |
| `kong` | Enruta `GET /venues/{id}` a Recintos. | `http://127.0.0.1:8000` |
| `recintos-mock` | Nginx sirve JSON estático. R01 admite 100 personas y R02 admite 40. | Red interna de Compose |
| `postgres` | PostgreSQL guarda los eventos en el volumen `postgres-data`. | Red interna de Compose |

## Levantar en Docker Desktop

Abre Docker Desktop con contenedores Linux. Extrae el ZIP y abre en VS Code la carpeta que contiene `compose.yaml`. Ejecuta desde PowerShell:

```powershell
docker compose version
docker compose config --quiet
docker compose up -d --build --wait --wait-timeout 180
docker compose ps
```

Docker descarga las imágenes y compila el proyecto en el primer arranque. Java, Maven y PostgreSQL se ejecutan dentro de los contenedores. Si el puerto 8080 u 8000 ya está ocupado, antes de levantar asigna un puerto libre, por ejemplo `$env:EVENTS_PORT = '8085'` o `$env:KONG_PORT = '8005'`, y ajusta las URLs de los comandos.

## Validación automática desde PowerShell

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\validar.ps1
```

Si usas otros puertos, pasa `-EventosUrl http://127.0.0.1:8085 -KongUrl http://127.0.0.1:8005` al script. La ejecución registra un evento de demostración. Puedes repetirla para generar un evento con un ID nuevo.

| Prueba | Resultado esperado |
|---|---|
| Consultar el recinto R01 en Kong | HTTP 200 y `capacidadMaxima: 100` |
| Enviar el registro sin JWT | HTTP 401 |
| Registrar 80 personas en R01 con JWT | HTTP 201 e ID del evento |
| Consultar el evento con ese ID | HTTP 200 y datos guardados |
| Intentar registrar 120 personas en R01 | HTTP 422 |
| Intentar registrar un evento con R99 | HTTP 404 |

## Validación manual para tomar capturas

### Pregunta 3 · JWT, registro y lectura desde PostgreSQL

Genera un JWT de demostración válido por una hora, y úsalo en los endpoints de Eventos:

```powershell
$token = (docker compose exec -T eventos java -cp /app/demo DemoToken).Trim()
$headers = @{ Authorization = "Bearer $token" }

$evento = @{
    title = 'Darkwave Night'
    startsAt = (Get-Date).AddDays(30).ToString('yyyy-MM-ddTHH:mm:sszzz')
    venueId = 'R01'
    requestedCapacity = 80
}

$creado = Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:8080/api/v1/events' -Headers $headers -ContentType 'application/json' -Body ($evento | ConvertTo-Json)
$creado | ConvertTo-Json
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/v1/events/$($creado.id)" -Headers $headers
```

En Postman, configura **Authorization → Bearer Token**, pega `$token` y envía este JSON como **Body → raw → JSON** a `POST http://127.0.0.1:8080/api/v1/events`:

```json
{
  "title": "Darkwave Night",
  "startsAt": "2027-11-08T22:00:00-05:00",
  "venueId": "R01",
  "requestedCapacity": 80
}
```

Puedes consultar también los registros directamente en PostgreSQL:

```powershell
docker compose exec -T postgres psql -U darkritual -d darkritual -c "SELECT id, title, venue_id, requested_capacity, venue_capacity FROM eventos ORDER BY starts_at;"
```

### Pregunta 4 · Consulta al dummy a través de Kong

```powershell
curl.exe -i http://127.0.0.1:8000/venues/R01

$evento.requestedCapacity = 120
try {
    Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:8080/api/v1/events' -Headers $headers -ContentType 'application/json' -Body ($evento | ConvertTo-Json)
} catch {
    [int]$_.Exception.Response.StatusCode
    $_.ErrorDetails.Message
}

docker compose logs --tail 30 eventos kong recintos-mock
```

La primera consulta muestra los datos ficticios publicados por el gateway. La segunda provoca otra consulta desde Eventos y devuelve HTTP 422. Para la evidencia, captura `gateway/kong.yml`, el `422` en Postman o PowerShell y las líneas que muestran `GET /venues/R01` en Kong y Recintos. Los logs de Eventos muestran el aforo que recibió.

## Código para explicar DDD e integración

| Archivo | Qué muestra |
|---|---|
| `eventos/src/main/java/com/darkritual/eventos/domain/Event.java` | El dominio aplica la regla de aforo y guarda como parte del evento la capacidad consultada al registrarlo. |
| `eventos/src/main/java/com/darkritual/eventos/application/EventService.java` | El caso de uso coordina la consulta, la validación y el guardado. |
| `eventos/src/main/java/com/darkritual/eventos/infrastructure/KongVenueClient.java` | El cliente HTTP llama a Kong mediante `VENUES_BASE_URL`. |
| `eventos/src/main/java/com/darkritual/eventos/infrastructure/PostgresEventRepository.java` | Implementa el repositorio de eventos en PostgreSQL. |
| `eventos/src/main/java/com/darkritual/eventos/infrastructure/SecurityConfig.java` | Valida la firma HS256, el emisor, la audiencia y la expiración del JWT. |
| `gateway/kong.yml` y `recintos-mock/venues/R01.json` | Configuración declarativa de Kong y datos del servicio ficticio. |

El generador de JWT y las credenciales predeterminadas están pensados para la demo local. Compose publica los puertos de Eventos y Kong en `127.0.0.1`.

Para detener los contenedores y conservar los eventos registrados:

```powershell
docker compose down
```
## Postman test + token + requests

```
docker compose exec -T eventos java -cp /app/demo DemoToken

http://127.0.0.1:8080/api/v1/events

{
  "title": "Darkwave Night",
  "startsAt": "2027-11-08T22:00:00-05:00",
  "venueId": "R01",
  "requestedCapacity": 800
}

http://127.0.0.1:8000/venues/R01

```