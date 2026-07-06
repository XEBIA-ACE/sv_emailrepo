'use strict';

const crypto = require('crypto');
const { logger } = require('../logging/validationFailureLogger');

class AuditLogService {
  constructor() {
    this._entries = [];
  }

  /**
   * Emits a structured audit log entry to the centralised audit system.
   * All PII is anonymised before emission.
   */
  emit(entry) {
    const auditEntry = {
      id: crypto.randomUUID(),
      timestampUtc: new Date().toISOString(),
      ...entry,
      sourceService: 'UserAuthService',
    };

    this._entries.push(auditEntry);

    logger.info({
      event: 'audit_event_emitted',
      auditId: auditEntry.id,
      eventType: auditEntry.eventType,
      anonymisedUserId: auditEntry.anonymisedUserId,
      outcome: auditEntry.outcome,
      timestampUtc: auditEntry.timestampUtc,
      correlationId: auditEntry.correlationId,
    });

    return auditEntry;
  }

  /**
   * Emits a UserRegistered audit event with consent metadata.
   */
  emitRegistrationEvent(anonymisedUserId, correlationId, consentTypes) {
    return this.emit({
      eventType: 'UserRegistered',
      anonymisedUserId,
      correlationId,
      outcome: 'success',
      metadata: {
        consentTypes,
        accountStatus: 'PENDING',
      },
    });
  }

  /**
   * Returns all audit entries (for testing/verification).
   */
  getEntries() {
    return [...this._entries];
  }
}

/**
 * Produces a SHA-256 hash of the input as a lowercase hex string.
 * Used to anonymise PII (email, IP) before logging or audit storage.
 */
function anonymiseIdentifier(input) {
  return crypto.createHash('sha256').update(input).digest('hex');
}

module.exports = { AuditLogService, anonymiseIdentifier };
