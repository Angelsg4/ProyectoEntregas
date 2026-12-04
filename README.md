# Proyecto

## Introducción

Entregas es una aplicación web para gestionar pedidos de paquetería desde su registro hasta la entrega. El cliente registra el pedido y consulta su estado. El administrador asigna un repartidor, revisa las evidencias y genera el reporte PDF del pedido. El repartidor actualiza el estado del envío y sube una foto como evidencia de entrega.

La aplicación envía notificaciones por correo durante el proceso. Está hecha con Java y Spring Boot, usa MySQL y se ejecuta localmente con Docker Compose.

## Diagramas

### Entidad–relación

![Modelo de datos de Entregas](fotos/diagrama2.png)

### Secuencia del pedido

![Flujo de un pedido desde su registro hasta la entrega](fotos/diagrama1.png)

### Arquitectura y despliegue local

![Arquitectura de Entregas con Docker Compose](fotos/diagrama3.png)

## Cómo ejecutar el proyecto

### Requisitos

- JDK 17 para compilar la aplicación.
- Docker con Docker Compose. En Windows, abre Docker Desktop antes de iniciar el proyecto.
- Git si vas a clonar el repositorio.

### 1. Descargar el proyecto

```
git clone https://github.com/Angelsg4/ProyectoEntregas.git
cd ProyectoEntregas
```

Si ya tienes el proyecto descargado, abre la terminal en la carpeta donde está `compose.yaml`.

### 2. Configurar el archivo `.env`

Crea un archivo llamado `.env` junto a `compose.yaml` y completa los valores después de cada `=`.

```
DB_USERNAME=
DB_PASSWORD=
MYSQL_ROOT_PASSWORD=
JWT_SECRET=
ADMIN_EMAIL=
ADMIN_PASSWORD=
SPRING_MAIL_USERNAME=
SPRING_MAIL_PASSWORD=
```

Usa `entregas_app` como usuario de MySQL y define una contraseña para ese usuario y otra para `root`. Usa un valor aleatorio para `JWT_SECRET`. En las variables de correo, pon tu cuenta de Gmail y su contraseña de aplicación para probar las notificaciones. Deja el `.env` con tus credenciales fuera de Git.

### 3. Compilar la aplicación

En PowerShell, ejecuta `.\gradlew.bat bootJar`.

En Linux, ejecuta `chmod +x gradlew` y luego `./gradlew bootJar`.

La compilación genera `build/libs/entregas-0.0.1-SNAPSHOT.jar`. Docker usa ese archivo para construir la imagen de la aplicación.

### 4. Iniciar los contenedores

```
docker compose up -d --build
docker compose ps
```

Cuando arranque la aplicación, abre [http://localhost:8080](http://localhost:8080). Si la cuenta de administrador se acaba de crear, entra con `ADMIN_EMAIL` y `ADMIN_PASSWORD`. Si la cuenta ya existía, usa la contraseña con la que se creó.

Si la página no abre, revisa el arranque con `docker compose logs -f app`. Para detener la aplicación y MySQL, ejecuta `docker compose down`.

## Pruebas con Postman

1. Inicia el proyecto con Docker Compose.
2. Importa la [colección de Entregas](postman/Pruebas%20de%20entregas.postman_collection.json).
3. Configura `baseUrl` con `http://localhost:8080` y llena las variables de credenciales con tus cuentas de prueba.
4. Abre la colección, selecciona Run y ejecuta las solicitudes en el orden guardado. Los resultados aparecen en el Runner de Postman.

## Pruebas de carga con k6

La prueba simula a un cliente que consulta sus pedidos y abre el detalle de uno de ellos. Comprueba que `GET /api/pedidos` y `GET /api/pedidos/{id}` devuelvan HTTP `200`. En el detalle también verifica que el ID de la respuesta coincida con el solicitado.

### Resultados

La prueba se ejecutó con 5 usuarios virtuales durante 15 segundos. Se hicieron 130 solicitudes, sin fallos HTTP y con el 100 % de las comprobaciones exitosas.

El tiempo promedio fue de 88.18 ms por solicitud y el percentil 95 fue de 201.06 ms. Aproximadamente el 95 % de las solicitudes tardó 201.06 ms o menos. Estas cifras incluyen las consultas de listado y de detalle.

### Cómo ejecutar la prueba

Con la aplicación corriendo y k6 instalado, inicia sesión como cliente en Postman. Copia el JWT y toma de `GET /api/pedidos` el ID de un pedido de esa misma cuenta.

Abre PowerShell en la carpeta del proyecto y ejecuta lo siguiente. Al ingresar el JWT, pega el token sin el prefijo `Bearer`.

```powershell
$env:K6_PEDIDO_ID = Read-Host "ID del pedido"
$jwt = Read-Host "JWT del cliente" -AsSecureString
$env:K6_CLIENT_TOKEN = [pscredential]::new('cliente', $jwt).GetNetworkCredential().Password
k6 run --vus 5 --duration 15s .\k6\pedidos-cliente.js
Remove-Item Env:K6_CLIENT_TOKEN, Env:K6_PEDIDO_ID
Remove-Variable jwt
```

El script guarda el reporte en `k6/reporte-pedidos-cliente.html`. Abre el archivo en el navegador para ver los resultados.

- [Script de la prueba de k6](k6/pedidos-cliente.js)
- [Reporte HTML de la ejecución](k6/reporte-pedidos-cliente.html)