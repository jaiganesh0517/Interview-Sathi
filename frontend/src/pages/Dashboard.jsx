import { useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function Dashboard() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  return (
    <div className="dashboard">
      <h2>Welcome, {user.userName} 👋</h2>
      <p>Interview credits: {user.credits}</p>
      <button onClick={handleLogout}>Logout</button>
    </div>
  );
}