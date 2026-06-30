const { getDatabase } = require('../config/database');

class UserModel {
  constructor(database) {
    this.db = database || getDatabase();
  }

  findByEmail(email) {
    const stmt = this.db.prepare('SELECT userID, email FROM users WHERE email = ?');
    return stmt.get(email);
  }

  findById(userID) {
    const stmt = this.db.prepare('SELECT userID, email FROM users WHERE userID = ?');
    return stmt.get(userID);
  }

  create(userID, email) {
    const stmt = this.db.prepare('INSERT INTO users (userID, email) VALUES (?, ?)');
    return stmt.run(userID, email);
  }

  findAll() {
    const stmt = this.db.prepare('SELECT userID, email FROM users');
    return stmt.all();
  }
}

module.exports = UserModel;
