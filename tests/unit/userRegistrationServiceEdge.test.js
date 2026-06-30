const Database = require('better-sqlite3');
const UserRegistrationService = require('../../src/services/userRegistrationService');
const { initializeSchema } = require('../../src/config/database');

describe('UserRegistrationService - edge cases', () => {
  let db;
  let service;

  beforeEach(() => {
    db = new Database(':memory:');
    initializeSchema(db);
    service = new UserRegistrationService(db);
  });

  afterEach(() => {
    if (db.open) db.close();
  });

  it('should catch UNIQUE constraint error from create and return 409', () => {
    jest.spyOn(service.userModel, 'findByEmail').mockReturnValue(undefined);
    jest.spyOn(service.userModel, 'create').mockImplementation(() => {
      const err = new Error('UNIQUE constraint failed: users.email');
      throw err;
    });

    const result = service.registerUser('dup@example.com', 'user-100');
    expect(result.success).toBe(false);
    expect(result.status).toBe(409);
    expect(result.message).toBe('Email is already registered.');
  });

  it('should re-throw non-unique-constraint errors from create', () => {
    jest.spyOn(service.userModel, 'findByEmail').mockReturnValue(undefined);
    jest.spyOn(service.userModel, 'create').mockImplementation(() => {
      throw new Error('Database connection lost');
    });

    expect(() => {
      service.registerUser('newuser@example.com', 'user-999');
    }).toThrow('Database connection lost');
  });

  it('should re-throw errors with no message property', () => {
    jest.spyOn(service.userModel, 'findByEmail').mockReturnValue(undefined);
    jest.spyOn(service.userModel, 'create').mockImplementation(() => {
      const err = new Error();
      err.message = '';
      throw err;
    });

    expect(() => {
      service.registerUser('newuser@example.com', 'user-998');
    }).toThrow();
  });
});
