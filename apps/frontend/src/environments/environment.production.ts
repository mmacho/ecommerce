/**
 * Production defaults.
 *
 * The public backend URL is the Render service (Neon database + Render backend).
 * CORS on the backend must list the Vercel origin. See infra/DEPLOYMENT.md.
 */
export const environment = {
  production: true,
  apiBaseUrl: 'https://shopstack-backend-5dkw.onrender.com',
  version: '1.0.1',
  e2eAuthEnabled: false,
  logto: {
    endpoint: 'https://w5y11l.logto.app/',
    appId: 'gikyc2gufllss6d6sqal3',
    resource: 'https://api.shopstack.local',
  },
};
