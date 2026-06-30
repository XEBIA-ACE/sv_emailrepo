# User Registration Service

A Node.js/Express.js service handling user registration with email format validation.

## Setup

```bash
npm install
npm run migrate   # Run database migrations (requires PostgreSQL)
npm start         # Start the server
```

## Testing

```bash
npm test              # Run all tests
npm run test:unit     # Run unit tests only
npm run test:integration  # Run integration tests only
```

## API Endpoints

- `POST /api/v1/registrations/validate-email` — Validate an email address format
- `POST /api/v1/registrations` — Create a new registration (with inline email validation)
