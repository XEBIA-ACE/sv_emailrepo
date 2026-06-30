const express = require('express');
const UserRegistrationService = require('../services/userRegistrationService');

function createUserRouter(database) {
  const router = express.Router();
  const registrationService = new UserRegistrationService(database);

  router.post('/register', (req, res) => {
    const { email, userID } = req.body;

    const result = registrationService.registerUser(email, userID);

    if (result.success) {
      return res.status(200).json({
        message: result.message,
        data: result.data,
      });
    }

    return res.status(result.status).json({
      error: result.message,
    });
  });

  return router;
}

module.exports = createUserRouter;
