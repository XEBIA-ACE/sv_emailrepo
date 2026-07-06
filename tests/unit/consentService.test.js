'use strict';

const ConsentService = require('../../src/services/consentService');

describe('ConsentService', () => {
  let service;

  beforeEach(() => {
    service = new ConsentService();
  });

  describe('validateConsent', () => {
    test('returns valid when gdprConsent is true', () => {
      const result = service.validateConsent(true);
      expect(result.valid).toBe(true);
      expect(result.errors).toHaveLength(0);
    });

    test('returns invalid when gdprConsent is false', () => {
      const result = service.validateConsent(false);
      expect(result.valid).toBe(false);
      expect(result.errors).toContain('GDPR consent is required to create an account');
    });

    test('returns invalid when gdprConsent is undefined', () => {
      const result = service.validateConsent(undefined);
      expect(result.valid).toBe(false);
      expect(result.errors).toContain('GDPR consent is required to create an account');
    });

    test('returns invalid when gdprConsent is null', () => {
      const result = service.validateConsent(null);
      expect(result.valid).toBe(false);
    });

    test('accepts valid pdpaConsent boolean', () => {
      const result = service.validateConsent(true, true);
      expect(result.valid).toBe(true);
    });

    test('accepts pdpaConsent as false', () => {
      const result = service.validateConsent(true, false);
      expect(result.valid).toBe(true);
    });

    test('accepts pdpaConsent as undefined', () => {
      const result = service.validateConsent(true, undefined);
      expect(result.valid).toBe(true);
    });

    test('rejects non-boolean pdpaConsent', () => {
      const result = service.validateConsent(true, 'yes');
      expect(result.valid).toBe(false);
      expect(result.errors).toContain('PDPA consent must be a boolean value');
    });
  });

  describe('recordConsent', () => {
    test('creates consent record with all required fields', () => {
      const record = service.recordConsent('user-hash', 'GDPR', true, 'ip-hash');

      expect(record.id).toBeDefined();
      expect(record.anonymisedUserId).toBe('user-hash');
      expect(record.consentType).toBe('GDPR');
      expect(record.granted).toBe(true);
      expect(record.grantedAtUtc).toBeDefined();
      expect(record.ipAddressHash).toBe('ip-hash');
    });

    test('generates unique IDs for each record', () => {
      const r1 = service.recordConsent('user-hash', 'GDPR', true, 'ip-hash');
      const r2 = service.recordConsent('user-hash', 'PDPA', true, 'ip-hash');

      expect(r1.id).not.toBe(r2.id);
    });

    test('persists records retrievable by anonymised user ID', () => {
      service.recordConsent('user-a', 'GDPR', true, 'ip-hash');
      service.recordConsent('user-a', 'PDPA', true, 'ip-hash');
      service.recordConsent('user-b', 'GDPR', true, 'ip-hash');

      const records = service.getConsentRecords('user-a');
      expect(records).toHaveLength(2);
    });

    test('records contain ISO-8601 timestamp', () => {
      const record = service.recordConsent('user-hash', 'GDPR', true, 'ip-hash');
      expect(record.grantedAtUtc).toMatch(/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}/);
    });
  });
});
