const Database = require('better-sqlite3');
const UserModel = require('../../src/models/user');
const { initializeSchema } = require('../../src/config/database');

describe('UserModel', () => {
  let db;
  let model;

  beforeEach(() => {
    db = new Database(':memory:');
    initializeSchema(db);
    model = new UserModel(db);
  });

  afterEach(() => {
    db.close();
  });

  describe('create', () => {
    it('should create a user successfully', () => {
      const result = model.create('user-001', 'test@example.com');
      expect(result.changes).toBe(1);
    });

    it('should throw on duplicate email', () => {
      model.create('user-001', 'test@example.com');
      expect(() => model.create('user-002', 'test@example.com')).toThrow();
    });

    it('should throw on duplicate userID', () => {
      model.create('user-001', 'test1@example.com');
      expect(() => model.create('user-001', 'test2@example.com')).toThrow();
    });
  });

  describe('findByEmail', () => {
    it('should find existing user by email', () => {
      model.create('user-001', 'test@example.com');
      const user = model.findByEmail('test@example.com');
      expect(user).toBeDefined();
      expect(user.userID).toBe('user-001');
      expect(user.email).toBe('test@example.com');
    });

    it('should return undefined for non-existent email', () => {
      const user = model.findByEmail('nonexistent@example.com');
      expect(user).toBeUndefined();
    });
  });

  describe('findById', () => {
    it('should find existing user by ID', () => {
      model.create('user-001', 'test@example.com');
      const user = model.findById('user-001');
      expect(user).toBeDefined();
      expect(user.email).toBe('test@example.com');
    });

    it('should return undefined for non-existent ID', () => {
      const user = model.findById('nonexistent');
      expect(user).toBeUndefined();
    });
  });

  describe('findAll', () => {
    it('should return empty array when no users', () => {
      const users = model.findAll();
      expect(users).toEqual([]);
    });

    it('should return all users', () => {
      model.create('user-001', 'test1@example.com');
      model.create('user-002', 'test2@example.com');
      const users = model.findAll();
      expect(users).toHaveLength(2);
    });
  });
});
