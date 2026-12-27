module.exports = {
  '/api': {
    target: 'http://localhost:8088',
    secure: false,
    changeOrigin: true,
    configure: (proxy) => {
      proxy.on('proxyReq', (proxyReq) => {
        proxyReq.removeHeader('origin');
      });
    },
  },
  '/docs': {
    target: 'http://localhost:8088',
    secure: false,
    changeOrigin: true,
  },
  '/keycloak': {
    target: 'http://localhost:8089',
    secure: false,
    changeOrigin: true,
    pathRewrite: {
      '^/keycloak': '',
    },
    configure: (proxy) => {
      proxy.on('proxyReq', (proxyReq) => {
        // Keycloak rejette les requêtes avec Origin: http://localhost:4200
        // si webOrigins du client "gateway" est vide dans TravelMate-realm.json
        proxyReq.removeHeader('origin');
        proxyReq.removeHeader('referer');
      });
    },
  },
};
