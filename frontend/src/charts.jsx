import { useState } from 'react';
import { formatCompact, formatMoney, formatPercent } from './format.js';

// A fixed colour order that was checked for colour-blind readers.
// The second value is the text colour that is readable on top of it.
const SERIES = [
  ['#257de0', '#fff'], ['#f47230', '#191919'], ['#00b894', '#191919'], ['#f2a600', '#191919'],
  ['#ee7fac', '#191919'], ['#008a17', '#fff'], ['#6a4ce2', '#fff'], ['#ec4647', '#fff'],
];
const OTHERS = ['#5d7276', '#fff']; // grey, because it is not one investor
const INVESTOR_COLOUR = SERIES[0][0];
const GP_COLOUR = SERIES[1][0];

/** Progress towards a whole, for example how much of a call is paid. */
export function Meter({ value, max, label }) {
  const percent = max ? Math.min(100, (value / max) * 100) : 0;
  return (
    <div className="meter" role="img" aria-label={`${label}: ${formatPercent(value, max)}`}>
      <span style={{ width: `${percent}%` }} />
    </div>
  );
}

/** The same progress as a circle, with the percentage in the middle. */
export function Ring({ value, max, label }) {
  const percent = max ? Math.min(100, (value / max) * 100) : 0;
  return (
    <svg className="ring" viewBox="0 0 100 100" role="img" aria-label={`${label}: ${formatPercent(value, max)}`}>
      <circle cx="50" cy="50" r="42" />
      {percent > 0 && <circle cx="50" cy="50" r="42" className="ring-value" pathLength="100" strokeDasharray={`${percent} 100`} />}
      <text x="50" y="51">{formatPercent(value, max)}</text>
    </svg>
  );
}

/** Gives every part a colour. With more than eight parts, the smallest ones become "N others". */
function colourParts(parts) {
  let visible = parts;
  if (parts.length > SERIES.length) {
    const largestFirst = [...parts].sort((a, b) => b.value - a.value);
    const others = largestFirst.slice(7);
    visible = [...largestFirst.slice(0, 7), {
      name: `${others.length} others`, value: others.reduce((total, part) => total + part.value, 0), colours: OTHERS,
    }];
  }
  return visible.map((part, index) => ({ ...part, colours: part.colours ?? SERIES[index] }));
}

/** One whole as a circle. The middle shows the total, or the part under the mouse. */
export function Donut({ parts, title }) {
  const [active, setActive] = useState(null);
  const visible = colourParts(parts);
  const total = visible.reduce((all, part) => all + part.value, 0);
  const gap = visible.length > 1 ? 0.8 : 0;
  const shown = visible.find((part) => part.name === active);
  let start = 0;

  return (
    <figure className="donut">
      <div className="donut-chart">
        <svg viewBox="0 0 200 200">
          {visible.map((part) => {
            const share = (part.value / total) * 100;
            const offset = -start;
            start += share;
            return (
              <circle key={part.name} cx="100" cy="100" r="82" pathLength="100" tabIndex={0} role="img"
                aria-label={`${part.name}: ${formatMoney(part.value)}, ${formatPercent(part.value, total)}`}
                stroke={part.colours[0]} strokeDasharray={`${Math.max(0.4, share - gap)} 100`} strokeDashoffset={offset}
                className={shown && shown !== part ? 'faded' : undefined}
                onMouseEnter={() => setActive(part.name)} onMouseLeave={() => setActive(null)}
                onFocus={() => setActive(part.name)} onBlur={() => setActive(null)} />
            );
          })}
        </svg>
        <div className="donut-middle" aria-hidden="true">
          <strong>{formatCompact(shown ? shown.value : total)}</strong>
          <small>{shown ? shown.name : title}</small>
        </div>
      </div>
      <figcaption className="legend donut-legend">
        {visible.map((part) => (
          <span key={part.name}>
            <i style={{ background: part.colours[0] }} />{part.name}<b>{formatPercent(part.value, total)}</b>
          </span>
        ))}
      </figcaption>
    </figure>
  );
}

/** One whole split into parts. Hover or tab through the parts for exact numbers. */
export function SegmentedBar({ parts }) {
  const visible = colourParts(parts);
  const total = visible.reduce((all, part) => all + part.value, 0);
  let start = 0;

  return (
    <figure className="chart">
      <div className="segments">
        {visible.map((part) => {
          const share = (part.value / total) * 100;
          const side = start + share / 2 > 50 ? 'right' : 'left';
          start += share;
          return (
            <span key={part.name} className="segment mark" tabIndex={0} role="img"
              aria-label={`${part.name}: ${formatMoney(part.value)}, ${formatPercent(part.value, total)}`}
              style={{ flexGrow: part.value, background: part.colours[0], color: part.colours[1] }}>
              {share >= 10 && formatPercent(part.value, total)}
              <span className={`tip ${side}`}>
                <strong>{formatMoney(part.value)}</strong>{part.name}, {formatPercent(part.value, total)}
              </span>
            </span>
          );
        })}
      </div>
      <Legend entries={visible.map((part) => [part.name, part.colours[0]])} />
    </figure>
  );
}

function Legend({ entries }) {
  return (
    <figcaption className="legend">
      {entries.map(([name, colour]) => (
        <span key={name}><i style={{ background: colour }} />{name}</span>
      ))}
    </figcaption>
  );
}

/** The four waterfall tiers. Each bar starts where the previous one ended, so money visibly flows down. */
export function CascadeChart({ totals, amount }) {
  const tiers = [
    ['Return of capital', 'Investors get their money back', totals.returnOfCapital, 0],
    ['Preferred return', '8% a year for waiting', totals.preferredReturn, 0],
    ['GP catch-up', 'Until the GP has 20% of the profit', 0, totals.catchUp],
    ['80/20 split', 'The rest is shared', totals.investorSplit, totals.gpSplit],
  ];
  let start = 0;

  return (
    <figure className="chart">
      <ol className="cascade">
        {tiers.map(([name, hint, investors, gp]) => {
          const bars = [['Investors', investors, INVESTOR_COLOUR], ['GP', gp, GP_COLOUR]].map(([who, value, colour]) => {
            const bar = { who, value, colour, left: (start / amount) * 100, width: (value / amount) * 100 };
            start += value;
            return bar;
          });
          return (
            <li key={name} className={investors + gp === 0 ? 'empty' : undefined}>
              <div className="cascade-name"><strong>{name}</strong><small>{hint}</small></div>
              <div className="cascade-track">
                {bars.map((bar) => (
                  <span key={bar.who} className="cascade-bar mark" tabIndex={bar.value ? 0 : -1} role="img"
                    aria-label={`${name}, ${bar.who}: ${formatMoney(bar.value)}`}
                    style={{ left: `${bar.left}%`, width: `${bar.width}%` }}>
                    <span className="fill" style={{ background: bar.colour }} />
                    {bar.value > 0 && (
                      <span className={`tip ${bar.left + bar.width / 2 > 50 ? 'right' : 'left'}`}>
                        <strong>{formatMoney(bar.value)}</strong>{bar.who}, {formatPercent(bar.value, amount)} of the total
                      </span>
                    )}
                  </span>
                ))}
              </div>
              <div className="cascade-value">{formatMoney(investors + gp)}</div>
            </li>
          );
        })}
      </ol>
      <Legend entries={[['Investors', INVESTOR_COLOUR], ['GP (fund manager)', GP_COLOUR]]} />
    </figure>
  );
}
