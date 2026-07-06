'use strict';

const { AuditLogService, anonymiseIdentifier } = require('../../src/services/auditLogService');

describe('AuditLogService', () => {
  let service;

  beforeEach(() => {
    service = new AuditLogService();
  });

  describe('emit', () => {
    test('creates audit entry with all required fields', () => {
      const entry = service.emit({
        eventType: 'UserRegistered',
        anonymisedUserId: 'user-hash',
        correlationId: 'corr-123',
        outcome: 'success',
      });

      expect(entry.id).toBeDefined();
      expect(entry.timestampUtc).toBeDefined();
      expect(entry.eventType).toBe('UserRegistered');
      expect(entry.anonymisedUserId).toBe('user-hash');
      expect(entry.correlationId).toBe('corr-123');
      expect(entry.outcome).toBe('success');
      expect(entry.sourceService).toBe('UserAuthService');
    });

    test('generates unique IDs for each entry', () => {
      const e1 = service.emit({ eventType: 'A', anonymisedUserId: 'x' });
      const e2 = service.emit({ eventType: 'B', anonymisedUserId: 'y' });

      expect(e1.id).not.toBe(e2.id);
    });

    test('entries contain ISO-8601 timestamp', () => {
      const entry = service.emit({ eventType: 'Test' });
      expect(entry.timestampUtc).toMatch(/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}/);
    });

    test('stores entries retrievable via getEntries', () => {
      service.emit({ eventType: 'A' });
      service.emit({ eventType: 'B' });

      const entries = service.getEntries();
      expect(entries).toHaveLength(2);
    });
  });

  describe('emitRegistrationEvent', () => {
    test('emits UserRegistered event with correct structure', () => {
      const entry = service.emitRegistrationEvent('user-hash', 'corr-456', 'GDPR');

      expect(entry.eventType).toBe('UserRegistered');
      expect(entry.anonymisedUserId).toBe('user-hash');
      expect(entry.correlationId).toBe('corr-456');
      expect(entry.outcome).toBe('success');
      expect(entry.metadata.consentTypes).toBe('GDPR');
      expect(entry.metadata.accountStatus).toBe('PENDING');
    });

    test('includes both consent types when GDPR and PDPA', () => {
      const entry = service.emitRegistrationEvent('user-hash', 'corr-789', 'GDPR,PDPA');

      expect(entry.metadata.consentTypes).toBe('GDPR,PDPA');
    });

    test('sets sourceService to UserAuthService', () => {
      const entry = service.emitRegistrationEvent('user-hash', 'corr-100', 'GDPR');

      expect(entry.sourceService).toBe('UserAuthService');
    });
  });
});

describe('anonymiseIdentifier', () => {
  test('returns a 64-character lowercase hex string', () => {
    const hash = anonymiseIdentifier('user@example.com');

    expect(hash).toHaveLength(64);
    expect(hash).toMatch(/^[0-9a-f]{64}$/);
  });

  test('is deterministic for the same input', () => {
    const h1 = anonymiseIdentifier('user@example.com');
    const h2 = anonymiseIdentifier('user@example.com');

    expect(h1).toBe(h2);
  });

  test('produces different hashes for different inputs', () => {
    const h1 = anonymiseIdentifier('user1@example.com');
    const h2 = anonymiseIdentifier('user2@example.com');

    expect(h1).not.toBe(h2);
  });

  test('does not contain the original input', () => {
    const hash = anonymiseIdentifier('user@example.com');

    expect(hash).not.toContain('user');
    expect(hash).not.toContain('@');
    expect(hash).not.toContain('example');
  });
});
