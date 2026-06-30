const Database = require('better-sqlite3');
const path = require('path');

let db;

function initializeSchema(database) {
  database.exec(`
    CREATE TABLE IF NOT EXISTS users (
      userID TEXT PRIMARY KEY,
      email TEXT UNIQUE NOT NULL
    );
    CREATE UNIQUE INDEX IF NOT EXISTS idx_users_email ON users(email);
  `);
}

function getDatabase(dbPath) {
  if (!db) {
    const resolvedPath = dbPath || path.join(__dirname, '..', '..', 'data', 'email_service.db');
    db = new Database(resolvedPath);
    db.pragma('journal_mode = WAL');
    db.pragma('foreign_keys = ON');
    initializeSchema(db);
  }
  return db;
}

function closeDatabase() {
  if (db) {
    db.close();
    db = undefined;
  }
}

function resetDatabase() {
  db = undefined;
}

module.exports = {
  getDatabase,
  closeDatabase,
  resetDatabase,
  initializeSchema,
};
