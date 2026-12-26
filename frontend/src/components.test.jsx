import { fireEvent, render, screen } from '@testing-library/react';
import { expect, test, vi } from 'vitest';
import { ApiError } from './api.js';
import { Field, Form } from './components.jsx';
import { formatLabel, formatMoney } from './format.js';
import { Distribution } from './pages/WaterfallPage.jsx';

test('formats amounts and codes', () => {
  expect(formatMoney(16640000)).toBe('16,640,000.00');
  expect(formatMoney(-0.5)).toBe('-0.50');
  expect(formatLabel('PARTIALLY_PAID')).toBe('Partially paid');
  expect(formatLabel('DISTRIBUTIONS_TO_GP')).toBe('Distributions to GP');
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
    totals: {
      returnOfCapital: 100000000, preferredReturn: 16640000, catchUp: 4160000,
      investorSplit: 23360000, gpSplit: 5840000, investorTotal: 140000000, gpTotal: 10000000,
    },
    investors: [{
      investorId: 1, investorName: 'Maple Pension', allocated: 150000000,
      steps: [{ step: 1, name: 'Return of capital', explanation: 'Owed 100', available: 150000000, toInvestor: 100000000, toGp: 0, remaining: 50000000 }],
    }],
  }} />);

  const totalRow = screen.getByText('Total').closest('tr');
  expect(totalRow.textContent).toBe('Total140,000,000.0010,000,000.00');
  expect(screen.getByText(/Maple Pension: step by step/)).toBeTruthy();
  expect(screen.getByText('50,000,000.00')).toBeTruthy();
});
