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
  // replies typed into the incoming table, keyed by application id
  const [replies, setReplies] = useState({})
  const [blockFilter, setBlockFilter] = useState('')
  const [search, setSearch] = useState('')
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
      await api.post('/swaps', { recipientId: Number(recipientId), applicantMessage: message || null })
      setRecipientId('')
      setMessage('')
    }, 'Swap request sent.')
  }

  const respond = (id, action) => {
    if (action === 'accept' && !window.confirm('Accept this swap? Your room will be exchanged immediately.')) return
    const text = { accept: 'Swap accepted. Your room has been updated.', reject: 'Request rejected.', cancel: 'Request withdrawn.' }[action]
    // accept/reject can carry an optional note back to the applicant, cancel doesn't
    const body = action === 'cancel' ? undefined : { recipientMessage: replies[id] || null }
    act(() => api.post(`/swaps/${id}/${action}`, body), text)
  }

  const logout = () => {
    localStorage.removeItem('token')
    localStorage.removeItem('role')
    window.google?.accounts?.id?.disableAutoSelect()
    navigate('/login')
  }

  if (!me) return <div className="container">{notice ? <div className="error">{notice.text}</div> : 'Loading…'}</div>

  const pendingCount = incoming.filter((r) => r.status === 'PENDING').length

  // narrow the list down by block and/or a search on name, roll no. or room no.
  const blocks = [...new Set(students.map((s) => s.room.hostelName))].sort()
  const q = search.trim().toLowerCase()
  const filtered = students.filter((s) =>
    (!blockFilter || s.room.hostelName === blockFilter) &&
    (!q || `${s.firstName} ${s.lastName ?? ''} ${s.rollNumber} ${s.room.roomNumber}`.toLowerCase().includes(q)))
  const picked = students.find((s) => String(s.id) === recipientId)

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
              <tr><th>From</th><th>Their room</th><th>Your room</th><th>Their message</th><th>Sent</th><th>Status</th><th>Your reply</th><th></th></tr>
            </thead>
            <tbody>
              {incoming.map((r) => (
                <tr key={r.id}>
                  <td>{r.applicant.name}<div className="muted">{r.applicant.rollNumber}</div></td>
                  <td><RoomLabel room={r.applicantRoom} /></td>
                  <td><RoomLabel room={r.recipientRoom} /></td>
                  <td>{r.applicantMessage || <span className="muted">—</span>}</td>
                  <td>{fmt(r.createdAt)}</td>
                  <td><StatusBadge status={r.status} /></td>
                  <td>
                    {r.status === 'PENDING' ? (
                      <input
                        className="reply-input"
                        placeholder="Optional reply"
                        maxLength={500}
                        value={replies[r.id] || ''}
                        onChange={(e) => setReplies({ ...replies, [r.id]: e.target.value })}
                      />
                    ) : (
                      r.recipientMessage || <span className="muted">—</span>
                    )}
                  </td>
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
          <form onSubmit={sendRequest}>
            <div className="swap-form">
              <select value={blockFilter} onChange={(e) => { setBlockFilter(e.target.value); setRecipientId('') }}>
                <option value="">All blocks</option>
                {blocks.map((b) => <option key={b} value={b}>Block {b}</option>)}
              </select>
              <input placeholder="Search name, roll no. or room no." value={search}
                     onChange={(e) => { setSearch(e.target.value); setRecipientId('') }} />
            </div>
            <div className="swap-form">
            <select value={recipientId} onChange={(e) => setRecipientId(e.target.value)} required>
              <option value="">{filtered.length ? `Select a student (${filtered.length} found)…` : 'No one matches that'}</option>
              {filtered.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.firstName} {s.lastName} ({s.rollNumber}) · {s.room.hostelName}, Room {s.room.roomNumber}
                </option>
              ))}
            </select>
            <input placeholder="Message (optional)" maxLength={500} value={message} onChange={(e) => setMessage(e.target.value)} />
            <button type="submit">Send request</button>
            </div>
            {picked && (
              <div className="swap-preview">
                If {picked.firstName} accepts: you move to <strong><RoomLabel room={picked.room} /></strong>,
                and {picked.firstName} moves to <strong><RoomLabel room={me.room} /></strong>.
              </div>
            )}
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
                  <td><RoomLabel room={r.applicantRoom} /></td>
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
              <tr><th></th><th>With</th><th>Rooms involved</th><th>Messages</th><th>Sent</th><th>Decided</th><th>Status</th></tr>
            </thead>
            <tbody>
              {history.map((r) => {
                const iSent = r.applicant.id === me.id
                const other = iSent ? r.recipient : r.applicant
                return (
                  <tr key={r.id}>
                    <td className="muted">{iSent ? 'Sent' : 'Received'}</td>
                    <td>{other.name}<div className="muted">{other.rollNumber}</div></td>
                    <td>
                      {r.applicantRoom.hostelName}-{r.applicantRoom.roomNumber} ⇄ {r.recipientRoom.hostelName}-{r.recipientRoom.roomNumber}
                    </td>
                    <td className="messages">
                      {r.applicantMessage && <div><span className="muted">{r.applicant.name}:</span> {r.applicantMessage}</div>}
                      {r.recipientMessage && <div><span className="muted">{r.recipient.name}:</span> {r.recipientMessage}</div>}
                      {!r.applicantMessage && !r.recipientMessage && <span className="muted">—</span>}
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
