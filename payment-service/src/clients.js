/** A call to another service failed; `status` is what it answered. */
export class UpstreamError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

async function request(url, { method = 'GET', token, body } = {}) {
  const response = await fetch(url, {
    method,
    signal: AbortSignal.timeout(5000),
    headers: {
      ...(token && { authorization: `Bearer ${token}` }),
      ...(body && { 'content-type': 'application/json' }),
    },
    body: body && JSON.stringify(body),
  });
  if (!response.ok) {
    throw new UpstreamError(response.status, `${method} ${new URL(url).pathname} answered ${response.status}`);
  }
  return response.status === 204 ? null : response.json();
}

/** Signs in as this service, and reuses the token until shortly before it runs out. */
export function serviceToken({ tokenUrl, clientId, clientSecret }) {
  let cached;
  return async () => {
    if (!cached || Date.now() > cached.until) {
      const response = await fetch(tokenUrl, {
        method: 'POST',
        signal: AbortSignal.timeout(5000),
        body: new URLSearchParams({
          grant_type: 'client_credentials', client_id: clientId, client_secret: clientSecret,
        }),
      });
      if (!response.ok) {
        throw new UpstreamError(response.status, 'The service could not sign in');
      }
      const { access_token: token, expires_in: seconds } = await response.json();
      cached = { token, until: Date.now() + (seconds - 30) * 1000 };
    }
    return cached.token;
  };
}

export const orderClient = (baseUrl, asService) => ({
  // With the buyer's own token, so the order service decides whether they may see it.
  get: (orderId, userToken) => request(`${baseUrl}/orders/${orderId}`, { token: userToken }),
  markPaid: async (orderId, paymentId) => request(`${baseUrl}/internal/orders/${orderId}/paid`,
    { method: 'POST', token: await asService(), body: { paymentId } }),
});

export const subscriptionClient = (baseUrl, asService) => ({
  plans: () => request(`${baseUrl}/subscriptions/plans`),
  activate: async (userId, plan, paymentId) => request(`${baseUrl}/internal/subscriptions`,
    { method: 'POST', token: await asService(), body: { userId, plan, paymentId } }),
});
