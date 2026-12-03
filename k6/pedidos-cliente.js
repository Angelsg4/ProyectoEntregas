import http from 'k6/http';
import { check, sleep } from 'k6';
import { htmlReport } from 'https://raw.githubusercontent.com/benc-uk/k6-reporter/main/dist/bundle.js';

const token = __ENV.K6_CLIENT_TOKEN;
const pedidoId = __ENV.K6_PEDIDO_ID;

if (!pedidoId) {
  throw new Error('Define K6_PEDIDO_ID con el ID de un pedido del cliente.');
}

if (!token) {
  throw new Error('Define K6_CLIENT_TOKEN antes de ejecutar la prueba.');
}

export const options = {
  vus: 1,
  duration: '15s',
  thresholds: {
    checks: ['rate==1'],
  },
};

export default function () {
  const response = http.get('http://localhost:8080/api/pedidos', {
    headers: {
      Authorization: `Bearer ${token}`,
    },
  });

  check(response, {
    'la consulta devuelve HTTP 200': (res) => res.status === 200,
  });

  const detalle = http.get(`http://localhost:8080/api/pedidos/${pedidoId}`, {
  headers: {
    Authorization: `Bearer ${token}`,
  },
});

check(detalle, {
  'el detalle devuelve HTTP 200': (res) => res.status === 200,
  'el detalle corresponde al pedido solicitado': (res) => {
    if (res.status !== 200) return false;

    try {
      return String(res.json('id')) === pedidoId;
    } catch {
      return false;
    }
  },
});
  sleep(1);
}
export function handleSummary(data) {
  return {
    'k6/reporte-pedidos-cliente.html': htmlReport(data),
  };
}