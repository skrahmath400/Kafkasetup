import { useCallback } from 'react'
import { Link, useParams } from 'react-router'
import { api, money } from '../api.js'
import { useToast } from '../toast.jsx'
import { usePolling } from '../usePolling.js'
import OrderTracker from '../components/OrderTracker.jsx'
import StatusBadge from '../components/StatusBadge.jsx'

export default function OrderPage() {
  const { id } = useParams()
  const toast = useToast()
  const load = useCallback(() => api.order(id), [id])
  const { data: order, error, refresh } = usePolling(load)

  // Runs a payment action, shows its error, then reloads
  const run = async (action) => {
    try {
      await action()
      await refresh()
    } catch (e) {
      toast(e.message, 'bad')
    }
  }

  return (
    <>
      <Link to="/orders">← My orders</Link>
      {error && <p className="banner">{error}</p>}
      {!order && !error && <div className="card skeleton tall" />}
      {order && (
        <section className="card narrow">
          <div className="between">
            <h1>Order #{order.orderId}</h1>
            <StatusBadge status={order.status} />
          </div>
          <p className="muted">
            {order.orderName} × {order.quantity} · {money(order.totalPrice)}
          </p>
          {order.status === 'COMPLETED' && <div className="success" role="img" aria-label="Order completed">✓</div>}
          <OrderTracker order={order} run={run} />
        </section>
      )}
    </>
  )
}
