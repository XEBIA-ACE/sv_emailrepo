'use strict';

const request = require('supertest');
const app = require('../../src/app');

describe('RegistrationCreationIT', () => {
  test('createRegistrationWithInvalidEmail_returns422AndNoRecordPersisted', async () => {
    const response = await request(app)
      .post('/api/v1/registrations')
      .send({ emailAddress: 'invalid-email' })
      .expect(422);

    expect(response.body.error).toContain('Email format validation failed');
    expect(response.body.rejectionReason).toBeDefined();
    expect(response.body.registrationId).toBeUndefined();
  });

  test('createRegistrationWithValidEmail_returns201AndCanonicalEmailStored', async () => {
    const response = await request(app)
      .post('/api/v1/registrations')
      .send({ emailAddress: 'User@EXAMPLE.COM' })
      .expect(201);

    expect(response.body.registrationId).toBeDefined();
    expect(response.body.emailAddress).toBe('User@EXAMPLE.COM');
    expect(response.body.canonicalEmail).toBe('User@example.com');
  });

  test('createRegistrationWithMissingEmail_returns422', async () => {
    const response = await request(app)
      .post('/api/v1/registrations')
      .send({})
      .expect(422);

    expect(response.body.error).toContain('emailAddress');
  });

  test('createRegistrationWithWhitespaceEmail_returns422', async () => {
    const response = await request(app)
      .post('/api/v1/registrations')
      .send({ emailAddress: 'user @example.com' })
      .expect(422);

    expect(response.body.error).toContain('Email format validation failed');
  });

  test('createRegistrationWithEmptyEmail_returns422', async () => {
    const response = await request(app)
      .post('/api/v1/registrations')
      .send({ emailAddress: '' })
      .expect(422);

    expect(response.body.error).toContain('Email format validation failed');
  });

  test('createRegistrationWithDomainNoDot_returns422', async () => {
    const response = await request(app)
      .post('/api/v1/registrations')
      .send({ emailAddress: 'user@localhost' })
      .expect(422);

    expect(response.body.error).toContain('Email format validation failed');
  });
});
