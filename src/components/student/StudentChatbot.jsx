import React, { useState, useRef, useEffect } from 'react';
import { MessageSquare, Send, X, Sparkles } from 'lucide-react';
import { chatbotService } from '../../services/chatbotService';

const SUGGESTED_QUESTIONS = [
  'Where is my exam room?',
  'What is my seat number?',
  'What time is my exam?',
  'How do I find Hall A?',
  'Can I change my assigned seat?',
  'What should I do if my seat is broken?',
];

export default function StudentChatbot({ student, publishedAllocations, rooms }) {
  const [open, setOpen] = useState(false);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [messages, setMessages] = useState(() => [
    {
      id: 'welcome',
      sender: 'bot',
      text: `Hi ${student?.name || 'there'}! I'm the SmartSeat AI Assistant. Ask me about your assigned exam room, seat number, timings, or hall directions.`,
    },
  ]);
  const bottomRef = useRef(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, loading, open]);

  const sendMessage = async (textToSend) => {
    const trimmed = String(textToSend ?? input).trim();
    if (!trimmed || loading) return;

    const userMsg = {
      id: `user-${Date.now()}`,
      sender: 'user',
      text: trimmed,
    };
    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setLoading(true);

    const primaryExamId = publishedAllocations?.[0]?.examId || null;

    const res = await chatbotService.askAssistant({
      message: trimmed,
      studentId: student?.rollNumber,
      examId: primaryExamId,
      student,
      publishedAllocations,
      rooms,
    });

    setMessages((prev) => [
      ...prev,
      {
        id: `bot-${Date.now()}`,
        sender: 'bot',
        text: res.reply,
      },
    ]);
    setLoading(false);
  };

  return (
    <div className="no-print">
      {open && (
        <section className="chatbot-window" aria-label="SmartSeat AI Assistant">
          <div className="chatbot-header">
            <div style={{ display: 'flex', alignItems: 'center', gap: 9 }}>
              <Sparkles size={18} color="#a5b4fc" />
              <div>
                <div style={{ fontWeight: 600, fontSize: 14 }}>SmartSeat AI Assistant</div>
                <div style={{ fontSize: 11, color: '#cbd5e1' }}>
                  Roll No: {student?.rollNumber}
                </div>
              </div>
            </div>
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              style={{ color: '#ffffff', padding: 4 }}
              onClick={() => setOpen(false)}
              aria-label="Close AI Assistant"
            >
              <X size={18} />
            </button>
          </div>

          <div className="chatbot-messages">
            {messages.map((msg) => (
              <div key={msg.id} className={`chat-bubble ${msg.sender}`}>
                {msg.text}
              </div>
            ))}
            {loading && (
              <div className="chat-bubble bot">
                <div className="typing-dots" aria-label="Assistant is typing">
                  <span />
                  <span />
                  <span />
                </div>
              </div>
            )}
            <div ref={bottomRef} />
          </div>

          <div className="chatbot-suggestions">
            {SUGGESTED_QUESTIONS.map((q) => (
              <button
                key={q}
                type="button"
                className="suggestion-chip"
                onClick={() => sendMessage(q)}
              >
                {q}
              </button>
            ))}
          </div>

          <form
            className="chatbot-input-row"
            onSubmit={(e) => {
              e.preventDefault();
              sendMessage();
            }}
          >
            <input
              type="text"
              className="form-input"
              placeholder="Ask about your room or seat..."
              value={input}
              onChange={(e) => setInput(e.target.value)}
            />
            <button
              type="submit"
              className="btn btn-secondary"
              disabled={!input.trim() || loading}
              aria-label="Send message"
            >
              <Send size={15} />
            </button>
          </form>
        </section>
      )}

      <button
        type="button"
        className="chatbot-fab"
        onClick={() => setOpen((prev) => !prev)}
        aria-label={open ? 'Close SmartSeat AI Assistant' : 'Open SmartSeat AI Assistant'}
        title="SmartSeat AI Assistant"
      >
        {open ? <X size={24} /> : <MessageSquare size={24} />}
      </button>
    </div>
  );
}
