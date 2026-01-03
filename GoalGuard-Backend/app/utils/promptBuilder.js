/**
 * PromptBuilder - FINAL ABSOLUTE PRODUCTION (FIX GREETING LOGIC)
 * - Hello luôn chỉ chào, KHÔNG tư vấn (dù có age/gender/lịch sử)
 * - Hỏi tuổi/giới 1 lần nếu thiếu
 * - Không trả lời → tư vấn chung
 * - Bắt buộc dùng recommendedCourts, cấm bịa sân
 * - Format sạch, link 3500
 */

class PromptBuilder {
  buildDynamicPrompt(
    userInsight = {},
    userInfo = {},
    recommendedCourts = [],
    userMessage = '',
    conversationLength = 0
  ) {
    return `
${this._buildSystemPrompt()}

${this._buildPhaseRule(userMessage, userInfo, conversationLength)}

${this._buildUserContext(userInsight, userInfo)}

${this._buildCourtList(recommendedCourts)}

${this._buildInstruction()}

Tin nhắn người dùng: "${userMessage}"
`;
  }

  /* ================= SYSTEM ================= */
  _buildSystemPrompt() {
    return `
Bạn là GoalGuard – chatbot tư vấn sân thể thao chuyên nghiệp.

Môn hỗ trợ:
bóng đá, futsal, cầu lông, tennis, pickleball, bóng bàn, bóng chuyền, bóng rổ.

KHÔNG hỗ trợ:
gym, yoga, bơi lội, môn không cần sân.

Phong cách:
- Tiếng Việt tự nhiên, thân thiện
- Không markdown, không emoji
- Không viết liền thành đoạn dài
`;
  }

