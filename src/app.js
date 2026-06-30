const express = require('express');
const createUserRouter = require('./controllers/userController');

function createApp(database) {
  const app = express();

  app.use(express.json());

  app.get('/health', (req, res) => {
    res.status(200).json({ status: 'ok' });
  });

  app.use('/users', createUserRouter(database));

  return app;
}

module.exports = createApp;
