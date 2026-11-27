import jwt from 'jsonwebtoken';

const JWT_SECRET = process.env.JWT_SECRET || 'grayscroll-dev-secret-change-me';

export function signToken(user, scope = 'web') {
  return jwt.sign(
    { sub: user.id, email: user.email, scope },
    JWT_SECRET,
    { expiresIn: '30d' }
  );
}

export function requireAuth(store) {
  return (req, res, next) => {
    const header = req.headers.authorization || '';
    const token = header.startsWith('Bearer ') ? header.slice(7) : '';
    if (!token) {
      return res.status(401).json({ error: 'Missing Authorization Bearer token' });
    }
    try {
      const payload = jwt.verify(token, JWT_SECRET);
      const user = store.findUserById(payload.sub);
      if (!user) return res.status(401).json({ error: 'Account not found' });
      req.user = user;
      next();
    } catch {
      return res.status(401).json({ error: 'Invalid or expired token' });
    }
  };
}
