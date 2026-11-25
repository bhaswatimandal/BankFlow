
import { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ArrowLeftRight, ShieldCheck } from "lucide-react";

import { useAuth } from "../context/AuthContext";
import BankFlowLayout from "../components/BankFlowLayout";

import accountService from "../services/accountService";
import transactionService from "../services/transactionService";

import "./FundTransfer.css";

const FundTransfer = () => {
    const { logout, customerId } = useAuth();
    const navigate = useNavigate();

    const [accounts, setAccounts] = useState([]);
    const [loading, setLoading] = useState(true);
    const [accountError, setAccountError] = useState("");

    const [sourceAccountId, setSourceAccountId] = useState("");
    const [recipientAccountNumber, setRecipientAccountNumber] = useState("");
    const [recipientAccount, setRecipientAccount] = useState(null);
    const [lookupLoading, setLookupLoading] = useState(false);
    const [lookupError, setLookupError] = useState("");

    const [amount, setAmount] = useState("");
    const [description, setDescription] = useState("");

    const [submitting, setSubmitting] = useState(false);
    const [transferMessage, setTransferMessage] = useState("");
    const [transferError, setTransferError] = useState("");

    // Retain the same key when retrying the same transfer.
    const idempotencyKeyRef = useRef(null);

    // Load customer's accounts.
    useEffect(() => {
        const loadAccounts = async () => {
            try {
                setLoading(true);
                setAccountError("");

                const response =
                    await accountService.getAccountsByCustomerId(customerId);

                const customerAccounts = Array.isArray(response)
                    ? response
                    : [];

                setAccounts(customerAccounts);

                if (customerAccounts.length > 0) {
                    setSourceAccountId(customerAccounts[0].accountId);
                }
            } catch (error) {
                console.error("Failed to load accounts:", error);
                setAccountError("Unable to load your accounts.");
            } finally {
                setLoading(false);
            }
        };

        if (customerId) {
            loadAccounts();
        } else {
            setLoading(false);
            setAccountError("Customer information is unavailable.");
        }
    }, [customerId]);

    // Logout.
    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    // Handle source account changes.
    const handleSourceAccountChange = (event) => {
        idempotencyKeyRef.current = null;
        setSourceAccountId(event.target.value);
        setTransferMessage("");
        setTransferError("");
    };

    // Handle recipient account number changes.
    const handleDestinationAccountChange = (event) => {
        idempotencyKeyRef.current = null;
        setRecipientAccountNumber(event.target.value);
        setRecipientAccount(null);
        setLookupError("");
        setTransferMessage("");
        setTransferError("");
    };

    // Verify recipient using the account number.
    const handleRecipientLookup = async () => {
        const accountNumber = recipientAccountNumber.trim();

        setRecipientAccount(null);
        setLookupError("");
        setTransferError("");

        if (!accountNumber) {
            setLookupError("Please enter the recipient account number.");
            return;
        }

        try {
            setLookupLoading(true);

            const response =
                await accountService.getAccountByAccountNumber(accountNumber);

            if (!response?.accountId || response.status !== "ACTIVE") {
                setLookupError("Recipient account is not active or valid.");
                return;
            }

            const isOwnAccount = accounts.some(
                (account) => account.accountId === response.accountId
            );

            if (isOwnAccount) {
                setLookupError("You cannot transfer money to your own account.");
                return;
            }

            setRecipientAccount(response);
        } catch (error) {
            console.error("Recipient lookup failed:", error);

            setLookupError(
                error.response?.data?.message ||
                "Recipient account could not be verified. Please check the account number."
            );
        } finally {
            setLookupLoading(false);
        }
    };

    // Handle amount changes.
    const handleAmountChange = (event) => {
        idempotencyKeyRef.current = null;
        setAmount(event.target.value);
        setTransferMessage("");
        setTransferError("");
    };

    // Submit fund transfer.
    const handleTransfer = async (event) => {
        event.preventDefault();

        setTransferMessage("");
        setTransferError("");

        const selectedAccount = accounts.find(
            (account) => account.accountId === sourceAccountId
        );

        if (!selectedAccount) {
            setTransferError("Please select a valid source account.");
            return;
        }

        const destinationId = recipientAccount?.accountId;
        const transferAmount = Number(amount);

        if (!destinationId) {
            setTransferError("Please verify the recipient account first.");
            return;
        }

        if (sourceAccountId === destinationId) {
            setTransferError(
                "Source and destination accounts cannot be the same."
            );
            return;
        }

        if (!Number.isFinite(transferAmount) || transferAmount <= 0) {
            setTransferError("Please enter a valid transfer amount.");
            return;
        }

        try {
            setSubmitting(true);

            // Generate a key once for this transfer.
            // Reuse it if the same request is retried.
            if (!idempotencyKeyRef.current) {
                idempotencyKeyRef.current = crypto.randomUUID();
            }

            const transactionRequest = {
                sourceAccountId: sourceAccountId,
                destinationAccountId: destinationId,
                amount: amount,
                currency: selectedAccount.currency || "INR",
                type: "TRANSFER",
                idempotencyKey: idempotencyKeyRef.current
            };

            await transactionService.createTransaction(transactionRequest);

            // Transfer API succeeded.
            setTransferMessage(
                "Your fund transfer was submitted successfully."
            );

            // A new transfer must use a new idempotency key.
            idempotencyKeyRef.current = null;

            setRecipientAccountNumber("");
            setRecipientAccount(null);
            setLookupError("");
            setAmount("");
            setDescription("");

            // Refresh account balances separately.
            // A refresh failure must not make a successful transfer
            // appear to have failed.
            try {
                const refreshedAccounts =
                    await accountService.getAccountsByCustomerId(customerId);

                setAccounts(
                    Array.isArray(refreshedAccounts)
                        ? refreshedAccounts
                        : []
                );
            } catch (refreshError) {
                console.error(
                    "Transfer succeeded, but account refresh failed:",
                    refreshError
                );
            }

        } catch (error) {
            console.error("Fund transfer failed:", error);

            setTransferError(
                error.response?.data?.message ||
                "Transfer could not be completed. Please verify the details and try again."
            );
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <BankFlowLayout
            navItems={[
                { label: "Dashboard", path: "/customer" },
                { label: "Fund Transfer", path: "/transfer" }
            ]}
            activePage="Fund Transfer"
            onLogout={handleLogout}
        >
            <div className="transfer-page">

                {/* Page Header */}
                <div className="transfer-header">
                    <div>
                        <h1>Fund Transfer</h1>
                        <p>
                            Transfer money securely from your BankFlow account.
                        </p>
                    </div>
                </div>

                {/* Transfer Card */}
                <div className="transfer-card">

                    <div className="transfer-card-heading">
                        <div className="transfer-icon">
                            <ArrowLeftRight size={22} />
                        </div>

                        <div>
                            <h2>New Transfer</h2>
                            <p>
                                Enter the recipient and transfer details.
                            </p>
                        </div>
                    </div>

                    {/* Loading */}
                    {loading ? (
                        <p>Loading your accounts...</p>
                    ) : accountError ? (
                        <p className="transfer-error">
                            {accountError}
                        </p>
                    ) : accounts.length === 0 ? (
                        <p>No active accounts were found.</p>
                    ) : (

                        <form onSubmit={handleTransfer}>

                            {/* Source Account */}
                            <label htmlFor="sourceAccount">
                                From Account
                            </label>

                            <select
                                id="sourceAccount"
                                value={sourceAccountId}
                                onChange={handleSourceAccountChange}
                                required
                                disabled={submitting}
                            >
                                {accounts.map((account) => (
                                    <option
                                        key={account.accountId}
                                        value={account.accountId}
                                    >
                                        {account.accountNumber} — Balance:{" "}
                                        {account.currency || "INR"}{" "}
                                        {Number(
                                            account.balance || 0
                                        ).toFixed(2)}
                                    </option>
                                ))}
                            </select>

                            {/* Recipient Account Number */}
                            <label htmlFor="destinationAccount">
                                Recipient Account Number
                            </label>

                            <div className="recipient-lookup">
                                <input
                                    id="destinationAccount"
                                    type="text"
                                    value={recipientAccountNumber}
                                    onChange={handleDestinationAccountChange}
                                    placeholder="Enter recipient account number"
                                    required
                                    disabled={submitting || lookupLoading}
                                />

                                <button
                                    type="button"
                                    onClick={handleRecipientLookup}
                                    disabled={submitting || lookupLoading}
                                >
                                    {lookupLoading ? "Verifying..." : "Verify"}
                                </button>
                            </div>

                            {lookupError && (
                                <p className="transfer-error">
                                    {lookupError}
                                </p>
                            )}

                            {recipientAccount && (
                                <p className="transfer-success">
                                    Recipient verified successfully. Currency:{" "}
                                    {recipientAccount.currency || "INR"}
                                </p>
                            )}

                            {/* Amount */}
                            <label htmlFor="transferAmount">
                                Amount (INR)
                            </label>

                            <input
                                id="transferAmount"
                                type="number"
                                min="0.01"
                                step="0.01"
                                value={amount}
                                onChange={handleAmountChange}
                                placeholder="Enter amount"
                                required
                                disabled={submitting}
                            />

                            {/* Description */}
                            <label htmlFor="transferDescription">
                                Description (Optional)
                            </label>

                            <input
                                id="transferDescription"
                                type="text"
                                value={description}
                                onChange={(event) =>
                                    setDescription(event.target.value)
                                }
                                placeholder="What's this transfer for?"
                                disabled={submitting}
                            />

                            {/* Security Note */}
                            <div className="transfer-security-note">
                                <ShieldCheck size={18} />
                                <span>
                                    Your transfer will be processed securely.
                                </span>
                            </div>

                            {/* Success Message */}
                            {transferMessage && (
                                <p className="transfer-success">
                                    {transferMessage}
                                </p>
                            )}

                            {/* Error Message */}
                            {transferError && (
                                <p className="transfer-error">
                                    {transferError}
                                </p>
                            )}

                            {/* Submit Button */}
                            <button
                                type="submit"
                                disabled={submitting}
                            >
                                {submitting
                                    ? "Processing Transfer..."
                                    : "Continue to Transfer"}
                            </button>

                        </form>
                    )}
                </div>
            </div>
        </BankFlowLayout>
    );
};

export default FundTransfer;
