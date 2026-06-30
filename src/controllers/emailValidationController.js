'use strict';

const EmailValidationService = require('../services/emailValidationService');

const emailValidationService = new EmailValidationService();

function validateEmail(req, res) {
  const { emailAddress } = req.body;

  if (emailAddress === undefined || emailAddress === null) {
    return res.status(422).json({
      error: 'Missing required field: emailAddress',
    });
  }

  const request = {
    emailAddress,
    submittedAt: new Date().toISOString(),
  };

  const result = emailValidationService.validateFormat(request);

  return res.status(200).json(result);
}

module.exports = { validateEmail };
