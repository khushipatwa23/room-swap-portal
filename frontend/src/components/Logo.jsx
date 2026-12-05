// logo is in frontend/public, taken from the header of iiitb.ac.in
export default function Logo({ height = 48 }) {
  return <img className="logo" src="/iiitb-logo.png" alt="IIIT Bangalore" style={{ height }} />
}
