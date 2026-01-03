const { GoogleGenerativeAI } = require("@google/generative-ai");
const fs = require('fs');
const path = require('path');

// Import services & utils
const bookingService = require("../services/bookingService");
const reviewService = require("../services/reviewService");
const courtService = require("../services/courtService");
const userInsightBuilder = require("../utils/userInsight");
const promptBuilder = require("../utils/promptBuilder");

// Khởi tạo Gemini
const genAI = new GoogleGenerativeAI(process.env.GEMINI_API_KEY || "");

// Lưu lịch sử chat theo session
const conversationHistory = {};

// === CACHING SYSTEM ===
// Cache recommended courts per user (1 hour TTL)
const recommendedCourtsCache = {}; // { userId -> { data, timestamp } }
const CACHE_TTL = 60 * 60 * 1000; // 1 hour in milliseconds

// === RATE LIMITING ===
// Track messages per user per minute (10 msgs/min max)
const rateLimitMap = {}; // { sessionId -> { timestamps: [...], blockedUntil } }
const RATE_LIMIT_WINDOW = 60 * 1000; // 1 minute
const RATE_LIMIT_MAX = 10; // max messages per window

// === BEHAVIOR LOGGING ===
// Log user interactions for analytics
const logsDir = path.join(__dirname, '../../logs/chatbot');
if (!fs.existsSync(logsDir)) {
  fs.mkdirSync(logsDir, { recursive: true });
}

// === CONSTANTS ===
const MODEL_NAME = "models/gemini-2.5-flash-lite";
const MAX_HISTORY_LENGTH = 50; // INCREASED from 20 to 50
const MAX_RECOMMENDATIONS = 5;

/**
 * HELPER: Log API errors to file for debugging
 */
function _logApiError(sessionId, userId, error, context = {}) {
  try {
    const timestamp = new Date().toISOString();
    const errorLog = {
      timestamp,
      sessionId,
      userId,
      error: error.message,
      stack: error.stack,
      model: MODEL_NAME,
      context
    };

    const logFile = path.join(logsDir, `api-errors-${new Date().toISOString().split('T')[0]}.jsonl`);
    fs.appendFileSync(logFile, JSON.stringify(errorLog) + '\n');
    
    console.error(`[ChatbotAPI] Error logged to ${logFile}`);
  } catch (logError) {
    console.error('[ChatbotAPI] Failed to write error log:', logError.message);
  }
}

/**
 * HELPER: Check and enforce rate limiting
 */
function _checkRateLimit(sessionId) {
  const now = Date.now();
  
  if (!rateLimitMap[sessionId]) {
    rateLimitMap[sessionId] = { timestamps: [], blockedUntil: null };
  }

  const record = rateLimitMap[sessionId];

  // If previously blocked, check if block time has passed
  if (record.blockedUntil && now < record.blockedUntil) {
    const retryAfterSeconds = Math.ceil((record.blockedUntil - now) / 1000);
    console.warn(`[RateLimit] Session ${sessionId.substring(0, 10)}... BLOCKED. Retry after ${retryAfterSeconds}s`);
    return { 
      allowed: false, 
      remainingRequests: 0,
      retryAfterSeconds 
    };
  }

  // Clear old timestamps outside rate limit window
  record.timestamps = record.timestamps.filter(ts => now - ts < RATE_LIMIT_WINDOW);

  if (record.timestamps.length >= RATE_LIMIT_MAX) {
    // Block for 1 minute
    record.blockedUntil = now + RATE_LIMIT_WINDOW;
    console.warn(`[RateLimit] Session ${sessionId.substring(0, 10)}... EXCEEDED LIMIT. Blocked until ${new Date(record.blockedUntil)}`);
    return {
      allowed: false,
      remainingRequests: 0,
      retryAfterSeconds: 60
    };
  }

  // Record this request
  record.timestamps.push(now);
  record.blockedUntil = null;

  const remainingRequests = RATE_LIMIT_MAX - record.timestamps.length;
  console.log(`[RateLimit] Session ${sessionId.substring(0, 10)}... OK. Remaining: ${remainingRequests}/${RATE_LIMIT_MAX}`);

  return { 
    allowed: true, 
    remainingRequests,
    retryAfterSeconds: 0
  };
}

