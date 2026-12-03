import { useState } from 'react'
import { api } from '../api.js'
import { usePolling } from '../usePolling.js'
import { ProductGrid } from '../components/ProductCard.jsx'

const sorters = {
  newest: (a, b) => b.id - a.id,
  low: (a, b) => a.sellingPrice - b.sellingPrice,
  high: (a, b) => b.sellingPrice - a.sellingPrice,
}

export default function Shop() {
  const { data: products, error } = usePolling(api.products, 4000)
  const [search, setSearch] = useState('')
  const [sort, setSort] = useState('newest')
  const [availableOnly, setAvailableOnly] = useState(false)

  const shown =
    products &&
    products
      .filter((p) => p.name.toLowerCase().includes(search.trim().toLowerCase()))
      .filter((p) => !availableOnly || p.stockCount > 0)
      .sort(sorters[sort])

  return (
    <>
      <h1>Shop</h1>
      <div className="toolbar">
        <input type="search" placeholder="Search products" aria-label="Search products" value={search} onChange={(e) => setSearch(e.target.value)} />
        <select aria-label="Sort" value={sort} onChange={(e) => setSort(e.target.value)}>
          <option value="newest">Newest</option>
          <option value="low">Price: low to high</option>
          <option value="high">Price: high to low</option>
        </select>
        <label className="check">
          <input type="checkbox" checked={availableOnly} onChange={(e) => setAvailableOnly(e.target.checked)} /> In stock only
        </label>
      </div>
      {error && <p className="banner">{error}</p>}
      {shown?.length === 0 && <p className="muted">No products match.</p>}
      {(shown || !error) && <ProductGrid products={shown} />}
    </>
  )
}
