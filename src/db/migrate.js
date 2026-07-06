'use strict';

/**
 * Database migration: adds canonical_email column to registration_records table.
 *
 * Run with: npm run migrate
 * Requires DATABASE_URL environment variable.
 */

const knex = require('knex');

async function migrate() {
  const db = knex({
    client: 'pg',
    connection: process.env.DATABASE_URL,
  });

  const hasTable = await db.schema.hasTable('registration_records');

  if (!hasTable) {
    await db.schema.createTable('registration_records', (table) => {
      table.string('registration_id').primary();
      table.string('email_address', 320).notNullable();
      table.string('canonical_email', 320).notNullable();
      table.timestamp('created_at').defaultTo(db.fn.now());
    });

    await db.schema.raw(
      'CREATE INDEX idx_registration_records_canonical_email ON registration_records (LOWER(canonical_email))'
    );

    console.log('Created registration_records table with canonical_email column'); // eslint-disable-line no-console
  } else {
    const hasColumn = await db.schema.hasColumn('registration_records', 'canonical_email');

    if (!hasColumn) {
      await db.schema.alterTable('registration_records', (table) => {
        table.string('canonical_email', 320).notNullable().defaultTo('');
      });

      await db.schema.raw(
        'CREATE INDEX IF NOT EXISTS idx_registration_records_canonical_email ON registration_records (LOWER(canonical_email))'
      );

      console.log('Added canonical_email column to registration_records table'); // eslint-disable-line no-console
    } else {
      console.log('canonical_email column already exists'); // eslint-disable-line no-console
    }
  }

  await db.destroy();
}

migrate().catch((err) => {
  console.error('Migration failed:', err); // eslint-disable-line no-console
  process.exit(1);
});
