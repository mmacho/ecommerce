/**
 * Production defaults.
 *
 * TODO(deploy): set apiBaseUrl to the public backend URL (HTTPS) before building on Vercel,
 * or keep it empty and add a Vercel rewrite/proxy from /api to the backend.
 * CORS on the backend must list the Vercel origin. See infra/DEPLOYMENT.md.
 */
export const environment = {
  production: true,
  apiBaseUrl: '',
};
