import { useEffect } from 'react'
import { Link, NavLink, Route, Routes, useLocation, useNavigate } from 'react-router'
import { Protected, useAuth } from './auth.jsx'
import Home from './pages/Home.jsx'
import Shop from './pages/Shop.jsx'
import ProductPage from './pages/ProductPage.jsx'
import AuthPage from './pages/AuthPage.jsx'
import Orders from './pages/Orders.jsx'
import OrderPage from './pages/OrderPage.jsx'
import Admin from './pages/Admin.jsx'
import Roles from './pages/Roles.jsx'
import RoleMaster from './pages/RoleMaster.jsx'
import Manage from './pages/Manage.jsx'
import Sale from './pages/Sale.jsx'
import Bubbles from './components/Bubbles.jsx'
import NotFound from './pages/NotFound.jsx'

function Nav() {
  const { user, can, logout } = useAuth()
  const navigate = useNavigate()

  return (
    <nav className="nav">
      <Link to="/" className="brand">
        <span className="logo">K</span> Kafkworking
      </Link>
      <div className="links">
        <NavLink to="/" end>Home</NavLink>
        <NavLink to="/shop">Shop</NavLink>
        <NavLink to="/sale">Sale</NavLink>
        {user && <NavLink to="/orders">My orders</NavLink>}
        {can('MANAGE_PRODUCTS') && <NavLink to="/manage">Manage</NavLink>}
        {(can('VIEW_ALL_ORDERS') || can('MANAGE_USERS')) && <NavLink to="/admin" end>Dashboard</NavLink>}
        {can('MANAGE_USERS') && <NavLink to="/admin/roles">User roles</NavLink>}
        {can('MANAGE_ROLES') && <NavLink to="/admin/masters/roles">Role master</NavLink>}
      </div>
      {user ? (
        <div className="account">
          <span className="avatar" title={user.email}>
            {user.username.charAt(0).toUpperCase()}
          </span>
          <button
            className="ghost"
            onClick={() => {
              navigate('/')
              logout()
            }}
          >
            Log out
          </button>
        </div>
      ) : (
        <div className="account">
          <Link className="button ghost" to="/login">
            Log in
          </Link>
          <Link className="button" to="/register">
            Sign up
          </Link>
        </div>
      )}
    </nav>
  )
}

export default function App() {
  const location = useLocation()
  const { user } = useAuth()
  // Braces matter: scrollTo can return a Promise, which React would treat as a clean-up function
  useEffect(() => {
    window.scrollTo(0, 0)
  }, [location.pathname])

  return (
    <>
      <Bubbles />
      <Nav />
      {/* A new key restarts the entry animation, and drops one account's data when another signs in */}
      <main key={`${location.pathname}:${user?.id}`} className="page">
        <Routes location={location}>
          <Route path="/" element={<Home />} />
          <Route path="/shop" element={<Shop />} />
          <Route path="/sale" element={<Sale />} />
          <Route path="/product/:id" element={<ProductPage />} />
          <Route path="/login" element={<AuthPage key="login" mode="login" />} />
          <Route path="/register" element={<AuthPage key="register" mode="register" />} />
          <Route path="/orders" element={<Protected><Orders /></Protected>} />
          <Route path="/orders/:id" element={<Protected><OrderPage /></Protected>} />
          <Route path="/manage" element={<Protected anyOf={['MANAGE_PRODUCTS']}><Manage /></Protected>} />
          <Route path="/admin" element={<Protected anyOf={['VIEW_ALL_ORDERS', 'MANAGE_USERS']}><Admin /></Protected>} />
          <Route path="/admin/roles" element={<Protected anyOf={['MANAGE_USERS']}><Roles /></Protected>} />
          <Route path="/admin/masters/roles" element={<Protected anyOf={['MANAGE_ROLES']}><RoleMaster /></Protected>} />
          <Route path="*" element={<NotFound />} />
        </Routes>
      </main>
      <footer>A learning project: Spring Boot, Kafka and React. Payments are simulated, no real money moves.</footer>
    </>
  )
}
