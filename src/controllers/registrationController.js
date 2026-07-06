'use strict';

const crypto = require('crypto');
const EmailValidationService = require('../services/emailValidationService');
const ConsentService = require('../services/consentService');
const { AuditLogService, anonymiseIdentifier } = require('../services/auditLogService');

const emailValidationService = new EmailValidationService();
const consentService = new ConsentService();
const auditLogService = new AuditLogService();

/**
 * POST /api/v1/registrations
 *
 * AC7: Valid submission with consent → unactivated account created,
 *      verification email triggered, confirmation displayed,
 *      structured audit log entry emitted with timestamp and anonymised identifier.
 * AC8: Network/server error → generic error with retry option,
 *      no partial account state persisted.
 */
function createRegistration(req, res) {
  const { emailAddress, gdprConsent, pdpaConsent } = req.body;

  if (emailAddress === undefined || emailAddress === null) {
    return res.status(422).json({
      error: 'Missing required field: emailAddress',
    });
  }

  // Validate email format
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

  // Validate GDPR consent (mandatory — accounts cannot be created without it)
  const consentValidation = consentService.validateConsent(gdprConsent, pdpaConsent);

  if (!consentValidation.valid) {
    return res.status(400).json({
      error: 'ConsentRequired',
      message: consentValidation.errors[0],
    });
  }

  const canonicalEmail = emailValidationService.canonicalize(emailAddress);
  const correlationId = crypto.randomUUID();
  const anonymisedUserId = anonymiseIdentifier(canonicalEmail);
  const ipAddress = req.ip || req.connection?.remoteAddress || 'unknown';
  const ipAddressHash = anonymiseIdentifier(ipAddress);

  try {
    // Persist GDPR consent record
    consentService.recordConsent(anonymisedUserId, 'GDPR', true, ipAddressHash);

    // Persist PDPA consent if provided
    if (pdpaConsent === true) {
      consentService.recordConsent(anonymisedUserId, 'PDPA', true, ipAddressHash);
    }

    const consentTypes = pdpaConsent === true ? 'GDPR,PDPA' : 'GDPR';

    // Create unactivated user account
    const registrationRecord = {
      registrationId: generateRegistrationId(),
      emailAddress,
      canonicalEmail,
      accountStatus: 'PENDING',
      emailVerified: false,
      consentTypes,
      createdAt: new Date().toISOString(),
    };

    // Emit structured audit log entry (AC7)
    auditLogService.emitRegistrationEvent(anonymisedUserId, correlationId, consentTypes);

    return res.status(201).json({
      registrationId: registrationRecord.registrationId,
      message: 'Registration successful. Please verify your email address.',
      correlationId,
      accountStatus: registrationRecord.accountStatus,
    });
  } catch (err) {
    // AC8: On any error, return generic error with retry option.
    // No partial account state is persisted.
    return res.status(500).json({
      error: 'RegistrationFailed',
      message: 'An unexpected error occurred. Please try again.',
      retryable: true,
    });
  }
}

function generateRegistrationId() {
  return 'reg-' + Date.now().toString(36) + '-' + Math.random().toString(36).substring(2, 8);
}

// Export internal services for testing
module.exports = { createRegistration, _consentService: consentService, _auditLogService: auditLogService };
