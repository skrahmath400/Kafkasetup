import { useEffect, useRef } from 'react'

// size (px), left (%), seconds to rise, delay, how far it follows the pointer
const bubbles = [
  [220, 4, 34, -4, 26], [90, 16, 22, -15, 14], [46, 27, 18, -2, 8], [150, 38, 30, -21, 20],
  [28, 47, 16, -9, 6], [70, 58, 21, -17, 12], [260, 68, 40, -28, 30], [36, 76, 17, -6, 7],
  [120, 84, 27, -12, 18], [54, 92, 20, -19, 10], [180, 22, 36, -30, 24], [64, 66, 24, -1, 11],
]

export default function Bubbles() {
  const ref = useRef(null)

  useEffect(() => {
    const move = (e) => {
      ref.current.style.setProperty('--x', (e.clientX / window.innerWidth - 0.5).toFixed(3))
      ref.current.style.setProperty('--y', (e.clientY / window.innerHeight - 0.5).toFixed(3))
    }
    window.addEventListener('pointermove', move)
    return () => window.removeEventListener('pointermove', move)
  }, [])

  return (
    <div className="bubbles" ref={ref} aria-hidden="true">
      {bubbles.map(([size, left, seconds, delay, depth], i) => (
        <span key={i} style={{ left: `${left}%`, animationDuration: `${seconds}s`, animationDelay: `${delay}s` }}>
          <i style={{ width: size, height: size, '--depth': `${depth}px` }} />
        </span>
      ))}
    </div>
  )
}
