'use strict';

const request = require('supertest');
const app = require('../../src/app');

describe('ValidateEmailEndpointIT', () => {
  test('postValidEmail_returns200WithIsValidTrue', async () => {
    const response = await request(app)
      .post('/api/v1/registrations/validate-email')
      .send({ emailAddress: 'user@example.com' })
      .expect(200);

    expect(response.body.isValid).toBe(true);
    expect(response.body.emailAddress).toBe('user@example.com');
    expect(response.body.rejectionReason).toBeNull();
    expect(response.body.evaluatedAt).toBeDefined();
  });

  test('postInvalidEmail_returns200WithIsValidFalseAndReason', async () => {
    const response = await request(app)
      .post('/api/v1/registrations/validate-email')
      .send({ emailAddress: 'invalid-email' })
      .expect(200);

    expect(response.body.isValid).toBe(false);
    expect(response.body.rejectionReason).toBeDefined();
    expect(typeof response.body.rejectionReason).toBe('string');
    expect(response.body.rejectionReason.length).toBeGreaterThan(0);
  });

  test('postMissingEmailField_returns422', async () => {
    const response = await request(app)
      .post('/api/v1/registrations/validate-email')
      .send({})
      .expect(422);

    expect(response.body.error).toContain('emailAddress');
  });

  test('postWhitespaceEmail_returns200WithIsValidFalse', async () => {
    const response = await request(app)
      .post('/api/v1/registrations/validate-email')
      .send({ emailAddress: 'user @example.com' })
      .expect(200);

    expect(response.body.isValid).toBe(false);
    expect(response.body.rejectionReason).toContain('whitespace');
  });

  test('postMultipleAtSigns_returns200WithIsValidFalse', async () => {
    const response = await request(app)
      .post('/api/v1/registrations/validate-email')
      .send({ emailAddress: 'user@@example.com' })
      .expect(200);

    expect(response.body.isValid).toBe(false);
    expect(response.body.rejectionReason).toContain('at-sign');
  });

  test('postDomainWithNoDot_returns200WithIsValidFalse', async () => {
    const response = await request(app)
      .post('/api/v1/registrations/validate-email')
      .send({ emailAddress: 'user@localhost' })
      .expect(200);

    expect(response.body.isValid).toBe(false);
    expect(response.body.rejectionReason).toContain('dot');
  });
});
