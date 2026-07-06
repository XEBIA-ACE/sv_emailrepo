'use strict';

const crypto = require('crypto');

class ConsentService {
  constructor() {
    this._records = [];
  }

  /**
   * Validates that GDPR consent is provided in the request.
   * Returns { valid, errors } where errors is an array of validation messages.
   */
  validateConsent(gdprConsent, pdpaConsent) {
    const errors = [];

    if (gdprConsent !== true) {
      errors.push('GDPR consent is required to create an account');
    }

    if (pdpaConsent !== undefined && pdpaConsent !== null && typeof pdpaConsent !== 'boolean') {
      errors.push('PDPA consent must be a boolean value');
    }

    return {
      valid: errors.length === 0,
      errors,
    };
  }

  /**
   * Records consent for a user. Persists an immutable consent record
   * with anonymised identifiers and timestamps.
   */
  recordConsent(anonymisedUserId, consentType, granted, ipAddressHash) {
    const record = {
      id: crypto.randomUUID(),
      anonymisedUserId,
      consentType,
      granted,
      grantedAtUtc: new Date().toISOString(),
      ipAddressHash,
    };

    this._records.push(record);
    return record;
  }

  /**
   * Returns all consent records for a given anonymised user ID.
   */
  getConsentRecords(anonymisedUserId) {
    return this._records.filter(r => r.anonymisedUserId === anonymisedUserId);
  }
}

module.exports = ConsentService;
