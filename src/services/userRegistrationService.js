const UserModel = require('../models/user');

// RFC-5322 compliant email regex
const EMAIL_REGEX = /^[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*$/;

function validateEmailFormat(email) {
  if (!email || typeof email !== 'string') {
    return { valid: false, message: 'Email is required.' };
  }

  const trimmed = email.trim();
  if (trimmed.length === 0) {
    return { valid: false, message: 'Email is required.' };
  }

  if (!EMAIL_REGEX.test(trimmed)) {
    return { valid: false, message: 'Invalid email format. Email must be RFC-5322 compliant.' };
  }

  return { valid: true, email: trimmed };
}

class UserRegistrationService {
  constructor(database) {
    this.userModel = new UserModel(database);
  }

  registerUser(email, userID) {
    if (!userID || typeof userID !== 'string' || userID.trim().length === 0) {
      return { success: false, status: 400, message: 'User ID is required.' };
    }

    const validation = validateEmailFormat(email);
    if (!validation.valid) {
      return { success: false, status: 400, message: validation.message };
    }

    const normalizedEmail = validation.email.toLowerCase();

    const existingUser = this.userModel.findByEmail(normalizedEmail);
    if (existingUser) {
      return { success: false, status: 409, message: 'Email is already registered.' };
    }

    try {
      this.userModel.create(userID.trim(), normalizedEmail);
      return {
        success: true,
        status: 200,
        message: 'Email registered successfully.',
        data: { userID: userID.trim(), email: normalizedEmail },
      };
    } catch (error) {
      if (error.message && error.message.includes('UNIQUE constraint failed')) {
        return { success: false, status: 409, message: 'Email is already registered.' };
      }
      throw error;
    }
  }
}

module.exports = UserRegistrationService;
module.exports.validateEmailFormat = validateEmailFormat;
