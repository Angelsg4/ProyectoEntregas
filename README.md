# Proyecto
## Introducción

Esta es una aplicación web para gestionar pedidos de paquetería desde su registro hasta la entrega. El cliente crea un pedido y consulta su estado, el administrador asigna un repartidor, imprime reportes y puede verificar las evidencias que entrega el repartidor, y el repartidor actualiza el estado del envío y adjunta una fotografía como evidencia de entrega.

El sistema envía notificaciones por correo durante el proceso y permite generar un reporte PDF del pedido. La aplicación está desarrollada con Java y Spring Boot, usa MySQL y se ejecuta localmente con Docker Compose.

## Diagramas

### Entidad–relación

![Modelo de datos de Entregas](fotos/diagrama2.png)

### Secuencia del pedido

![Flujo de un pedido desde su registro hasta la entrega](fotos/diagrama1.png)

### Arquitectura y despliegue local

![Arquitectura de Entregas con Docker Compose](fotos/diagrama3.png)



## Cómo ejecutar el proyecto

Entregas se ejecuta localmente con Docker Compose, que levanta la aplicación y la base de datos MySQL.

### Requisitos

- JDK 17 para compilar la aplicación.
- Docker con Docker Compose. En Windows, inicia Docker Desktop antes de continuar.

### 1. Descargar el proyecto

```bash
git clone https://github.com/Angelsg4/ProyectoEntregas.git
cd ProyectoEntregas
```

Si ya descargaste el proyecto, abre una terminal en la carpeta que contiene `compose.yaml` y `gradlew.bat`.

### 2. Configurar el archivo `.env`

Crea un archivo llamado `.env` en la misma carpeta que `compose.yaml`. Usa estas variables y crea tus propias variables.

```dotenv
DB_USERNAME=
DB_PASSWORD=
MYSQL_ROOT_PASSWORD=
JWT_SECRET=
ADMIN_EMAIL=
ADMIN_PASSWORD=
SPRING_MAIL_USERNAME=
SPRING_MAIL_PASSWORD=
```

Para probar el envío de notificaciones, usa tu cuenta de Gmail y su contraseña de aplicación en las variables de correo. Mantén el `.env` con tus credenciales fuera de Git.

### 3. Compilar la aplicación

En Windows, desde PowerShell:

```powershell
.\gradlew.bat bootJar
```

En Linux:

```bash
chmod +x gradlew
./gradlew bootJar
```

El comando genera `build/libs/entregas-0.0.1-SNAPSHOT.jar`, que Docker usa para construir la imagen.

### 4. Iniciar los contenedores

```bash
docker compose up -d --build
docker compose ps
```

Cuando la aplicación esté lista, abre [http://localhost:8080](http://localhost:8080). Puedes iniciar sesión como administrador con el correo y la contraseña definidos en `ADMIN_EMAIL` y `ADMIN_PASSWORD` si es la primera vez que inicializas la base de datos.

Si la página todavía no abre, revisa el arranque de la aplicación con `docker compose logs -f app`.



## Pruebas con Postman

1. Levanta Entregas con Docker Compose siguiendo los pasos de la sección anterior.

2. Importa en Postman la [colección de Entregas](postman/Pruebas de entregas.postman_collection.json).

3. Configura `baseUrl` con el valor `http://localhost:8080` y completa las variables de credenciales que utiliza la colección con tus cuentas de prueba.

4. Abre la colección, selecciona **Run** y ejecuta las solicitudes en el orden guardado. Revisa los resultados de las pruebas en el Runner.



## Pruebas de carga con k6

El script simula a un cliente autenticado que consulta su lista de pedidos
y abre el detalle de uno de ellos.

| Operación | Comprobación |
|---|---|
| `GET /api/pedidos` | La API devuelve HTTP `200`. |
| `GET /api/pedidos/{id}` | La API devuelve HTTP `200` y el ID de la respuesta coincide con el solicitado. |


### Resultados

La corrida se realizó con **5 usuarios virtuales durante 15 segundos**.

| Métrica | Resultado |
|---|---:|
| Solicitudes HTTP | 130 |
| Fallos HTTP | 0 % |
| Comprobaciones exitosas | 100 % |
| Tiempo promedio por solicitud | 88.18 ms |
| Percentil 95 (`p95`) | 201.06 ms |

Los tiempos incluyen las solicitudes de listado y de detalle. Aproximadamente
el 95 % de las solicitudes tardó 201.06 ms o menos.

### Cómo ejecutar la prueba

Con el proyecto corriendo en Docker y k6 instalado, inicia sesión como cliente
en Postman. Obtén el JWT y elige un ID de pedido de la respuesta de
`GET /api/pedidos` de ese mismo cliente.

Desde la raíz del proyecto, ejecuta este bloque en PowerShell. Cuando se te
pida el JWT, pega solo el token, sin el prefijo `Bearer`.

```powershell
$env:K6_PEDIDO_ID = Read-Host "ID del pedido del cliente"
$jwtSeguro = Read-Host "JWT del cliente" -AsSecureString
$env:K6_CLIENT_TOKEN = [pscredential]::new('cliente', $jwtSeguro).GetNetworkCredential().Password

try {
    k6 run --vus 5 --duration 15s .\k6\pedidos-cliente.js
} finally {
    Remove-Item Env:K6_CLIENT_TOKEN, Env:K6_PEDIDO_ID
    Remove-Variable jwtSeguro
}
```

El reporte se genera en `k6/reporte-pedidos-cliente.html`. Para verlo como
página, abre el archivo en tu navegador.

- [Script de la prueba de k6](k6/pedidos-cliente.js)
- [Reporte HTML de la ejecución](k6/reporte-pedidos-cliente.html)