import { money } from '../api.js'

export const discount = (p) => Math.round((1 - p.sellingPrice / p.price) * 100)

export default function Price({ product }) {
  if (product.salePrice == null) return <strong>{money(product.price)}</strong>
  return (
    <span className="price-pair">
      <strong>{money(product.sellingPrice)}</strong>
      <s>{money(product.price)}</s>
    </span>
  )
}