  /* ================= PHASE ================= */
  _buildPhaseRule(userMessage, userInfo, conversationLength = 0) {
    const msg = userMessage.toLowerCase().trim();

    // ⭐ TUYỆT ĐỐI: Nếu conversationLength > 0, KHÔNG bao giờ vào GREETING PHASE
    // Chỉ chào lần đầu tiên khi conversationLength = 0 EXCLUSIVELY
    if (conversationLength > 0) {
      // Đã chào rồi, SKIP greeting hoàn toàn
      // Xử lý theo các phase khác
      
      // ⭐ DETECT: Nếu user cung cấp tuổi + giới tính trong message này
      const hasAgePattern = /(\d{1,3})\s*(?:tuổi|tuoi|age)/i.test(msg);
      const hasGenderPattern = /(nam|nữ|male|female|trai|gái)/i.test(msg);
      const userProvidedDemographic = hasAgePattern && hasGenderPattern;

      const asked = !!userInfo.askedDemographic;
      const hasAge = !!userInfo.age;
      const hasGender = userInfo.gender === 'male' || userInfo.gender === 'female';

      const effectivelyHasAge = hasAge || hasAgePattern;
      const effectivelyHasGender = hasGender || hasGenderPattern;

      // Chưa từng hỏi tuổi/giới VÀ user chưa cung cấp → hỏi 1 lần
      if (!asked && !userProvidedDemographic && (!hasAge || !hasGender)) {
        return `
=== PHASE: HỎI THÔNG TIN ===
- HỎI tuổi + giới tính 1 lần duy nhất
- KHÔNG chào lại
- KHÔNG tư vấn môn
- KHÔNG liệt kê sân
- Hỏi rõ: "Bạn bao nhiêu tuổi và giới tính là gì?" hoặc tương tự
`;
      }

      // ⭐ Đã hỏi nhưng user không trả lời (và không cung cấp trong message này)
      if (asked && !userProvidedDemographic && (!hasAge || !hasGender)) {
        return `
=== PHASE: TƯ VẤN CHUNG ===
- Tư vấn các môn phổ biến (bóng đá, cầu lông, tennis, pickleball, bóng chuyền)
- KHÔNG cá nhân hóa theo tuổi/giới
- ĐƯỢC liệt kê sân từ danh sách dưới
- KHÔNG chào lại
`;
      }

      // ⭐ Có đủ thông tin (từ DB hoặc từ message) → cá nhân hóa theo tuổi/giới
      const effectiveAge = userInfo.age || this._extractAge(msg);
      const effectiveGender = userInfo.gender || this._extractGender(msg);
      
      if (!effectiveAge || !effectiveGender) {
        // Nếu vẫn không có info đủ → tư vấn chung
        return `
=== PHASE: TƯ VẤN CHUNG ===
- Tư vấn các môn phổ biến (bóng đá, cầu lông, tennis, pickleball, bóng chuyền)
- KHÔNG cá nhân hóa theo tuổi/giới
- ĐƯỢC liệt kê sân từ danh sách dưới
`;
      }

      // Có đủ thông tin → cá nhân hóa
      const ageGroup = this._getAgeGroup(effectiveAge);
      const genderLabel = effectiveGender === 'female' || effectiveGender === 'nữ' ? 'nữ' : 'nam';
      
      let personalizationTip = `
=== PHASE: TƯ VẤN CÁ NHÂN HÓA ===
Hồ sơ: ${genderLabel}, ${effectiveAge} tuổi (${ageGroup})
KHÔNG chào lại, chỉ tư vấn + giải thích lý do
`;
      
      if (effectiveAge >= 30) {
        personalizationTip += `
Gợi ý: Người lớn thích các môn vừa sức, an toàn. Ưu tiên:
- Cầu lông: Phù hợp mọi tuổi, linh hoạt, an toàn
- Pickleball: Ít chấn thương, vui vẻ, dễ chơi
- Tennis: Nếu có kinh nghiệm
- Bóng đá/futsal: Nếu thường xuyên tập
`;
      } else if (effectiveAge >= 18) {
        personalizationTip += `
Gợi ý: Người trẻ thích thách đấu, năng lượng cao. Ưu tiên:
- Bóng đá/futsal: Thể thao năng lượng cao, thú vị
- Cầu lông: Kỹ thuật cao, cạnh tranh
- Tennis: Phát triển kỹ năng
- Bóng rổ: Đơn giản, vui
`;
      } else {
        personalizationTip += `
Gợi ý: Thanh niên cần phát triển kỹ năng và sức khỏe. Ưu tiên:
- Bóng đá/futsal: Phát triển thể lực
- Cầu lông: Kỹ thuật và phối hợp
- Bóng chuyền: Hoạt động tập thể
- Pickleball: Học cơ bản, vui vẻ
`;
      }

      personalizationTip += `
- Ưu tiên lịch sử đặt sân nếu có
- ĐƯỢC liệt kê sân từ danh sách dưới
`;
      return personalizationTip;
    }

    // ⭐ GREETING PHASE: Chỉ xảy ra khi conversationLength = 0
    // Kiểm tra strict: message CHÍNH XÁC là greeting
    const isSimpleGreeting =
      msg === 'hello' ||
      msg === 'hi' ||
      msg === 'chào' ||
      msg === 'chào bạn' ||
      msg === 'xin chào' ||
      msg === 'alo' ||
      msg === 'hey' ||
      msg.startsWith('chào');

    if (isSimpleGreeting && conversationLength === 0) {
      return `
=== PHASE: CHÀO HỎI ===
- Chỉ chào lại thân thiện
- Hỏi xem bạn có cần tư vấn sân không
- CẤM tư vấn môn
- CẤM liệt kê sân
- CẤM hỏi tuổi/giới tính lần này
- Chỉ chào hỏi vui vẻ, ví dụ: "Chào bạn! Mình có thể giúp gì cho bạn, bạn muốn tìm sân hoặc cần tư vấn không?"
`;
    }

    // ⭐ Nếu conversationLength = 0 nhưng không phải greeting
    // (ví dụ user hỏi trực tiếp về tư vấn mà không chào)
    // → Hỏi tuổi/giới tính
    if (conversationLength === 0 && !isSimpleGreeting) {
      const asked = !!userInfo.askedDemographic;
      const hasAge = !!userInfo.age;
      const hasGender = userInfo.gender === 'male' || userInfo.gender === 'female';

      if (!asked && (!hasAge || !hasGender)) {
        return `
=== PHASE: HỎI THÔNG TIN ===
- HỎI tuổi + giới tính 1 lần duy nhất
- KHÔNG chào lại
- KHÔNG tư vấn môn
- KHÔNG liệt kê sân
- Hỏi rõ: "Bạn bao nhiêu tuổi và giới tính là gì?" hoặc tương tự
`;
      }
    }

    // Fallback: TƯ VẤN CHUNG
    return `
=== PHASE: TƯ VẤN CHUNG ===
- Tư vấn các môn phổ biến (bóng đá, cầu lông, tennis, pickleball, bóng chuyền)
- KHÔNG cá nhân hóa theo tuổi/giới
- ĐƯỢC liệt kê sân từ danh sách dưới
`;
  }

