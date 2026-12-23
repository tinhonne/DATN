import { handleApiError } from '../../apis/apiError';
import { useState, useEffect, useRef } from "react";
import axiosClient from "../../apis/axiosClient";
import { useCurrentUser } from "../../utils/currentUser";
import "./chatbot.css";
import { MessageOutlined, DeleteOutlined, CloseOutlined } from "@ant-design/icons";

const priceFormat = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });
const slot = value => typeof value === "string" ? value.slice(0,5) : "";

function CourtCards({ courts }) {
  if (!Array.isArray(courts) || !courts.length) return null;
  return (
    <div className="chat-court-list">
      {courts.filter(court => Number.isSafeInteger(court.id) && court.id > 0).map(court => (
        <article className="chat-court-card" key={court.id}>
          {court.image && /^(https?:\/\/|\/(?!\/))/i.test(court.image) && (
            <img className="chat-court-image" src={court.image} alt={court.name} loading="lazy"
                 onError={event => { event.currentTarget.style.display = "none"; }} />
          )}
          <div className="chat-court-info">
            <strong>{court.name}</strong>
            <small>{[court.sport, court.area].filter(Boolean).join(" · ")}</small>
            <strong className="chat-court-price">{priceFormat.format(court.hourlyPrice)}/giờ</strong>
            {court.reviewCount > 0 && <small>★ {court.averageRating}/5 ({court.reviewCount} đánh giá)</small>}
            {court.estimatedCourtCost != null && Number.isFinite(Number(court.estimatedCourtCost)) && (
              <small className="chat-court-estimate">Ước tính tiền sân: <strong>{priceFormat.format(court.estimatedCourtCost)}</strong></small>
            )}
            {Array.isArray(court.recommendationReasons) && court.recommendationReasons.length > 0 && (
              <ul className="chat-court-reasons" aria-label="Lý do gợi ý">
                {court.recommendationReasons.map((reason,index) => <li key={index}>{reason}</li>)}
              </ul>
            )}
            {court.availabilityChecked && (
              <small className="chat-court-available">
                Trống lúc tra cứu: {court.bookingDate} · {slot(court.startTime)}–{slot(court.endTime)}
              </small>
            )}
            <a className="chat-court-action" href={`/product-detail/${court.id}`}>Xem sân và đặt lịch</a>
          </div>
        </article>
      ))}
      <small className="chat-court-note">Giá cơ bản; lịch trống và giá được xác nhận lại khi đặt sân.</small>
    </div>
  );
}

export default function Chatbot() {
  const user = useCurrentUser();
  // Remount the conversation UI when the signed-in account changes.
  return <FloatingChat key={user?.id ?? "guest"} />;
}

