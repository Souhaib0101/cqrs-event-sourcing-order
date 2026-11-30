import Keycloak from 'keycloak-js';

export const keycloak = new Keycloak({ url: 'http://localhost:8280', realm: 'orders', clientId: 'orders-ui' });
export const signIn = () => keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
export const signOut = () => keycloak.logout({ redirectUri: `${location.origin}/` });

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

export async function request(path, method = 'GET', data) {
  try {
    await keycloak.updateToken(30);
  } catch {
    throw new ApiError(401, 'Session expirée. Rechargez la page pour vous reconnecter.');
  }
  const headers = { Authorization: `Bearer ${keycloak.token}` };
  if (data !== undefined) headers['Content-Type'] = 'application/json';
  const response = await fetch(`/api${path}`, {
    method, headers, body: data === undefined ? undefined : JSON.stringify(data),
    signal: AbortSignal.timeout(100_000),
  });
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    throw new ApiError(response.status, problem.detail || problem.message || `Requête refusée (${response.status}).`);
  }
  return response.json();
}

export async function awaitProjection(path, visible = () => true) {
  for (let attempt = 0; attempt < 12; attempt++) {
    try {
      const resource = await request(path);
      if (visible(resource)) return true;
    } catch (error) {
      if (error.status !== 404 && error.status !== 503) throw error;
    }
    await new Promise(resolve => setTimeout(resolve, 550));
  }
  return false;
}
