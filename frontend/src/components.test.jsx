import { fireEvent, render, screen } from '@testing-library/react';
import { expect, test, vi } from 'vitest';
import { ApiError } from './api.js';
import { Donut, SegmentedBar } from './charts.jsx';
import { Field, Form, MoneyField } from './components.jsx';
import { formatCompact, formatDate, formatLabel, formatMoney } from './format.js';
import { Distribution } from './pages/WaterfallPage.jsx';

test('formats amounts and codes', () => {
  expect(formatMoney(16640000)).toBe('₹1,66,40,000.00');
  expect(formatMoney(-0.5)).toBe('-₹0.50');
  expect(formatLabel('PARTIALLY_PAID')).toBe('Partially paid');
  expect(formatLabel('DISTRIBUTIONS_TO_GP')).toBe('Distributions to GP');
});

test('uses lakh, crore and Indian dates', () => {
  expect(formatCompact(1500000000)).toBe('₹150 Cr');
  expect(formatCompact(12345678)).toBe('₹1.23 Cr');
  expect(formatCompact(250000)).toBe('₹2.5 L');
  expect(formatCompact(99999)).toBe('₹99,999');
  expect(formatDate('2025-01-15')).toBe('15 Jan 2025');
});

test('an amount field shows the typed number in words', () => {
  render(<MoneyField label="Amount" name="amount" />);
  fireEvent.change(screen.getByLabelText('Amount'), { target: { value: '25000000' } });
  expect(screen.getByText('₹2,50,00,000 (2.5 crore)')).toBeTruthy();
});

test('a form keeps its values and shows the reason when saving fails', async () => {
  const onSubmit = vi.fn().mockRejectedValue(new ApiError(409, { detail: 'Already exists' }));
  render(<Form submitLabel="Save" onSubmit={onSubmit}><Field label="Name" name="name" /></Form>);

  fireEvent.change(screen.getByLabelText('Name'), { target: { value: 'Alpha' } });
  fireEvent.click(screen.getByRole('button', { name: 'Save' }));

  expect((await screen.findByRole('alert')).textContent).toContain('Already exists');
  expect(onSubmit).toHaveBeenCalledWith({ name: 'Alpha' });
  expect(screen.getByLabelText('Name').value).toBe('Alpha');
});

test('shows the waterfall per tier and step by step', () => {
  render(<Distribution distribution={{
    totalAmount: 150000000,
    totals: {
      returnOfCapital: 100000000, preferredReturn: 16640000, catchUp: 4160000,
      investorSplit: 23360000, gpSplit: 5840000, investorTotal: 140000000, gpTotal: 10000000,
    },
    investors: [{
      investorId: 1, investorName: 'Maple Pension', allocated: 150000000, investorTotal: 140000000, gpTotal: 10000000,
      steps: [{ step: 1, name: 'Return of capital', explanation: 'Owed 100', available: 150000000, toInvestor: 100000000, toGp: 0, remaining: 50000000 }],
    }],
  }} />);

  expect(screen.getByLabelText('Preferred return, Investors: ₹1,66,40,000.00').style.width).toMatch(/^11\.09/);
  expect(screen.getByLabelText('80/20 split, GP: ₹58,40,000.00')).toBeTruthy();
  expect(screen.getByText(/Maple Pension: step by step/)).toBeTruthy();
  expect(screen.getByText('Total').closest('tr').textContent).toBe('Total₹14,00,00,000.00₹1,00,00,000.00');
});

test('names every part of the commitment bar with its share', () => {
  render(<SegmentedBar parts={[{ name: 'Maple', value: 75 }, { name: 'Oak', value: 25 }]} />);

  expect(screen.getByLabelText('Maple: ₹75.00, 75%')).toBeTruthy();
  expect(screen.getByLabelText('Oak: ₹25.00, 25%')).toBeTruthy();
});

test('groups the smallest investors when there are too many for one bar', () => {
  render(<SegmentedBar parts={Array.from({ length: 10 }, (_, i) => ({ name: `Investor ${i + 1}`, value: i + 1 }))} />);

  expect(screen.getByLabelText('Investor 10: ₹10.00, 18%')).toBeTruthy();
  expect(screen.getByLabelText('3 others: ₹6.00, 11%')).toBeTruthy(); // 1 + 2 + 3
  expect(screen.queryByLabelText(/Investor 3:/)).toBeNull();
});

test('the circle shows the total, and one investor while pointing at it', () => {
  render(<Donut title="promised" parts={[{ name: 'Maple', value: 75000000 }, { name: 'Oak', value: 25000000 }]} />);
  expect(screen.getByText('₹10 Cr')).toBeTruthy();

  fireEvent.mouseEnter(screen.getByLabelText('Oak: ₹2,50,00,000.00, 25%'));
  expect(screen.getByText('₹2.5 Cr')).toBeTruthy();
});
