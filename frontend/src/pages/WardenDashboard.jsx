import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import api, { errorMessage } from '../api'
import Logo from '../components/Logo.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

const fmt = (ts) => (ts ? new Date(ts).toLocaleString() : '')
const short = (room) => `${room.hostelName}-${room.roomNumber}`

/** Warden-only page: who lives where, plus every swap request in the hostel. */
export default function WardenDashboard() {
  const navigate = useNavigate()
  const [warden, setWarden] = useState(null)
  const [rooms, setRooms] = useState([])
  const [swaps, setSwaps] = useState([])
  const [error, setError] = useState('')
  const [block, setBlock] = useState('')
  const [floor, setFloor] = useState('')
  const [availability, setAvailability] = useState('') // '', 'occupied' or 'vacant'
  const [statusFilter, setStatusFilter] = useState('')

  const load = useCallback(async () => {
    try {
      const [me, r, s] = await Promise.all([
        api.get('/warden/me'), api.get('/warden/rooms'), api.get('/warden/swaps'),
      ])
      setWarden(me.data)
      setRooms(r.data)
      setSwaps(s.data)
      setError('')
    } catch (err) {
      setError(errorMessage(err))
    }
  }, [])

  useEffect(() => { load() }, [load])

  const logout = () => {
    localStorage.removeItem('token')
    localStorage.removeItem('role')
    window.google?.accounts?.id?.disableAutoSelect()
    navigate('/login')
  }

  if (!warden) return <div className="container">{error ? <div className="error">{error}</div> : 'Loading…'}</div>

  const blocks = [...new Set(rooms.map((r) => r.room.hostelName))].sort()
  const floors = [...new Set(rooms.map((r) => r.room.floor))].sort((a, b) => a - b)
  const shownRooms = rooms.filter((r) =>
    (!block || r.room.hostelName === block) &&
    (!floor || String(r.room.floor) === floor) &&
    (!availability || (availability === 'vacant' ? !r.occupant : !!r.occupant)))
  const occupied = rooms.filter((r) => r.occupant).length
  const shownSwaps = swaps.filter((s) => !statusFilter || s.status === statusFilter)

  return (
    <div className="container">
      <header className="topbar">
        <div className="brand">
          <Logo height={52} />
          <div>
            <h1>Warden view</h1>
            <div className="muted">{warden.name} · {warden.email}</div>
          </div>
        </div>
        <div className="actions">
          <button className="secondary" onClick={load}>Refresh</button>
          <button className="secondary" onClick={logout}>Log out</button>
        </div>
      </header>

      {error && <div className="error">{error}</div>}

      <div className="stats">
        <div className="card stat"><div className="stat-num">{rooms.length}</div><div className="muted">Rooms</div></div>
        <div className="card stat"><div className="stat-num">{occupied}</div><div className="muted">Occupied</div></div>
        <div className="card stat"><div className="stat-num">{rooms.length - occupied}</div><div className="muted">Vacant</div></div>
        <div className="card stat">
          <div className="stat-num">{swaps.filter((s) => s.status === 'PENDING').length}</div>
          <div className="muted">Pending swaps</div>
        </div>
      </div>

      <section className="card">
        <h2>Rooms and occupants</h2>
        <div className="swap-form">
          <select value={block} onChange={(e) => setBlock(e.target.value)}>
            <option value="">All blocks</option>
            {blocks.map((b) => <option key={b} value={b}>Block {b}</option>)}
          </select>
          <select value={floor} onChange={(e) => setFloor(e.target.value)}>
            <option value="">All floors</option>
            {floors.map((f) => <option key={f} value={f}>Floor {f}</option>)}
          </select>
          <select value={availability} onChange={(e) => setAvailability(e.target.value)}>
            <option value="">Occupied and vacant</option>
            <option value="occupied">Occupied only</option>
            <option value="vacant">Vacant only</option>
          </select>
        </div>
        <table>
          <thead><tr><th>Block</th><th>Room</th><th>Floor</th><th>Occupant</th><th>Roll no.</th></tr></thead>
          <tbody>
            {shownRooms.map(({ room, occupant }) => (
              <tr key={room.id}>
                <td>{room.hostelName}</td>
                <td>{room.roomNumber}</td>
                <td>{room.floor}</td>
                <td>{occupant ? occupant.name : <span className="badge badge-cancelled">Vacant</span>}</td>
                <td>{occupant?.rollNumber ?? ''}</td>
              </tr>
            ))}
            {shownRooms.length === 0 && <tr><td colSpan={5} className="muted">No rooms match these filters.</td></tr>}
          </tbody>
        </table>
      </section>

      <section className="card">
        <h2>All swap requests</h2>
        <div className="swap-form">
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">Any status</option>
            {['PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED'].map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
        </div>
        {shownSwaps.length === 0 ? (
          <p className="muted">No swap requests yet.</p>
        ) : (
          <table>
            <thead><tr><th>From</th><th>To</th><th>Rooms</th><th>Messages</th><th>Sent</th><th>Decided</th><th>Status</th></tr></thead>
            <tbody>
              {shownSwaps.map((s) => (
                <tr key={s.id}>
                  <td>{s.applicant.name}<div className="muted">{s.applicant.rollNumber}</div></td>
                  <td>{s.recipient.name}<div className="muted">{s.recipient.rollNumber}</div></td>
                  <td>{short(s.applicantRoom)} ⇄ {short(s.recipientRoom)}</td>
                  <td className="messages">
                    {s.applicantMessage && <div><span className="muted">Asked:</span> {s.applicantMessage}</div>}
                    {s.recipientMessage && <div><span className="muted">Reply:</span> {s.recipientMessage}</div>}
                    {!s.applicantMessage && !s.recipientMessage && <span className="muted">—</span>}
                  </td>
                  <td>{fmt(s.createdAt)}</td>
                  <td>{fmt(s.respondedAt)}</td>
                  <td><StatusBadge status={s.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </div>
  )
}
