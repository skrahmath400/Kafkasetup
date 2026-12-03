import { Link } from 'react-router'

export default function NotFound() {
  return (
    <section className="hero">
      <h1 className="gradient-text">404</h1>
      <p>This page does not exist.</p>
      <Link className="button big" to="/">Go home</Link>
    </section>
  )
}
