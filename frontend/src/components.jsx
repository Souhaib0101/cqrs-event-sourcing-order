import { useEffect, useState } from 'react';

export const PRODUCT_LABEL = { AVAILABLE: 'Disponible', OUT_OF_STOCK: 'Rupture', IN_PRODUCTION: 'Production', DISCONTINUED: 'Abandon' };
export const ORDER_LABEL = { CREATED: 'Créée', ACTIVATED: 'Activée', ABANDONED: 'Abandonnée', PREPARING: 'En préparation', SHIPPED: 'Expédiée', DELIVERED: 'Livrée' };
export const amount = value => new Intl.NumberFormat('fr-MA', { style: 'currency', currency: 'MAD' }).format(value);
export const day = value => new Intl.DateTimeFormat('fr-MA', { dateStyle: 'medium', timeZone: 'UTC' }).format(new Date(value));

export function Field({ label, ...props }) {
  return <label>{label}<input required {...props} /></label>;
}

export function Choice({ label, children, ...props }) {
  return <label>{label}<select required {...props}>{children}</select></label>;
}

export function Table({ columns, rows, empty = 'Aucun résultat pour le moment.' }) {
  if (rows.length === 0) return <p className="empty">{empty}</p>;
  return <div className="table-scroll"><table>
    <thead><tr>{columns.map((column, i) => <th key={i} scope="col">{column}</th>)}</tr></thead>
    <tbody>{rows.map(({ id, cells }) => <tr key={id}>{cells.map((cell, i) => <td key={i}>{cell}</td>)}</tr>)}</tbody>
  </table></div>;
}

export function usePanel(load) {
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);

  const perform = async operation => {
    setBusy(true);
    setError('');
    setNotice('');
    try {
      await operation();
    } catch (failure) {
      setError(failure.message);
    } finally {
      setBusy(false);
    }
  };
  useEffect(() => { void perform(load); }, []);
  return { busy, error, notice, setNotice, perform };
}

export function Feedback({ error, notice }) {
  return <>{error && <p role="alert" className="feedback error">{error}</p>}
    {notice && <p role="status" className="feedback">{notice}</p>}</>;
}

export function projectionNotice(projected) {
  return projected ? 'Enregistré.' : 'Écriture acceptée. La projection est encore en cours ; actualisez dans un instant.';
}
