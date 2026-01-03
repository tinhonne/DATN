import { useState, useEffect, useRef } from "react";
import axios from "axios";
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
  const [userContext, setUserContext] = useState(() => {
    const saved = localStorage.getItem("chatbot_userContext");
    return saved ? JSON.parse(saved) : null;
  });
  const [isRateLimited, setIsRateLimited] = useState(false);
  const rateLimitTimeoutRef = useRef(null);

  // Tạo hoặc lấy sessionId từ localStorage
  const [sessionId] = useState(() => {
    let id = localStorage.getItem("goalguard_session");
    if (!id) {
      id = "ss_" + Math.random().toString(36).substr(2, 9);
      localStorage.setItem("goalguard_session", id);
    }
    return id;
  });

  const scrollRef = useRef(null);

  // 1. Lấy lịch sử chat khi mở khung chat 
  useEffect(() => {
    if (open) {
      fetchHistory();
    }
  }, [open]);

  // Tự động cuộn xuống cuối
  useEffect(() => {
    if (scrollRef.current) {
      scrollRef.current.scrollTop = scrollRef.current.scrollHeight;
    }
  }, [messages, loading]);

  const fetchHistory = async () => {
    try {
      const res = await axios.get(`http://localhost:3100/api/chatbot/history?sessionId=${sessionId}`);
      if (res.data.status) {
        // Xử lý data trả về
        const messagesArray = res.data.data.messages || [];
        const history = messagesArray
          .map(m => ({
            from: m.role === "user" ? "user" : "bot",
            text: m.parts[0]?.text || ""
          }))
          .filter(m => m.text.trim() !== "");
        setMessages(history);
      }
    } catch (err) {
      console.error("Lỗi lấy lịch sử:", err);
    }
  };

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

    // Lấy userId từ localStorage
    const user = JSON.parse(localStorage.getItem("user"));
    const userId = user?.id;
    
    if (!userId) {
      setMessages((prev) => [...prev, { 
        from: "bot", 
        text: "Vui lòng đăng nhập để sử dụng tính năng này." 
      }]);
      return;
    }

    const userMsg = { from: "user", text: text };
    setMessages((prev) => [...prev, userMsg]);
    setText("");
    setLoading(true);

    try {
      const res = await axios.post("http://localhost:3100/api/chatbot/send", {
        message: text,
        sessionId: sessionId,
        userId: userId,
      });

      if (res.data.status) {
        const data = res.data.data;
        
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
        
        // Cập nhật user context và lưu vào localStorage
        if (data.userContext) {
          setUserContext(data.userContext);
          localStorage.setItem("chatbot_userContext", JSON.stringify(data.userContext));
        }

        // Thêm tin nhắn reply
        setMessages((prev) => [...prev, { from: "bot", text: data.reply }]);
        
        // Log API error status
        if (data.hasApiError) {
          console.warn("⚠️ API fallback response được sử dụng");
        }
      } else {
        // Xử lý lỗi rate limit (status: false)
        if (res.data.data?.retryAfter) {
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
          }, res.data.data.retryAfter * 1000);
          
          const retryMsg = `Bạn đã gửi quá nhiều tin nhắn. Vui lòng chờ ${res.data.data.retryAfter} giây.`;
          setMessages((prev) => [...prev, { from: "bot", text: retryMsg }]);
        } else {
          setMessages((prev) => [...prev, { from: "bot", text: res.data.message }]);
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
        const res = await axios.post("http://localhost:3100/api/chatbot/clear-history", { sessionId });
        if (res.data.status) {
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