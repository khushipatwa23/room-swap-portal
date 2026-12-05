import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import api, { errorMessage } from '../api'
import Logo from '../components/Logo.jsx'

const CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID

export default function Login() {
  const navigate = useNavigate()
  const buttonRef = useRef(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  // Google hands us an ID token (response.credential). The backend checks it with Google and
  // decides the role from its own tables: warden email -> ADMIN, student email -> USER.
  const onGoogleSignIn = async (response) => {
    setError('')
    setLoading(true)
    try {
      const { data } = await api.post('/auth/google', { credential: response.credential })
      localStorage.setItem('token', data.token)
      localStorage.setItem('role', data.role)
      navigate(data.role === 'ADMIN' ? '/warden' : '/')
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setLoading(false)
    }
  }

  // the Google script loads async from index.html, so wait for it before drawing the button
  useEffect(() => {
    if (!CLIENT_ID) {
      setError('Google login isn\'t set up: add VITE_GOOGLE_CLIENT_ID to frontend/.env and restart npm run dev')
      return
    }
    let tries = 0
    const timer = setInterval(() => {
      tries += 1
      if (window.google?.accounts?.id && buttonRef.current) {
        clearInterval(timer)
        window.google.accounts.id.initialize({ client_id: CLIENT_ID, callback: onGoogleSignIn })
        window.google.accounts.id.renderButton(buttonRef.current, {
          theme: 'outline', size: 'large', text: 'signin_with', shape: 'rectangular', width: 300,
        })
      } else if (tries > 50) {
        clearInterval(timer)
        setError('Couldn\'t load Google sign-in. Check your internet connection and refresh')
      }
    }, 100)
    return () => clearInterval(timer)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  return (
    <div className="login-page">
      <div className="card login-card">
        <div className="login-logo"><Logo height={64} /></div>
        <h1>Hostel Room Swap</h1>
        <p className="muted">Sign in with your Google account. Students and the hostel warden both log in here.</p>
        <div className="google-button" ref={buttonRef} />
        {loading && <p className="muted">Signing you in…</p>}
        {error && <div className="error">{error}</div>}
      </div>
    </div>
  )
}
