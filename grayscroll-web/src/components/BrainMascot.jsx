import React from 'react';

export function getMoodFromUsage(total, limit, grayscaleTriggered) {
  const ratio = total / Math.max(limit || 30, 1);
  if (grayscaleTriggered || ratio >= 1) return 'overloaded';
  if (ratio >= 0.8) return 'worried';
  if (ratio >= 0.4) return 'alert';
  return 'fresh';
}

export default function BrainMascot({ mood = 'fresh', size = 96, showCaption = true }) {
  const palette = {
    fresh: { fill: '#818CF8', aura: 'rgba(129, 140, 248, 0.18)', label: 'Fresh & Focused' },
    alert: { fill: '#34D399', aura: 'rgba(52, 211, 153, 0.18)', label: 'Staying Mindful' },
    worried: { fill: '#FBBF24', aura: 'rgba(251, 191, 36, 0.18)', label: 'Nearing Limit' },
    overloaded: { fill: '#9CA3AF', aura: 'rgba(156, 163, 175, 0.18)', label: 'Grayscale Rest' }
  }[mood];

  return (
    <div className="flex flex-col items-center gap-1.5">
      <svg width={size} height={size} viewBox="0 0 120 120" aria-label={`Brain mascot: ${palette.label}`}>
        <circle cx="60" cy="60" r="54" fill={palette.aura} />
        <ellipse cx="42" cy="62" rx="25" ry="31" fill={palette.fill} />
        <ellipse cx="78" cy="62" rx="25" ry="31" fill={palette.fill} />
        <ellipse cx="60" cy="42" rx="29" ry="20" fill={palette.fill} />
        <line x1="60" y1="24" x2="60" y2="44" stroke="#090D16" strokeOpacity="0.3" strokeWidth="3.5" strokeLinecap="round" />
        <path d="M 27 42 Q 36 33 46 39" fill="none" stroke="#090D16" strokeOpacity="0.25" strokeWidth="3" strokeLinecap="round" />
        <path d="M 74 39 Q 84 33 93 42" fill="none" stroke="#090D16" strokeOpacity="0.25" strokeWidth="3" strokeLinecap="round" />

        {mood === 'overloaded' ? (
          <>
            <path d="M 41 53 L 49 61 M 49 53 L 41 61" stroke="#090D16" strokeWidth="3.5" strokeLinecap="round" />
            <path d="M 71 53 L 79 61 M 79 53 L 71 61" stroke="#090D16" strokeWidth="3.5" strokeLinecap="round" />
            <ellipse cx="60" cy="76" rx="6" ry="5" fill="#090D16" />
          </>
        ) : mood === 'worried' ? (
          <>
            <line x1="36" y1="47" x2="50" y2="50" stroke="#090D16" strokeWidth="3" strokeLinecap="round" />
            <line x1="84" y1="47" x2="70" y2="50" stroke="#090D16" strokeWidth="3" strokeLinecap="round" />
            <circle cx="45" cy="58" r="5.5" fill="#090D16" />
            <circle cx="75" cy="58" r="5.5" fill="#090D16" />
            <circle cx="45" cy="58" r="2" fill="#FFFFFF" />
            <circle cx="75" cy="58" r="2" fill="#FFFFFF" />
            <path d="M 46 75 Q 53 69 60 75 Q 67 81 74 74" fill="none" stroke="#090D16" strokeWidth="3.5" strokeLinecap="round" />
          </>
        ) : mood === 'alert' ? (
          <>
            <circle cx="45" cy="57" r="4.8" fill="#090D16" />
            <circle cx="75" cy="57" r="4.8" fill="#090D16" />
            <circle cx="94" cy="40" r="3.5" fill="#38BDF8" />
            <line x1="50" y1="74" x2="70" y2="73" stroke="#090D16" strokeWidth="3.5" strokeLinecap="round" />
          </>
        ) : (
          <>
            <circle cx="45" cy="57" r="4.8" fill="#090D16" />
            <circle cx="75" cy="57" r="4.8" fill="#090D16" />
            <circle cx="43.5" cy="55.5" r="1.6" fill="#FFFFFF" />
            <circle cx="73.5" cy="55.5" r="1.6" fill="#FFFFFF" />
            <path d="M 47 71 Q 60 82 73 71" fill="none" stroke="#090D16" strokeWidth="3.8" strokeLinecap="round" />
          </>
        )}
      </svg>
      {showCaption && <span className="text-xs font-medium text-slate-400">{palette.label}</span>}
    </div>
  );
}
