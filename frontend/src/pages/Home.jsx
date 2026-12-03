import { Link } from 'react-router'
import { api } from '../api.js'
import { useAuth } from '../auth.jsx'
import { usePolling } from '../usePolling.js'
import { ProductGrid } from '../components/ProductCard.jsx'

const flow = [
  ['Order', 'Your order is saved and announced on Kafka.'],
  ['Stock', 'Inventory holds the items for you.'],
  ['Pay', 'You approve a UPI request (simulated here).'],
  ['Done', 'The order completes, or the stock is released.'],
]

export default function Home() {
  const { user } = useAuth()
  const { data: products, error } = usePolling(api.products, 5000)

  return (
    <>
      <section className="hero">
        <div className="cluster" aria-hidden="true">
          <i />
          <i />
          <i />
          <i />
        </div>
        <h1>
          A shop that shows <span className="gradient-text">every step</span>
        </h1>
        <p>Place an order and watch it travel through an event-driven system, live.</p>
        <div className="actions">
          <Link className="button big" to="/shop">
            Browse products
          </Link>
          <Link className="button ghost big" to="/sale">
            See the sale
          </Link>
          {!user && (
            <Link className="button ghost big" to="/register">
              Create account
            </Link>
          )}
        </div>
      </section>

      <section className="flow">
        {flow.map(([title, text], i) => (
          <div key={title} className="card" style={{ animationDelay: `${i * 120}ms` }}>
            <span className="number">{i + 1}</span>
            <h3>{title}</h3>
            <p className="muted">{text}</p>
          </div>
        ))}
      </section>

      <h2>New arrivals</h2>
      {error && !products ? (
        <p className="banner">{error}</p>
      ) : (
        <ProductGrid products={products && [...products].sort((a, b) => b.id - a.id).slice(0, 4)} />
      )}
    </>
  )
}
