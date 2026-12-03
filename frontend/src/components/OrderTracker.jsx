import UpiCheckout from './UpiCheckout.jsx'

const steps = [
  { title: 'Order placed', detail: 'OrderService queues an orders-placed event' },
  { title: 'Stock held', detail: 'InventoryService queues an orders-reserved event' },
  { title: 'UPI payment', detail: 'PaymentService waits for the webhook' },
  { title: 'Completed', detail: 'orders-paid updates the order' },
]

// How far each status got: steps before "at" are done, "at" is in progress or failed
const progress = {
  PENDING: { at: 1 },
  AWAITING_PAYMENT: { at: 2 },
  COMPLETED: { at: 4 },
  OUT_OF_STOCK: { at: 1, failed: 'Not enough stock. Published to orders-failed.' },
  PAYMENT_FAILED: { at: 2, failed: 'Payment rejected. Stock is released.' },
  PAYMENT_EXPIRED: { at: 2, failed: 'No payment in time. Stock is released.' },
  FAILED: { at: 2, failed: 'The order failed.' },
}

export default function OrderTracker({ order, run }) {
  const { at, failed } = progress[order.status] || { at: 0 }

  return (
    <>
      <ol className="steps">
        {steps.map((step, i) => {
          const state = i < at ? 'done' : i === at ? (failed ? 'failed' : 'current') : 'todo'
          return (
            <li key={step.title} className={state}>
              <strong>{step.title}</strong>
              <div className="muted">{state === 'failed' ? failed : step.detail}</div>
            </li>
          )
        })}
      </ol>
      {order.status !== 'PENDING' && order.status !== 'OUT_OF_STOCK' && (
        <UpiCheckout orderId={order.orderId} run={run} />
      )}
    </>
  )
}
