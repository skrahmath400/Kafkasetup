import { useCallback } from 'react'
import { Link } from 'react-router'
import { api, money } from '../api.js'
import { usePolling } from '../usePolling.js'
import OrderTable from '../components/OrderTable.jsx'
import { useAuth } from '../auth.jsx'

export default function Admin() {
  const { can } = useAuth()
  const seesOrders = can('VIEW_ALL_ORDERS')
  const seesUsers = can('MANAGE_USERS')
  // Ask only for what this role may read
  const loadAll = useCallback(async () => {
    const [products, orders, users] = await Promise.all([
      api.products(),
      seesOrders ? api.allOrders() : null,
      seesUsers ? api.users() : null,
    ])
    return { products, orders, users }
  }, [seesOrders, seesUsers])
  const { data, error } = usePolling(loadAll, 3000)

  if (!data) return error ? <p className="banner">{error}</p> : <div className="card skeleton tall" />

  const revenue = (data.orders ?? []).filter((o) => o.status === 'COMPLETED').reduce((sum, o) => sum + Number(o.totalPrice), 0)
  const stats = [
    ['Products', data.products.length],
    ['Low or no stock', data.products.filter((p) => p.stockCount <= 5).length],
    data.users && ['Users', data.users.length],
    data.orders && ['Paid in recent orders', money(revenue)],
  ].filter(Boolean)

  return (
    <>
      <h1>Dashboard</h1>
      {error && <p className="banner">{error}</p>}
      <div className="stats">
        {stats.map(([label, value]) => (
          <div key={label} className="card">
            <div className="muted">{label}</div>
            <div className="stat">{value}</div>
          </div>
        ))}
      </div>
      <div className="actions left">
        {can('MANAGE_PRODUCTS') && <Link className="button" to="/manage">Products and sales</Link>}
        {seesUsers && <Link className="button ghost" to="/admin/roles">Assign roles</Link>}
      </div>
      {data.orders && (
        <>
          <h2>Recent orders</h2>
          {data.orders.length === 0 && <p className="muted">No orders yet.</p>}
          <OrderTable orders={data.orders} showCustomer />
        </>
      )}
    </>
  )
}