/**
 * HELPER: Get cached recommended courts
 */
function _getCachedRecommendations(userId) {
  if (!userId || !recommendedCourtsCache[userId]) {
    return null;
  }

  const cache = recommendedCourtsCache[userId];
  const now = Date.now();

  // Check if cache expired
  if (now - cache.timestamp > CACHE_TTL) {
    console.log(`[Cache] Recommendations for user ${userId} EXPIRED`);
    delete recommendedCourtsCache[userId];
    return null;
  }

  console.log(`[Cache] Recommendations for user ${userId} HIT (age: ${Math.round((now - cache.timestamp) / 1000)}s)`);
  return { data: cache.data, isCached: true };
}

/**
 * HELPER: Set cache for recommended courts
 */
function _setCachedRecommendations(userId, courts) {
  if (!userId) return;
  
  recommendedCourtsCache[userId] = {
    data: courts,
    timestamp: Date.now()
  };
  console.log(`[Cache] Cached ${courts.length} recommendations for user ${userId} (expires in 1h)`);
}

/**
 * HELPER: Log user behavior for analytics
 */
function _logBehavior(userId, sessionId, action, data = {}) {
  try {
    const timestamp = new Date().toISOString();
    const logEntry = {
      timestamp,
      userId,
      sessionId,
      action,
      ...data
    };

    const logFile = path.join(logsDir, `chatbot-${new Date().toISOString().split('T')[0]}.jsonl`);
    fs.appendFileSync(logFile, JSON.stringify(logEntry) + '\n');
    
    console.log(`[Analytics] ${action} logged for user ${userId}`);
  } catch (error) {
    console.error('[Analytics] Logging error:', error.message);
  }
}

/**
 * HELPER: Get fallback response when API fails
 */
function _getFallbackResponse(userInsight, recommendedCourts) {
  // Handle case where there are no courts
  if (!recommendedCourts || recommendedCourts.length === 0) {
    return "Xin lỗi, hiện tại tôi gặp sự cố kỹ thuật. Vui lòng thử lại sau ít phút. Bạn có thể liên hệ với đội hỗ trợ nếu sự cố tiếp tục xảy ra.";
  }

  const courtNames = recommendedCourts
    .slice(0, 3)
    .map((c, i) => `${i + 1}. ${c.name} (${c.area_name}, ${c.price}₫)`)
    .join('\n');

  const defaultMessages = [
    `Xin lỗi, tôi có lỗi kỹ thuật lúc này. Dựa trên lịch sử của bạn, tôi có thể gợi ý:\n\n${courtNames}\n\nVui lòng thử lại sau ít phút.`,
    `Tôi đang gặp vấn đề kết nối. Để giúp bạn tốt hơn, tôi gợi ý các sân phổ biến:\n\n${courtNames}\n\nVui lòng chờ và thử lại.`,
    `Hiện tại tôi không thể trò chuyện, nhưng tôi biết bạn thích chơi tại:\n\n${courtNames}\n\nVui lòng quay lại sau.`
  ];

  return defaultMessages[Math.floor(Math.random() * defaultMessages.length)];
}

/**
 * Main handler: Send message to chatbot
 * Flow:
 * 1. Validate input & userId (REQUIRED for personalization)
 * 2. Check rate limiting
 * 3. Query user info (age, name) from DB
 * 4. Build user insight từ database (booking history)
 * 5. Check cache for recommendations
 * 6. Lấy court recommendations (with caching)
 * 7. Build dynamic prompt WITH context
 * 8. Call Gemini API (with fallback on error)
 * 9. Log behavior for analytics
 * 10. Return reply
 */
