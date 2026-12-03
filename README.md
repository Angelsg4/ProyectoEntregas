## Pruebas de carga con k6

Se probó la consulta autenticada `GET /api/pedidos` con 5 usuarios
virtuales durante 15 segundos. Las 70 solicitudes devolvieron HTTP 200,
con 0 % de fallos HTTP y un p95 de 232.17 ms.

- [Script de la prueba](k6/pedidos-cliente.js)
- [Reporte HTML de la ejecución](k6/reporte-pedidos-cliente.html)

Para repetir la prueba, levanta Entregas360 con Docker, inicia sesión
como cliente y configura el JWT en la variable de entorno
`K6_CLIENT_TOKEN`. Desde la raíz del proyecto, ejecuta:

```powershell
k6 run --vus 5 --duration 15s .\k6\pedidos-cliente.js


