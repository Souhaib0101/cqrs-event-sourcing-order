import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { resolve } from 'node:path';
import { setTimeout as sleep } from 'node:timers/promises';
import { pathToFileURL } from 'node:url';

export async function smoke(origin, token) {
  assert.ok(token, 'Set ORDERS_TOKEN to a valid Keycloak access token for orders-api.');
  const base = new URL('/api/', origin);
  const suffix = randomUUID().slice(0, 8);

  async function call(path, { method = 'GET', body, authorized = true } = {}) {
    const headers = new Headers();
    if (authorized) headers.set('Authorization', `Bearer ${token}`);
    if (body !== undefined) headers.set('Content-Type', 'application/json');
    return fetch(new URL(path, base), {
      method, headers, body: JSON.stringify(body), signal: AbortSignal.timeout(20_000),
    });
  }

  async function expectStatus(path, status, options) {
    const result = await call(path, options);
    const body = await result.text();
    assert.equal(result.status, status, `${path}: ${body}`);
    return body && status >= 200 && status < 300 ? JSON.parse(body) : undefined;
  }

  async function projected(path, match = () => true) {
    const deadline = Date.now() + 25_000;
    do {
      const response = await call(path);
      if (response.ok) {
        const value = await response.json();
        if (match(value)) return value;
      } else if (![404, 503].includes(response.status)) {
        throw new Error(`${path}: HTTP ${response.status} ${await response.text()}`);
      } else {
        await response.arrayBuffer();
      }
      await sleep(500);
    } while (Date.now() < deadline);
    throw new Error(`Projection not visible: ${path}`);
  }

  const post = (path, body, status = 202) => expectStatus(path, status, { method: 'POST', body });
  await expectStatus('customers', 401, { authorized: false });
  const { id: customerId } = await post('customers', {
    name: `Client de test ${suffix}`, address: 'Rabat', email: `customer-${suffix}@example.test`, phone: '0600000001',
  });
  await projected(`customers/${customerId}`);
  const { id: categoryId } = await post('inventory/categories', { name: `Mobilier ${suffix}`, description: 'Catégorie de test' });
  await projected(`inventory/categories/${categoryId}`);
  const { id: productId } = await post('inventory/products', {
    categoryId, name: `Chaise ${suffix}`, price: 19.99, stock: 4, status: 'AVAILABLE',
  });
  await projected(`inventory/products/${productId}`);

  const deliveryDate = new Date(Date.now() + 86_400_000).toISOString().slice(0, 10);
  const request = { customerId, deliveryDate, deliveryAddress: 'Rabat', lines: [{ productId, quantity: 3, discount: 10 }] };
  await post('orders', { ...request, deliveryDate: '2000-01-01' }, 400);
  await post('orders', { ...request, lines: [{ productId, quantity: 5 }] }, 409);
  const analyticsPath = 'analytics/windows?limit=100';
  const before = new Map((await projected(analyticsPath)).map(window => [Date.parse(window.start), window]));
  const { id } = await post('orders', request);
  const { order, lines } = await projected(`orders/${id}`);
  assert.equal(order.status, 'CREATED');
  assert.equal(order.total, 53.97);
  assert.equal(lines.length, 1);
  assert.equal(lines[0].unitPrice, 19.99);
  const transition = (status, httpStatus = 202) => expectStatus(`orders/${id}/status`, httpStatus, {
    method: 'PATCH', body: { status },
  });
  await transition('DELIVERED', 409);
  for (const status of ['ACTIVATED', 'PREPARING', 'SHIPPED', 'DELIVERED']) await transition(status);
  await projected(`orders/${id}`, result => result.order.status === 'DELIVERED');

  const start = Math.floor(Date.parse(order.orderedAt) / 5000) * 5000;
  const previous = before.get(start);
  const previousCents = Math.round((previous?.total ?? 0) * 100);
  const found = windows => windows.find(window => Date.parse(window.start) === start
    && window.count > (previous?.count ?? 0) && Math.round(window.total * 100) - previousCents >= 5397);
  const window = found(await projected(analyticsPath, found));
  assert.equal(Date.parse(window.end), start + 5000);
  console.log(`Smoke test passed: customer, inventory, order ${id}, lifecycle and Kafka Streams.`);
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  smoke(process.env.ORDERS_URL ?? 'http://localhost:8088', process.env.ORDERS_TOKEN).catch(error => {
    console.error(error.message);
    process.exitCode = 1;
  });
}
