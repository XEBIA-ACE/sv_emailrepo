const fs = require('fs');
const path = require('path');
const createApp = require('./app');
const { getDatabase } = require('./config/database');

const PORT = process.env.PORT || 3000;

const dataDir = path.join(__dirname, '..', 'data');
if (!fs.existsSync(dataDir)) {
  fs.mkdirSync(dataDir, { recursive: true });
}

const db = getDatabase();
const app = createApp(db);

app.listen(PORT, () => {
  console.log(`Email Service running on port ${PORT}`);
});
