import { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { getMe, saveToken, removeToken, login as apiLogin, register as apiRegister } from '../api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null); // { username, fullName, role }
  const [loading, setLoading] = useState(true);

  // Check token on mount
  useEffect(() => {
    const token = localStorage.getItem('token');
    if (token) {
      getMe()
        .then((data) => {
          if (data.token) {
            setUser({ username: data.username, fullName: data.fullName, role: data.role });
          }
        })
        .catch(() => removeToken())
        .finally(() => setLoading(false));
    } else {
      setLoading(false);
    }
  }, []);

  const login = useCallback(async (username, password) => {
    const data = await apiLogin(username, password);
    if (data.token) {
      saveToken(data.token);
      setUser({ username: data.username, fullName: data.fullName, role: data.role });
    }
    return data;
  }, []);

  const register = useCallback(async (username, email, password, fullName) => {
    const data = await apiRegister(username, email, password, fullName);
    if (data.token) {
      saveToken(data.token);
      setUser({ username: data.username, fullName: data.fullName, role: data.role });
    }
    return data;
  }, []);

  const logout = useCallback(() => {
    removeToken();
    setUser(null);
  }, []);

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
