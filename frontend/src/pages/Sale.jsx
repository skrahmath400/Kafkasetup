import { Link } from 'react-router'
import { api } from '../api.js'
import { usePolling } from '../usePolling.js'
import { discount } from '../components/Price.jsx'
import { ProductGrid } from '../components/ProductCard.jsx'

export default function Sale() {
  const { data: products, error } = usePolling(api.products, 3000)
  const onSale = products?.filter((p) => p.salePrice != null).sort((a, b) => discount(b) - discount(a))

  return (
    <>
      <h1>
        On <span className="gradient-text">sale</span>
      </h1>
      {error && <p className="banner">{error}</p>}
      {onSale?.length === 0 && (
        <p className="muted">
          Nothing is on sale right now. <Link to="/shop">See all products</Link>
        </p>
      )}
      {(onSale || !error) && <ProductGrid products={onSale} />}
    </>
  )
}
