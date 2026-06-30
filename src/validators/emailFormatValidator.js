'use strict';

/**
 * Stateless email format validator implementing FR-001 through FR-012.
 */
class EmailFormatValidator {
  validate(rawEmail, _receivedAt) {
    const evaluatedAt = new Date().toISOString();

    if (rawEmail === null || rawEmail === undefined || rawEmail.trim().length === 0) {
      return this._invalid(rawEmail || '', 'Email address is empty or blank', evaluatedAt);
    }

    if (/\s/.test(rawEmail)) {
      return this._invalid(rawEmail, 'Email address must not contain whitespace characters', evaluatedAt);
    }

    const atCount = (rawEmail.match(/@/g) || []).length;

    if (atCount === 0) {
      return this._invalid(rawEmail, 'Email address must contain an at-sign (@)', evaluatedAt);
    }

    if (atCount > 1) {
      return this._invalid(rawEmail, 'Email address must not contain more than one at-sign (@)', evaluatedAt);
    }

    const atIndex = rawEmail.indexOf('@');
    const localPart = rawEmail.substring(0, atIndex);
    const domainPart = rawEmail.substring(atIndex + 1);

    if (localPart.length === 0) {
      return this._invalid(rawEmail, 'Local part of email address must not be empty', evaluatedAt);
    }

    if (domainPart.length === 0) {
      return this._invalid(rawEmail, 'Domain part of email address must not be empty', evaluatedAt);
    }

    if (!this._isValidDomain(domainPart)) {
      return this._invalid(rawEmail, 'Domain part must contain at least one dot separating non-empty labels', evaluatedAt);
    }

    return this._valid(rawEmail, evaluatedAt);
  }

  canonicalize(emailAddress) {
    const atIndex = emailAddress.indexOf('@');
    const localPart = emailAddress.substring(0, atIndex);
    const domainPart = emailAddress.substring(atIndex + 1).toLowerCase();
    return `${localPart}@${domainPart}`;
  }

  _isValidDomain(domain) {
    if (!domain.includes('.')) {
      return false;
    }
    const labels = domain.split('.');
    return labels.every(label => label.length > 0);
  }

  _valid(emailAddress, evaluatedAt) {
    return {
      emailAddress,
      isValid: true,
      rejectionReason: null,
      evaluatedAt,
    };
  }

  _invalid(emailAddress, rejectionReason, evaluatedAt) {
    return {
      emailAddress,
      isValid: false,
      rejectionReason,
      evaluatedAt,
    };
  }
}

module.exports = EmailFormatValidator;
