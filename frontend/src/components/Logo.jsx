// logo is in frontend/public, grabbed from iiitb.ac.in (see README if it's missing)
export default function Logo({ height = 48 }) {
  return <img className="logo" src="/iiitb-logo.png" alt="IIIT Bangalore" style={{ height }} />
}
