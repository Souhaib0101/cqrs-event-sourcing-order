import { useState } from 'react';
import { awaitProjection, request } from './api';
import { Feedback, Field, projectionNotice, Table, usePanel } from './components';

const blank = { name: '', address: '', email: '', phone: '' };

export default function Customers() {
  const [customers, setCustomers] = useState([]);
  const [contact, setContact] = useState(blank);
  const [editing, setEditing] = useState(null);
  const load = async () => setCustomers(await request('/customers'));
  const panel = usePanel(load);
  const reset = () => { setEditing(null); setContact(blank); };
  const input = key => ({ value: contact[key], onChange: e => setContact({ ...contact, [key]: e.target.value }) });

  const submit = event => {
    event.preventDefault();
    void panel.perform(async () => {
      const values = Object.fromEntries(Object.entries(contact).map(([key, value]) => [key, value.trim()]));
      const { id } = await request(editing ? `/customers/${editing}` : '/customers', editing ? 'PUT' : 'POST', values);
      reset();
      const visible = await awaitProjection(`/customers/${id}`, item => Object.keys(values).every(key => item[key] === values[key]));
      panel.setNotice(projectionNotice(visible));
      await load();
    });
  };

  return <section aria-labelledby="customers-title">
    <h2 id="customers-title">Clients</h2>
    <Feedback {...panel} />
    <div className="card">
      <h3>{editing ? 'Modifier le client' : 'Nouveau client'}</h3>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Nom" maxLength="120" {...input('name')} />
        <Field label="Adresse" maxLength="240" {...input('address')} />
        <Field label="Adresse mail" type="email" maxLength="160" {...input('email')} />
        <Field label="Téléphone" type="tel" maxLength="32" {...input('phone')} />
        <div className="actions"><button disabled={panel.busy}>Enregistrer</button>
          {editing && <button type="button" className="secondary" onClick={reset}>Annuler</button>}</div>
      </form>
    </div>
    <div className="card">
      <div className="section-head"><h3>Répertoire</h3><button className="secondary" disabled={panel.busy} onClick={() => panel.perform(load)}>Actualiser</button></div>
      <Table columns={['Nom', 'Adresse', 'Courriel', 'Téléphone', '']} rows={customers.map(({ id, name, address, email, phone }) => ({
        id, cells: [name, address, email, phone, <button className="secondary" disabled={panel.busy} onClick={() => {
          setEditing(id); setContact({ name, address, email, phone });
        }}>Modifier</button>],
      }))} />
    </div>
  </section>;
}
