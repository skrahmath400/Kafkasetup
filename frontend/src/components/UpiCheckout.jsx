import { useEffect, useState } from 'react'
import { QRCodeSVG } from 'qrcode.react'
import { api, money } from '../api.js'

export default function UpiCheckout({ orderId, run }) {
  const [payment, setPayment] = useState(null)
  const [now, setNow] = useState(Date.now())
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let active = true
    const load = () => {
      setNow(Date.now())
      api.checkout(orderId).then((p) => active && setPayment(p)).catch(() => {})
    }
    load()
    const timer = setInterval(load, 1000)
    return () => {
      active = false
      clearInterval(timer)
    }
  }, [orderId])

  if (!payment) return null

  const simulate = async (result) => {
    setBusy(true)
    await run(async () => setPayment(await api.mockPay(orderId, result)))
    setBusy(false)
  }

  if (payment.status !== 'CREATED') {
    return (
      <p className="result">
        Payment of {money(payment.amount)}: <strong>{payment.status}</strong>
        {payment.status === 'EXPIRED' && (
          <button className="secondary" disabled={busy} onClick={() => simulate('SUCCESS')}>
            Simulate late payment (gets refunded)
          </button>
        )}
      </p>
    )
  }

  const seconds = Math.max(0, Math.round((new Date(payment.expiresAt) - now) / 1000))

  return (
    <div className="checkout">
      <QRCodeSVG value={payment.upiLink} size={160} marginSize={2} />
      <div>
        <div className="amount">{money(payment.amount)}</div>
        <div className="muted">
          Expires in {Math.floor(seconds / 60)}:{String(seconds % 60).padStart(2, '0')}
        </div>
        <p className="muted">Demo QR only. Use the buttons to act as the customer.</p>
        <button disabled={busy} onClick={() => simulate('SUCCESS')}>Approve payment</button>
        <button className="secondary" disabled={busy} onClick={() => simulate('FAILED')}>Reject</button>
      </div>
    </div>
  )
}
