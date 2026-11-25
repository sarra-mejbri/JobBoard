const app = require('./app');
const { createEurekaClient } = require('./eureka');

// Port lu depuis la variable d'environnement PORT -> plusieurs instances possibles
const PORT = process.env.PORT || 8083;

const server = app.listen(PORT, () => {
  console.log(`meeting microservice running on http://localhost:${PORT}`);
  console.log(`Swagger UI: http://localhost:${PORT}/swagger-ui`);
});

// ---- Enregistrement dans Eureka (désactivable avec EUREKA_ENABLED=false) ----
let eurekaClient = null;
if (process.env.EUREKA_ENABLED !== 'false') {
  eurekaClient = createEurekaClient(PORT);
  eurekaClient.start((error) => {
    if (error) console.error('Eureka: enregistrement impossible', error.message || error);
    else console.log('Eureka: MEETING enregistré sur http://localhost:8761');
  });
}

// ---- Désinscription propre à l'arrêt (Ctrl+C) ----
function shutdown() {
  const close = () => server.close(() => process.exit(0));
  if (eurekaClient) eurekaClient.stop(close);
  else close();
}
process.on('SIGINT', shutdown);
process.on('SIGTERM', shutdown);
