const Database = require('better-sqlite3');
const UserRegistrationService = require('../../src/services/userRegistrationService');
const { validateEmailFormat } = require('../../src/services/userRegistrationService');
const { initializeSchema } = require('../../src/config/database');

describe('UserRegistrationService', () => {
  let db;
  let service;

  beforeEach(() => {
    db = new Database(':memory:');
    initializeSchema(db);
    service = new UserRegistrationService(db);
  });

  afterEach(() => {
    db.close();
  });

  describe('validateEmailFormat', () => {
    it('should accept a valid email address', () => {
      const result = validateEmailFormat('user@example.com');
      expect(result.valid).toBe(true);
      expect(result.email).toBe('user@example.com');
    });

    it('should accept email with subdomain', () => {
      const result = validateEmailFormat('user@mail.example.com');
      expect(result.valid).toBe(true);
    });

    it('should accept email with plus addressing', () => {
      const result = validateEmailFormat('user+tag@example.com');
      expect(result.valid).toBe(true);
    });

    it('should accept email with dots in local part', () => {
      const result = validateEmailFormat('first.last@example.com');
      expect(result.valid).toBe(true);
    });

    it('should reject null email', () => {
      const result = validateEmailFormat(null);
      expect(result.valid).toBe(false);
      expect(result.message).toBe('Email is required.');
    });

    it('should reject undefined email', () => {
      const result = validateEmailFormat(undefined);
      expect(result.valid).toBe(false);
      expect(result.message).toBe('Email is required.');
    });

    it('should reject empty string email', () => {
      const result = validateEmailFormat('');
      expect(result.valid).toBe(false);
      expect(result.message).toBe('Email is required.');
    });

    it('should reject whitespace-only email', () => {
      const result = validateEmailFormat('   ');
      expect(result.valid).toBe(false);
      expect(result.message).toBe('Email is required.');
    });

    it('should reject non-string email', () => {
      const result = validateEmailFormat(12345);
      expect(result.valid).toBe(false);
      expect(result.message).toBe('Email is required.');
    });

    it('should reject email without @ symbol', () => {
      const result = validateEmailFormat('userexample.com');
      expect(result.valid).toBe(false);
      expect(result.message).toContain('Invalid email format');
    });

    it('should reject email without domain', () => {
      const result = validateEmailFormat('user@');
      expect(result.valid).toBe(false);
      expect(result.message).toContain('Invalid email format');
    });

    it('should reject email without local part', () => {
      const result = validateEmailFormat('@example.com');
      expect(result.valid).toBe(false);
      expect(result.message).toContain('Invalid email format');
    });

    it('should trim whitespace from valid email', () => {
      const result = validateEmailFormat('  user@example.com  ');
      expect(result.valid).toBe(true);
      expect(result.email).toBe('user@example.com');
    });
  });

  describe('registerUser', () => {
    it('should register a user with valid unique email', () => {
      const result = service.registerUser('user@example.com', 'user-001');
      expect(result.success).toBe(true);
      expect(result.status).toBe(200);
      expect(result.message).toBe('Email registered successfully.');
      expect(result.data.email).toBe('user@example.com');
      expect(result.data.userID).toBe('user-001');
    });

    it('should reject registration with invalid email format', () => {
      const result = service.registerUser('invalid-email', 'user-001');
      expect(result.success).toBe(false);
      expect(result.status).toBe(400);
      expect(result.message).toContain('Invalid email format');
    });

    it('should reject registration with empty email', () => {
      const result = service.registerUser('', 'user-001');
      expect(result.success).toBe(false);
      expect(result.status).toBe(400);
      expect(result.message).toBe('Email is required.');
    });

    it('should reject registration with null email', () => {
      const result = service.registerUser(null, 'user-001');
      expect(result.success).toBe(false);
      expect(result.status).toBe(400);
    });

    it('should reject duplicate email registration', () => {
      service.registerUser('user@example.com', 'user-001');
      const result = service.registerUser('user@example.com', 'user-002');
      expect(result.success).toBe(false);
      expect(result.status).toBe(409);
      expect(result.message).toBe('Email is already registered.');
    });

    it('should treat email case-insensitively for uniqueness', () => {
      service.registerUser('User@Example.com', 'user-001');
      const result = service.registerUser('user@example.com', 'user-002');
      expect(result.success).toBe(false);
      expect(result.status).toBe(409);
    });

    it('should reject registration with missing userID', () => {
      const result = service.registerUser('user@example.com', '');
      expect(result.success).toBe(false);
      expect(result.status).toBe(400);
      expect(result.message).toBe('User ID is required.');
    });

    it('should reject registration with null userID', () => {
      const result = service.registerUser('user@example.com', null);
      expect(result.success).toBe(false);
      expect(result.status).toBe(400);
    });

    it('should reject registration with undefined userID', () => {
      const result = service.registerUser('user@example.com', undefined);
      expect(result.success).toBe(false);
      expect(result.status).toBe(400);
    });

    it('should reject registration with non-string userID', () => {
      const result = service.registerUser('user@example.com', 123);
      expect(result.success).toBe(false);
      expect(result.status).toBe(400);
    });

    it('should reject registration with whitespace-only userID', () => {
      const result = service.registerUser('user@example.com', '   ');
      expect(result.success).toBe(false);
      expect(result.status).toBe(400);
    });

    it('should trim userID', () => {
      const result = service.registerUser('user@example.com', '  user-001  ');
      expect(result.success).toBe(true);
      expect(result.data.userID).toBe('user-001');
    });

    it('should normalize email to lowercase', () => {
      const result = service.registerUser('User@EXAMPLE.com', 'user-001');
      expect(result.success).toBe(true);
      expect(result.data.email).toBe('user@example.com');
    });

    it('should handle concurrent duplicate via DB constraint', () => {
      // Directly insert to simulate race condition
      db.prepare('INSERT INTO users (userID, email) VALUES (?, ?)').run('user-001', 'race@example.com');
      const result = service.registerUser('race@example.com', 'user-002');
      expect(result.success).toBe(false);
      expect(result.status).toBe(409);
    });
  });
});
