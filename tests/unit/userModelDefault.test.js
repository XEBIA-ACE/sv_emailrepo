const path = require('path');
const fs = require('fs');
const UserModel = require('../../src/models/user');
const { closeDatabase, resetDatabase } = require('../../src/config/database');

describe('UserModel - default database', () => {
  beforeAll(() => {
    const dataDir = path.join(__dirname, '..', '..', 'data');
    if (!fs.existsSync(dataDir)) {
      fs.mkdirSync(dataDir, { recursive: true });
    }
  });

  afterEach(() => {
    closeDatabase();
    resetDatabase();
  });

  it('should use default database when none provided', () => {
    const model = new UserModel();
    expect(model.db).toBeDefined();
  });
});