const sendMessage = async (req, res) => {
  try {
    const { message, sessionId, userId: userIdRaw } = req.body;

    // ✅ TYPE CONVERSION: Ép userId thành number
    const userId = parseInt(userIdRaw);

    console.log('[ChatbotController] sendMessage START - userId:', userId, 'sessionId:', sessionId?.substring(0, 10) + '...', 'userIdType:', typeof userId);

    // === VALIDATION ===
    if (!message?.trim()) {
      console.warn('[ChatbotController] Message validation FAILED - empty message');
      return res.json({ status: false, message: "Vui lòng nhập tin nhắn" });
    }

    if (!process.env.GEMINI_API_KEY) {
      console.error('[ChatbotController] GEMINI_API_KEY not configured');
      return res.json({ status: false, message: "Chưa cấu hình API Key Gemini" });
    }

    if (!sessionId) {
      console.warn('[ChatbotController] Session validation FAILED - no sessionId');
      return res.json({ status: false, message: "Thiếu sessionId" });
    }

    // ❌ REQUIRED: userId không được null/NaN để có personalization
    if (!userId || isNaN(userId) || userId <= 0) {
      console.warn('[ChatbotController] userId validation FAILED - value:', userIdRaw, 'parsed:', userId);
      return res.json({ 
        status: false, 
        message: "userId không hợp lệ. Vui lòng đăng nhập để có tư vấn cá nhân hóa.",
        data: { requireLogin: true }
      });
    }

    // === CHECK RATE LIMITING ===
    const rateLimitCheck = _checkRateLimit(sessionId);
    if (!rateLimitCheck.allowed) {
      console.warn(`[ChatbotController] Rate limit exceeded for session ${sessionId.substring(0, 10)}...`);
      _logBehavior(userId, sessionId, 'RATE_LIMIT_EXCEEDED', {
        retryAfterSeconds: rateLimitCheck.retryAfterSeconds
      });
      return res.json({
        status: false,
        message: `Bạn đã gửi quá nhiều tin nhắn. Vui lòng chờ ${rateLimitCheck.retryAfterSeconds} giây.`,
        data: { retryAfter: rateLimitCheck.retryAfterSeconds }
      });
    }

    // === FETCH USER INFO FROM DATABASE ===
    let userInfo = null;
    try {
      const db = require('../config/db');
      const userQuery = 'SELECT id, username, email, age, gender FROM users WHERE id = ?';
      const [userRows] = await db.execute(userQuery, [userId]);
      
      if (userRows.length === 0) {
        console.warn('[ChatbotController] User not found in DB - userId:', userId);
        _logBehavior(userId, sessionId, 'USER_NOT_FOUND');
        return res.json({ 
          status: false, 
          message: "Người dùng không tồn tại trong hệ thống" 
        });
      }
      
      userInfo = userRows[0];
      console.log('[ChatbotController] User info from DB - name:', userInfo.username, 'age:', userInfo.age);
    } catch (error) {
      console.error('[ChatbotController] Error querying user info:', error.message);
      _logBehavior(userId, sessionId, 'USER_QUERY_ERROR', { error: error.message });
      return res.json({ 
        status: false, 
        message: "Lỗi lấy thông tin người dùng: " + error.message 
      });
    }

    // === BUILD USER INSIGHT & GET RECOMMENDATIONS (WITH CACHING) ===
    let userInsight = {};
    let recommendedCourts = [];

    try {
      // Xây dựng insight từ user data (booking history từ DB)
      userInsight = await userInsightBuilder.buildUserInsight(userId);
      
      if (!userInsight || !userInsight.bookingStats) {
        console.warn('[ChatbotController] Invalid user insight structure - using default');
        userInsight = _getDefaultInsight();
      }
      
      console.log('[ChatbotController] User insight built - totalBookings:', userInsight.bookingStats.totalBookings);

      // ⭐ CHECK CACHE FIRST
      const cachedResult = _getCachedRecommendations(userId);
      if (cachedResult) {
        recommendedCourts = cachedResult.data;
        _logBehavior(userId, sessionId, 'CACHE_HIT', { recommendationCount: recommendedCourts.length });
      } else {
        // Lấy danh sách sân gợi ý dựa trên preferences
        const avoidedCourtIds = userInsight._technical?.avoidedCourtIds || [];

        try {
          recommendedCourts = await courtService.getRecommendedCourts(
            {
              preferredFieldTypeIds: userInsight._technical?.preferredFieldTypeIds || [],
              preferredAreaIds: userInsight._technical?.preferredAreaIds || [],
              priceRange: userInsight._technical?.priceRange || { min: 0, max: 999999999 }
            },
            avoidedCourtIds,
            MAX_RECOMMENDATIONS
          );
        } catch (courtError) {
          console.warn('[ChatbotController] Error getting recommended courts:', courtError.message);
          recommendedCourts = [];
        }
        
        // ⭐ CACHE RECOMMENDATIONS
        if (recommendedCourts && recommendedCourts.length > 0) {
          _setCachedRecommendations(userId, recommendedCourts);
        }
        _logBehavior(userId, sessionId, 'CACHE_MISS', { recommendationCount: recommendedCourts?.length || 0 });
      }

      console.log('[ChatbotController] Recommended courts fetched - count:', recommendedCourts?.length || 0);
    } catch (error) {
      console.error("[ChatbotController] Error building insight:", error.message);
      _logBehavior(userId, sessionId, 'INSIGHT_ERROR', { error: error.message });
      // Use default insight if error
      userInsight = _getDefaultInsight();
      recommendedCourts = [];
    }

    // === INITIALIZE CONVERSATION HISTORY ===
    if (!conversationHistory[sessionId]) {
      conversationHistory[sessionId] = [];
      console.log('[ChatbotController] New conversation history initialized for session:', sessionId?.substring(0, 10) + '...');
    }

    // ⭐ FIX: Tính conversationLength TRƯỚC khi build prompt
    const conversationLength = conversationHistory[sessionId].length;

    // === BUILD DYNAMIC PROMPT (WITH FULL CONTEXT) ===
    const dynamicPrompt = promptBuilder.buildDynamicPrompt(
      userInsight,
      userInfo,
      recommendedCourts,
      message,
      conversationLength
    );

    console.log('[ChatbotController] Prompt built - length:', dynamicPrompt.length, 'chars | conversationLength:', conversationLength);

    // === CALL GEMINI API (WITH ERROR HANDLING & FALLBACK) ===
    let reply;
    let apiError = null;

    try {
      const model = genAI.getGenerativeModel({ model: MODEL_NAME });

      const contents = [
        {
          role: "user",
          parts: [{ text: dynamicPrompt }]
        }
      ];

      if (conversationHistory[sessionId].length > 0) {
        contents.unshift(...conversationHistory[sessionId]);
        console.log('[ChatbotController] Added conversation history - messages count:', conversationHistory[sessionId].length);
      }

      console.log('[ChatbotController] Calling Gemini API with model:', MODEL_NAME);
      console.log('[ChatbotController] Prompt length:', dynamicPrompt.length, 'chars');
      
      const result = await model.generateContent({ contents });

      reply = result.response?.text() || null;

      if (!reply) {
        throw new Error('Empty response from Gemini API');
      }

      console.log('[ChatbotController] ✅ Gemini replied successfully - length:', reply.length, 'chars');
      _logBehavior(userId, sessionId, 'MESSAGE_SUCCESS', { replyLength: reply.length });
    } catch (error) {
      console.error('[ChatbotController] ❌ Gemini API error:', error.message);
      console.error('[ChatbotController] Error details:', error);
      _logApiError(sessionId, userId, error, { userMessage: message, modelUsed: MODEL_NAME });
      apiError = error.message;

      // ⭐ FALLBACK RESPONSE when API fails
      reply = _getFallbackResponse(userInsight, recommendedCourts);
      console.log('[ChatbotController] Using fallback response');
      _logBehavior(userId, sessionId, 'API_FALLBACK', { error: apiError, fallbackLength: reply.length });
    }

    // === SAVE HISTORY (EVEN IF FALLBACK USED) ===
    conversationHistory[sessionId].push(
      { role: "user", parts: [{ text: message }] },
      { role: "model", parts: [{ text: reply }] }
    );

    // ⭐ Giữ tối đa MAX_HISTORY_LENGTH messages (now 50)
    if (conversationHistory[sessionId].length > MAX_HISTORY_LENGTH) {
      conversationHistory[sessionId] =
        conversationHistory[sessionId].slice(-MAX_HISTORY_LENGTH);
      console.log('[ChatbotController] History trimmed to MAX_HISTORY_LENGTH:', MAX_HISTORY_LENGTH);
    }

    console.log('[ChatbotController] sendMessage SUCCESS');

    // === RESPONSE ===
    return res.json({
      status: true,
      message: "Gửi tin nhắn thành công",
      data: {
        reply,
        timestamp: new Date(),
        userContext: {
          username: userInfo.username,
          age: userInfo.age,
          gender: userInfo.gender,
          totalBookings: userInsight.bookingStats.totalBookings
        },
        recommendationsCount: recommendedCourts.length,
        rateLimitRemaining: rateLimitCheck.remainingRequests,
        hasApiError: !!apiError
      }
    });
  } catch (error) {
    console.error("[ChatbotController] ❌ sendMessage FAILED:", error.message);
    console.error("[ChatbotController] Error stack:", error.stack);
    const sessionId = req.body?.sessionId;
    const userId = req.body?.userId;
    _logApiError(sessionId, userId || 'unknown', error, { step: 'sendMessage_outer' });
    return res.json({
      status: false,
      message: "Lỗi xử lý tin nhắn: " + error.message
    });
  }
};

