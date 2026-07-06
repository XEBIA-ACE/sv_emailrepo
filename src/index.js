'use strict';

const app = require('./app');
const { logger } = require('./logging/validationFailureLogger');

const PORT = process.env.PORT || 3000;

app.listen(PORT, () => {
  logger.info({ port: PORT }, 'User Registration Service started');
});
