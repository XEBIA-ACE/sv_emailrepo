'use strict';

const EmailFormatValidator = require('../../src/validators/emailFormatValidator');

describe('EmailFormatValidator', () => {
  let validator;

  beforeEach(() => {
    validator = new EmailFormatValidator();
  });

  test('givenNoAtSign_thenInvalid', () => {
    const result = validator.validate('userexample.com', new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('at-sign');
  });

  test('givenMultipleAtSigns_thenInvalid', () => {
    const result = validator.validate('user@@example.com', new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('more than one at-sign');
  });

  test('givenEmptyLocalPart_thenInvalid', () => {
    const result = validator.validate('@example.com', new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('Local part');
  });

  test('givenEmptyDomainPart_thenInvalid', () => {
    const result = validator.validate('user@', new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('Domain part');
  });

  test('givenDomainWithNoDot_thenInvalid', () => {
    const result = validator.validate('user@localhost', new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('dot separating');
  });

  test('givenWhitespaceInAddress_thenInvalid', () => {
    const result = validator.validate('user @example.com', new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('whitespace');
  });

  test('givenTabInAddress_thenInvalid', () => {
    const result = validator.validate('user\t@example.com', new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('whitespace');
  });

  test('givenBlankOrWhitespaceOnlyInput_thenInvalid', () => {
    const resultBlank = validator.validate('', new Date().toISOString());
    expect(resultBlank.isValid).toBe(false);
    expect(resultBlank.rejectionReason).toContain('empty or blank');

    const resultWhitespace = validator.validate('   ', new Date().toISOString());
    expect(resultWhitespace.isValid).toBe(false);
    expect(resultWhitespace.rejectionReason).toMatch(/empty or blank|whitespace/);
  });

  test('givenNullInput_thenInvalid', () => {
    const result = validator.validate(null, new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('empty or blank');
  });

  test('givenUndefinedInput_thenInvalid', () => {
    const result = validator.validate(undefined, new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('empty or blank');
  });

  test('givenValidAsciiEmail_thenValid', () => {
    const result = validator.validate('user@example.com', new Date().toISOString());
    expect(result.isValid).toBe(true);
    expect(result.rejectionReason).toBeNull();
    expect(result.emailAddress).toBe('user@example.com');
  });

  test('givenUnicodeLocalPart_thenValid', () => {
    const result = validator.validate('\u00FC\u00F6\u00E4@example.com', new Date().toISOString());
    expect(result.isValid).toBe(true);
    expect(result.rejectionReason).toBeNull();
  });

  test('givenMixedCaseDomain_thenCanonicalFormIsLowercased', () => {
    const canonical = validator.canonicalize('User@EXAMPLE.COM');
    expect(canonical).toBe('User@example.com');
  });

  test('givenIdnDomain_thenValid', () => {
    const result = validator.validate('user@\u00E9xample.\u00E7om', new Date().toISOString());
    expect(result.isValid).toBe(true);
  });

  test('givenDomainWithTrailingDot_thenInvalid', () => {
    const result = validator.validate('user@example.com.', new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('dot separating');
  });

  test('givenDomainWithLeadingDot_thenInvalid', () => {
    const result = validator.validate('user@.example.com', new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('dot separating');
  });

  test('givenDomainWithConsecutiveDots_thenInvalid', () => {
    const result = validator.validate('user@example..com', new Date().toISOString());
    expect(result.isValid).toBe(false);
    expect(result.rejectionReason).toContain('dot separating');
  });

  test('givenValidSubdomainEmail_thenValid', () => {
    const result = validator.validate('user@mail.example.co.uk', new Date().toISOString());
    expect(result.isValid).toBe(true);
  });

  test('resultContainsEvaluatedAt', () => {
    const result = validator.validate('user@example.com', new Date().toISOString());
    expect(result.evaluatedAt).toBeDefined();
    expect(typeof result.evaluatedAt).toBe('string');
  });
});
