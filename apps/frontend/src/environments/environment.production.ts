/**
 * Production defaults.
 *
 * Uses same-origin /api requests. Vercel rewrites /api/* to the Render backend
 * (see vercel.json), so no cross-origin API calls/CORS preflight from the browser.
 * See infra/DEPLOYMENT.md.
 */
export const environment = {
  production: true,
  apiBaseUrl: '',
  version: '1.0.1',
  e2eAuthEnabled: false,
  logto: {
    endpoint: 'https://w5y11l.logto.app/',
    appId: 'gikyc2gufllss6d6sqal3',
    resource: 'https://api.shopstack.local',
  },
};
