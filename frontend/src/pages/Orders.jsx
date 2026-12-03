import { Link } from 'react-router'
import { api } from '../api.js'
import { usePolling } from '../usePolling.js'
import OrderTable from '../components/OrderTable.jsx'

export default function Orders() {
  const { data: orders, error } = usePolling(api.myOrders, 2000)

  return (
    <>
      <h1>My orders</h1>
      {error && <p className="banner">{error}</p>}
      {!orders && !error && <div className="card skeleton" />}
      {orders?.length === 0 && (
        <p className="muted">
          No orders yet. <Link to="/shop">Find something to buy</Link>
        </p>
      )}
      {orders && <OrderTable orders={orders} />}
    </>
  )
}
