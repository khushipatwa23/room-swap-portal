import { Navigate, Route, Routes } from 'react-router-dom'
import Login from './pages/Login.jsx'
import Dashboard from './pages/Dashboard.jsx'
import Footer from './components/Footer.jsx'
import WardenDashboard from './pages/WardenDashboard.jsx'

// not logged in -> login page. Logged in as the wrong kind of user -> your own home page.
// (the backend checks the role too, this just stops people landing on a page that would 403)
function RequireRole({ role, children }) {
  if (!localStorage.getItem('token')) return <Navigate to="/login" replace />
  const mine = localStorage.getItem('role')
  // a role we don't know (e.g. left over from the old password login) -> start again at login
  if (mine !== 'ADMIN' && mine !== 'USER') {
    localStorage.removeItem('token')
    localStorage.removeItem('role')
    return <Navigate to="/login" replace />
  }
  if (mine !== role) return <Navigate to={mine === 'ADMIN' ? '/warden' : '/'} replace />
  return children
}

export default function App() {
  return (
    <div className="app">
      <main className="app-main">
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/" element={<RequireRole role="USER"><Dashboard /></RequireRole>} />
          <Route path="/warden" element={<RequireRole role="ADMIN"><WardenDashboard /></RequireRole>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
      <Footer />
    </div>
  )
}