/**
 * Clear conversation history
 */
const clearHistory = async (req, res) => {
  try {
    const { sessionId } = req.body;

    if (!sessionId) {
      return res.json({ status: false, message: "Thiếu sessionId" });
    }

    const historyCount = conversationHistory[sessionId]?.length || 0;
    delete conversationHistory[sessionId];

    console.log(`[ChatbotController] Conversation history cleared for session ${sessionId.substring(0, 10)}... (${historyCount} messages)`);

    return res.json({
      status: true,
      message: "Xóa lịch sử trò chuyện thành công"
    });
  } catch (error) {
    console.error("[ChatbotController] clearHistory error:", error.message);
    return res.json({
      status: false,
      message: "Lỗi xóa lịch sử: " + error.message
    });
  }
};

/**
 * Get conversation history
 */
const getHistory = async (req, res) => {
  try {
    const { sessionId } = req.query;

    if (!sessionId) {
      return res.json({ status: false, message: "Thiếu sessionId" });
    }

    const history = conversationHistory[sessionId] || [];

    return res.json({
      status: true,
      message: "Lấy lịch sử thành công",
      data: {
        sessionId,
        messageCount: history.length,
        messages: history
      }
    });
  } catch (error) {
    console.error("[ChatbotController] getHistory error:", error.message);
    return res.json({
      status: false,
      message: "Lỗi lấy lịch sử: " + error.message
    });
  }
};

