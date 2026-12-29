/**
 * Development defaults. The production configuration is swapped by angular.json
 * (fileReplacements) so deployments never point to localhost.
 */
export const environment = {
  production: false,
  apiBaseUrl: 'http://localhost:8080',
  version: '1.0.1',
  e2eAuthEnabled: false,
  logto: {
    endpoint: 'https://w5y11l.logto.app/',
    appId: 'gikyc2gufllss6d6sqal3',
    resource: 'https://api.shopstack.local',
  },
};
