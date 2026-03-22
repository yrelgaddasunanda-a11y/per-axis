import clsx from 'clsx'

const STATUS_MAP = {
  // Orders
  PENDING:     { label: 'Pending',     cls: 'badge-yellow' },
  CONFIRMED:   { label: 'Confirmed',   cls: 'badge-blue' },
  PROCESSING:  { label: 'Processing',  cls: 'badge-blue' },
  SHIPPED:     { label: 'Shipped',     cls: 'badge-purple' },
  DELIVERED:   { label: 'Delivered',   cls: 'badge-green' },
  CANCELLED:   { label: 'Cancelled',   cls: 'badge-red' },
  REFUNDED:    { label: 'Refunded',    cls: 'badge-gray' },
  // Payments
  PAID:        { label: 'Paid',        cls: 'badge-green' },
  CREATED:     { label: 'Created',     cls: 'badge-yellow' },
  FAILED:      { label: 'Failed',      cls: 'badge-red' },
  // Products
  ACTIVE:      { label: 'Active',      cls: 'badge-green' },
  INACTIVE:    { label: 'Inactive',    cls: 'badge-gray' },
  DRAFT:       { label: 'Draft',       cls: 'badge-yellow' },
  ARCHIVED:    { label: 'Archived',    cls: 'badge-gray' },
  // Users
  ADMIN:       { label: 'Admin',       cls: 'badge-purple' },
  CUSTOMER:    { label: 'Customer',    cls: 'badge-blue' },
  SUPPORT:     { label: 'Support',     cls: 'badge-yellow' },
  // Support tickets
  OPEN:        { label: 'Open',        cls: 'badge-blue' },
  IN_PROGRESS: { label: 'In Progress', cls: 'badge-yellow' },
  RESOLVED:    { label: 'Resolved',    cls: 'badge-green' },
  CLOSED:      { label: 'Closed',      cls: 'badge-gray' },
  // Health
  UP:          { label: 'UP',          cls: 'badge-green' },
  DOWN:        { label: 'DOWN',        cls: 'badge-red' },
  DEGRADED:    { label: 'Degraded',    cls: 'badge-yellow' },
  // Priority
  LOW:         { label: 'Low',         cls: 'badge-gray' },
  MEDIUM:      { label: 'Medium',      cls: 'badge-blue' },
  HIGH:        { label: 'High',        cls: 'badge-yellow' },
  URGENT:      { label: 'Urgent',      cls: 'badge-red' },
}

export default function StatusBadge({ status, className }) {
  const config = STATUS_MAP[status] ?? { label: status, cls: 'badge-gray' }
  return <span className={clsx(config.cls, className)}>{config.label}</span>
}
