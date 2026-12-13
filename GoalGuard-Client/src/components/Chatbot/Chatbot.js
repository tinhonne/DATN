import { useState, useEffect, useRef } from "react";
import axiosClient from "../../apis/axiosClient";
import "./chatbot.css";
import {
  MessageOutlined,
  DeleteOutlined,
  CloseOutlined,
} from "@ant-design/icons";

export default function Chatbot() {
  const [open, setOpen] = useState(false);
  const [messages, setMessages] = useState([]);
  const [text, setText] = useState("");
  const [loading, setLoading] = useState(false);
  const [rateLimitRemaining, setRateLimitRemaining] = useState(10);
  const [userContext, setUserContext] = useState(null);
  const [isRateLimited, setIsRateLimited] = useState(false);
  const rateLimitTimeoutRef = useRef(null);

  const [sessionId] = useState(() => {
    const key = "goalguard_chat_session";
    const existing = localStorage.getItem(key);
    if (existing) return existing;
    const bytes = window.crypto.getRandomValues(new Uint8Array(16));
    const id = Array.from(bytes, value => value.toString(16).padStart(2, "0")).join("");
    localStorage.setItem(key, id);
    return id;
  });

  const scrollRef = useRef(null);

  useEffect(() => {
    if (!open) return;
    let active = true;
    const fetchHistory = async () => {
      try {
        const result = await axiosClient.get("/chatbot/history", { params: { sessionId } });
        if (!active) return;
        const history = result?.data?.messages ?? [];
        setMessages(history.map(message => ({
          from: message.role === "user" ? "user" : "bot",
          text: message.parts[0]?.text || "",
        })).filter(message => message.text.trim() !== ""));
      } catch (error) {
        console.error("Lỗi lấy lịch sử:", error);
      }
    };
    setMessages([]);
    setUserContext(null);
    fetchHistory();
    return () => { active = false; };
  }, [open, sessionId]);

  useEffect(() => {
    if (scrollRef.current) {
      scrollRef.current.scrollTop = scrollRef.current.scrollHeight;
    }
  }, [messages, loading]);

  useEffect(() => () => clearTimeout(rateLimitTimeoutRef.current), []);

  const sendMessage = async () => {
    if (!text.trim() || loading) return;

    // Kiểm tra rate limit trước khi gửi
    if (rateLimitRemaining <= 0) {
      setIsRateLimited(true);
      setMessages((prev) => [...prev, { 
        from: "bot", 
        text: "Bạn đã gửi quá nhiều tin nhắn. Vui lòng chờ 60 giây trước khi thử lại." 
      }]);
      return;
    }

    const userMsg = { from: "user", text: text };
    setMessages((prev) => [...prev, userMsg]);
    setText("");
    setLoading(true);

    try {
      const result = await axiosClient.post("/chatbot/send", { message: text, sessionId });
      if (!result) throw new Error("Máy chủ không trả về kết quả");

      if (result.status) {
        const data = result.data;
        
        // Cập nhật rate limit info
        if (typeof data.rateLimitRemaining === "number") {
          setRateLimitRemaining(data.rateLimitRemaining);
          
          // Auto reset rate limit sau 60 giây nếu vượt quá
          if (data.rateLimitRemaining === 0) {
            if (rateLimitTimeoutRef.current) {
              clearTimeout(rateLimitTimeoutRef.current);
            }
            setIsRateLimited(true);
            rateLimitTimeoutRef.current = setTimeout(() => {
              setRateLimitRemaining(10);
              setIsRateLimited(false);
              console.log("Rate limit reset after 60 seconds");
            }, 60000);
          }
        }
        
        setUserContext(data.userContext || null);

        // Thêm tin nhắn reply
        setMessages((prev) => [...prev, { from: "bot", text: data.reply }]);
        
        // Log API error status
        if (data.hasApiError) {
          console.warn("⚠️ API fallback response được sử dụng");
        }
      } else {
        // Xử lý lỗi rate limit (status: false)
        if (result.data?.retryAfter) {
          setRateLimitRemaining(0);
          setIsRateLimited(true);
          
          // Auto reset rate limit
          if (rateLimitTimeoutRef.current) {
            clearTimeout(rateLimitTimeoutRef.current);
          }
          rateLimitTimeoutRef.current = setTimeout(() => {
            setRateLimitRemaining(10);
            setIsRateLimited(false);
            console.log("Rate limit reset after retry period");
          }, result.data.retryAfter * 1000);
          
          const retryMsg = `Bạn đã gửi quá nhiều tin nhắn. Vui lòng chờ ${result.data.retryAfter} giây.`;
          setMessages((prev) => [...prev, { from: "bot", text: retryMsg }]);
        } else {
          setMessages((prev) => [...prev, { from: "bot", text: result.message }]);
        }
      }
    } catch (error) {
      console.error("Lỗi gửi tin nhắn:", error);
      setMessages((prev) => [...prev, { from: "bot", text: "Lỗi kết nối máy chủ. Vui lòng thử lại." }]);
    } finally {
      setLoading(false);
    }
  };

  // 2. Xóa lịch sử trò chuyện 
  // 3. Xóa lịch sử trò chuyện 
  const clearChat = async () => {
    if (window.confirm("Bạn có chắc chắn muốn xóa lịch sử trò chuyện?")) {
      try {
        const result = await axiosClient.post("/chatbot/clear-history", { sessionId });
        if (result?.status) {
          setMessages([]);
          setRateLimitRemaining(10);
          setIsRateLimited(false);
          
          // Clear rate limit timeout
          if (rateLimitTimeoutRef.current) {
            clearTimeout(rateLimitTimeoutRef.current);
          }
        }
      } catch (err) {
        console.error("Lỗi xóa lịch sử:", err);
      }
    }
  };

  // 4. Render message với hỗ trợ xuống dòng và link clickable
  const renderMessage = (text) => {
    // Chia text thành các dòng
    const lines = text.split('\n');
    
    return lines.map((line, lineIndex) => {
      // Regex để tìm link
      const urlRegex = /(https?:\/\/[^\s]+|\/[^\s]*courts[^\s]*)/gi;
      const parts = [];
      let lastIndex = 0;
      let match;

      while ((match = urlRegex.exec(line)) !== null) {
        // Thêm text trước link
        if (match.index > lastIndex) {
          parts.push(line.substring(lastIndex, match.index));
        }

        // Thêm link
        const url = match[0];
        const isRelative = url.startsWith('/');
        const href = isRelative ? window.location.origin + url : url;

        parts.push(
          <a 
            key={`link-${lineIndex}-${match.index}`}
            href={href} 
            target="_blank" 
            rel="noopener noreferrer"
            style={{ color: '#1677ff', textDecoration: 'underline', cursor: 'pointer' }}
          >
            {url}
          </a>
        );

        lastIndex = urlRegex.lastIndex;
      }

      // Thêm text còn lại
      if (lastIndex < line.length) {
        parts.push(line.substring(lastIndex));
      }

      // Nếu không có link, chỉ thêm text
      if (parts.length === 0) {
        parts.push(line);
      }

      return (
        <div key={lineIndex} style={{ marginBottom: lineIndex < lines.length - 1 ? '6px' : '0' }}>
          {parts}
        </div>
      );
    });
  };

  return (
    <>
      <div className="chatbot-icon" onClick={() => setOpen(!open)}>
  <span className="icon-pulse"></span>
  <MessageOutlined />
</div>

      {open && (
        <div className="chatbot-box">
          <div className="chatbot-header">
            <div className="header-info">
              <div className="online-dot"></div>
              <span>AI Support</span>
              {userContext && (
                <span className="user-info" title={`${userContext.username} - ${userContext.totalBookings} lần đặt sân`}>
                  👤 {userContext.username}
                </span>
              )}
            </div>
            <div className="header-actions">
              {rateLimitRemaining <= 3 && rateLimitRemaining > 0 && (
                <span className="rate-limit-warning" title={`Còn ${rateLimitRemaining}/10 tin nhắn`}>
                  ⚠️ {rateLimitRemaining}/10
                </span>
              )}
              <span
                className="action-btn"
                title="Xóa lịch sử"
                onClick={clearChat}
              >
                <DeleteOutlined />
              </span>
              <span
                className="action-btn"
                onClick={() => setOpen(false)}
              >
                <CloseOutlined />
              </span>
            </div>
          </div>

          <div className="chatbot-body" ref={scrollRef}>
            {messages.length === 0 && !loading && (
              <div className="bot-welcome">Chào bạn! Mình có thể giúp gì cho bạn?</div>
            )}
            {messages.map((m, i) => (
              <div key={i} className={`message-wrapper ${m.from}`}>
                <div className="message-bubble">
                  {renderMessage(m.text)}
                </div>
              </div>
            ))}
            {loading && (
              <div className="message-wrapper bot">
                <div className="message-bubble typing">•••</div>
              </div>
            )}
          </div>

          <div className="chatbot-footer">
            <input
              value={text}
              onChange={(e) => setText(e.target.value)}
              onKeyPress={(e) => e.key === "Enter" && sendMessage()}
              placeholder={isRateLimited ? "Chờ 60 giây..." : "Nhập tin nhắn..."}
              disabled={isRateLimited}
            />
            <button 
              onClick={sendMessage} 
              disabled={loading || !text.trim() || isRateLimited}
              title={isRateLimited ? "Bạn đã vượt quá giới hạn tin nhắn" : "Gửi tin nhắn"}
            >
              <svg viewBox="0 0 24 24" width="24" height="24" fill="currentColor">
                <path d="M2.01 21L23 12 2.01 3 2 10l15 2-15 2z"></path>
              </svg>
            </button>
          </div>
        </div>
      )}
    </>
  );
}