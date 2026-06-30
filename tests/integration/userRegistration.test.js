const Database = require('better-sqlite3');
const request = require('supertest');
const createApp = require('../../src/app');
const { initializeSchema } = require('../../src/config/database');

describe('POST /users/register - Integration', () => {
  let db;
  let app;

  beforeEach(() => {
    db = new Database(':memory:');
    initializeSchema(db);
    app = createApp(db);
  });

  afterEach(() => {
    db.close();
  });

  it('should register a user with valid unique email (200)', async () => {
    const response = await request(app)
      .post('/users/register')
      .send({ email: 'user@example.com', userID: 'user-001' })
      .expect(200);

    expect(response.body.message).toBe('Email registered successfully.');
    expect(response.body.data.email).toBe('user@example.com');
    expect(response.body.data.userID).toBe('user-001');
  });

  it('should reject invalid email format (400)', async () => {
    const response = await request(app)
      .post('/users/register')
      .send({ email: 'not-an-email', userID: 'user-001' })
      .expect(400);

    expect(response.body.error).toContain('Invalid email format');
  });

  it('should reject empty email (400)', async () => {
    const response = await request(app)
      .post('/users/register')
      .send({ email: '', userID: 'user-001' })
      .expect(400);

    expect(response.body.error).toBe('Email is required.');
  });

  it('should reject missing email field (400)', async () => {
    const response = await request(app)
      .post('/users/register')
      .send({ userID: 'user-001' })
      .expect(400);

    expect(response.body.error).toBe('Email is required.');
  });

  it('should reject duplicate email (409)', async () => {
    await request(app)
      .post('/users/register')
      .send({ email: 'user@example.com', userID: 'user-001' })
      .expect(200);

    const response = await request(app)
      .post('/users/register')
      .send({ email: 'user@example.com', userID: 'user-002' })
      .expect(409);

    expect(response.body.error).toBe('Email is already registered.');
  });

  it('should treat email case-insensitively for uniqueness (409)', async () => {
    await request(app)
      .post('/users/register')
      .send({ email: 'User@Example.COM', userID: 'user-001' })
      .expect(200);

    const response = await request(app)
      .post('/users/register')
      .send({ email: 'user@example.com', userID: 'user-002' })
      .expect(409);

    expect(response.body.error).toBe('Email is already registered.');
  });

  it('should reject missing userID (400)', async () => {
    const response = await request(app)
      .post('/users/register')
      .send({ email: 'user@example.com' })
      .expect(400);

    expect(response.body.error).toBe('User ID is required.');
  });

  it('should reject empty body (400)', async () => {
    const response = await request(app)
      .post('/users/register')
      .send({})
      .expect(400);

    expect(response.body.error).toBeDefined();
  });

  it('should respond to health check', async () => {
    const response = await request(app)
      .get('/health')
      .expect(200);

    expect(response.body.status).toBe('ok');
  });

  it('should handle email with special characters in local part', async () => {
    const response = await request(app)
      .post('/users/register')
      .send({ email: 'user+tag@example.com', userID: 'user-001' })
      .expect(200);

    expect(response.body.data.email).toBe('user+tag@example.com');
  });

  it('should reject email with spaces', async () => {
    await request(app)
      .post('/users/register')
      .send({ email: 'user @example.com', userID: 'user-001' })
      .expect(400);
  });

  it('should register multiple users with different emails', async () => {
    await request(app)
      .post('/users/register')
      .send({ email: 'user1@example.com', userID: 'user-001' })
      .expect(200);

    await request(app)
      .post('/users/register')
      .send({ email: 'user2@example.com', userID: 'user-002' })
      .expect(200);
  });
});
