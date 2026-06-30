'use strict';

const express = require('express');
const { validateEmail } = require('./controllers/emailValidationController');
const { createRegistration } = require('./controllers/registrationController');
const errorHandler = require('./middleware/errorHandler');

const app = express();

app.use(express.json());

app.post('/api/v1/registrations/validate-email', validateEmail);
app.post('/api/v1/registrations', createRegistration);

app.use(errorHandler);

module.exports = app;
