'use strict';

const EmailValidationService = require('../services/emailValidationService');

const emailValidationService = new EmailValidationService();

function createRegistration(req, res) {
  const { emailAddress } = req.body;

  if (emailAddress === undefined || emailAddress === null) {
    return res.status(422).json({
      error: 'Missing required field: emailAddress',
    });
  }

  const validationRequest = {
    emailAddress,
    submittedAt: new Date().toISOString(),
  };

  const validationResult = emailValidationService.validateFormat(validationRequest);

  if (!validationResult.isValid) {
    return res.status(422).json({
      error: 'Email format validation failed',
      rejectionReason: validationResult.rejectionReason,
    });
  }

  const canonicalEmail = emailValidationService.canonicalize(emailAddress);

  const registrationRecord = {
    registrationId: generateRegistrationId(),
    emailAddress,
    canonicalEmail,
    createdAt: new Date().toISOString(),
  };

  return res.status(201).json(registrationRecord);
}

function generateRegistrationId() {
  return 'reg-' + Date.now().toString(36) + '-' + Math.random().toString(36).substring(2, 8);
}

module.exports = { createRegistration };
