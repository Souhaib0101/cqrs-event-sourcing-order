import { useEffect, useState } from 'react';
import { request } from './api';
import { amount, Feedback, Table } from './components';

const clock = new Intl.DateTimeFormat('fr-MA', { timeStyle: 'medium' });

export default function Analytics() {
  const [windows, setWindows] = useState([]);
  const [error, setError] = useState('');
  const [updated, setUpdated] = useState(null);

  useEffect(() => {
    let stopped = false;
    let timer;
    async function refresh() {
      try {
        const data = await request('/analytics/windows?limit=20');
        if (!stopped) { setWindows(data); setUpdated(new Date()); setError(''); }
      } catch (failure) {
        if (!stopped) setError(failure.message);
      }
      if (!stopped) timer = setTimeout(refresh, 2500);
    }
    void refresh();
    return () => { stopped = true; clearTimeout(timer); };
  }, []);

  return <section aria-labelledby="analytics-title">
    <h2 id="analytics-title">Analyse en temps réel</h2>
    <Feedback error={error} />
    <div className="card">
      <div className="section-head"><h3>Fenêtres de 5 secondes</h3>
        <span className="tag">{updated ? `Mis à jour à ${clock.format(updated)}` : 'Connexion…'}</span></div>
      <p className="muted">Commandes créées, après remise. Les fenêtres vides ne sont pas affichées.</p>
      <Table columns={['Début', 'Fin', 'Commandes', 'Total']} empty="Créez une commande pour alimenter le flux." rows={windows.map(window => ({
        id: window.start, cells: [clock.format(new Date(window.start)), clock.format(new Date(window.end)), window.count, amount(window.total)],
      }))} />
    </div>
  </section>;
}
