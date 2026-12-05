export default function RoomLabel({ room }) {
  if (!room) return <span className="muted">No room</span>
  return <span>{room.hostelName}, Room {room.roomNumber} (Floor {room.floor})</span>
}