/**
 * Get user insight (for debugging/analytics)
 * Endpoint này hữu ích để xem AI thấy gì về user
 */
const getUserInsight = async (req, res) => {
  try {
    const { userId } = req.query;

    if (!userId) {
      return res.json({ status: false, message: "Thiếu userId" });
    }

    const insight = await userInsightBuilder.buildUserInsight(userId);

    return res.json({
      status: true,
      message: "Lấy user insight thành công",
      data: insight
    });
  } catch (error) {
    console.error("[ChatbotController] getUserInsight error:", error.message);
    return res.json({
      status: false,
      message: "Lỗi lấy insight: " + error.message
    });
  }
};

/**
 * Get recommended courts for user (with caching)
 */
const getRecommendedCourts = async (req, res) => {
  try {
    const { userId, limit = 5 } = req.query;

    if (!userId) {
      return res.json({ status: false, message: "Thiếu userId" });
    }

    // ⭐ CHECK CACHE FIRST
    const cachedResult = _getCachedRecommendations(parseInt(userId));
    if (cachedResult) {
      return res.json({
        status: true,
        message: "Lấy sân gợi ý thành công (từ cache)",
        data: cachedResult.data
      });
    }

    const insight = await userInsightBuilder.buildUserInsight(userId);
    
    // ✅ ENSURE avoidedCourtIds is always array
    const avoidedCourtIds = Array.isArray(insight._technical?.avoidedCourtIds) 
      ? insight._technical.avoidedCourtIds 
      : [];

    // ✅ ENSURE priceRange always has min & max
    const priceRange = insight._technical?.priceRange;
    const safepriceRange = priceRange && typeof priceRange === 'object'
      ? {
          min: priceRange.min !== undefined && priceRange.min !== null ? priceRange.min : 0,
          max: priceRange.max !== undefined && priceRange.max !== null ? priceRange.max : 999999999
        }
      : { min: 0, max: 999999999 };

    console.log('[ChatbotController] getRecommendedCourts - Input:');
    console.log('  - preferredFieldTypeIds:', insight._technical?.preferredFieldTypeIds);
    console.log('  - preferredAreaIds:', insight._technical?.preferredAreaIds);
    console.log('  - priceRange:', safepriceRange);
    console.log('  - avoidedCourtIds:', avoidedCourtIds);
    console.log('  - limit:', limit);

    const courts = await courtService.getRecommendedCourts(
      {
        // ✅ Truyền actual values từ insight, ensure arrays
        preferredFieldTypeIds: Array.isArray(insight._technical?.preferredFieldTypeIds)
          ? insight._technical.preferredFieldTypeIds
          : [],
        preferredAreaIds: Array.isArray(insight._technical?.preferredAreaIds)
          ? insight._technical.preferredAreaIds
          : [],
        priceRange: safepriceRange
      },
      avoidedCourtIds,
      Number(limit) || 5
    );

    // ⭐ CACHE THE RESULT
    _setCachedRecommendations(parseInt(userId), courts);

    console.log('[ChatbotController] getRecommendedCourts - Result: found', courts?.length || 0, 'courts');

    return res.json({
      status: true,
      message: "Lấy sân gợi ý thành công",
      data: courts
    });
  } catch (error) {
    console.error("[ChatbotController] getRecommendedCourts error:", error.message);
    return res.json({
      status: false,
      message: "Lỗi lấy sân gợi ý: " + error.message
    });
  }
};

