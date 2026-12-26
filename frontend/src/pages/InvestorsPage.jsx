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

  return (
    <>
      <div className="page-head">
        <h1>Investors</h1>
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
          : <InvestorList rows={rows} />}
      </Loaded>
    </>
  );
}

function InvestorList({ rows }) {
  const list = useList(rows, { searchIn: ['name', 'email'], defaultSort: 'name' });

  return (
    <>
      <div className="toolbar"><SearchBox list={list} label="Search by name or email" /></div>
      <Card>
        {list.total === 0 ? <Empty>No investor matches “{list.query}”.</Empty> : (
          <SortableTable list={list} columns={[['name', 'Investor'], ['email', 'Email']]}>
            {list.visible.map((investor) => (
              <tr key={investor.id}>
                <td>{investor.name}</td>
                <td>{investor.email}</td>
              </tr>
            ))}
          </SortableTable>
        )}
        <Pager list={list} />
      </Card>
    </>
  );
}
