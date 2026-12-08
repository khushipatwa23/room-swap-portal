import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api',
})

// every call carries the token we got at login
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// a 401 means the token expired or is junk, so log out and go back to login.
// not for the sign-in call itself, there the login page shows the error
api.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401 && !err.config.url.includes('/auth/google')) {
      localStorage.removeItem('token')
      localStorage.removeItem('role')
      window.location.href = '/login'
    }
    return Promise.reject(err)
  },
)

export const errorMessage = (err) =>
  err.response?.data?.error || err.message || 'Something went wrong'

export default api
