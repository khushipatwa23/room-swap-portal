import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import api, { errorMessage } from '../api'
import RoomLabel from '../components/RoomLabel.jsx'
import StatusBadge from '../components/StatusBadge.jsx'
import Logo from '../components/Logo.jsx'

const fmt = (ts) => (ts ? new Date(ts).toLocaleString() : '')

export default function Dashboard() {
  const navigate = useNavigate()
  const [me, setMe] = useState(null)
  const [students, setStudents] = useState([])
  const [incoming, setIncoming] = useState([])
  const [outgoing, setOutgoing] = useState([])
  const [history, setHistory] = useState([])
  const [recipientId, setRecipientId] = useState('')
  const [message, setMessage] = useState('')
  const [notice, setNotice] = useState(null) // green or red banner at the top: { type, text }

  const load = useCallback(async () => {
    try {
      const [meRes, stuRes, inRes, outRes, histRes] = await Promise.all([
        api.get('/auth/me'),
        api.get('/students'),
        api.get('/swaps/incoming'),
        api.get('/swaps/outgoing'),
        api.get('/swaps/history'),
      ])
      setMe(meRes.data)
      setStudents(stuRes.data)
      setIncoming(inRes.data)
      setOutgoing(outRes.data.filter((r) => r.status === 'PENDING'))
      setHistory(histRes.data)
    } catch (err) {
      setNotice({ type: 'error', text: errorMessage(err) })
    }
  }, [])

  useEffect(() => { load() }, [load])

  // check for new requests every 20s, so you don't have to log out and back in to see one
  useEffect(() => {
    const id = setInterval(() => {
      if (document.visibilityState === 'visible') load()
    }, 20000)
    return () => clearInterval(id)
  }, [load])

  const act = async (fn, successText) => {
    setNotice(null)
    try {
      await fn()
      setNotice({ type: 'success', text: successText })
    } catch (err) {
      setNotice({ type: 'error', text: errorMessage(err) })
    }
    load()
  }

  const sendRequest = (e) => {
    e.preventDefault()
    if (!recipientId) return
    act(async () => {
      await api.post('/swaps', { recipientId: Number(recipientId), message: message || null })
      setRecipientId('')
      setMessage('')
    }, 'Swap request sent.')
  }

  const respond = (id, action) => {
    if (action === 'accept' && !window.confirm('Accept this swap? Your room will be exchanged immediately.')) return
    const text = { accept: 'Swap accepted. Your room has been updated.', reject: 'Request rejected.', cancel: 'Request withdrawn.' }[action]
    act(() => api.post(`/swaps/${id}/${action}`), text)
  }

  const logout = () => {
    localStorage.removeItem('token')
    navigate('/login')
  }

  if (!me) return <div className="container">{notice ? <div className="error">{notice.text}</div> : 'Loading…'}</div>

  const pendingCount = incoming.filter((r) => r.status === 'PENDING').length

  return (
    <div className="container">
      <header className="topbar">
        <div className="brand">
          <Logo height={52} />
          <div>
            <h1>Hostel Room Swap</h1>
            <div className="muted">{me.firstName} {me.lastName} · {me.rollNumber}</div>
          </div>
        </div>
        <div className="actions">
          <button className="secondary" onClick={load}>Refresh</button>
          <button className="secondary" onClick={logout}>Log out</button>
        </div>
      </header>

      {notice && <div className={notice.type}>{notice.text}</div>}

      <section className="card">
        <h2>My room</h2>
        <p className="big"><RoomLabel room={me.room} /></p>
      </section>

      <section className="card">
        <h2>
          Incoming requests {pendingCount > 0 && <span className="count">{pendingCount}</span>}
        </h2>
        {incoming.length === 0 ? (
          <p className="muted">Nothing waiting for you right now.</p>
        ) : (
          <table>
            <thead>
              <tr><th>From</th><th>Their room</th><th>Your room</th><th>Message</th><th>Sent</th><th>Status</th><th></th></tr>
            </thead>
            <tbody>
              {incoming.map((r) => (
                <tr key={r.id}>
                  <td>{r.requester.name}<div className="muted">{r.requester.rollNumber}</div></td>
                  <td><RoomLabel room={r.requesterRoom} /></td>
                  <td><RoomLabel room={r.recipientRoom} /></td>
                  <td>{r.message || <span className="muted">—</span>}</td>
                  <td>{fmt(r.createdAt)}</td>
                  <td><StatusBadge status={r.status} /></td>
                  <td className="actions">
                    {r.status === 'PENDING' && (
                      <>
                        <button onClick={() => respond(r.id, 'accept')}>Accept</button>
                        <button className="danger" onClick={() => respond(r.id, 'reject')}>Reject</button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <section className="card">
        <h2>Request a room swap</h2>
        {!me.room ? (
          <p className="muted">You need an allotted room before you can request a swap.</p>
        ) : (
          <form className="swap-form" onSubmit={sendRequest}>
            <select value={recipientId} onChange={(e) => setRecipientId(e.target.value)} required>
              <option value="">Select a student…</option>
              {students.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.firstName} {s.lastName} ({s.rollNumber}) · Block {s.room.hostelBlock}, Room {s.room.roomNumber}
                </option>
              ))}
            </select>
            <input placeholder="Message (optional)" maxLength={500} value={message} onChange={(e) => setMessage(e.target.value)} />
            <button type="submit">Send request</button>
          </form>
        )}
      </section>

      <section className="card">
        <h2>Requests I've sent</h2>
        {outgoing.length === 0 ? (
          <p className="muted">No pending requests from you.</p>
        ) : (
          <table>
            <thead>
              <tr><th>To</th><th>Their room</th><th>Your room</th><th>Sent</th><th>Status</th><th></th></tr>
            </thead>
            <tbody>
              {outgoing.map((r) => (
                <tr key={r.id}>
                  <td>{r.recipient.name}<div className="muted">{r.recipient.rollNumber}</div></td>
                  <td><RoomLabel room={r.recipientRoom} /></td>
                  <td><RoomLabel room={r.requesterRoom} /></td>
                  <td>{fmt(r.createdAt)}</td>
                  <td><StatusBadge status={r.status} /></td>
                  <td className="actions">
                    {r.status === 'PENDING' && (
                      <button className="secondary" onClick={() => respond(r.id, 'cancel')}>Withdraw</button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <section className="card">
        <h2>Past requests</h2>
        {history.length === 0 ? (
          <p className="muted">No history yet. Accepted, rejected and withdrawn requests will show up here.</p>
        ) : (
          <table>
            <thead>
              <tr><th></th><th>With</th><th>Rooms involved</th><th>Sent</th><th>Decided</th><th>Status</th></tr>
            </thead>
            <tbody>
              {history.map((r) => {
                const iSent = r.requester.id === me.id
                const other = iSent ? r.recipient : r.requester
                return (
                  <tr key={r.id}>
                    <td className="muted">{iSent ? 'Sent' : 'Received'}</td>
                    <td>{other.name}<div className="muted">{other.rollNumber}</div></td>
                    <td>
                      {r.requesterRoom.hostelBlock}-{r.requesterRoom.roomNumber} ⇄ {r.recipientRoom.hostelBlock}-{r.recipientRoom.roomNumber}
                    </td>
                    <td>{fmt(r.createdAt)}</td>
                    <td>{fmt(r.respondedAt)}</td>
                    <td><StatusBadge status={r.status} /></td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        )}
      </section>
    </div>
  )
}
