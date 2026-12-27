/*
 * The picture behind every page: three investors send money to the fund (the big coin),
 * and the fund pays it out over the four steps of the waterfall. It is decoration only.
 */
const FUND = { x: 960, y: 790 };

// Where each stream starts, and how thick it is: 50%, 30% and 20% of the money
const INVESTORS = [
  { name: 'Pension trust', y: 768, width: 46 },
  { name: 'Insurer', y: 846, width: 28 },
  { name: 'Family office', y: 910, width: 18 },
];

// Each payout leaves the fund at `from`, falls at `x` and continues at `y`
const PAYOUTS = [
  { name: '1. Money back', from: 832, x: 1130, y: 930 },
  { name: '2. 8% return', from: 805, x: 1265, y: 890 },
  { name: '3. Manager catch-up', from: 778, x: 1400, y: 850 },
  { name: '4. Profit split 80/20', from: 751, x: 1535, y: 810 },
];

const inflow = (y, end) => `M-40 ${y}C360 ${y} 520 ${end} ${FUND.x} ${end}`;
const outflow = ({ from, x, y }, shift = 0) => {
  const [top, side, bottom] = [from + shift, x - shift, y + shift]; // keeps the lines of one stream parallel
  return `M${FUND.x} ${top}H${side - 22}Q${side} ${top} ${side} ${top + 22}V${bottom - 22}Q${side} ${bottom} ${side + 22} ${bottom}H1960`;
};

/** A stream is a bundle of thin lines, like threads of silk. */
const threads = (count, draw) => Array.from({ length: count }, (_, i) => (
  <path key={i} d={draw(count === 1 ? 0 : i / (count - 1) - 0.5)} opacity={0.35 + 0.65 * Math.abs(Math.sin(i * 2.4))} />
));

function Coin({ path, distance, seconds }) {
  return (
    <g className="flow-coin" style={{ offsetPath: `path('${path}')`, offsetDistance: `${distance}%`, animationDuration: `${seconds}s`, animationDelay: `${-seconds * distance / 100}s` }}>
      <circle r="13" /><Rupee scale={0.85} />
    </g>
  );
}

const Rupee = ({ scale }) => <path className="rupee" transform={`scale(${scale})`} d="M-5.500-7.500H6M-5.500-3H6M-5.500-7.500H-1.500C4-7.500 4 1.500-1.500 1.500H-5.500L3.500 8.500" />;

export function FundFlow({ intro = false }) {
  return (
    <svg className={`flow ${intro ? 'intro' : ''}`} viewBox="0 640 1920 320" aria-hidden="true">
      <defs>
        <linearGradient id="flow-in" gradientUnits="userSpaceOnUse" x1="0" x2="960"><stop stopColor="#5b7cff" /><stop offset="1" stopColor="#ffb938" /></linearGradient>
        <linearGradient id="flow-out" gradientUnits="userSpaceOnUse" x1="960" x2="1920"><stop stopColor="#ffb938" /><stop offset="1" stopColor="#ff6f4d" /></linearGradient>
        <radialGradient id="flow-glow"><stop stopColor="#ffb938" stopOpacity="0.5" /><stop offset="1" stopColor="#ffb938" stopOpacity="0" /></radialGradient>
        <linearGradient id="flow-gold" x2="1" y2="1"><stop stopColor="#ffe6a6" /><stop offset="0.5" stopColor="#ffb938" /><stop offset="1" stopColor="#d9780f" /></linearGradient>
      </defs>

      <g stroke="url(#flow-in)">
        {INVESTORS.map(({ name, y, width }, i) => (
          <g key={name}>{threads(Math.round(width / 3), (t) => inflow(y + t * width, FUND.y + (i - 1) * 34 + t * width * 0.7))}</g>
        ))}
      </g>
      <g stroke="url(#flow-out)">
        {PAYOUTS.map((payout) => <g key={payout.name}>{threads(6, (t) => outflow(payout, t * 15))}</g>)}
      </g>

      {INVESTORS.flatMap(({ name, y }, i) => [18, 62].map((distance) => (
        <Coin key={name + distance} path={inflow(y, FUND.y + (i - 1) * 34)} distance={distance + i * 9} seconds={16 + i * 3} />
      )))}
      {PAYOUTS.map((payout, i) => <Coin key={payout.name} path={outflow(payout)} distance={74 - i * 9} seconds={18 + i * 2} />)}

      <g transform={`translate(${FUND.x} ${FUND.y})`}>
        <circle r="230" fill="url(#flow-glow)" />
        <circle r="84" fill="url(#flow-gold)" />
        <circle r="70" fill="none" stroke="#9a5208" strokeOpacity="0.55" strokeWidth="2.500" strokeDasharray="1 7" strokeLinecap="round" />
        <Rupee scale={5} />
      </g>

      {intro && (
        <g className="flow-labels">
          {INVESTORS.map(({ name, y, width }) => <text key={name} x="148" y={y - width / 2 - 14}>{name}</text>)}
          <text x={FUND.x} y={FUND.y + 116} textAnchor="middle">The fund</text>
          {PAYOUTS.map(({ name, x, y }) => <text key={name} x={x + 26} y={y - 15}>{name}</text>)}
        </g>
      )}
    </svg>
  );
}
