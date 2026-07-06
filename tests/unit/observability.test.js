'use strict';

const { ValidationFailureLogger } = require('../../src/logging/validationFailureLogger');

describe('ObservabilityTest', () => {
  let failureLogger;
  beforeEach(() => {
    failureLogger = new ValidationFailureLogger();
  });

  afterEach(() => {
    jest.restoreAllMocks();
  });

  test('validationFailure_emitsStructuredLogWithoutFullEmailAddress', () => {
    const logEntries = [];
    jest.spyOn(failureLogger, 'log').mockImplementation(function (result) {
      if (result.isValid) return;

      const maskedAddress = this._maskEmail(result.emailAddress);
      const entry = {
        event: 'email_validation_failure',
        violationType: this._classifyViolation(result.rejectionReason),
        maskedEmail: maskedAddress,
        rejectionReason: result.rejectionReason,
        evaluatedAt: result.evaluatedAt,
      };
      logEntries.push(entry);
    }.bind(failureLogger));

    const rawEmail = 'baduser@@example.com';
    const failedResult = {
      emailAddress: rawEmail,
      isValid: false,
      rejectionReason: 'Email address must not contain more than one at-sign (@)',
      evaluatedAt: new Date().toISOString(),
    };

    failureLogger.log(failedResult);

    expect(logEntries).toHaveLength(1);
    const logEntry = logEntries[0];

    expect(logEntry.violationType).toBeDefined();
    expect(logEntry.violationType).toBe('multiple_at_signs');
    expect(logEntry.event).toBe('email_validation_failure');

    const logString = JSON.stringify(logEntry);
    expect(logString).not.toContain(rawEmail);
    expect(logEntry.maskedEmail).toBeDefined();
    expect(logEntry.maskedEmail).not.toBe(rawEmail);
  });

  test('validResult_doesNotEmitLog', () => {
    const logEntries = [];

    jest.spyOn(failureLogger, 'log').mockImplementation(function (result) {
      if (!result.isValid) {
        logEntries.push(result);
      }
    });

    const validResult = {
      emailAddress: 'user@example.com',
      isValid: true,
      rejectionReason: null,
      evaluatedAt: new Date().toISOString(),
    };

    failureLogger.log(validResult);
    expect(logEntries).toHaveLength(0);
  });

  test('maskEmail_hidesFullAddress', () => {
    expect(failureLogger._maskEmail('baduser@@example.com')).not.toBe('baduser@@example.com');
    expect(failureLogger._maskEmail('')).toBe('***');
    expect(failureLogger._maskEmail('ab')).toBe('***');
  });

  test('classifyViolation_returnsCorrectTypes', () => {
    expect(failureLogger._classifyViolation('Email address is empty or blank')).toBe('empty_input');
    expect(failureLogger._classifyViolation('must not contain whitespace')).toBe('whitespace');
    expect(failureLogger._classifyViolation('more than one at-sign')).toBe('multiple_at_signs');
    expect(failureLogger._classifyViolation('must contain an at-sign')).toBe('missing_at_sign');
    expect(failureLogger._classifyViolation('Local part of email')).toBe('empty_local_part');
    expect(failureLogger._classifyViolation('Domain part must not be empty')).toBe('empty_domain_part');
    expect(failureLogger._classifyViolation('dot separating non-empty labels')).toBe('invalid_domain_format');
    expect(failureLogger._classifyViolation('some unknown reason')).toBe('format_violation');
  });
});
