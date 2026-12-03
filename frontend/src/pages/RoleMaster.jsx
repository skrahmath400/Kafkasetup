import { useState } from 'react'
import { api } from '../api.js'
import { useToast } from '../toast.jsx'
import { usePolling } from '../usePolling.js'

const empty = { name: '', description: '', permissions: [] }

export default function RoleMaster() {
  const toast = useToast()
  const { data: roles, error, refresh } = usePolling(api.roles, 4000)
  const { data: permissions } = usePolling(api.permissions, 60000)
  const [form, setForm] = useState(empty)
  const [editing, setEditing] = useState(null) // name of the role being changed

  const reset = () => {
    setEditing(null)
    setForm(empty)
  }

  const toggle = (permission) =>
    setForm((f) => ({
      ...f,
      permissions: f.permissions.includes(permission)
        ? f.permissions.filter((p) => p !== permission)
        : [...f.permissions, permission],
    }))

  const save = async (e) => {
    e.preventDefault()
    try {
      if (editing) await api.updateRole(editing, { description: form.description, permissions: form.permissions })
      else await api.createRole(form)
      toast(`Role ${form.name} ${editing ? 'saved' : 'created'}`)
      reset()
    } catch (err) {
      toast(err.message, 'bad')
    }
    refresh()
  }

  const remove = async (role) => {
    if (!window.confirm(`Delete the role ${role.name}?`)) return
    try {
      await api.deleteRole(role.name)
      toast(`Role ${role.name} deleted`)
      if (editing === role.name) reset()
    } catch (err) {
      toast(err.message, 'bad')
    }
    refresh()
  }

  const edit = (role) => {
    setEditing(role.name)
    setForm({ name: role.name, description: role.description ?? '', permissions: role.permissions })
  }

  return (
    <>
      <h1>Role master</h1>
      <p className="muted">Create a role and tick what it may do, then give it to people under User roles.</p>
      {error && <p className="banner">{error}</p>}
      <div className="manage">
        <form className="card form" onSubmit={save}>
          <h2>{editing ? `Change ${editing}` : 'Add role'}</h2>
          <label>
            Role name
            <input
              required
              minLength={2}
              maxLength={30}
              pattern="[A-Z][A-Z0-9_]+"
              title="Capital letters, digits or _, starting with a letter"
              placeholder="SALES_STAFF"
              disabled={!!editing}
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value.toUpperCase().replace(/ /g, '_') })}
            />
          </label>
          <label>
            Description
            <input maxLength={200} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          </label>
          {permissions?.map((p) => (
            <label key={p.name} className="check">
              <input type="checkbox" checked={form.permissions.includes(p.name)} onChange={() => toggle(p.name)} />
              {p.description}
            </label>
          ))}
          <button type="submit">{editing ? 'Save' : 'Add role'}</button>
          {editing && (
            <button type="button" className="ghost" onClick={reset}>
              Cancel
            </button>
          )}
        </form>

        <ul className="orders">
          {roles?.map((role) => (
            <li key={role.name} className="card">
              <div className="between">
                <strong>{role.name}</strong>
                <span className="muted">
                  {role.users} {role.users === 1 ? 'user' : 'users'}
                </span>
                {role.system ? (
                  <span className="badge wait">System</span>
                ) : (
                  <span className="inline">
                    <button type="button" className="ghost" onClick={() => edit(role)}>Edit</button>
                    <button type="button" className="ghost" onClick={() => remove(role)}>Delete</button>
                  </span>
                )}
              </div>
              {role.description && <p className="muted">{role.description}</p>}
              <div className="muted">
                {role.permissions.length === 0
                  ? 'No extra permissions'
                  : role.permissions.map((p) => permissions?.find((x) => x.name === p)?.description ?? p).join(' · ')}
              </div>
            </li>
          ))}
        </ul>
      </div>
    </>
  )
}