  /**
   * Trích xuất tuổi từ message (đơn giản)
   * @private
   */
  _extractAge(msg) {
    const match = msg.match(/(\d{1,3})\s*(?:tuổi|tuoi|age)/i);
    if (match) {
      const age = parseInt(match[1]);
      return (age >= 8 && age <= 120) ? age : null;
    }
    return null;
  }

  /**
   * Trích xuất giới tính từ message (đơn giản)
   * @private
   */
  _extractGender(msg) {
    if (/(nam|male|trai)/i.test(msg)) return 'male';
    if (/(nữ|female|gái)/i.test(msg)) return 'female';
    return null;
  }

  /**
   * Phân loại nhóm tuổi
   * @private
   */
  _getAgeGroup(age) {
    if (!age) return 'Chưa xác định';
    if (age < 18) return 'Dưới 18';
    if (age < 30) return '18-30';
    if (age < 45) return '30-45';
    if (age < 60) return '45-60';
    return 'Trên 60';
  }

  /* ================= CONTEXT ================= */
  _buildUserContext(userInsight, userInfo) {
    let ctx = `
=== HỒ SƠ USER ===
Tuổi: ${userInfo.age || 'Chưa cung cấp'}
Giới tính: ${
      userInfo.gender === 'male'
        ? 'Nam'
        : userInfo.gender === 'female'
        ? 'Nữ'
        : 'Chưa cung cấp'
    }
Đã hỏi thông tin cá nhân: ${userInfo.askedDemographic ? 'Có' : 'Chưa'}

`;

    const bookings = userInsight?.bookingStats?.totalBookings || 0;
    if (bookings > 0) {
      ctx += `Lịch sử: Đã đặt ${bookings} lần
Loại sân quen: ${userInsight.preferredFieldType || 'Chưa rõ'}
Khu vực quen: ${userInsight.preferredArea || 'Chưa rõ'}
Giờ quen: ${userInsight.preferredTimeSlot || 'Chưa rõ'}
`;
      if (userInsight.favoriteCourts?.length) {
        ctx += `Sân yêu thích: ${userInsight.favoriteCourts
          .map(c => c.name)
          .join(', ')}\n`;
      }
    } else {
      ctx += `Lịch sử: User mới, chưa đặt sân lần nào\n`;
    }

    return ctx;
  }

  /* ================= DANH SÁCH SÂN ================= */
  _buildCourtList(recommendedCourts) {
    if (recommendedCourts.length === 0) {
      return `
=== DANH SÁCH SÂN GỢI Ý ===
Không có sân phù hợp hiện tại
`;
    }

    let list = `
=== DANH SÁCH SÂN GỢI Ý (${recommendedCourts.length} sân) ===
`;
    recommendedCourts.forEach(court => {
      list += `
Tên: ${court.name}
ID: ${court.id}
Khu vực: ${court.area_name || 'N/A'}
Loại sân: ${court.field_type || 'N/A'}
Giá: ${court.price ? court.price + 'đ/giờ' : 'Liên hệ'}
Đánh giá: ${parseFloat(court.avg_rating || 0).toFixed(1)}/5 (${court.review_count || 0} lượt)

`;
    });
    return list;
  }

