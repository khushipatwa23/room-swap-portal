// The logo file lives in frontend/public/iiitb-logo.png (downloaded from iiitb.ac.in).
export default function Logo({ height = 48 }) {
  return <img className="logo" src="/iiitb-logo.png" alt="IIIT Bangalore" style={{ height }} />
}
