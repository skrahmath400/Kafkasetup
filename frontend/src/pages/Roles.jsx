import { useState } from 'react'
import { api } from '../api.js'
import { useAuth } from '../auth.jsx'
import { useToast } from '../toast.jsx'
import { usePolling } from '../usePolling.js'

import { Link } from 'react-router'

export default function Roles() {
  const { user: me, can } = useAuth()
  const toast = useToast()
  const { data: users, error, refresh } = usePolling(api.users, 4000)
  const { data: roles } = usePolling(api.roles, 4000)
  const [search, setSearch] = useState('')

  const change = async (user, role) => {
    if (!window.confirm(`Make ${user.username} (${user.email}) ${role}?`)) return
    try {
      await api.changeRole(user.id, role)
      toast(`${user.username} is now ${role}`)
    } catch (e) {
      toast(e.message, 'bad')
    }
    refresh()
  }

  const shown = users?.filter((u) => `${u.username} ${u.email}`.toLowerCase().includes(search.trim().toLowerCase()))

  return (
    <>
      <h1>User roles</h1>
      <p className="muted">People sign up first; then give them a role here. It takes effect at once.</p>
      {can('MANAGE_ROLES') && (
        <p>
          <Link to="/admin/masters/roles">Add or change roles in the Role master</Link>
        </p>
      )}
      <div className="toolbar">
        <input type="search" placeholder="Find by name or email" aria-label="Find user" value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>
      {error && <p className="banner">{error}</p>}
      {shown && (
        <div className="card">
          <table>
            <thead>
              <tr><th>Name</th><th>Email</th><th>Role</th></tr>
            </thead>
            <tbody>
              {shown.map((u) => (
                <tr key={u.id}>
                  <td>{u.username}</td>
                  <td>{u.email}</td>
                  <td>
                    {!u.role ? (
                      <span className="muted">No login</span>
                    ) : u.id === me.id ? (
                      <span className="muted">{u.role} (you)</span>
                    ) : (
                      <select aria-label={`Role of ${u.email}`} value={u.role} onChange={(e) => change(u, e.target.value)}>
                        {/* Keeps the current value visible while the list loads */}
                        {(roles?.map((r) => r.name) ?? [u.role]).map((name) => (
                          <option key={name}>{name}</option>
                        ))}
                      </select>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  )
}
