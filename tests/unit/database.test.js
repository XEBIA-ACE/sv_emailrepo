const Database = require('better-sqlite3');
const path = require('path');
const fs = require('fs');
const {
  getDatabase, closeDatabase, resetDatabase, initializeSchema,
} = require('../../src/config/database');

describe('Database configuration', () => {
  afterEach(() => {
    closeDatabase();
    resetDatabase();
  });

  it('should create and return a database instance', () => {
    const db = getDatabase(':memory:');
    expect(db).toBeDefined();
    expect(db.open).toBe(true);
  });

  it('should return the same instance on subsequent calls', () => {
    const db1 = getDatabase(':memory:');
    const db2 = getDatabase(':memory:');
    expect(db1).toBe(db2);
  });

  it('should use default path when no dbPath provided', () => {
    // Reset first so we get a fresh state
    resetDatabase();
    const dataDir = path.join(__dirname, '..', '..', 'src', '..', 'data');
    if (!fs.existsSync(dataDir)) {
      fs.mkdirSync(dataDir, { recursive: true });
    }
    const db = getDatabase();
    expect(db).toBeDefined();
    expect(db.open).toBe(true);
  });

  it('should close the database', () => {
    const db = getDatabase(':memory:');
    expect(db.open).toBe(true);
    closeDatabase();
  });

  it('should handle closeDatabase when no database exists', () => {
    resetDatabase();
    expect(() => closeDatabase()).not.toThrow();
  });

  it('should reset the database reference', () => {
    getDatabase(':memory:');
    resetDatabase();
    const db = getDatabase(':memory:');
    expect(db).toBeDefined();
  });

  it('should initialize schema with users table', () => {
    const db = new Database(':memory:');
    initializeSchema(db);
    const tables = db.prepare("SELECT name FROM sqlite_master WHERE type='table' AND name='users'").all();
    expect(tables).toHaveLength(1);
    db.close();
  });

  it('should create unique index on email', () => {
    const db = new Database(':memory:');
    initializeSchema(db);
    const indexes = db.prepare("SELECT name FROM sqlite_master WHERE type='index' AND name='idx_users_email'").all();
    expect(indexes).toHaveLength(1);
    db.close();
  });
});
