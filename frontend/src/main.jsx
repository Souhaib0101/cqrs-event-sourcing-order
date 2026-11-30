import { useState } from 'react';
import { createRoot } from 'react-dom/client';
import { keycloak, signIn, signOut } from './api';
import Customers from './Customers';
import Inventory from './Inventory';
import Orders from './Orders';
import Analytics from './Analytics';
import './style.css';

const pages = [ ['Clients', Customers], ['Catalogue', Inventory], ['Commandes', Orders], ['Temps réel', Analytics] ];
const root = createRoot(document.getElementById('root'));

function App() {
  const [active, setActive] = useState(0);
  const [logoutError, setLogoutError] = useState(false);
  const Page = pages[active][1];
  return <>
    <header className="masthead"><div className="shell header-inner">
      <div><p className="eyebrow">SYSTÈME DISTRIBUÉ · CQRS</p><h1>Atelier Commandes</h1></div>
      <div className="account"><span>{keycloak.tokenParsed?.preferred_username}</span>
        <button className="secondary" onClick={() => void signOut().catch(() => setLogoutError(true))}>Se déconnecter</button></div>
    </div></header>
    <nav className="shell navigation" aria-label="Navigation principale">
      {pages.map(([title], index) => <button key={title} aria-pressed={active === index} onClick={() => setActive(index)}>{title}</button>)}
    </nav>
    <main className="shell">
      {logoutError && <p role="alert" className="feedback error">La déconnexion a échoué. Réessayez dans un instant.</p>}
      <Page />
    </main>
  </>;
}

root.render(<main className="shell"><p role="status">Connexion à l’atelier…</p></main>);
signIn().then(authenticated => {
  if (authenticated) root.render(<App />);
  else throw new Error('Non authentifié');
}).catch(() => root.render(<main className="shell">
  <h1>Atelier Commandes</h1><p role="alert">Impossible de joindre l’authentification.</p>
  <button onClick={() => location.reload()}>Réessayer</button>
</main>));