/**
 * Private: Get default insight for new users
 */
function _getDefaultInsight() {
  return {
    bookingStats: {
      totalBookings: 0,
      averageSpending: "Chưa có dữ liệu"
    },
    preferredFieldType: "Tất cả loại sân",
    preferredArea: "Tất cả khu vực",
    preferredTimeSlot: "Bất kỳ lúc nào",
    ratingPattern: {
      averageRating: 0,
      totalReviews: 0,
      isSelective: false
    },
    favoriteCourts: [],
    avoidedCourts: [],
    _technical: {
      preferredFieldTypeIds: [],
      preferredAreaIds: [],
      priceRange: { min: 0, max: 999999999 },
      avoidedCourtIds: []
    }
  };
}

/**
 * ⭐ NEW: Get cache stats (for monitoring)
 */
const getCacheStats = async (req, res) => {
  try {
    const cacheKeys = Object.keys(recommendedCourtsCache);
    const rateLimitKeys = Object.keys(rateLimitMap);
    const now = Date.now();

    const cacheInfo = cacheKeys.map(userId => {
      const cache = recommendedCourtsCache[userId];
      const age = now - cache.timestamp;
      const isExpired = age > CACHE_TTL;
      return {
        userId,
        cachedCount: cache.data.length,
        ageSeconds: Math.round(age / 1000),
        isExpired
      };
    });

    const rateLimitInfo = rateLimitKeys.map(sessionId => {
      const record = rateLimitMap[sessionId];
      return {
        sessionId: sessionId.substring(0, 10) + '...',
        messagesSinceMinute: record.timestamps.length,
        isBlocked: record.blockedUntil && now < record.blockedUntil,
        blockedUntilSeconds: record.blockedUntil ? Math.round((record.blockedUntil - now) / 1000) : 0
      };
    });

    return res.json({
      status: true,
      message: "Cache stats retrieved",
      data: {
        cacheStats: {
          totalCachedUsers: cacheKeys.length,
          ttlSeconds: Math.round(CACHE_TTL / 1000),
          details: cacheInfo
        },
        rateLimitStats: {
          totalTrackedSessions: rateLimitKeys.length,
          maxMessagesPerMinute: RATE_LIMIT_MAX,
          details: rateLimitInfo
        },
        conversationHistoryCount: Object.keys(conversationHistory).length
      }
    });
  } catch (error) {
    console.error("[ChatbotController] getCacheStats error:", error.message);
    return res.json({
      status: false,
      message: "Lỗi lấy cache stats: " + error.message
    });
  }
};

module.exports = {
  sendMessage,
  clearHistory,
  getHistory,
  getUserInsight,
  getRecommendedCourts,
  getCacheStats
};
