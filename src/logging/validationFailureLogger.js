'use strict';

const pino = require('pino');

const logger = pino({
  level: process.env.LOG_LEVEL || 'info',
  formatters: {
    level(label) {
      return { level: label };
    },
  },
  timestamp: pino.stdTimeFunctions.isoTime,
});

class ValidationFailureLogger {
  log(validationResult) {
    if (validationResult.isValid) {
      return;
    }

    const maskedAddress = this._maskEmail(validationResult.emailAddress);

    logger.warn({
      event: 'email_validation_failure',
      violationType: this._classifyViolation(validationResult.rejectionReason),
      maskedEmail: maskedAddress,
      rejectionReason: validationResult.rejectionReason,
      evaluatedAt: validationResult.evaluatedAt,
    });
  }

  _maskEmail(email) {
    if (!email || email.length === 0) {
      return '***';
    }
    if (email.length <= 3) {
      return '***';
    }
    return email[0] + '***' + email[email.length - 1];
  }

  _classifyViolation(reason) {
    if (!reason) return 'unknown';
    if (reason.includes('empty or blank')) return 'empty_input';
    if (reason.includes('whitespace')) return 'whitespace';
    if (reason.includes('more than one at-sign')) return 'multiple_at_signs';
    if (reason.includes('must contain an at-sign')) return 'missing_at_sign';
    if (reason.includes('Local part')) return 'empty_local_part';
    if (reason.includes('Domain part must not be empty')) return 'empty_domain_part';
    if (reason.includes('dot separating')) return 'invalid_domain_format';
    return 'format_violation';
  }
}

module.exports = { ValidationFailureLogger, logger };
