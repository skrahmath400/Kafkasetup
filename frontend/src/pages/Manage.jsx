import { useState } from 'react'
import { api } from '../api.js'
import { useToast } from '../toast.jsx'
import { usePolling } from '../usePolling.js'
import Price from '../components/Price.jsx'
import { StockLabel } from '../components/ProductCard.jsx'

const empty = { name: '', description: '', price: '', salePrice: '', stockCount: '' }

// An empty sale price means "not on sale"
const details = (form) => ({
  name: form.name,
  description: form.description,
  price: Number(form.price),
  salePrice: form.salePrice === '' ? null : Number(form.salePrice),
})

function Fields({ form, setForm }) {
  const bind = (key) => ({ value: form[key], onChange: (e) => setForm({ ...form, [key]: e.target.value }) })
  const money = { type: 'number', min: '0.01', step: '0.01' }
  return (
    <>
      <label>Name<input required {...bind('name')} /></label>
      <label>Description<input maxLength={255} {...bind('description')} /></label>
      <label>Price (₹)<input required {...money} {...bind('price')} /></label>
      <label>Sale price (₹), empty for no sale<input {...money} {...bind('salePrice')} /></label>
    </>
  )
}

function Row({ product, save }) {
  const [form, setForm] = useState(null) // not null while editing
  const [quantity, setQuantity] = useState('')

  const update = async (event) => {
    event.preventDefault()
    if (await save(() => api.updateProduct(product.id, details(form)), `${form.name} saved`)) setForm(null)
  }

  const restock = async (event) => {
    event.preventDefault()
    if (await save(() => api.restock(product.id, Number(quantity)), `${quantity} added to ${product.name}`)) setQuantity('')
  }

  return (
    <li className="card" data-product={product.name}>
      <div className="between">
        <strong>{product.name}</strong>
        <Price product={product} />
        <span>
          {product.stockCount} <StockLabel count={product.stockCount} />
        </span>
        <form className="inline" onSubmit={restock}>
          <input type="number" min="1" step="1" required placeholder="Qty" aria-label={`Restock ${product.name}`} value={quantity} onChange={(e) => setQuantity(e.target.value)} />
          <button className="ghost">Add stock</button>
        </form>
        <button
          className="ghost"
          onClick={() =>
            setForm(form ? null : { ...product, description: product.description ?? '', salePrice: product.salePrice ?? '' })
          }
        >
          {form ? 'Cancel' : 'Edit / sale'}
        </button>
      </div>
      {form && (
        <form className="form edit" onSubmit={update}>
          <Fields form={form} setForm={setForm} />
          <button>Save</button>
        </form>
      )}
    </li>
  )
}

export default function Manage() {
  const toast = useToast()
  const { data: products, error, refresh } = usePolling(api.products, 3000)
  const [product, setProduct] = useState(empty)

  // Runs a change, reports the result, reloads. Returns true on success.
  const save = async (action, message) => {
    try {
      await action()
      toast(message)
      await refresh()
      return true
    } catch (e) {
      toast(e.message, 'bad')
      return false
    }
  }

  const add = async (event) => {
    event.preventDefault()
    const body = { ...details(product), stockCount: Number(product.stockCount) }
    if (await save(() => api.addProduct(body), `${product.name} added`)) setProduct(empty)
  }

  return (
    <>
      <h1>Products and sales</h1>
      {error && <p className="banner">{error}</p>}
      <div className="manage">
        <form className="card form" onSubmit={add} aria-label="Add product">
          <h2>Add product</h2>
          <Fields form={product} setForm={setProduct} />
          <label>Stock<input type="number" min="0" step="1" required value={product.stockCount} onChange={(e) => setProduct({ ...product, stockCount: e.target.value })} /></label>
          <button>Add product</button>
        </form>
        <ul className="orders">
          {products &&
            [...products].sort((a, b) => b.id - a.id).map((p) => <Row key={p.id} product={p} save={save} />)}
        </ul>
      </div>
    </>
  )
}
