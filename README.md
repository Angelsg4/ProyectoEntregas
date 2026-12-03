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



## Pruebas de carga con k6

El script simula a un cliente autenticado que consulta su lista de pedidos
y abre el detalle de uno de ellos.

| Operación | Comprobación |
|---|---|
| `GET /api/pedidos` | La API devuelve HTTP `200`. |
| `GET /api/pedidos/{id}` | La API devuelve HTTP `200` y el ID de la respuesta coincide con el solicitado. |

La prueba exige que el 100 % de las comprobaciones se cumpla.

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

Con Entregas360 corriendo en Docker y k6 instalado, inicia sesión como cliente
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