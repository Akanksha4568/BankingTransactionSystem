
import React, { useEffect, useState } from 'react';
import {
  historyRequest,
  getMyAccounts,
} from '../api/transactions';
import { getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';

const money = (value) =>
  new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
  }).format(Number(value || 0));

const maskAccountNumber = (accountNumber) => {
  if (!accountNumber) return '—';

  const number = String(accountNumber);

  return number.length <= 4 ? number : `****${number.slice(-4)}`;
};

const formatDate = (value) => {
  if (!value) return '—';
  return new Date(value).toLocaleString('en-IN');
};

const getDateGroup = (value) => {
  if (!value) return 'Date unavailable';

  return new Date(value).toLocaleDateString('en-IN', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  });
};

export default function TransactionHistory() {
  const { user } = useAuth();
  const storageKey = `banking_account_id_${user?.userId}`;

  const [accounts, setAccounts] = useState([]);
  const [accountId, setAccountId] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [transactionType, setTransactionType] = useState('');
  const [status, setStatus] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [accountsBusy, setAccountsBusy] = useState(true);
  const [reload, setReload] = useState(0);

  // Load the logged-in user's accounts.
  useEffect(() => {
    let cancelled = false;

    const loadAccounts = async () => {
      if (!user?.userId) {
        setAccountsBusy(false);
        return;
      }

      setAccountsBusy(true);

      try {
        const result = await getMyAccounts();

        if (cancelled) return;

        const accountList = Array.isArray(result) ? result : [];
        setAccounts(accountList);

        const savedId = sessionStorage.getItem(storageKey);
        const savedAccount = accountList.find(
          (account) => String(account.accountId) === String(savedId)
        );

        const selectedId = savedAccount
          ? String(savedAccount.accountId)
          : accountList.length > 0
            ? String(accountList[0].accountId)
            : '';

        setAccountId(selectedId);

        if (selectedId) {
          sessionStorage.setItem(storageKey, selectedId);
        } else {
          setData(null);
        }
      } catch (err) {
        if (!cancelled) {
          setAccounts([]);
          setError(getErrorMessage(err));
        }
      } finally {
        if (!cancelled) setAccountsBusy(false);
      }
    };

    loadAccounts();

    return () => {
      cancelled = true;
    };
  }, [user?.userId, storageKey]);

  // Load transaction history and apply filters.
  useEffect(() => {
    let cancelled = false;

    const loadHistory = async () => {
      if (!accountId || !user?.userId) {
        setData(null);
        setBusy(false);
        return;
      }

      setBusy(true);
      setError('');

      try {
        const result = await historyRequest({
          userId: user.userId,
          accountId: Number(accountId),
          page,
          size: 10,
          transactionType,
          status,
        });

        if (!cancelled) setData(result);
      } catch (err) {
        if (!cancelled) {
          setData(null);
          setError(getErrorMessage(err));
        }
      } finally {
        if (!cancelled) setBusy(false);
      }
    };

    loadHistory();

    return () => {
      cancelled = true;
    };
  }, [
    accountId,
    page,
    transactionType,
    status,
    reload,
    user?.userId,
  ]);

  const handleAccountChange = (value) => {
    setAccountId(value);
    setPage(0);

    if (value) sessionStorage.setItem(storageKey, value);
  };

  const rows = data?.transactions || [];
  const pages = data?.totalPages ?? 0;
  const totalTransactions = data?.totalTransactions ?? 0;

  const groupedTransactions = rows.reduce((groups, transaction) => {
    const date = getDateGroup(transaction.createdAt);

    if (!groups[date]) groups[date] = [];
    groups[date].push(transaction);

    return groups;
  }, {});

  return (
    <>
      <div className="page-heading">
        <div>
          <span className="eyebrow">ACCOUNT ACTIVITY</span>
          <h1>Transaction History</h1>
          <p>Review your deposits, withdrawals and transfers.</p>
        </div>
      </div>

      <div className="panel account-lookup">
        <div>
          <strong>Select Bank Account</strong>
          <small>Choose the account whose transactions you want to review.</small>
        </div>

        <select
          value={accountId}
          onChange={(e) => handleAccountChange(e.target.value)}
          disabled={accountsBusy || accounts.length === 0}
        >
          <option value="">
            {accountsBusy ? 'Loading accounts...' : 'Select account'}
          </option>

          {accounts.map((account) => (
            <option key={account.accountId} value={account.accountId}>
              {maskAccountNumber(account.accountNumber)} - {account.accountType}
            </option>
          ))}
        </select>
      </div>

      <div className="panel account-lookup">
        <div>
          <strong>Filter Transactions</strong>
          <small>Filter by transaction type and status.</small>
        </div>

        <select
          value={transactionType}
          onChange={(e) => {
            setTransactionType(e.target.value);
            setPage(0);
          }}
        >
          <option value="">All transaction types</option>
          <option value="DEPOSIT">Deposit</option>
          <option value="WITHDRAWAL">Withdrawal</option>
          <option value="TRANSFER">Transfer</option>
        </select>

        <select
          value={status}
          onChange={(e) => {
            setStatus(e.target.value);
            setPage(0);
          }}
        >
          <option value="">All statuses</option>
          <option value="SUCCESS">Success</option>
          <option value="FAILED">Failed</option>
          <option value="REJECTED">Rejected</option>
        </select>

        <button
          type="button"
          className="primary-button"
          disabled={busy || !accountId}
          onClick={() => setReload((previous) => previous + 1)}
        >
          Refresh
        </button>
      </div>

      {error && <div className="notice error">{error}</div>}

      <div className="panel table-panel">
        {accountsBusy ? (
          <div className="empty-state">Loading your accounts...</div>
        ) : busy ? (
          <div className="empty-state">Loading transactions...</div>
        ) : accounts.length === 0 ? (
          <div className="empty-state">
            No bank accounts found. Create an account first.
          </div>
        ) : rows.length === 0 ? (
          <div className="empty-state">
            No transactions found for the selected filters.
          </div>
        ) : (
          <div className="transaction-groups">
            {Object.entries(groupedTransactions).map(([date, transactions]) => (
              <section key={date} className="transaction-date-group">
                <h3>{date}</h3>

                <div className="table-scroll">
                  <table>
                    <thead>
                      <tr>
                        <th>ID</th>
                        <th>TYPE</th>
                        <th>FROM</th>
                        <th>TO / RECIPIENT</th>
                        <th>AMOUNT</th>
                        <th>DATE</th>
                        <th>STATUS</th>
                      </tr>
                    </thead>

                    <tbody>
                      {transactions.map((transaction) => (
                        <tr key={transaction.transactionId}>
                          <td>#{transaction.transactionId}</td>

                          <td>
                            <strong>{transaction.transactionType}</strong>
                            {transaction.description && (
                              <small className="cell-sub">
                                {transaction.description}
                              </small>
                            )}
                          </td>

                          <td>
                            <strong>{transaction.fromCustomerName || '—'}</strong>
                            <small className="cell-sub">
                              {transaction.fromAccountNumber || '—'}
                            </small>
                          </td>

                          <td>
                            <strong>{transaction.toCustomerName || '—'}</strong>
                            <small className="cell-sub">
                              {transaction.toAccountNumber || '—'}
                            </small>
                          </td>

                          <td className="amount-cell">
                            {money(transaction.amount)}
                          </td>

                          <td>{formatDate(transaction.createdAt)}</td>

                          <td>
                            <span
                              className={`status ${String(
                                transaction.status || ''
                              ).toLowerCase()}`}
                            >
                              {transaction.status || '—'}
                            </span>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </section>
            ))}
          </div>
        )}
      </div>

      <div className="pagination">
        <span>
          Page {page + 1} of {Math.max(pages, 1)}
          {' · '}
          {totalTransactions} transactions
        </span>

        <div>
          <button
            type="button"
            className="ghost-button"
            disabled={page === 0 || busy}
            onClick={() => setPage((previous) => previous - 1)}
          >
            Previous
          </button>

          <button
            type="button"
            className="ghost-button"
            disabled={!pages || page + 1 >= pages || busy}
            onClick={() => setPage((previous) => previous + 1)}
          >
            Next
          </button>
        </div>
      </div>
    </>
  );
}
