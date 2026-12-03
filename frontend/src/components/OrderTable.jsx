import { Link } from 'react-router'
import { money } from '../api.js'
import StatusBadge from './StatusBadge.jsx'

export default function OrderTable({ orders, showCustomer }) {
  return (
    <ul className="orders">
      {orders.map((o, i) => (
        <li key={o.orderId} style={{ animationDelay: `${Math.min(i, 10) * 50}ms` }}>
          <Link to={`/orders/${o.orderId}`} className="card order-row">
            <span>
              <strong>#{o.orderId}</strong> {o.orderName} × {o.quantity}
              {showCustomer && <span className="muted"> · customer {o.userId}</span>}
            </span>
            <span>{money(o.totalPrice)}</span>
            <StatusBadge status={o.status} />
          </Link>
        </li>
      ))}
    </ul>
  )
}
