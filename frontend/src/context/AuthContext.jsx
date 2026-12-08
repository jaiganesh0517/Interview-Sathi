import { createContext, useContext, useState } from "react";
import api from "../api/axios";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const token = localStorage.getItem("token");
    if (!token) return null;
    return {
      token,
      userName: localStorage.getItem("userName"),
      credits: Number(localStorage.getItem("credits")),
    };
  });

  const saveSession = (data) => {
    localStorage.setItem("token", data.token);
    localStorage.setItem("userName", data.userName);
    localStorage.setItem("credits", data.credits);
    setUser(data);
  };

  const login = async (emailId, password) => {
    const res = await api.post("/auth/login", { emailId, password });
    saveSession(res.data);
  };

  const register = async (userName, emailId, password) => {
    const res = await api.post("/auth/register", { userName, emailId, password });
    saveSession(res.data);
  };

  const logout = () => {
    localStorage.clear();
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);