function FloatingChat() {
  const [open,setOpen] = useState(false);
  const [messages,setMessages] = useState([]);
  const [text,setText] = useState("");
  const [loading,setLoading] = useState(false);
  const [historyLoading,setHistoryLoading] = useState(false);
  const [userContext,setUserContext] = useState(null);
  const [rateLimitRemaining,setRateLimitRemaining] = useState(null);
  const [rateLimitMax,setRateLimitMax] = useState(null);
  const [isRateLimited,setIsRateLimited] = useState(false);
  const timer = useRef(null);
  const active = useRef(true);
  const scrollRef = useRef(null);
  const [sessionId] = useState(() => {
    const key = "goalguard_chat_session";
    const existing = localStorage.getItem(key);
    if (existing && /^[a-zA-Z0-9_-]{20,128}$/.test(existing)) return existing;
    const bytes = window.crypto.getRandomValues(new Uint8Array(16));
    const id = Array.from(bytes, value => value.toString(16).padStart(2,"0")).join("");
    localStorage.setItem(key,id);
    return id;
  });

  useEffect(() => {
    active.current = true;
    return () => { active.current = false; clearTimeout(timer.current); };
  }, []);

  useEffect(() => {
    if (!open) return;
    let current = true;
    setHistoryLoading(true);
    axiosClient.get("/chatbot/history",{params:{sessionId}}).then(result => {
      if (!current) return;
      setMessages((result?.messages ?? []).map(message => ({
        from: message.role === "user" ? "user" : "bot",
        text: (message.parts ?? []).map(part => part.text).filter(Boolean).join("\n"),
        courts: message.courts ?? []
      })).filter(message => message.text || message.courts.length));
    }).catch(error => { if(current) handleApiError(error); })
      .finally(() => { if(current) setHistoryLoading(false); });
    return () => { current = false; };
  },[open,sessionId]);

  useEffect(() => {
    if (scrollRef.current) scrollRef.current.scrollTop = scrollRef.current.scrollHeight;
  },[messages,loading,historyLoading]);

  const blockFor = seconds => {
    if (!Number.isFinite(seconds) || seconds<=0) return;
    setIsRateLimited(true);
    clearTimeout(timer.current);
    timer.current = setTimeout(() => {
      setRateLimitRemaining(null);
      setIsRateLimited(false);
    },seconds*1000);
  };

  const sendMessage = async () => {
    const message = text.trim();
    if (!message || loading || historyLoading || isRateLimited) return;
    setMessages(prev => [...prev,{from:"user",text:message}]);
    setText("");
    setLoading(true);
    try {
      const data = await axiosClient.post("/chatbot/send",{message,sessionId});
      if (!active.current) return;
      if (!data || typeof data.reply !== "string") throw new Error("Máy chủ không trả về kết quả");
      if (Number.isFinite(data.rateLimitRemaining)) {
        setRateLimitRemaining(data.rateLimitRemaining);
        if (Number.isFinite(data.rateLimitMax)) setRateLimitMax(data.rateLimitMax);
        if (data.rateLimitRemaining === 0) blockFor(data.rateLimitWindowSeconds);
      }
      setUserContext(data.userContext ?? null);
      setMessages(prev => [...prev,{from:"bot",text:data.reply,courts:data.courts ?? []}]);
    } catch(error) {
      if (!active.current) return;
      if(error.response?.status===429) {
        const retry=error.response?.data?.result?.retryAfter;
        if (Number.isFinite(retry)&&retry>0) { setRateLimitRemaining(0); blockFor(retry); }
      }
      setMessages(prev => [...prev,{from:"bot",text:error.response?.data?.message || "Trợ lý đang gặp sự cố. Vui lòng thử lại."}]);
      handleApiError(error);
    } finally {
      if (active.current) setLoading(false);
    }
  };

  const clearChat = async () => {
    if (loading || historyLoading || !window.confirm("Bạn có chắc chắn muốn xóa lịch sử trò chuyện?")) return;
    setLoading(true);
    try {
      await axiosClient.post("/chatbot/clear-history",{sessionId});
      if (active.current) setMessages([]);
      // Clearing history does not reset the server's rate limit.
    } catch(error) {
      if(active.current) handleApiError(error);
    } finally {
      if(active.current) setLoading(false);
    }
  };

  return (
    <>
      <button type="button" className="chatbot-icon" aria-label={open ? "Đóng trợ lý" : "Mở trợ lý đặt sân"}
              onClick={() => { if(!loading) setOpen(!open); }}>
        <span className="icon-pulse"></span><MessageOutlined />
      </button>
      {open && (
        <div className="chatbot-box">
          <div className="chatbot-header">
            <div className="header-info">
              <div className="online-dot"></div><span>Trợ lý tư vấn sân</span>
              {userContext && <span className="user-info" title={userContext.username}>{userContext.username}</span>}
            </div>
            <div className="header-actions">
              {rateLimitRemaining !== null && rateLimitRemaining <= 3 && rateLimitMax !== null &&
                <span className="rate-limit-warning">{rateLimitRemaining}/{rateLimitMax}</span>}
              <button type="button" className="action-btn" title="Xóa lịch sử" aria-label="Xóa lịch sử" onClick={clearChat} disabled={loading || historyLoading}><DeleteOutlined/></button>
              <button type="button" className="action-btn" title="Đóng" aria-label="Đóng" onClick={() => setOpen(false)} disabled={loading}><CloseOutlined/></button>
            </div>
          </div>
          <div className="chatbot-body" ref={scrollRef}>
            {messages.length === 0 && !loading && !historyLoading && (
              <div className="bot-welcome">
                Chào bạn! Mình có thể tư vấn chọn sân theo nhu cầu, ngân sách và sở thích của bạn.
                <div className="chat-suggestions">
                  {["Gợi ý sân cho tôi","Tư vấn sân cho nhóm 6 người, ngân sách 500k trong 2 tiếng","So sánh sân cầu lông ở Hà Đông","Quy định khi phải hủy sân"].map(item =>
                    <button type="button" key={item} onClick={() => setText(item)}>{item}</button>)}
                </div>
              </div>
            )}
            {messages.map((message,index) => (
              <div key={index} className={`message-wrapper ${message.from}`}>
                <div className="message-bubble">
                  <div className="chat-message-text">{message.text}</div>
                  {message.from === "bot" && <CourtCards courts={message.courts}/>}
                </div>
              </div>
            ))}
            {(loading || historyLoading) && <div className="message-wrapper bot"><div className="message-bubble typing">Đang xử lý…</div></div>}
          </div>
          <div className="chatbot-footer">
            <input value={text} onChange={event => setText(event.target.value)} onKeyDown={event => {
              if(event.key === "Enter" && !event.nativeEvent.isComposing) sendMessage();
            }} maxLength={2000} aria-label="Tin nhắn" disabled={isRateLimited || historyLoading}
              placeholder={isRateLimited ? "Vui lòng chờ…" : "Nhập tin nhắn..."}/>
            <button type="button" aria-label="Gửi tin nhắn" onClick={sendMessage}
              disabled={loading || historyLoading || !text.trim() || isRateLimited}>
              <svg viewBox="0 0 24 24" width="24" height="24" fill="currentColor"><path d="M2.01 21L23 12 2.01 3 2 10l15 2-15 2z"/></svg>
            </button>
          </div>
        </div>
      )}
    </>
  );
}
