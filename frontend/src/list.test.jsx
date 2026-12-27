import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { expect, test } from 'vitest';
import { InvestorPicker } from './pages/CommitmentsPage.jsx';
import { FundList } from './pages/FundsPage.jsx';

const funds = (count) => Array.from({ length: count }, (_, i) => ({
  id: i + 1, name: `Fund ${i + 1}`, vintageYear: 2020, committed: (i + 1) * 1000, called: 0, investorCount: 2,
}));

const show = (rows, address = '/funds') => render(<MemoryRouter initialEntries={[address]}><FundList rows={rows} /></MemoryRouter>);
const names = () => screen.getAllByRole('link').map((link) => link.textContent);

test('shows a few funds as cards and many as a table', () => {
  const { unmount } = show(funds(6));
  expect(screen.queryByRole('table')).toBeNull();
  unmount();

  show(funds(7));
  expect(screen.getByRole('table')).toBeTruthy();
  fireEvent.click(screen.getByRole('button', { name: 'Cards' }));
  expect(screen.queryByRole('table')).toBeNull();
});

test('goes through the pages, and Fund 2 comes before Fund 10', () => {
  show(funds(25));
  expect(names()).toEqual(funds(10).map((fund) => fund.name));

  fireEvent.click(screen.getByRole('button', { name: 'Next' }));
  fireEvent.click(screen.getByRole('button', { name: 'Next' }));
  expect(screen.getByText('21 to 25 of 25')).toBeTruthy();
  expect(names()).toHaveLength(5);
  expect(screen.getByRole('button', { name: 'Next' }).disabled).toBe(true);
});

test('sorts by amount with the largest first, then the other way round', () => {
  show(funds(25), '/funds?page=2');
  fireEvent.click(screen.getByRole('button', { name: /Committed/ }));
  expect(names()[0]).toBe('Fund 25');

  fireEvent.click(screen.getByRole('button', { name: /Committed/ }));
  expect(names()[0]).toBe('Fund 1');
  expect(screen.getByRole('columnheader', { name: /Committed/ }).getAttribute('aria-sort')).toBe('ascending');
});

test('searching starts again at the first page', () => {
  show(funds(25), '/funds?page=3');
  fireEvent.change(screen.getByLabelText('Search by name or year'), { target: { value: 'FUND 1' } });
  expect(names()).toHaveLength(10); // Fund 1 and Fund 10 to 18
  expect(screen.getByText('1 to 10 of 11')).toBeTruthy();

  fireEvent.change(screen.getByLabelText('Search by name or year'), { target: { value: 'xyz' } });
  expect(screen.getByText('No fund matches “xyz”.')).toBeTruthy();
});

test('the chosen investor stays visible while searching for another', () => {
  render(<InvestorPicker investors={[
    { id: 1, name: 'Maple Pension', email: 'ops@maple.example' },
    { id: 2, name: 'Oak Endowment', email: 'ops@oak.example' },
    { id: 3, name: 'Elm Foundation', email: 'ops@elm.example' },
  ]} />);
  fireEvent.click(screen.getByRole('radio', { name: /Maple/ }));
  fireEvent.change(screen.getByLabelText('Find an investor'), { target: { value: 'oak' } });

  expect(screen.getAllByRole('radio').map((radio) => radio.value)).toEqual(['1', '2']);
  expect(screen.getByRole('radio', { name: /Maple/ }).checked).toBe(true);
});

test('closed funds have their own list', () => {
  const rows = [
    { id: 1, name: 'Active Fund', vintageYear: 2025, committed: 100, called: 50, investorCount: 1, endedOn: null },
    { id: 2, name: 'Finished Fund', vintageYear: 2015, committed: 100, called: 100, investorCount: 1, endedOn: '2026-06-30' },
  ];
  show(rows);
  expect(screen.getByText('Active Fund')).toBeTruthy();
  expect(screen.queryByText('Finished Fund')).toBeNull();

  fireEvent.click(screen.getByRole('button', { name: 'Closed (1)' }));
  expect(screen.queryByText('Active Fund')).toBeNull();
  expect(screen.getByText('30 Jun 2026')).toBeTruthy();
});
