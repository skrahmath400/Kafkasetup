const KEY = 'kafkworking.session'

// The token is kept in localStorage so a refresh keeps you signed in
export const session = {
  load: () => {
    try {
      return JSON.parse(localStorage.getItem(KEY))
    } catch {
      return null
    }
  },
  save: (value) => localStorage.setItem(KEY, JSON.stringify(value)),
  clear: () => localStorage.removeItem(KEY),
}

let onExpired = () => {}
export const onSessionExpired = (handler) => (onExpired = handler)

async function request(path, body, method = body ? 'POST' : 'GET') {
  const token = session.load()?.token
  const headers = {}
  if (body) headers['Content-Type'] = 'application/json'
  // Login and registration must work even with an old token still stored
  if (token && !['/auth/login', '/auth/register'].includes(path)) headers.Authorization = `Bearer ${token}`

  const response = await fetch(`/api/v1${path}`, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
  })
  const data = await response.json().catch(() => null)
  if (!response.ok) {
    if (response.status === 401 && headers.Authorization) onExpired()
    // Spring returns problem details: { title, detail, status }
    const fallback =
      response.status === 403 ? 'You are not allowed to do that.' : `Request failed (${response.status}). Is the backend running?`
    const error = new Error(data?.detail || fallback)
    error.status = response.status
    throw error
  }
  return data
}

export const api = {
  register: (user) => request('/auth/register', user),
  login: (credentials) => request('/auth/login', credentials),
  me: () => request('/auth/me'),
  products: () => request('/products/all'),
  addProduct: (product) => request('/products/add', product),
  updateProduct: (id, product) => request(`/products/${id}`, product, 'PUT'),
  restock: (id, quantity) => request(`/products/${id}/restock`, { quantity }),
  changeRole: (userId, role) => request(`/users/${userId}/role`, { role }, 'PUT'),
  users: () => request('/users/all'),
  roles: () => request('/roles'),
  permissions: () => request('/roles/permissions'),
  createRole: (role) => request('/roles', role),
  updateRole: (name, role) => request(`/roles/${name}`, role, 'PUT'),
  deleteRole: (name) => request(`/roles/${name}`, null, 'DELETE'),
  myOrders: () => request('/orders'),
  allOrders: () => request('/orders/all'),
  order: (orderId) => request(`/orders/${orderId}`),
  placeOrder: (order) => request('/orders/place', order),
  checkout: (orderId) => request(`/payments/order/${orderId}/checkout`),
  mockPay: (orderId, result) => request(`/mock-upi/${orderId}?result=${result}`, null, 'POST'),
}

export const money = (amount) =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(amount)
