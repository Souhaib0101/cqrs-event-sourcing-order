import { useState } from 'react';
import { awaitProjection, request } from './api';
import { amount, Choice, day, Feedback, Field, ORDER_LABEL, projectionNotice, Table, usePanel } from './components';

const nextStatuses = { CREATED: ['ACTIVATED', 'ABANDONED'], ACTIVATED: ['PREPARING', 'ABANDONED'],
  PREPARING: ['SHIPPED'], SHIPPED: ['DELIVERED'], ABANDONED: [], DELIVERED: [] };
const blankLine = () => ({ key: crypto.randomUUID(), productId: '', quantity: '1', discount: '' });
const today = () => new Date().toISOString().slice(0, 10);

export default function Orders() {
  const [orders, setOrders] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [products, setProducts] = useState([]);
  const [customerId, setCustomerId] = useState('');
  const [lines, setLines] = useState(() => [blankLine()]);
  const [details, setDetails] = useState(null);
  const loadOrders = async () => setOrders(await request('/orders'));
  const load = async () => {
    const [nextCustomers, nextProducts] = await Promise.all([request('/customers'), request('/inventory/products'), loadOrders()]);
    setCustomers(nextCustomers);
    setProducts(nextProducts);
  };
  const panel = usePanel(load);
  const available = products.filter(product => product.status === 'AVAILABLE' && product.stock > 0);
  const showOrder = async id => setDetails(await request(`/orders/${id}`));
  const changeLine = (key, field, value) => setLines(current => current.map(line => line.key === key ? { ...line, [field]: value } : line));
  const customerName = id => customers.find(customer => customer.id === id)?.name ?? id;

  const submit = event => {
    event.preventDefault();
    const form = event.currentTarget;
    const data = Object.fromEntries(new FormData(form));
    data.customerId = customerId;
    data.lines = lines.map(line => ({ productId: line.productId, quantity: Number(line.quantity), discount: Number(line.discount) }));
    void panel.perform(async () => {
      const { id } = await request('/orders', 'POST', data);
      form.reset(); setCustomerId(''); setLines([blankLine()]);
      const visible = await awaitProjection(`/orders/${id}`);
      panel.setNotice(projectionNotice(visible));
      if (visible) await showOrder(id);
      await loadOrders();
    });
  };

  const moveTo = status => panel.perform(async () => {
    const id = details.order.id;
    await request(`/orders/${id}/status`, 'PATCH', { status });
    panel.setNotice(projectionNotice(await awaitProjection(`/orders/${id}`, item => item.order.status === status)));
    await Promise.all([showOrder(id), loadOrders()]);
  });

  return <section aria-labelledby="orders-title">
    <h2 id="orders-title">Commandes</h2>
    <Feedback {...panel} />
    <div className="card">
      <h3>Nouvelle commande</h3>
      {(!customers.length || !available.length) && <p className="empty">Ajoutez d’abord un client et un produit disponible.</p>}
      <form className="form-grid" onSubmit={submit}>
        <Choice label="Client" value={customerId} onChange={event => setCustomerId(event.target.value)}>
          <option value="">Choisir</option>{customers.map(({ id, name }) => <option key={id} value={id}>{name}</option>)}
        </Choice>
        <Field label="Date de livraison" name="deliveryDate" type="date" min={today()} defaultValue={today()} />
        <Field label="Adresse de livraison" name="deliveryAddress" maxLength="240" />
        <fieldset>
          <legend>Lignes de commande</legend>
          {lines.map((line, index) => <div key={line.key} className="order-line">
            <Choice label={`Produit ${index + 1}`} value={line.productId} onChange={e => changeLine(line.key, 'productId', e.target.value)}>
              <option value="">Choisir</option>
              {available.filter(product => product.id === line.productId || !lines.some(other => other.productId === product.id))
                .map(product => <option key={product.id} value={product.id}>{product.name} · {amount(product.price)}</option>)}
            </Choice>
            <Field label="Quantité" type="number" min="1" max={Math.min(10000, available.find(p => p.id === line.productId)?.stock ?? 10000)}
              value={line.quantity} onChange={e => changeLine(line.key, 'quantity', e.target.value)} />
            <Field label="Remise (%)" type="number" min="0" max="100" step="0.01" required={false}
              value={line.discount} onChange={e => changeLine(line.key, 'discount', e.target.value)} />
            <button type="button" className="secondary" disabled={lines.length < 2}
              aria-label={`Retirer la ligne ${index + 1}`} onClick={() => setLines(lines.filter(item => item.key !== line.key))}>Retirer</button>
          </div>)}
          <button type="button" className="secondary" disabled={lines.length >= Math.min(20, available.length)}
            onClick={() => setLines([...lines, blankLine()])}>Ajouter une ligne</button>
        </fieldset>
        <div className="actions"><button disabled={panel.busy || !customers.length || !available.length}>Créer la commande</button></div>
      </form>
    </div>
    {details && <div className="card">
      <div className="section-head"><h3>Commande {details.order.id.slice(0, 8)}</h3>
        <button className="secondary" onClick={() => setDetails(null)}>Fermer</button></div>
      <p>{customerName(details.order.customerId)} · {details.order.deliveryAddress} · Livraison {day(details.order.deliveryDate)}</p>
      <Table columns={['Produit', 'Quantité', 'Prix unitaire', 'Remise', 'Sous-total']} rows={details.lines.map(line => ({
        id: line.id, cells: [products.find(p => p.id === line.productId)?.name ?? line.productId, line.quantity,
          amount(line.unitPrice), `${line.discount} %`, amount(line.total)],
      }))} />
      <p className="total">Total : {amount(details.order.total)} · {ORDER_LABEL[details.order.status]}</p>
      <div className="actions">{nextStatuses[details.order.status].map(status => <button key={status} disabled={panel.busy}
        onClick={() => moveTo(status)}>{ORDER_LABEL[status]}</button>)}</div>
    </div>}
    <div className="card">
      <div className="section-head"><h3>Journal des commandes</h3><button className="secondary" disabled={panel.busy} onClick={() => panel.perform(load)}>Actualiser</button></div>
      <Table columns={['Réf.', 'Client', 'Date', 'Statut', 'Total', '']} rows={orders.map(order => ({ id: order.id,
        cells: [order.id.slice(0, 8), customerName(order.customerId), day(order.orderedAt),
          <span className="tag">{ORDER_LABEL[order.status]}</span>, amount(order.total),
          <button className="secondary" disabled={panel.busy} onClick={() => panel.perform(() => showOrder(order.id))}>Détails</button>],
      }))} />
    </div>
  </section>;
}
