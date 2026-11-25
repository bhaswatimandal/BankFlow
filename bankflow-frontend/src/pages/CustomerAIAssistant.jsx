
import { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
    Bot,
    Send,
    UserRound,
    Sparkles,
    MessageCircle,
    AlertCircle,
    RefreshCw
} from "lucide-react";

import { useAuth } from "../context/AuthContext";
import BankFlowLayout from "../components/BankFlowLayout";
import aiAssistantService from "../services/aiAssistantService";

import "./CustomerAIAssistant.css";

const SUGGESTED_PROMPTS = [
    "Can you help me understand my recent transactions?",
    "What should I do if I notice an unauthorized transaction?",
    "Can you explain why a transaction might be declined?",
    "How can I check my account balance?"
];

const INITIAL_MESSAGE = {
    id: "welcome",
    sender: "assistant",
    text: "Hello! I'm your BankFlow AI Assistant. I can help with questions about your banking activity, transactions, account information and security. How can I help you today?"
};

const CustomerAIAssistant = () => {
    const { logout } = useAuth();
    const navigate = useNavigate();

    const [messages, setMessages] = useState([INITIAL_MESSAGE]);
    const [message, setMessage] = useState("");
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const messagesEndRef = useRef(null);
    const inputRef = useRef(null);

    useEffect(() => {
        messagesEndRef.current?.scrollIntoView({
            behavior: "smooth"
        });
    }, [messages, loading]);

    const handleLogout = () => {
        logout();
        navigate("/login", { replace: true });
    };

    const handleSendMessage = async (event) => {
        event?.preventDefault();

        const trimmedMessage = message.trim();

        if (!trimmedMessage || loading) {
            return;
        }

        const userMessage = {
            id: `${Date.now()}-user`,
            sender: "user",
            text: trimmedMessage
        };

        setMessages((previous) => [...previous, userMessage]);
        setMessage("");
        setError("");
        setLoading(true);

        try {
            const result = await aiAssistantService.sendMessage(
                trimmedMessage
            );

            if (!result?.response || !result.response.trim()) {
                throw new Error("The assistant returned an empty response.");
            }

            setMessages((previous) => [
                ...previous,
                {
                    id: `${Date.now()}-assistant`,
                    sender: "assistant",
                    text: result.response
                }
            ]);
        } catch (err) {
            console.error("AI assistant request failed:", err);

            setError(
                err?.response?.data?.message ||
                "I couldn't process your message right now. Please try again."
            );
        } finally {
            setLoading(false);
            inputRef.current?.focus();
        }
    };

    const handlePromptClick = (prompt) => {
        setMessage(prompt);
        inputRef.current?.focus();
    };

    return (
        <BankFlowLayout
            activePage="AI Assistant"
            onLogout={handleLogout}
        >
            <main className="ai-assistant-page">
                <section className="ai-assistant-header">
                    <div className="ai-assistant-heading">
                        <span className="ai-assistant-eyebrow">
                            BANKFLOW SUPPORT
                        </span>

                        <h1>AI Banking Assistant</h1>

                        <p>
                            Your smart banking companion, ready to help
                            you understand your banking activity.
                        </p>
                    </div>

                    <div className="ai-assistant-status">
                        <span className="ai-status-dot"></span>
                        AI Assistant
                    </div>
                </section>

                <section className="ai-chat-card">
                    <div className="ai-chat-topbar">
                        <div className="ai-chat-profile">
                            <div className="ai-chat-avatar">
                                <Bot size={23} />
                            </div>

                            <div>
                                <h2>BankFlow Assistant</h2>
                                <span>
                                    <span className="ai-status-dot"></span>
                                    Banking support
                                </span>
                            </div>
                        </div>

                        <div className="ai-chat-secure-label">
                            <Sparkles size={15} />
                            Smart assistance
                        </div>
                    </div>

                    <div className="ai-chat-messages">
                        {messages.map((item) => (
                            <div
                                key={item.id}
                                className={`ai-message-row ${
                                    item.sender === "user"
                                        ? "user-message-row"
                                        : "assistant-message-row"
                                }`}
                            >
                                <div className="ai-message-avatar">
                                    {item.sender === "user" ? (
                                        <UserRound size={18} />
                                    ) : (
                                        <Bot size={18} />
                                    )}
                                </div>

                                <div className="ai-message-content">
                                    <span className="ai-message-sender">
                                        {item.sender === "user"
                                            ? "You"
                                            : "BankFlow Assistant"}
                                    </span>

                                    <div className="ai-message-bubble">
                                        {item.text}
                                    </div>
                                </div>
                            </div>
                        ))}

                        {loading && (
                            <div className="ai-message-row assistant-message-row">
                                <div className="ai-message-avatar">
                                    <Bot size={18} />
                                </div>

                                <div className="ai-message-content">
                                    <span className="ai-message-sender">
                                        BankFlow Assistant
                                    </span>

                                    <div className="ai-message-bubble ai-typing">
                                        <span></span>
                                        <span></span>
                                        <span></span>
                                    </div>
                                </div>
                            </div>
                        )}

                        <div ref={messagesEndRef} />
                    </div>

                    {messages.length === 1 && (
                        <div className="ai-suggestions">
                            <div className="ai-suggestions-heading">
                                <MessageCircle size={17} />
                                <span>Try asking</span>
                            </div>

                            <div className="ai-suggestions-list">
                                {SUGGESTED_PROMPTS.map((prompt) => (
                                    <button
                                        key={prompt}
                                        type="button"
                                        onClick={() => handlePromptClick(prompt)}
                                        disabled={loading}
                                    >
                                        {prompt}
                                    </button>
                                ))}
                            </div>
                        </div>
                    )}

                    {error && (
                        <div className="ai-chat-error" role="alert">
                            <AlertCircle size={17} />
                            <span>{error}</span>

                            <button
                                type="button"
                                onClick={() => setError("")}
                                aria-label="Dismiss error"
                            >
                                ×
                            </button>
                        </div>
                    )}

                    <form
                        className="ai-chat-composer"
                        onSubmit={handleSendMessage}
                    >
                        <input
                            ref={inputRef}
                            type="text"
                            value={message}
                            onChange={(event) => setMessage(event.target.value)}
                            placeholder="Ask anything about your banking..."
                            disabled={loading}
                            aria-label="Type your message"
                        />

                        <button
                            type="submit"
                            disabled={!message.trim() || loading}
                            aria-label="Send message"
                        >
                            {loading ? (
                                <RefreshCw size={19} className="ai-spinning" />
                            ) : (
                                <Send size={19} />
                            )}
                        </button>
                    </form>

                    <p className="ai-chat-disclaimer">
                        AI responses may not always be accurate. Never share
                        your password, PIN or OTP in chat.
                    </p>
                </section>
            </main>
        </BankFlowLayout>
    );
};

export default CustomerAIAssistant;
