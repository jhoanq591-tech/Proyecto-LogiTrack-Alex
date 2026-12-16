import { mmss } from '../format';
import { VIDA_TOKEN_MS } from '../store';

interface Props {
  restanteMs: number;
  tamano?: number;
}

/** Cuenta atrás de la vida del token de acceso (15 minutos). */
export function Anillo({ restanteMs, tamano = 52 }: Props) {
  const radio = tamano / 2 - 5;
  const circunferencia = 2 * Math.PI * radio;
  const fraccion = Math.min(1, Math.max(0, restanteMs / VIDA_TOKEN_MS));
  const critico = restanteMs < 60_000;
  return (
    <div
      className={`ring${tamano < 48 ? ' pequeno' : ''}`}
      style={{ width: tamano, height: tamano }}
      role="timer"
      aria-label={`El token vence en ${mmss(restanteMs)}`}
    >
      <svg width={tamano} height={tamano} aria-hidden="true">
        <circle cx={tamano / 2} cy={tamano / 2} r={radio} fill="none" stroke="#ece9f7" strokeWidth="5" />
        <circle
          cx={tamano / 2}
          cy={tamano / 2}
          r={radio}
          fill="none"
          stroke={critico ? '#e5484d' : '#6c4de6'}
          strokeWidth="5"
          strokeLinecap="round"
          strokeDasharray={circunferencia}
          strokeDashoffset={circunferencia * (1 - fraccion)}
          style={{ transition: 'stroke-dashoffset 1s linear, stroke 0.3s' }}
        />
      </svg>
      <b className="num">{mmss(restanteMs)}</b>
    </div>
  );
}
