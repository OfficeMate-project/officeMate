import type { HTMLAttributes } from 'react'
import './Card.css'

export default function Card({ className, ...props }: HTMLAttributes<HTMLElement>) {
  return <section className={className ? `card ${className}` : 'card'} {...props} />
}