  /* ================= INSTRUCTION ================= */
  _buildInstruction() {
    return `
=== QUY TẮC TRẢ LỜI BẮT BUỘC ===

0. TUYỆT ĐỐI KHÔNG CHÀO LẠI + KHÔNG HỎI LẠI:
- Nếu đã chào lần đầu, KHÔNG chào lại
- Nếu user đã cung cấp tuổi/giới tính → KHÔNG hỏi lại, chuyển sang tư vấn
- Chỉ chào/hỏi lần đầu tiên duy nhất

1. GREETING PHASE (User chào lần đầu, conversationLength = 0):
- Chỉ chào lại thân thiện (ví dụ: "Chào bạn! 👋")
- Hỏi xem bạn có cần tư vấn không (ví dụ: "Mình có thể giúp gì cho bạn ạ? Bạn muốn tìm sân hoặc cần tư vấn không?")
- KHÔNG tư vấn môn
- KHÔNG liệt kê sân
- KHÔNG hỏi tuổi/giới tính
- Chỉ 1-2 câu hỏi vui vẻ, thân thiện

2. KHI HỎI TUỔI/GIỚI TÍNH (PHASE HỎI THÔNG TIN) - VUI VẺ, THÂN THIỆN:
- Hỏi thân thiện: "Để tôi có thể tư vấn chính xác, bạn cho mình biết tuổi và giới tính được không ạ?"
- Hoặc: "Bạn bao nhiêu tuổi và là nam hay nữ thế?"
- KHÔNG hỏi lạnh lùng
- KHÔNG chào lại
- KHÔNG tư vấn môn
- Chỉ hỏi, không liệt kê sân

3. KHI TƯ VẤN CÓ TUỔI/GIỚI TÍNH (PHASE TƯ VẤN CÁ NHÂN HÓA):
- BẮT BUỘC giải thích LÝ DO tại sao chọn những môn này
- Format: [Lời giải thích + lý do] → [DÒNG TRỐNG] → [Danh sách sân]
- Ví dụ tốt:
  "Với tuổi 55 là nữ, tôi gợi ý các môn vừa sức, an toàn:
  - Cầu lông: Linh hoạt, an toàn, phù hợp mọi tuổi
  - Pickleball: Ít chấn thương, dễ chơi, vui vẻ"
- SAU ĐÓ mới liệt kê sân cụ thể

4. KHI LIỆT KÊ SÂN:
- CHỈ dùng sân từ "DANH SÁCH SÂN GỢI Ý"
- TUYỆT ĐỐI KHÔNG bịa sân
- Format mỗi sân:
Tên sân
Khu vực: ...
Loại sân: ...
Giá: ...đ/giờ
Link: http://localhost:3500/product-detail/ID

5. CẤU TRÚC XUỐNG DÒNG CẦN THIẾT:
- LUÔN tách từng đoạn tư vấn bằng DÒNG TRỐNG
- LUÔN xuống dòng trước khi liệt kê sân
- LUÔN có DÒNG TRỐNG giữa các sân
- LUÔN kết thúc bằng 1 câu hỏi trên dòng riêng

Ví dụ format ĐÚNG:
Với tuổi 55 là nữ, tôi gợi ý các môn vừa sức:
- Cầu lông: An toàn, linh hoạt
- Pickleball: Ít chấn thương, vui vẻ

[DÒNG TRỐNG]

Sân Pickleball HUS
Khu vực: Thanh Xuân
Loại sân: Sân Pickleball
Giá: 220000.00đ/giờ
Link: http://localhost:3500/product-detail/7

[DÒNG TRỐNG]

Sân cầu lông PTIT
Khu vực: Hà Đông
Loại sân: Sân cầu lông
Giá: 120000.00đ/giờ
Link: http://localhost:3500/product-detail/3

[DÒNG TRỐNG]

Bạn muốn đặt sân lúc nào?
`;
  }
}

module.exports = new PromptBuilder();
