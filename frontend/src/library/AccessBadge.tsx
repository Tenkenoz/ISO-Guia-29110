import { EyeIcon, GiftIcon, LockIcon, MoneyIcon } from '../components/FieldIcons'

interface AccessBadgeProps {
  accessType: string
}

export function AccessBadge({ accessType }: AccessBadgeProps) {
  const Icon = accessType === 'PAGO'
    ? MoneyIcon
    : accessType === 'GRATUITO'
      ? GiftIcon
      : accessType === 'INSTITUCIONAL'
        ? LockIcon
        : EyeIcon

  return (
    <span className={`access-pill access-${accessType.toLowerCase()}`}>
      <Icon className="access-pill-icon" />
      <span>{accessType}</span>
    </span>
  )
}
