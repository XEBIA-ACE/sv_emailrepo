'use strict';

const EmailFormatValidator = require('../validators/emailFormatValidator');
const { ValidationFailureLogger } = require('../logging/validationFailureLogger');

class EmailValidationService {
  constructor() {
    this.validator = new EmailFormatValidator();
    this.failureLogger = new ValidationFailureLogger();
  }

  validateFormat(emailValidationRequest) {
    const result = this.validator.validate(
      emailValidationRequest.emailAddress,
      emailValidationRequest.submittedAt
    );

    this.failureLogger.log(result);

    return result;
  }

  canonicalize(emailAddress) {
    return this.validator.canonicalize(emailAddress);
  }
}

module.exports = EmailValidationService;
