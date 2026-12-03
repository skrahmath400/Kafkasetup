const tone = { PENDING: 'wait', AWAITING_PAYMENT: 'wait', COMPLETED: 'good' }

export default function StatusBadge({ status }) {
  return <span className={`badge ${tone[status] || 'bad'}`}>{status.replaceAll('_', ' ')}</span>
}
