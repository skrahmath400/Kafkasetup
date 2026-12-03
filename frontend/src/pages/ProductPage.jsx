import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { api, money } from '../api.js'
import { useAuth } from '../auth.jsx'
import { useToast } from '../toast.jsx'
import { usePolling } from '../usePolling.js'
import Price from '../components/Price.jsx'
import { ProductArt, StockLabel } from '../components/ProductCard.jsx'

export default function ProductPage() {
  const { id } = useParams()
  const { user } = useAuth()
  const toast = useToast()
  const navigate = useNavigate()
  const location = useLocation()
  const { data: products, error } = usePolling(api.products, 3000)
  const [quantity, setQuantity] = useState(1)
  const [busy, setBusy] = useState(false)

  if (!products) return error ? <p className="banner">{error}</p> : <div className="card skeleton tall" />
  const product = products.find((p) => String(p.id) === id)
  if (!product) return <p>This product does not exist. <Link to="/shop">Back to the shop</Link></p>

  const buy = async (event) => {
    event.preventDefault()
    if (!user) {
      navigate('/login', { state: { from: location.pathname } })
      return
    }
    setBusy(true) // stops a double click from placing two orders
    try {
      const order = await api.placeOrder({ productId: product.id, quantity: Number(quantity), orderName: product.name })
      toast(`Order #${order.orderId} placed`)
      navigate(`/orders/${order.orderId}`)
    } catch (e) {
      toast(e.message, 'bad')
      setBusy(false)
    }
  }

  return (
    <>
      <Link to="/shop">← Back to the shop</Link>
      <div className="detail">
        <ProductArt product={product} large />
        <div className="card">
          <h1>{product.name}</h1>
          <StockLabel count={product.stockCount} />
          <p className="price"><Price product={product} /></p>
          <p className="muted">{product.description || 'No description yet.'}</p>
          <form onSubmit={buy} className="buy">
            <label>
              Quantity
              <input type="number" min="1" step="1" required value={quantity} onChange={(e) => setQuantity(e.target.value)} />
            </label>
            <button className="big" disabled={busy || product.stockCount === 0}>
              {busy ? 'Placing…' : user ? 'Buy now' : 'Log in to buy'}
            </button>
          </form>
          <p className="muted">Total: {money(product.sellingPrice * (Number(quantity) || 0))}</p>
        </div>
      </div>
    </>
  )
}
