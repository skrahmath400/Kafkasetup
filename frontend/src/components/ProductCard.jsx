import { Link } from 'react-router'
import Price, { discount } from './Price.jsx'

// Products have no photos, so each is a glossy bubble with its initial
export function ProductArt({ product, large }) {
  return (
    <div className={`art ${large ? 'large' : ''}`} aria-hidden="true">
      <span className="orb" style={{ '--tint': [262, 224, 43, 340][product.id % 4] /* purple, sapphire, gold, ruby */ }}>
        {product.name.charAt(0).toUpperCase()}
      </span>
      {product.salePrice != null && <em className="ribbon">{discount(product)}% off</em>}
    </div>
  )
}

export function StockLabel({ count }) {
  if (count === 0) return <span className="badge bad">Out of stock</span>
  if (count <= 5) return <span className="badge wait">Only {count} left</span>
  return <span className="badge good">In stock</span>
}

export function ProductGrid({ products }) {
  if (!products) {
    return (
      <div className="grid">
        {[0, 1, 2, 3].map((i) => (
          <div key={i} className="card skeleton" />
        ))}
      </div>
    )
  }
  return (
    <div className="grid">
      {products.map((product, i) => (
        <Link
          key={product.id}
          to={`/product/${product.id}`}
          className="card product"
          style={{ animationDelay: `${Math.min(i, 10) * 70}ms` }}
        >
          <ProductArt product={product} />
          <h3>{product.name}</h3>
          <div className="between">
            <Price product={product} />
            <StockLabel count={product.stockCount} />
          </div>
        </Link>
      ))}
    </div>
  )
}
