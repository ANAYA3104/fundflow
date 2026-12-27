// Simple line drawings on a 24 x 24 grid
const PATHS = {
  overview: 'M4 13h6V4H4zM14 20h6v-9h-6zM4 20h6v-3H4zM14 7h6V4h-6z',
  commitments: 'M8 12l3 3 5-6M12 3l8 3v6c0 5-3.500 7.500-8 9-4.500-1.500-8-4-8-9V6z',
  'capital-calls': 'M12 4v11M7 10l5 5 5-5M4 20h16',
  reconciliation: 'M4 8h13M13 4l4 4-4 4M20 16H7M11 12l-4 4 4 4',
  waterfall: 'M4 5h16M8 10h12M12 15h8M16 20h4',
  ledger: 'M5 4h11a3 3 0 013 3v13H8a3 3 0 01-3-3zM9 9h6M9 13h6',
  funds: 'M4 20h16M6 20V10M10 20V10M14 20V10M18 20V10M3 10l9-6 9 6z',
  investors: 'M9 11a3.500 3.500 0 100-7 3.500 3.500 0 000 7zM3 20c0-4 2.500-6 6-6s6 2 6 6M16 4.500a3.500 3.500 0 010 6M18 14.500c2 .8 3 2.700 3 5.500',
  upload: 'M12 16V5M7 10l5-5 5 5M4 20h16',
};

export function Icon({ name }) {
  return <svg className="icon" viewBox="0 0 24 24" aria-hidden="true"><path d={PATHS[name]} /></svg>;
}
