import { api } from '../api.js';
import { Card, DialogButton, Empty, Field, Form, Loaded } from '../components.jsx';
import { useData } from '../hooks.js';
import { Pager, SearchBox, SortableTable, useList } from '../list.jsx';
import { useToast } from '../toast.jsx';

export default function InvestorsPage() {
  const investors = useData('/api/investors');
  const toast = useToast();

  async function addInvestor(values) {
    await api.post('/api/investors', values);
    investors.reload();
    toast(`${values.name} was added`);
  }

  async function deleteInvestor(investor) {
    await api.delete(`/api/investors/${investor.id}`);
    investors.reload();
    toast(`${investor.name} was deleted`);
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Investors</h1>
          <p>Pension trusts, insurers and family offices that promise money to your funds.</p>
        </div>
        <DialogButton label="New investor" title="Add an investor" className="bright">
          {(close) => (
            <Form submitLabel="Add investor" onSubmit={(values) => addInvestor(values).then(close)}>
              <Field label="Investor name" name="name" maxLength={200} autoFocus />
              <Field label="Email" name="email" type="email" maxLength={254} />
            </Form>
          )}
        </DialogButton>
      </div>
      <Loaded request={investors}>
        {(rows) => rows.length === 0
          ? <Card><Empty>No investors yet. Add the first one with the New investor button.</Empty></Card>
          : <InvestorList rows={rows} onDelete={deleteInvestor} />}
      </Loaded>
    </>
  );
}

/** Sahyadri Pension Trust becomes SP. */
const initials = (name) => name.split(/\s+/).slice(0, 2).map((word) => word.charAt(0).toUpperCase()).join('');

function InvestorList({ rows, onDelete }) {
  const list = useList(rows, { searchIn: ['name', 'email'], defaultSort: 'name' });

  return (
    <>
      <div className="toolbar"><SearchBox list={list} label="Search by name or email" /></div>
      <Card>
        {list.total === 0 ? <Empty>No investor matches “{list.query}”.</Empty> : (
          <SortableTable list={list} columns={[['name', 'Investor'], ['email', 'Email'], ['', '']]}>
            {list.visible.map((investor) => (
              <tr key={investor.id}>
                <td><span className="person"><i aria-hidden="true">{initials(investor.name)}</i>{investor.name}</span></td>
                <td>{investor.email}</td>
                <td>
                  <DialogButton label="Delete" title={`Delete ${investor.name}?`} className="link">
                    {(close) => (
                      <>
                        <p>This works only if the investor has promised nothing to any fund. It cannot be undone.</p>
                        <Form submitLabel="Yes, delete this investor" onSubmit={() => onDelete(investor).then(close)} />
                      </>
                    )}
                  </DialogButton>
                </td>
              </tr>
            ))}
          </SortableTable>
        )}
        <Pager list={list} />
      </Card>
    </>
  );
}
