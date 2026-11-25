/**
 * Enregistrement du microservice Meeting dans Eureka (atelier Eureka, partie 3 + atelier Actuator, partie 5).
 */
const { Eureka } = require('eureka-js-client');

function createEurekaClient(port) {
  const host = process.env.EUREKA_INSTANCE_HOST || 'localhost';
  const baseUrl = `http://${host}:${port}`;

  return new Eureka({
    instance: {
      app: 'MEETING',                         // nom dans Eureka
      instanceId: `meeting:${port}`,          // unique par instance -> plusieurs instances possibles
      hostName: host,
      ipAddr: '127.0.0.1',
      port: { $: Number(port), '@enabled': true },
      vipAddress: 'meeting',
      homePageUrl: `${baseUrl}/`,
      statusPageUrl: `${baseUrl}/info`,       // lien de l'instance dans le dashboard
      healthCheckUrl: `${baseUrl}/health`,    // URL de santé déclarée à Eureka
      dataCenterInfo: {
        '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo',
        name: 'MyOwn',
      },
    },
    eureka: {
      host: process.env.EUREKA_HOST || 'localhost',
      port: Number(process.env.EUREKA_PORT || 8761),
      servicePath: '/eureka/apps/',
      maxRetries: 10,
      requestRetryDelay: 2000,
    },
  });
}

module.exports = { createEurekaClient };
