interface SpeechmarkProps {
  size?: 'sm' | 'md' | 'lg'
  className?: string
}

/**
 * Marca de la aplicación: orbe rojo con el signo de cita.
 * Es el único elemento decorativo que no es una llamada a la acción.
 */
export function Speechmark({ size = 'md', className = '' }: SpeechmarkProps) {
  return (
    <span className={`speechmark speechmark-${size} ${className}`.trim()} aria-hidden="true">
      <svg viewBox="0 0 32 32" focusable="false">
        <path
          fill="currentColor"
          d="M9.1 6.6C5.4 9 3.5 12.2 3.5 16c0 4.4 2.8 7.3 6.4 7.3 3.2 0 5.5-2.1 5.5-5.2 0-2.9-2-5-4.9-5-.5 0-1.1.1-1.5.2.6-2 2.2-3.6 4.3-4.8L9.1 6.6Z"
        />
        <path
          fill="currentColor"
          d="M22.8 6.6c-3.7 2.4-5.6 5.6-5.6 9.4 0 4.4 2.8 7.3 6.4 7.3 3.2 0 5.5-2.1 5.5-5.2 0-2.9-2-5-4.9-5-.5 0-1.1.1-1.5.2.6-2 2.2-3.6 4.3-4.8l-4.2-1.9Z"
        />
      </svg>
    </span>
  )
}
