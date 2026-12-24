import { useAuth } from '../context/AuthContext'
import { useNavigate } from 'react-router-dom'

export default function Navbar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = async () => {
    await logout()
    navigate('/login')
  }

  return (
    <nav className="bg-indigo-600 text-white px-6 py-3 flex justify-between items-center shadow">
      <span className="font-bold text-lg cursor-pointer" onClick={() => navigate('/dashboard')}>
        ApplyFlow
      </span>
      <div className="flex items-center gap-4">
        <span className="text-sm">{user?.name}</span>
        <button
          onClick={handleLogout}
          className="bg-white text-indigo-600 text-sm px-3 py-1 rounded hover:bg-indigo-50"
        >
          Logout
        </button>
      </div>
    </nav>
  )
}
