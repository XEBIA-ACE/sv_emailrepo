'use strict';

const { logger } = require('../logging/validationFailureLogger');

function errorHandler(err, _req, res, _next) {
  logger.error({ err, event: 'unhandled_error' }, 'Unhandled error');

  res.status(500).json({
    error: 'Internal server error',
  });
}

module.exports = errorHandler;
